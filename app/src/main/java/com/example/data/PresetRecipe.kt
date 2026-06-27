package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "preset_recipes")
data class PresetRecipe(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    // Adjustments
    val exposure: Float = 0f,       // -1f to 1f
    val contrast: Float = 0f,       // -1f to 1f
    val highlights: Float = 0f,     // -1f to 1f
    val shadows: Float = 0f,        // -1f to 1f
    val temperature: Float = 0f,    // -1f to 1f
    val tint: Float = 0f,           // -1f to 1f
    val saturation: Float = 0f,     // -1f to 1f
    val vibrance: Float = 0f,       // -1f to 1f
    val clarity: Float = 0f,        // -1f to 1f
    val vignette: Float = 0f,       // 0f to 1f
    // Light Leak
    val lightLeakType: String = "None", // "None", "Golden Hour", "Neon Rose", "Sun Flare", "Prism Refract"
    val lightLeakIntensity: Float = 0f, // 0f to 1f
    // Curves (serialized as string of comma-separated floats)
    val curvePoints: String = "0,0,1,1", // Start (0,0) and End (1,1)
    val timestamp: Long = System.currentTimeMillis()
)
