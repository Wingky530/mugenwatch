package com.mugenwatch.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mugenwatch.app.data.model.LibraryCategoryDto
import com.mugenwatch.app.data.model.LibraryEntryDto
import com.mugenwatch.app.data.model.LibrarySettingsDto
import com.mugenwatch.app.data.model.WatchHistoryEntryDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random

private val Context.appDataStore by preferencesDataStore(name = "mugen_app")

class LocalStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private val libraryKey = stringPreferencesKey("library_entries_v2")
    private val categoriesKey = stringPreferencesKey("library_categories_v2")
    private val librarySettingsKey = stringPreferencesKey("library_settings")
    private val historyKey = stringPreferencesKey("guest_history")
    private val searchHistoryKey = stringPreferencesKey("search_history")
    private val titlePrefKey = stringPreferencesKey("title_preference")
    private val autoNextKey = booleanPreferencesKey("auto_next")
    private val autoSyncKey = booleanPreferencesKey("auto_sync")
    private val incognitoKey = booleanPreferencesKey("incognito_mode")
    private val dailyUserIdKey = stringPreferencesKey("daily_user_id")
    private val discordTokenKey = stringPreferencesKey("discord_user_token")
    private val discordRpcEnabledKey = booleanPreferencesKey("discord_rpc_enabled")
    private val rpcSettingsKey = stringPreferencesKey("discord_rpc_settings")

    val library: Flow<List<LibraryEntryDto>> = context.appDataStore.data.map { prefs ->
        readLibrary(prefs[libraryKey])
    }

    val categories: Flow<List<LibraryCategoryDto>> = context.appDataStore.data.map { prefs ->
        readCategories(prefs[categoriesKey])
    }

    val librarySettings: Flow<LibrarySettingsDto> = context.appDataStore.data.map { prefs ->
        prefs[librarySettingsKey]?.let {
            runCatching { json.decodeFromString<LibrarySettingsDto>(it) }.getOrNull()
        } ?: LibrarySettingsDto()
    }

    val guestHistory: Flow<List<WatchHistoryEntryDto>> = context.appDataStore.data.map { prefs ->
        readHistory(prefs[historyKey])
    }

    val searchHistory: Flow<List<String>> = context.appDataStore.data.map { prefs ->
        readStrings(prefs[searchHistoryKey])
    }

    val titlePreference: Flow<String> = context.appDataStore.data.map { prefs ->
        prefs[titlePrefKey]?.takeIf { it in listOf("romaji", "english", "native") } ?: "romaji"
    }

    val autoNext: Flow<Boolean> = context.appDataStore.data.map { prefs ->
        prefs[autoNextKey] ?: true
    }

    val autoSync: Flow<Boolean> = context.appDataStore.data.map { prefs ->
        prefs[autoSyncKey] ?: true
    }

    val incognito: Flow<Boolean> = context.appDataStore.data.map { prefs ->
        prefs[incognitoKey] ?: false
    }

    val discordToken: Flow<String?> = context.appDataStore.data.map { prefs ->
        prefs[discordTokenKey]
    }

    val discordRpcEnabled: Flow<Boolean> = context.appDataStore.data.map { prefs ->
        prefs[discordRpcEnabledKey] ?: false
    }

    val rpcSettings: Flow<RpcSettings> = context.appDataStore.data.map { prefs ->
        prefs[rpcSettingsKey]?.let {
            runCatching { json.decodeFromString<RpcSettings>(it) }.getOrNull()
        } ?: RpcSettings()
    }

    suspend fun setDiscordToken(token: String?) {
        context.appDataStore.edit { prefs ->
            if (token.isNullOrBlank()) prefs.remove(discordTokenKey) else prefs[discordTokenKey] = token
        }
    }

    suspend fun setDiscordRpcEnabled(enabled: Boolean) {
        context.appDataStore.edit { prefs -> prefs[discordRpcEnabledKey] = enabled }
    }

    suspend fun setRpcSettings(settings: RpcSettings) {
        context.appDataStore.edit { prefs -> prefs[rpcSettingsKey] = json.encodeToString(settings) }
    }

    suspend fun getOrCreateDailyUserId(): String {
        val current = context.appDataStore.data.first()[dailyUserIdKey]
        if (!current.isNullOrBlank()) return current
        val created = Random.nextInt(1, 1_000_000).toString()
        context.appDataStore.edit { it[dailyUserIdKey] = created }
        return created
    }

    suspend fun saveLibrary(entries: List<LibraryEntryDto>) {
        context.appDataStore.edit { prefs ->
            prefs[libraryKey] = json.encodeToString(entries)
        }
    }

    suspend fun saveCategories(categories: List<LibraryCategoryDto>) {
        context.appDataStore.edit { prefs ->
            prefs[categoriesKey] = json.encodeToString(categories)
        }
    }

    suspend fun saveLibrarySettings(settings: LibrarySettingsDto) {
        context.appDataStore.edit { prefs ->
            prefs[librarySettingsKey] = json.encodeToString(settings)
        }
    }

    suspend fun clearGuestLibrary() {
        context.appDataStore.edit { prefs ->
            prefs[libraryKey] = "[]"
            prefs[categoriesKey] = "[]"
        }
    }

    suspend fun saveGuestHistory(entry: WatchHistoryEntryDto) {
        context.appDataStore.edit { prefs ->
            val current = readHistory(prefs[historyKey]).toMutableList()
            val index = current.indexOfFirst { it.animeId == entry.animeId && it.episode == entry.episode }
            if (index >= 0) current[index] = entry else current.add(0, entry)
            prefs[historyKey] = json.encodeToString(current.sortedByDescending { it.timestamp }.take(200))
        }
    }

    suspend fun removeGuestHistory(animeIds: Set<String>) {
        context.appDataStore.edit { prefs ->
            val current = readHistory(prefs[historyKey]).filterNot { it.animeId in animeIds }
            prefs[historyKey] = json.encodeToString(current)
        }
    }

    suspend fun clearGuestHistory() {
        context.appDataStore.edit { prefs ->
            prefs[historyKey] = "[]"
        }
    }

    suspend fun addSearchHistory(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        context.appDataStore.edit { prefs ->
            val current = readStrings(prefs[searchHistoryKey]).filterNot { it.equals(clean, true) }.toMutableList()
            current.add(0, clean)
            prefs[searchHistoryKey] = json.encodeToString(current.take(5))
        }
    }

    suspend fun removeSearchHistory(query: String) {
        context.appDataStore.edit { prefs ->
            val current = readStrings(prefs[searchHistoryKey]).filterNot { it == query }
            prefs[searchHistoryKey] = json.encodeToString(current)
        }
    }

    suspend fun setTitlePreference(pref: String) {
        context.appDataStore.edit { it[titlePrefKey] = pref }
    }

    suspend fun setAutoNext(enabled: Boolean) {
        context.appDataStore.edit { it[autoNextKey] = enabled }
    }

    suspend fun setAutoSync(enabled: Boolean) {
        context.appDataStore.edit { it[autoSyncKey] = enabled }
    }

    suspend fun setIncognito(enabled: Boolean) {
        context.appDataStore.edit { it[incognitoKey] = enabled }
    }

    private fun readLibrary(raw: String?): List<LibraryEntryDto> =
        raw?.let { runCatching { json.decodeFromString<List<LibraryEntryDto>>(it) }.getOrDefault(emptyList()) } ?: emptyList()

    private fun readCategories(raw: String?): List<LibraryCategoryDto> =
        raw?.let { runCatching { json.decodeFromString<List<LibraryCategoryDto>>(it) }.getOrDefault(emptyList()) } ?: emptyList()

    private fun readHistory(raw: String?): List<WatchHistoryEntryDto> =
        raw?.let { runCatching { json.decodeFromString<List<WatchHistoryEntryDto>>(it) }.getOrDefault(emptyList()) } ?: emptyList()

    private fun readStrings(raw: String?): List<String> =
        raw?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList()) } ?: emptyList()
}
