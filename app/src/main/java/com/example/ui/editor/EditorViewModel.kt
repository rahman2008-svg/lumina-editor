package com.example.ui.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.PresetRecipe
import com.example.data.PresetRecipeRepository
import com.example.ui.image.ImageProcessor
import com.example.ui.image.ImageProcessor.AdjustmentState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.Stack

class EditorViewModel(
    private val repository: PresetRecipeRepository,
    private val context: Context
) : ViewModel() {

    enum class ToolTab {
        Filters, AdjustLight, AdjustColor, VignetteLeaks, Curves, CropRotate, Recipes
    }

    // Saved Preset Recipes from Room Database
    val savedRecipes: StateFlow<List<PresetRecipe>> = repository.allRecipes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Image Bitmaps
    private var originalFullResBitmap: Bitmap? = null
    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    
    // Live displayed image (with adjustments applied)
    private val _displayedBitmap = MutableStateFlow<Bitmap?>(null)
    val displayedBitmap: StateFlow<Bitmap?> = _displayedBitmap.asStateFlow()

    // Active Tab
    private val _activeTab = MutableStateFlow(ToolTab.Filters)
    val activeTab: StateFlow<ToolTab> = _activeTab.asStateFlow()

    // Selected Preset Filter name
    private val _selectedFilter = MutableStateFlow("Original")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    // Live adjustments state
    private val _adjustments = MutableStateFlow(AdjustmentState())
    val adjustments: StateFlow<AdjustmentState> = _adjustments.asStateFlow()

    // Undo/Redo stacks
    private val undoStack = Stack<AdjustmentState>()
    private val redoStack = Stack<AdjustmentState>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    // Progress/Status states
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _exportSuccessMessage = MutableStateFlow<String?>(null)
    val exportSuccessMessage: StateFlow<String?> = _exportSuccessMessage.asStateFlow()

    // Job to handle real-time image rendering with debouncing
    private var renderJob: Job? = null

    init {
        // Load default photo on initialization
        loadDefaultPhoto()
    }

    private fun loadDefaultPhoto() {
        viewModelScope.launch(Dispatchers.IO) {
            _isProcessing.value = true
            try {
                val options = BitmapFactory.Options().apply { inScaled = false }
                val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_sample_photo, options)
                if (bitmap != null) {
                    setPhotoBitmaps(bitmap)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun loadCustomPhoto(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _isProcessing.value = true
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (bitmap != null) {
                    // Reset editing states
                    resetAdjustments()
                    setPhotoBitmaps(bitmap)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isProcessing.value = false
            }
        }
    }

    private suspend fun setPhotoBitmaps(fullRes: Bitmap) = withContext(Dispatchers.Default) {
        originalFullResBitmap = fullRes
        
        // Generate a screen-optimized downscaled preview bitmap
        // Target max dimension of 1080px for high-performance fluid slider rendering
        val maxDimension = 1080
        val scale = minOf(
            1f,
            maxDimension.toFloat() / maxOf(fullRes.width, fullRes.height)
        )
        
        val preview = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                fullRes,
                (fullRes.width * scale).toInt(),
                (fullRes.height * scale).toInt(),
                true
            )
        } else {
            fullRes.copy(Bitmap.Config.ARGB_8888, true)
        }

        _previewBitmap.value = preview
        // Initial render
        triggerRender()
    }

    fun updateTab(tab: ToolTab) {
        _activeTab.value = tab
    }

    /**
     * Updates individual adjustment slider values and debounces rendering to keep UI highly responsive.
     */
    fun updateAdjustment(update: (AdjustmentState) -> AdjustmentState) {
        val oldState = _adjustments.value
        val newState = update(oldState)
        _adjustments.value = newState
        
        // Add to undo stack on a slider change
        // To avoid flooding the stack during active sliding, we only push states occasionally
        // or when they pause. For simplicity, we trigger render instantly and manage stack separately on touch up.
        triggerRender()
    }

    /**
     * Push active state to undo stack when a gesture concludes (e.g., slider release).
     */
    fun saveStateForUndo() {
        val current = _adjustments.value
        if (undoStack.isEmpty() || undoStack.peek() != current) {
            undoStack.push(current)
            redoStack.clear()
            _canUndo.value = true
            _canRedo.value = false
        }
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            val current = _adjustments.value
            redoStack.push(current)
            _canRedo.value = true

            val previous = undoStack.pop()
            _adjustments.value = previous
            _canUndo.value = undoStack.isNotEmpty()
            
            triggerRender()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val current = _adjustments.value
            undoStack.push(current)
            _canUndo.value = true

            val next = redoStack.pop()
            _adjustments.value = next
            _canRedo.value = redoStack.isNotEmpty()

            triggerRender()
        }
    }

    fun selectFilter(filterName: String) {
        val filterState = ImageProcessor.FILTERS[filterName] ?: return
        saveStateForUndo()
        _selectedFilter.value = filterName
        _adjustments.value = filterState
        triggerRender()
    }

    private fun triggerRender() {
        renderJob?.cancel()
        renderJob = viewModelScope.launch(Dispatchers.Default) {
            // Tiny debounce (16ms = 1 frame) to avoid choking the thread if sliders move extremely fast
            delay(16)
            val preview = _previewBitmap.value ?: return@launch
            val adjusted = ImageProcessor.processImage(preview, _adjustments.value)
            _displayedBitmap.value = adjusted
        }
    }

    // Reset all adjustments back to original
    fun resetAdjustments() {
        saveStateForUndo()
        _selectedFilter.value = "Original"
        _adjustments.value = AdjustmentState()
        triggerRender()
    }

    // Rotate photo 90 degrees clockwise
    fun rotatePhoto() {
        viewModelScope.launch(Dispatchers.Default) {
            _isProcessing.value = true
            try {
                val fullRes = originalFullResBitmap ?: return@launch
                val matrix = Matrix().apply { postRotate(90f) }
                val rotatedFull = Bitmap.createBitmap(fullRes, 0, 0, fullRes.width, fullRes.height, matrix, true)
                setPhotoBitmaps(rotatedFull)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isProcessing.value = false
            }
        }
    }

    // Flip photo horizontally
    fun flipPhotoHorizontal() {
        viewModelScope.launch(Dispatchers.Default) {
            _isProcessing.value = true
            try {
                val fullRes = originalFullResBitmap ?: return@launch
                val matrix = Matrix().apply { postScale(-1f, 1f) }
                val flippedFull = Bitmap.createBitmap(fullRes, 0, 0, fullRes.width, fullRes.height, matrix, true)
                setPhotoBitmaps(flippedFull)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isProcessing.value = false
            }
        }
    }

    // Crop photo with a preset aspect ratio (simply crops the fullRes center and updates preview)
    fun cropPhoto(aspectRatioX: Int, aspectRatioY: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            _isProcessing.value = true
            try {
                val fullRes = originalFullResBitmap ?: return@launch
                val w = fullRes.width
                val h = fullRes.height

                val targetRatio = aspectRatioX.toFloat() / aspectRatioY.toFloat()
                val currentRatio = w.toFloat() / h.toFloat()

                var cropWidth = w
                var cropHeight = h
                var xOffset = 0
                var yOffset = 0

                if (currentRatio > targetRatio) {
                    cropWidth = (h * targetRatio).toInt()
                    xOffset = (w - cropWidth) / 2
                } else {
                    cropHeight = (w / targetRatio).toInt()
                    yOffset = (h - cropHeight) / 2
                }

                val cropped = Bitmap.createBitmap(fullRes, xOffset, yOffset, cropWidth, cropHeight)
                setPhotoBitmaps(cropped)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isProcessing.value = false
            }
        }
    }

    // Save Custom Preset Recipe in local database
    fun savePresetRecipe(recipeName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val adj = _adjustments.value
            // Serialize curves coordinates to a simple string
            val curveStr = adj.curvePoints.joinToString(",") { "${it.x},${it.y}" }
            
            val recipe = PresetRecipe(
                name = recipeName,
                exposure = adj.exposure,
                contrast = adj.contrast,
                highlights = adj.highlights,
                shadows = adj.shadows,
                temperature = adj.temperature,
                tint = adj.tint,
                saturation = adj.saturation,
                vibrance = adj.vibrance,
                clarity = adj.clarity,
                vignette = adj.vignette,
                lightLeakType = adj.lightLeakType,
                lightLeakIntensity = adj.lightLeakIntensity,
                curvePoints = curveStr
            )
            repository.insert(recipe)
        }
    }

    // Apply saved preset recipe
    fun applyPresetRecipe(recipe: PresetRecipe) {
        saveStateForUndo()
        
        // Parse curve points from string
        val curvePointsList = try {
            val tokens = recipe.curvePoints.split(",")
            val list = mutableListOf<Offset>()
            for (i in tokens.indices step 2) {
                if (i + 1 < tokens.size) {
                    list.add(Offset(tokens[i].toFloat(), tokens[i + 1].toFloat()))
                }
            }
            if (list.isEmpty()) listOf(Offset(0f,0f), Offset(1f,1f)) else list
        } catch (e: Exception) {
            listOf(Offset(0f, 0f), Offset(1f, 1f))
        }

        val parsedState = AdjustmentState(
            exposure = recipe.exposure,
            contrast = recipe.contrast,
            highlights = recipe.highlights,
            shadows = recipe.shadows,
            temperature = recipe.temperature,
            tint = recipe.tint,
            saturation = recipe.saturation,
            vibrance = recipe.vibrance,
            clarity = recipe.clarity,
            vignette = recipe.vignette,
            lightLeakType = recipe.lightLeakType,
            lightLeakIntensity = recipe.lightLeakIntensity,
            curvePoints = curvePointsList
        )

        _selectedFilter.value = recipe.name
        _adjustments.value = parsedState
        triggerRender()
    }

    // Delete saved recipe
    fun deletePresetRecipe(recipeId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(recipeId)
        }
    }

    // Clear export success message
    fun clearExportSuccess() {
        _exportSuccessMessage.value = null
    }

    /**
     * Exports the edited photo in FULL HIGH RESOLUTION to the system gallery offline!
     */
    fun exportEditedImage() {
        viewModelScope.launch(Dispatchers.Default) {
            _isProcessing.value = true
            try {
                val fullRes = originalFullResBitmap ?: return@launch
                
                // 1. Process full high-resolution image with the exact same adjustment values
                val exportedFullRes = ImageProcessor.processImage(fullRes, _adjustments.value)
                
                // 2. Save full high-res image to MediaStore
                val savedUri = saveBitmapToGallery(context, exportedFullRes)
                
                withContext(Dispatchers.Main) {
                    if (savedUri != null) {
                        _exportSuccessMessage.value = "Photo saved successfully to Gallery!"
                    } else {
                        _exportSuccessMessage.value = "Error saving photo. Please try again."
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    _exportSuccessMessage.value = "Export failed: ${e.localizedMessage}"
                }
            } finally {
                _isProcessing.value = false
            }
        }
    }

    private suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Uri? = withContext(Dispatchers.IO) {
        val filename = "Lumina_${System.currentTimeMillis()}.jpg"
        var outputStream: OutputStream? = null
        var uri: Uri? = null

        try {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LuminaEditor")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

            if (uri != null) {
                outputStream = resolver.openOutputStream(uri)
                if (outputStream != null) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            if (uri != null) {
                context.contentResolver.delete(uri, null, null)
                uri = null
            }
        } finally {
            outputStream?.close()
        }
        uri
    }
}

/**
 * ViewModel Factory to pass application context and Room repository cleanly.
 */
class EditorViewModelFactory(
    private val repository: PresetRecipeRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EditorViewModel::class.java)) {
            return EditorViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
