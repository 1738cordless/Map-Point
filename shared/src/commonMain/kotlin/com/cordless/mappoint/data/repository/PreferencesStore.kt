package com.cordless.mappoint.data.repository

import com.cordless.mappoint.data.model.AppSettings
import com.cordless.mappoint.data.model.SavedGameFilterState
import kotlinx.coroutines.flow.Flow

interface PreferencesStore {
    val favoriteGameIds: Flow<Set<String>>
    val lastOpenedGameId: Flow<String?>
    val appSettings: Flow<AppSettings>

    fun observeFilterState(gameId: String): Flow<SavedGameFilterState>
    fun observeAllFilterStates(gameIds: List<String>): Flow<Map<String, SavedGameFilterState>>

    suspend fun saveFilterState(state: SavedGameFilterState)
    suspend fun updateFilterState(
        gameId: String,
        transform: (SavedGameFilterState) -> SavedGameFilterState
    )
    suspend fun clearFilters(gameId: String)
    suspend fun recordGameOpened(gameId: String)
    suspend fun toggleFavorite(gameId: String)
    suspend fun updateAppSettings(transform: (AppSettings) -> AppSettings)
}
