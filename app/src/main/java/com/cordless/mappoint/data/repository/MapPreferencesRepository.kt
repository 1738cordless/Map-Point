package com.cordless.mappoint.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cordless.mappoint.data.model.SavedGameFilterState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.mapPointDataStore: DataStore<Preferences> by preferencesDataStore(name = "map_point_prefs")

class MapPreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val favoritesKey = stringSetPreferencesKey("favorite_game_ids")
    private val lastGameKey = stringPreferencesKey("last_opened_game_id")

    private fun filterKey(gameId: String) = stringPreferencesKey("filter_state_$gameId")

    val favoriteGameIds: Flow<Set<String>> = context.mapPointDataStore.data.map { prefs ->
        prefs[favoritesKey] ?: emptySet()
    }

    val lastOpenedGameId: Flow<String?> = context.mapPointDataStore.data.map { prefs ->
        prefs[lastGameKey]
    }

    fun observeFilterState(gameId: String): Flow<SavedGameFilterState> =
        context.mapPointDataStore.data.map { prefs ->
            val raw = prefs[filterKey(gameId)]
            if (raw.isNullOrBlank()) {
                SavedGameFilterState(gameId = gameId)
            } else {
                runCatching { json.decodeFromString<SavedGameFilterState>(raw) }
                    .getOrDefault(SavedGameFilterState(gameId = gameId))
            }
        }

    fun observeAllFilterStates(gameIds: List<String>): Flow<Map<String, SavedGameFilterState>> =
        context.mapPointDataStore.data.map { prefs ->
            gameIds.associateWith { id ->
                val raw = prefs[filterKey(id)]
                if (raw.isNullOrBlank()) {
                    SavedGameFilterState(gameId = id)
                } else {
                    runCatching { json.decodeFromString<SavedGameFilterState>(raw) }
                        .getOrDefault(SavedGameFilterState(gameId = id))
                }
            }
        }

    suspend fun saveFilterState(state: SavedGameFilterState) {
        context.mapPointDataStore.edit { prefs ->
            prefs[filterKey(state.gameId)] = json.encodeToString(state)
        }
    }

    suspend fun updateFilterState(
        gameId: String,
        transform: (SavedGameFilterState) -> SavedGameFilterState
    ) {
        context.mapPointDataStore.edit { prefs ->
            val current = prefs[filterKey(gameId)]?.let {
                runCatching { json.decodeFromString<SavedGameFilterState>(it) }.getOrNull()
            } ?: SavedGameFilterState(gameId = gameId)
            val updated = transform(current)
            prefs[filterKey(gameId)] = json.encodeToString(updated)
        }
    }

    suspend fun clearFilters(gameId: String) {
        updateFilterState(gameId) { current ->
            current.copy(
                soloCategories = emptyList(),
                hiddenCategories = emptyList(),
                searchQuery = "",
                hideFound = false
            )
        }
    }

    suspend fun recordGameOpened(gameId: String) {
        context.mapPointDataStore.edit { prefs ->
            prefs[lastGameKey] = gameId
            val current = prefs[filterKey(gameId)]?.let {
                runCatching { json.decodeFromString<SavedGameFilterState>(it) }.getOrNull()
            } ?: SavedGameFilterState(gameId = gameId)
            prefs[filterKey(gameId)] = json.encodeToString(
                current.copy(lastOpenedEpochMs = System.currentTimeMillis())
            )
        }
    }

    suspend fun toggleFavorite(gameId: String) {
        context.mapPointDataStore.edit { prefs ->
            val current = prefs[favoritesKey] ?: emptySet()
            prefs[favoritesKey] = if (gameId in current) current - gameId else current + gameId
        }
    }
}
