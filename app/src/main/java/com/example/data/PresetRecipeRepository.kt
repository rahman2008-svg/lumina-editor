package com.example.data

import kotlinx.coroutines.flow.Flow

class PresetRecipeRepository(private val presetRecipeDao: PresetRecipeDao) {
    val allRecipes: Flow<List<PresetRecipe>> = presetRecipeDao.getAllRecipes()

    suspend fun insert(recipe: PresetRecipe) {
        presetRecipeDao.insertRecipe(recipe)
    }

    suspend fun deleteById(id: Int) {
        presetRecipeDao.deleteRecipeById(id)
    }

    suspend fun getById(id: Int): PresetRecipe? {
        return presetRecipeDao.getRecipeById(id)
    }
}
