package com.example.ui.editor

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterBAndW
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.geometry.Offset
import com.example.ui.editor.EditorViewModel.ToolTab
import com.example.ui.image.ImageProcessor.AdjustmentState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PresetRecipe
import com.example.ui.image.CurvesEditor
import com.example.ui.image.ImageProcessor

// Editorial Aesthetic - Premium dark & indigo themed color palette
private val EditorDarkBackground = Color(0xFF0F0F0F)
private val EditorPanelBackground = Color(0xFF141414)
private val EditorCardBackground = Color(0xFF1F1F1F)
private val EditorAccentCyan = Color(0xFF6366F1) // Indigo/Violet primary accent
private val EditorAccentPink = Color(0xFFEC4899) // Pink accent for dual gradient elements
private val EditorTextPrimary = Color(0xFFE0E0E0) // Warm-white editorial text
private val EditorTextSecondary = Color(0xFF9CA3AF) // Cool gray secondary text

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier
) {
    val displayedBitmap by viewModel.displayedBitmap.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val adjustments by viewModel.adjustments.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    val exportMessage by viewModel.exportSuccessMessage.collectAsState()
    val savedRecipes by viewModel.savedRecipes.collectAsState()

    var showSaveRecipeDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var recipeNameInput by remember { mutableStateOf("") }
    
    // Press and hold state for comparing original vs edited image
    var isComparing by remember { mutableStateOf(false) }

    // Media Picker launcher (No permissions required on Android!)
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.loadCustomPhoto(uri)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EditorDarkBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // 1. TOP HEADER ACTION BAR
            HeaderActionBar(
                canUndo = canUndo,
                canRedo = canRedo,
                onUndo = { viewModel.undo() },
                onRedo = { viewModel.redo() },
                onReset = { viewModel.resetAdjustments() },
                onSelectPhoto = {
                    mediaPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onExport = { viewModel.exportEditedImage() },
                onShowAbout = { showAboutDialog = true }
            )

            // 2. MAIN IMAGE CANVAS (Takes up remaining vertical space except panels)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (displayedBitmap != null) {
                    // Let the user click and hold on the canvas to inspect the unedited original image
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        isComparing = true
                                        tryAwaitRelease()
                                        isComparing = false
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = displayedBitmap!!.asImageBitmap(),
                            contentDescription = "Editing image",
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .testTag("main_editor_image"),
                            contentScale = ContentScale.Fit
                        )

                        // Visual watermark of selected filter
                        if (selectedFilter != "Original") {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(16.dp)
                                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = selectedFilter,
                                    color = EditorAccentCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        // Floating comparison label when pressing
                        if (isComparing) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Comparing Original",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Loading image",
                            tint = EditorTextSecondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Loading Photo Canvas...", color = EditorTextSecondary, fontSize = 14.sp)
                    }
                }
            }

            // 3. EDIT PANEL (SLIDERS, CURVES, RECIPES ETC.)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EditorPanelBackground)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                    )
            ) {
                // Inside content of active panel tab
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .padding(16.dp)
                ) {
                    when (activeTab) {
                        ToolTab.Filters -> FiltersPanel(
                            currentFilter = selectedFilter,
                            onFilterSelect = { viewModel.selectFilter(it) }
                        )
                        ToolTab.AdjustLight -> AdjustLightPanel(
                            state = adjustments,
                            onAdjustChange = { viewModel.updateAdjustment(it) },
                            onRelease = { viewModel.saveStateForUndo() }
                        )
                        ToolTab.AdjustColor -> AdjustColorPanel(
                            state = adjustments,
                            onAdjustChange = { viewModel.updateAdjustment(it) },
                            onRelease = { viewModel.saveStateForUndo() }
                        )
                        ToolTab.VignetteLeaks -> VignetteLeaksPanel(
                            state = adjustments,
                            onAdjustChange = { viewModel.updateAdjustment(it) },
                            onRelease = { viewModel.saveStateForUndo() }
                        )
                        ToolTab.Curves -> CurvesPanel(
                            state = adjustments,
                            onAdjustChange = { viewModel.updateAdjustment(it) },
                            onReset = {
                                viewModel.updateAdjustment { it.copy(curvePoints = listOf(Offset(0f, 0f), Offset(1f, 1f))) }
                                viewModel.saveStateForUndo()
                            }
                        )
                        ToolTab.CropRotate -> CropRotatePanel(
                            onRotate = { viewModel.rotatePhoto() },
                            onFlip = { viewModel.flipPhotoHorizontal() },
                            onCrop = { x, y -> viewModel.cropPhoto(x, y) }
                        )
                        ToolTab.Recipes -> RecipesPanel(
                            savedRecipes = savedRecipes,
                            onApply = { viewModel.applyPresetRecipe(it) },
                            onDelete = { viewModel.deletePresetRecipe(it) },
                            onSaveClick = {
                                recipeNameInput = "My Recipe ${savedRecipes.size + 1}"
                                showSaveRecipeDialog = true
                            }
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))

                // 4. BOTTOM NAVIGATION TABS BAR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TabItemButton(
                        tab = ToolTab.Filters,
                        activeTab = activeTab,
                        icon = Icons.Default.FilterBAndW,
                        label = "Filters",
                        onClick = { viewModel.updateTab(ToolTab.Filters) }
                    )
                    TabItemButton(
                        tab = ToolTab.AdjustLight,
                        activeTab = activeTab,
                        icon = Icons.Default.LightMode,
                        label = "Light",
                        onClick = { viewModel.updateTab(ToolTab.AdjustLight) }
                    )
                    TabItemButton(
                        tab = ToolTab.AdjustColor,
                        activeTab = activeTab,
                        icon = Icons.Default.ColorLens,
                        label = "Color",
                        onClick = { viewModel.updateTab(ToolTab.AdjustColor) }
                    )
                    TabItemButton(
                        tab = ToolTab.VignetteLeaks,
                        activeTab = activeTab,
                        icon = Icons.Default.AutoAwesome,
                        label = "Effects",
                        onClick = { viewModel.updateTab(ToolTab.VignetteLeaks) }
                    )
                    TabItemButton(
                        tab = ToolTab.Curves,
                        activeTab = activeTab,
                        icon = Icons.Default.ShowChart,
                        label = "Curves",
                        onClick = { viewModel.updateTab(ToolTab.Curves) }
                    )
                    TabItemButton(
                        tab = ToolTab.CropRotate,
                        activeTab = activeTab,
                        icon = Icons.Default.Crop,
                        label = "Crop/Rotate",
                        onClick = { viewModel.updateTab(ToolTab.CropRotate) }
                    )
                    TabItemButton(
                        tab = ToolTab.Recipes,
                        activeTab = activeTab,
                        icon = Icons.Default.History,
                        label = "Recipes",
                        onClick = { viewModel.updateTab(ToolTab.Recipes) }
                    )
                }
            }
        }

        // 5. LOADING / PROCESSING DIALOG OVERLAY
        if (isProcessing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(enabled = false) {}, // Prevent back clicks
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = EditorPanelBackground),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.padding(32.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = EditorAccentCyan, strokeWidth = 3.5.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Applying High-Res Formulas...",
                            color = EditorTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Processing GPU matrix tables",
                            color = EditorTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // 6. EXPORT / SAVE RECIPE SUCCESS DIALOGS
        if (exportMessage != null) {
            AlertDialog(
                onDismissRequest = { viewModel.clearExportSuccess() },
                containerColor = EditorPanelBackground,
                title = { Text("Lumina Studio", color = EditorTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                text = { Text(exportMessage!!, color = EditorTextSecondary) },
                confirmButton = {
                    Button(
                        onClick = { viewModel.clearExportSuccess() },
                        colors = ButtonDefaults.buttonColors(containerColor = EditorAccentCyan, contentColor = Color.Black)
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        if (showSaveRecipeDialog) {
            AlertDialog(
                onDismissRequest = { showSaveRecipeDialog = false },
                containerColor = EditorPanelBackground,
                title = { Text("Save Custom Preset", color = EditorTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            "Save current slider & curve values as a reusable recipe preset.",
                            color = EditorTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        OutlinedTextField(
                            value = recipeNameInput,
                            onValueChange = { recipeNameInput = it },
                            label = { Text("Preset Name") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EditorAccentCyan,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                focusedLabelColor = EditorAccentCyan,
                                unfocusedLabelColor = EditorTextSecondary,
                                focusedTextColor = EditorTextPrimary,
                                unfocusedTextColor = EditorTextPrimary
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (recipeNameInput.isNotBlank()) {
                                viewModel.savePresetRecipe(recipeNameInput)
                                showSaveRecipeDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EditorAccentCyan, contentColor = Color.Black)
                    ) {
                        Text("Save Preset", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSaveRecipeDialog = false }) {
                        Text("Cancel", color = EditorTextSecondary)
                    }
                }
            )
        }

        if (showAboutDialog) {
            AboutDeveloperDialog(onDismiss = { showAboutDialog = false })
        }
    }
}

// -------------------------------------------------------------
// CHILD UI MODULES
// -------------------------------------------------------------

@Composable
fun HeaderActionBar(
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onSelectPhoto: () -> Unit,
    onExport: () -> Unit,
    onShowAbout: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left side: Gradient Logo and Text brand
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(EditorAccentCyan, EditorAccentPink)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.BlurOn,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = "LUMINA",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = (-0.5).sp,
                    lineHeight = 16.sp
                )
                Text(
                    text = "PRO EDITOR",
                    color = Color(0xFF818CF8), // beautiful indigo text
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp,
                    lineHeight = 9.sp
                )
            }
        }

        // Right side: Undo, Redo, Reset, Load Photo and styled EXPORT button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
                    .testTag("undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = onRedo,
                enabled = canRedo,
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
                    .testTag("redo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Redo,
                    contentDescription = "Redo",
                    tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
                    .testTag("reset_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset adjustments",
                    tint = EditorTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = onSelectPhoto,
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
                    .testTag("load_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = "Pick photo",
                    tint = Color(0xFF818CF8),
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = onShowAbout,
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
                    .testTag("about_app_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "About Developer",
                    tint = Color(0xFFEC4899),
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // White rounded pill active export button matching the Editorial Aesthetic
            Button(
                onClick = onExport,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("export_photo_button")
            ) {
                Text(
                    text = "EXPORT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun TabItemButton(
    tab: EditorViewModel.ToolTab,
    activeTab: EditorViewModel.ToolTab,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val isActive = tab == activeTab
    val contentColor by animateColorAsState(if (isActive) EditorAccentCyan else EditorTextSecondary)
    val indicatorHeight by animateDpAsState(if (isActive) 3.dp else 0.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 4.dp)
            .widthIn(min = 60.dp)
            .testTag("tab_${tab.name.lowercase()}")
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 10.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(indicatorHeight)
                .background(EditorAccentCyan, RoundedCornerShape(1.5.dp))
        )
    }
}

// ---------------------------
// TABS CONTENT PANELS
// ---------------------------

@Composable
fun FiltersPanel(
    currentFilter: String,
    onFilterSelect: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Original") }
    val categoryScrollState = rememberScrollState()
    val filterScrollState = rememberScrollState()

    // Map current filter to its category automatically for sync
    LaunchedEffect(currentFilter) {
        if (currentFilter == "Original") {
            selectedCategory = "Original"
        } else {
            val matchedCategory = ImageProcessor.FILTER_CATEGORIES.firstOrNull { cat ->
                (1..40).any { idx -> ImageProcessor.getFilterName(cat, idx) == currentFilter }
            }
            if (matchedCategory != null) {
                selectedCategory = matchedCategory
            }
        }
    }

    val categories = listOf("Original") + ImageProcessor.FILTER_CATEGORIES
    val filtersForCategory = if (selectedCategory == "Original") {
        listOf("Original")
    } else {
        (1..40).map { idx -> ImageProcessor.getFilterName(selectedCategory, idx) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "FILTER CATEGORIES",
            color = EditorTextSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(categoryScrollState)
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { cat ->
                val isSelected = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isSelected) {
                                Brush.linearGradient(listOf(EditorAccentCyan, EditorAccentPink))
                            } else {
                                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.04f)))
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) Color.Transparent else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = cat.uppercase(),
                        color = if (isSelected) Color.White else EditorTextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        Text(
            text = "PRESET FORMULAS ($selectedCategory)".uppercase(),
            color = EditorTextSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(filterScrollState),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            filtersForCategory.forEach { name ->
                val isSelected = name == currentFilter
                val borderColor = if (isSelected) EditorAccentCyan else Color.White.copy(alpha = 0.08f)
                val textStyle = if (isSelected) FontWeight.Bold else FontWeight.Normal
                val textColor = if (isSelected) EditorAccentCyan else EditorTextPrimary

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onFilterSelect(name) }
                        .width(76.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .background(EditorCardBackground, RoundedCornerShape(10.dp))
                            .border(1.5.dp, borderColor, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            // Dynamic programmatically calculated gradients representing filters
                            val gradientColors = getFilterGradient(name)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(colors = gradientColors))
                            )
                            
                            // Glowing inner filter indicator
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = name,
                        color = textColor,
                        fontSize = 10.sp,
                        fontWeight = textStyle,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// Generates dynamic preview gradients for the 400+ filters programmatically
private fun getFilterGradient(name: String): List<Color> {
    if (name == "Original") return listOf(Color(0xFF33333C), Color(0xFF1F1F27))
    
    val idxStr = name.substringAfter("#", "1")
    val idx = idxStr.toIntOrNull() ?: 1
    val factor = idx / 40f
    
    return when {
        name.contains("Cinema") -> {
            listOf(
                Color(0xFF1E293B).copy(red = 0.08f + factor * 0.15f),
                Color(0xFF0F172A).copy(blue = 0.12f + (1f - factor) * 0.15f)
            )
        }
        name.contains("Cyberpunk") -> {
            listOf(
                Color(0xFFD946EF).copy(alpha = 0.3f + factor * 0.7f),
                Color(0xFF06B6D4).copy(alpha = 0.3f + (1f - factor) * 0.7f)
            )
        }
        name.contains("Vintage") -> {
            listOf(
                Color(0xFF78350F).copy(red = 0.2f + factor * 0.3f),
                Color(0xFF451A03).copy(green = 0.1f + factor * 0.2f)
            )
        }
        name.contains("Pastel") -> {
            listOf(
                Color(0xFFFBCFE8).copy(green = 0.8f - factor * 0.2f),
                Color(0xFFE0E7FF).copy(blue = 0.9f - factor * 0.1f)
            )
        }
        name.contains("Noir") -> {
            val v1 = (0.2f + factor * 0.6f)
            val v2 = (0.05f + factor * 0.3f)
            listOf(Color(v1, v1, v1), Color(v2, v2, v2))
        }
        name.contains("Teal") -> {
            listOf(
                Color(0xFFEA580C).copy(red = 0.8f + factor * 0.2f),
                Color(0xFF0D9488).copy(blue = 0.5f + factor * 0.3f)
            )
        }
        name.contains("Nordic") -> {
            listOf(
                Color(0xFFE2E8F0).copy(red = 0.5f - factor * 0.2f),
                Color(0xFF334155).copy(blue = 0.4f + factor * 0.2f)
            )
        }
        name.contains("Sunset") -> {
            listOf(
                Color(0xFFF97316).copy(red = 0.7f + factor * 0.3f),
                Color(0xFF701A75).copy(blue = 0.3f + factor * 0.5f)
            )
        }
        name.contains("Neon") -> {
            listOf(
                Color(0xFF22C55E).copy(green = 0.5f + factor * 0.5f),
                Color(0xFFEF4444).copy(red = 0.5f + factor * 0.5f)
            )
        }
        name.contains("Aura") -> {
            listOf(
                Color(0xFF6366F1).copy(blue = 0.6f + factor * 0.4f),
                Color(0xFFEC4899).copy(red = 0.6f + factor * 0.4f)
            )
        }
        else -> listOf(Color(0xFFEC407A), Color(0xFF880E4F))
    }
}

@Composable
fun AdjustLightPanel(
    state: AdjustmentState,
    onAdjustChange: ((AdjustmentState) -> AdjustmentState) -> Unit,
    onRelease: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CustomSlider(
            label = "EXPOSURE",
            value = state.exposure,
            valueRange = -1f..1f,
            onValueChange = { v -> onAdjustChange { it.copy(exposure = v) } },
            onRelease = onRelease
        )
        CustomSlider(
            label = "CONTRAST",
            value = state.contrast,
            valueRange = -1f..1f,
            onValueChange = { v -> onAdjustChange { it.copy(contrast = v) } },
            onRelease = onRelease
        )
    }
}

@Composable
fun AdjustColorPanel(
    state: AdjustmentState,
    onAdjustChange: ((AdjustmentState) -> AdjustmentState) -> Unit,
    onRelease: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Temperature slider has colorful background (cold blue on left, warm orange on right)
        CustomSlider(
            label = "TEMPERATURE",
            value = state.temperature,
            valueRange = -1f..1f,
            onValueChange = { v -> onAdjustChange { it.copy(temperature = v) } },
            onRelease = onRelease,
            trackBrush = Brush.horizontalGradient(listOf(Color(0xFF29B6F6), Color(0xFF14141A), Color(0xFFFF9100)))
        )
        CustomSlider(
            label = "TINT",
            value = state.tint,
            valueRange = -1f..1f,
            onValueChange = { v -> onAdjustChange { it.copy(tint = v) } },
            onRelease = onRelease,
            trackBrush = Brush.horizontalGradient(listOf(Color(0xFF66BB6A), Color(0xFF14141A), Color(0xFFEC407A)))
        )
        CustomSlider(
            label = "SATURATION",
            value = state.saturation,
            valueRange = -1f..1f,
            onValueChange = { v -> onAdjustChange { it.copy(saturation = v) } },
            onRelease = onRelease
        )
    }
}

@Composable
fun VignetteLeaksPanel(
    state: AdjustmentState,
    onAdjustChange: ((AdjustmentState) -> AdjustmentState) -> Unit,
    onRelease: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Vignette Slider
        CustomSlider(
            label = "VIGNETTE SHADOW",
            value = state.vignette,
            valueRange = 0f..1f,
            onValueChange = { v -> onAdjustChange { it.copy(vignette = v) } },
            onRelease = onRelease
        )

        // 2. Light Leaks Selector and Intensity Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LIGHT LEAK ELEMENT",
                    color = EditorTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val leakTypes = listOf("None", "Golden Hour", "Neon Rose", "Sun Flare", "Prism")
                    leakTypes.forEach { type ->
                        val isSel = state.lightLeakType == type
                        Box(
                            modifier = Modifier
                                .background(
                                    if (isSel) EditorAccentCyan.copy(alpha = 0.15f) else EditorCardBackground,
                                    RoundedCornerShape(6.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isSel) EditorAccentCyan else Color.White.copy(alpha = 0.05f),
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    onAdjustChange { it.copy(lightLeakType = type) }
                                    onRelease()
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = type,
                                color = if (isSel) EditorAccentCyan else EditorTextPrimary,
                                fontSize = 10.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            if (state.lightLeakType != "None") {
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.width(120.dp)) {
                    CustomSlider(
                        label = "INTENSITY",
                        value = state.lightLeakIntensity,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onAdjustChange { it.copy(lightLeakIntensity = v) } },
                        onRelease = onRelease
                    )
                }
            }
        }
    }
}

@Composable
fun CurvesPanel(
    state: AdjustmentState,
    onAdjustChange: ((AdjustmentState) -> AdjustmentState) -> Unit,
    onReset: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left side: Curves interactive grid
        Box(
            modifier = Modifier
                .size(148.dp)
                .background(Color.Black, RoundedCornerShape(8.dp))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                .padding(4.dp)
        ) {
            CurvesEditor(
                points = state.curvePoints,
                onPointsChange = { updated ->
                    onAdjustChange { it.copy(curvePoints = updated) }
                }
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Right side: Info and actions
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "RGB TONE CURVES",
                color = EditorAccentCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "• Tap grid to place node\n• Drag node to shape tones\n• Tap node to remove",
                color = EditorTextSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onReset,
                colors = ButtonDefaults.buttonColors(containerColor = EditorCardBackground, contentColor = EditorTextPrimary),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .height(28.dp)
                    .testTag("reset_curves_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Flatten Curve", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CropRotatePanel(
    onRotate: () -> Unit,
    onFlip: () -> Unit,
    onCrop: (Int, Int) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "CANVAS GEOMETRY",
            color = EditorTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rotate Button
            GeometryActionButton(
                icon = Icons.Default.Refresh,
                label = "Rotate 90°",
                onClick = onRotate,
                testTag = "rotate_button"
            )

            // Flip Button
            GeometryActionButton(
                icon = Icons.Default.Flip,
                label = "Flip Horiz",
                onClick = onFlip,
                testTag = "flip_button"
            )

            VerticalDividerDivider()

            // Crop aspect ratios
            CropAspectRatioButton(label = "1:1 Square", onClick = { onCrop(1, 1) })
            CropAspectRatioButton(label = "4:3 Classic", onClick = { onCrop(4, 3) })
            CropAspectRatioButton(label = "16:9 Cinema", onClick = { onCrop(16, 9) })
            CropAspectRatioButton(label = "3:4 Portr", onClick = { onCrop(3, 4) })
        }
    }
}

@Composable
fun RecipesPanel(
    savedRecipes: List<PresetRecipe>,
    onApply: (PresetRecipe) -> Unit,
    onDelete: (Int) -> Unit,
    onSaveClick: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SAVED RECIPES (${savedRecipes.size})",
                color = EditorTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            
            Button(
                onClick = onSaveClick,
                colors = ButtonDefaults.buttonColors(containerColor = EditorAccentCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .height(26.dp)
                    .testTag("save_recipe_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) {
                Text("Save Current", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (savedRecipes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(EditorCardBackground, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No saved recipes yet. Configure sliders and tap 'Save Current' to store your style formula!",
                    color = EditorTextSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                savedRecipes.forEach { recipe ->
                    Box(
                        modifier = Modifier
                            .width(130.dp)
                            .fillMaxHeight()
                            .background(EditorCardBackground, RoundedCornerShape(8.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                            .clickable { onApply(recipe) }
                            .padding(8.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = recipe.name,
                                color = EditorTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recipe formula",
                                    color = EditorAccentCyan,
                                    fontSize = 9.sp
                                )
                                
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = Color.Red.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDelete(recipe.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// HELPER COMPOSABLE PIECES
// -------------------------------------------------------------

@Composable
fun CustomSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onRelease: () -> Unit,
    trackBrush: Brush? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = EditorTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                text = String.format("%.2f", value),
                color = EditorAccentCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        
        Spacer(modifier = Modifier.height(2.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            // Optional custom background track brush for colorful sliders (like warmth/tint)
            if (trackBrush != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(trackBrush)
                )
            }

            Slider(
                value = value,
                valueRange = valueRange,
                onValueChange = onValueChange,
                onValueChangeFinished = onRelease,
                colors = SliderDefaults.colors(
                    activeTrackColor = if (trackBrush != null) Color.Transparent else EditorAccentCyan,
                    inactiveTrackColor = if (trackBrush != null) Color.Transparent else Color.White.copy(alpha = 0.12f),
                    thumbColor = EditorTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .testTag("slider_${label.lowercase().replace(" ", "_")}")
            )
        }
    }
}

@Composable
fun GeometryActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(76.dp)
            .background(EditorCardBackground, RoundedCornerShape(8.dp))
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = EditorAccentCyan, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, color = EditorTextPrimary, fontSize = 10.sp)
    }
}

@Composable
fun CropAspectRatioButton(
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(76.dp)
            .background(EditorCardBackground, RoundedCornerShape(8.dp))
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .testTag("crop_${label.lowercase().split(" ")[0]}")
    ) {
        Icon(imageVector = Icons.Default.Crop, contentDescription = label, tint = EditorTextSecondary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, color = EditorTextPrimary, fontSize = 10.sp, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
fun VerticalDividerDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(50.dp)
            .background(Color.White.copy(alpha = 0.08f))
    )
}

// Fixed spacing representation helper
@Composable
fun PaddingValues(horizontal: androidx.compose.ui.unit.Dp, vertical: androidx.compose.ui.unit.Dp): androidx.compose.foundation.layout.PaddingValues {
    return androidx.compose.foundation.layout.PaddingValues(horizontal, vertical)
}

@Composable
fun AboutDeveloperDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EditorAccentCyan, EditorAccentPink)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "ABOUT CREATOR",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 0.5.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Section 1: Developer
                Column {
                    Text(
                        text = "DEVELOPER",
                        color = Color(0xFF818CF8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Prince AR Abdur Rahman",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Independent App Developer passionate about building modern Android applications, productivity tools, AI-powered experiences, media players, educational apps, and next-generation digital products.",
                        color = EditorTextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Section 2: Contacts
                Column {
                    Text(
                        text = "CONNECT",
                        color = Color(0xFFEC4899),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    ContactBadge(
                        label = "WhatsApp: 01707424006",
                        onClick = { uriHandler.openUri("https://wa.me/8801707424006") }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    ContactBadge(
                        label = "WhatsApp: 01796951709",
                        onClick = { uriHandler.openUri("https://wa.me/8801796951709") }
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    ContactBadge(
                        label = "Facebook Profile",
                        onClick = { uriHandler.openUri("https://www.facebook.com/share/1BNn32qoJo/") }
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    ContactBadge(
                        label = "Instagram Profile",
                        onClick = { uriHandler.openUri("https://www.instagram.com/ur___abdur____rahman__2008") }
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Section 3: Company
                Column {
                    Text(
                        text = "STUDIO",
                        color = Color(0xFF818CF8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "NexVora Lab's Ofc",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "NexVora Lab's Ofc focuses on creating innovative Android applications designed to improve productivity, entertainment, learning, and digital experiences.\n\nMission: Build fast, beautiful, privacy-friendly, and user-focused applications accessible to everyone.",
                        color = EditorTextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Section 4: Technical & Credits
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "VERSION",
                            color = EditorTextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(text = "1.0.0", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "CREDITS",
                            color = EditorTextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(text = "Prince AR Abdur Rahman", color = Color.White, fontSize = 11.sp)
                        Text(text = "NexVora Lab's Ofc", color = Color.White, fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "© 2026 NexVora Lab's Ofc. All Rights Reserved.",
                    color = EditorTextSecondary.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("CLOSE", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        },
        containerColor = EditorPanelBackground,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag("about_dialog")
    )
}

@Composable
fun ContactBadge(
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "OPEN ↗",
            color = Color(0xFFEC4899),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
