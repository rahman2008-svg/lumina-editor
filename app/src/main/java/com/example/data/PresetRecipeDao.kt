package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PresetRecipeDao {
    @Query("SELECT * FROM preset_recipes ORDER BY timestamp DESC")
    fun getAllRecipes(): Flow<List<PresetRecipe>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: PresetRecipe)

    @Query("DELETE FROM preset_recipes WHERE id = :id")
    suspend fun deleteRecipeById(id: Int)

    @Query("SELECT * FROM preset_recipes WHERE id = :id")
    suspend fun getRecipeById(id: Int): PresetRecipe?
}
