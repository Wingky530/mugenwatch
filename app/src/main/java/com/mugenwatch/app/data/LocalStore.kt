package com.mugenwatch.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mugenwatch.app.data.model.WatchHistoryEntryDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.appDataStore by preferencesDataStore(name = "mugen_app")

@Serializable
data class LibraryEntry(
    val animeId: String,
    val anilistId: Int? = null,
    val title: String,
    val poster: String? = null,
    val banner: String? = null,
    val score: Double? = null,
    val format: String? = null,
    val status: String? = null,
    val episodes: Int? = null,
    val genres: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
    val addedAt: Long = System.currentTimeMillis()
)

class LocalStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val libraryKey = stringPreferencesKey("library_entries")
    private val historyKey = stringPreferencesKey("guest_history")
    private val searchHistoryKey = stringPreferencesKey("search_history")
    private val categoriesKey = stringPreferencesKey("library_categories")

    val library: Flow<List<LibraryEntry>> = context.appDataStore.data.map { prefs ->
        prefs[libraryKey]?.let { runCatching { json.decodeFromString<List<LibraryEntry>>(it) }.getOrDefault(emptyList()) } ?: emptyList()
    }

    val guestHistory: Flow<List<WatchHistoryEntryDto>> = context.appDataStore.data.map { prefs ->
        prefs[historyKey]?.let { runCatching { json.decodeFromString<List<WatchHistoryEntryDto>>(it) }.getOrDefault(emptyList()) } ?: emptyList()
    }

    val searchHistory: Flow<List<String>> = context.appDataStore.data.map { prefs ->
        prefs[searchHistoryKey]?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList()) } ?: emptyList()
    }

    val categories: Flow<List<String>> = context.appDataStore.data.map { prefs ->
        prefs[categoriesKey]?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList()) } ?: emptyList()
    }

    suspend fun toggleLibrary(entry: LibraryEntry) {
        context.appDataStore.edit { prefs ->
            val current = readLibrary(prefs[libraryKey]).toMutableList()
            val index = current.indexOfFirst { it.animeId == entry.animeId }
            if (index >= 0) current.removeAt(index) else current.add(0, entry)
            prefs[libraryKey] = json.encodeToString(current)
        }
    }

    suspend fun isInLibrary(animeId: String): Boolean {
        var found = false
        context.appDataStore.edit { prefs ->
            found = readLibrary(prefs[libraryKey]).any { it.animeId == animeId }
        }
        return found
    }

    suspend fun saveGuestHistory(entry: WatchHistoryEntryDto) {
        context.appDataStore.edit { prefs ->
            val current = readHistory(prefs[historyKey]).toMutableList()
            val index = current.indexOfFirst { it.animeId == entry.animeId && it.episode == entry.episode }
            if (index >= 0) current[index] = entry else current.add(0, entry)
            prefs[historyKey] = json.encodeToString(current.sortedByDescending { it.timestamp }.take(200))
        }
    }

    suspend fun removeGuestHistory(animeId: String) {
        context.appDataStore.edit { prefs ->
            val current = readHistory(prefs[historyKey]).filterNot { it.animeId == animeId }
            prefs[historyKey] = json.encodeToString(current)
        }
    }

    suspend fun clearGuestHistory() {
        context.appDataStore.edit { prefs -> prefs[historyKey] = json.encodeToString(emptyList<WatchHistoryEntryDto>()) }
    }

    suspend fun addSearchHistory(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        context.appDataStore.edit { prefs ->
            val current = readStrings(prefs[searchHistoryKey]).filterNot { it.equals(clean, true) }.toMutableList()
            current.add(0, clean)
            prefs[searchHistoryKey] = json.encodeToString(current.take(20))
        }
    }

    suspend fun removeSearchHistory(query: String) {
        context.appDataStore.edit { prefs ->
            val current = readStrings(prefs[searchHistoryKey]).filterNot { it == query }
            prefs[searchHistoryKey] = json.encodeToString(current)
        }
    }

    suspend fun addCategory(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        context.appDataStore.edit { prefs ->
            val current = readStrings(prefs[categoriesKey]).toMutableList()
            if (!current.any { it.equals(clean, true) }) current.add(clean)
            prefs[categoriesKey] = json.encodeToString(current)
        }
    }

    private fun readLibrary(raw: String?): List<LibraryEntry> =
        raw?.let { runCatching { json.decodeFromString<List<LibraryEntry>>(it) }.getOrDefault(emptyList()) } ?: emptyList()

    private fun readHistory(raw: String?): List<WatchHistoryEntryDto> =
        raw?.let { runCatching { json.decodeFromString<List<WatchHistoryEntryDto>>(it) }.getOrDefault(emptyList()) } ?: emptyList()

    private fun readStrings(raw: String?): List<String> =
        raw?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList()) } ?: emptyList()
}
