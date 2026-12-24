package com.cordless.mappoint.desktop

import com.cordless.mappoint.data.model.AppSettings
import com.cordless.mappoint.data.model.SavedGameFilterState
import com.cordless.mappoint.data.repository.PreferencesStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
private data class DesktopPrefsSnapshot(
    val favoriteGameIds: Set<String> = emptySet(),
    val lastOpenedGameId: String? = null,
    val filters: Map<String, SavedGameFilterState> = emptyMap(),
    val settings: AppSettings = AppSettings()
)

class DesktopPreferencesRepository : PreferencesStore {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val prefsFile: File by lazy {
        val appData = System.getenv("APPDATA") ?: System.getProperty("user.home") ?: "."
        File(appData, "MapPoint/preferences.json").apply {
            parentFile?.mkdirs()
        }
    }

    private val writeMutex = Mutex()
    private val state = MutableStateFlow(loadInitial())

    private fun loadInitial(): DesktopPrefsSnapshot {
        if (!prefsFile.exists()) return DesktopPrefsSnapshot()
        return runCatching {
            json.decodeFromString<DesktopPrefsSnapshot>(prefsFile.readText())
        }.getOrDefault(DesktopPrefsSnapshot())
    }

    private suspend fun mutate(transform: (DesktopPrefsSnapshot) -> DesktopPrefsSnapshot) {
        writeMutex.withLock {
            val next = transform(state.value)
            state.value = next
            withContext(Dispatchers.IO) {
                runCatching {
                    val tmp = File(prefsFile.parentFile, "preferences.json.tmp")
                    tmp.writeText(json.encodeToString(next))
                    tmp.copyTo(prefsFile, overwrite = true)
                    tmp.delete()
                }
            }
        }
    }

    override val favoriteGameIds: Flow<Set<String>> = state.map { it.favoriteGameIds }

    override val lastOpenedGameId: Flow<String?> = state.map { it.lastOpenedGameId }

    override val appSettings: Flow<AppSettings> = state.map { it.settings }

    val currentSettings: AppSettings
        get() = state.value.settings

    override fun observeFilterState(gameId: String): Flow<SavedGameFilterState> =
        state.map { it.filters[gameId] ?: SavedGameFilterState(gameId = gameId) }

    override fun observeAllFilterStates(gameIds: List<String>): Flow<Map<String, SavedGameFilterState>> =
        state.map { snap ->
            gameIds.associateWith { id -> snap.filters[id] ?: SavedGameFilterState(gameId = id) }
        }

    override suspend fun saveFilterState(state: SavedGameFilterState) {
        mutate { snap -> snap.copy(filters = snap.filters + (state.gameId to state)) }
    }

    override suspend fun updateFilterState(
        gameId: String,
        transform: (SavedGameFilterState) -> SavedGameFilterState
    ) {
        mutate { snap ->
            val current = snap.filters[gameId] ?: SavedGameFilterState(gameId = gameId)
            val updated = transform(current)
            snap.copy(filters = snap.filters + (gameId to updated))
        }
    }

    override suspend fun clearFilters(gameId: String) {
        updateFilterState(gameId) { it.showAll() }
    }

    override suspend fun recordGameOpened(gameId: String) {
        mutate { snap ->
            val current = snap.filters[gameId] ?: SavedGameFilterState(gameId = gameId)
            val updated = current.copy(lastOpenedEpochMs = System.currentTimeMillis())
            snap.copy(
                lastOpenedGameId = gameId,
                filters = snap.filters + (gameId to updated)
            )
        }
    }

    override suspend fun toggleFavorite(gameId: String) {
        mutate { snap ->
            val nextFavs = if (gameId in snap.favoriteGameIds) {
                snap.favoriteGameIds - gameId
            } else {
                snap.favoriteGameIds + gameId
            }
            snap.copy(favoriteGameIds = nextFavs)
        }
    }

    override suspend fun updateAppSettings(transform: (AppSettings) -> AppSettings) {
        mutate { snap ->
            snap.copy(settings = transform(snap.settings))
        }
    }
}
