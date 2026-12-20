package com.mugenwatch.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mugenwatch.app.data.ApiResult
import com.mugenwatch.app.data.DiscordRpc
import com.mugenwatch.app.data.GenreBentoUi
import com.mugenwatch.app.data.GenresData
import com.mugenwatch.app.data.LocalStore
import com.mugenwatch.app.data.MugenApi
import com.mugenwatch.app.data.RpcSettings
import com.mugenwatch.app.data.model.CommentDto
import com.mugenwatch.app.data.model.JikanAnimeFullDto
import com.mugenwatch.app.data.model.LibraryCategoryDto
import com.mugenwatch.app.data.model.LibraryEntryDto
import com.mugenwatch.app.data.model.LibrarySettingsDto
import com.mugenwatch.app.data.model.MalTrackingDto
import com.mugenwatch.app.data.model.RecentUpdateDto
import com.mugenwatch.app.data.model.ResolveMappingRequest
import com.mugenwatch.app.data.model.ScheduleEntryDto
import com.mugenwatch.app.data.model.ServerDto
import com.mugenwatch.app.data.model.SubtitleTrackDto
import com.mugenwatch.app.data.model.UserDto
import com.mugenwatch.app.data.model.WatchHistoryEntryDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Calendar

data class AnimeCardUi(
    val id: Int,
    val idMal: Int? = null,
    val title: String,
    val romajiTitle: String? = null,
    val englishTitle: String? = null,
    val nativeTitle: String? = null,
    val poster: String? = null,
    val banner: String? = null,
    val synopsis: String? = null,
    val score: Double? = null,
    val popularity: Int? = null,
    val episodes: Int? = null,
    val format: String? = null,
    val status: String? = null,
    val genres: List<String> = emptyList(),
    val year: Int? = null,
    val season: String? = null,
    val duration: Int? = null,
    val source: String? = null,
    val updatedAt: Long? = null,
    val episodeText: String? = null,
    val animeIdOverride: String? = null
) {
    fun displayTitle(pref: String): String = when (pref) {
        "english" -> englishTitle?.takeIf { it.isNotBlank() } ?: romajiTitle?.takeIf { it.isNotBlank() } ?: title
        "native" -> nativeTitle?.takeIf { it.isNotBlank() } ?: romajiTitle?.takeIf { it.isNotBlank() } ?: title
        else -> romajiTitle?.takeIf { it.isNotBlank() } ?: englishTitle?.takeIf { it.isNotBlank() } ?: title
    }

    fun statusLabel(): String? = when (status) {
        "RELEASING" -> "Ongoing"
        "FINISHED" -> "Completed"
        "NOT_YET_RELEASED" -> "Upcoming"
        else -> null
    }
}

data class CharacterUi(
    val name: String,
    val role: String,
    val image: String?
)

data class HomeUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val hero: List<AnimeCardUi> = emptyList(),
    val recentlyUpdated: List<AnimeCardUi> = emptyList(),
    val seasonal: List<AnimeCardUi> = emptyList(),
    val upcoming: List<AnimeCardUi> = emptyList(),
    val topRated: List<AnimeCardUi> = emptyList(),
    val topRatedPage: Int = 1,
    val topRatedLoadingMore: Boolean = false,
    val topRatedVisibleCount: Int = 12,
    val bentoGenres: List<GenreBentoUi> = GenresData.ALL_GENRES.map {
        GenreBentoUi(it.name, it.slug, it.fallbackBanner ?: it.defaultImage, it.fallbackTitle, it.spanTwoCols)
    },
    val currentSeason: String = currentSeasonName(),
    val currentYear: Int = currentYearValue(),
    val nextSeason: String = nextSeasonPair().first,
    val nextYear: Int = nextSeasonPair().second
)

data class SearchUiState(
    val tokens: List<String> = emptyList(),
    val currentInput: String = "",
    val sort: String = "POPULARITY_DESC",
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val results: List<AnimeCardUi> = emptyList(),
    val page: Int = 1,
    val hasNextPage: Boolean = false,
    val hasSearched: Boolean = false,
    val tags: List<String> = emptyList()
)

data class SeasonalUiState(
    val season: String = currentSeasonName(),
    val year: Int = currentYearValue(),
    val sort: String = "POPULARITY_DESC",
    val searchQuery: String = "",
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val results: List<AnimeCardUi> = emptyList(),
    val page: Int = 1,
    val hasNextPage: Boolean = false
)

data class GenreUiState(
    val genreSlug: String = "",
    val genreName: String = "",
    val sort: String = "POPULARITY_DESC",
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val hero: AnimeCardUi? = null,
    val results: List<AnimeCardUi> = emptyList(),
    val page: Int = 1,
    val hasNextPage: Boolean = false
)

data class DetailUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val anilistId: Int = 0,
    val malId: Int? = null,
    val media: AnimeCardUi? = null,
    val synopsis: String = "",
    val banner: String? = null,
    val startDateText: String? = null,
    val studios: List<String> = emptyList(),
    val trailerUrl: String? = null,
    val nextAiringEpisode: Int? = null,
    val nextAiringAt: Long? = null,
    val characters: List<CharacterUi> = emptyList(),
    val recommendations: List<AnimeCardUi> = emptyList(),
    val relations: List<AnimeCardUi> = emptyList(),
    val jikan: JikanAnimeFullDto? = null,
    val allanimeId: String? = null,
    val episodes: List<String> = emptyList(),
    val mappingLoading: Boolean = false,
    val malTracking: MalTrackingDto? = null,
    val malSaving: Boolean = false,
    val comments: List<CommentDto> = emptyList(),
    val commentsLoading: Boolean = false
)

data class PlayerUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val animeId: String = "",
    val anilistId: Int? = null,
    val title: String = "",
    val poster: String? = null,
    val episode: String = "",
    val mode: String = "sub", // sub | dub | sub-id
    val servers: List<ServerDto> = emptyList(),
    val selectedServer: ServerDto? = null,
    val videoUrl: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val embedUrl: String? = null,
    val externalUrl: String? = null,
    val useMegaPlayFallback: Boolean = false,
    val episodeSynopsis: String = "",
    val episodeList: List<String> = emptyList(),
    val media: AnimeCardUi? = null,
    val recommendations: List<AnimeCardUi> = emptyList(),
    val comments: List<CommentDto> = emptyList(),
    val commentsLoading: Boolean = false,
    val subtitles: List<SubtitleTrackDto> = emptyList(),
    val subtitleUrl: String? = null,
    val subtitleLabel: String = "Subtitle",
    val subtitleMode: String = "BUILTIN", // BUILTIN | CUSTOM | OFF
    val customSubtitleUrl: String? = null,
    val customSubtitleLabel: String? = null
)

data class ScheduleUiState(
    val today: String = currentDayName(),
    val activeDay: String = currentDayName(),
    val searchQuery: String = "",
    val map: Map<String, List<ScheduleEntryDto>> = emptyMap(),
    val loadingDays: Set<String> = emptySet()
)

class MugenWatchViewModel(application: Application) : AndroidViewModel(application) {
    val api = MugenApi(application)
    val store = LocalStore(application)

    private val _home = MutableStateFlow(HomeUiState())
    val home: StateFlow<HomeUiState> = _home.asStateFlow()

    private val _search = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    private val _seasonal = MutableStateFlow(SeasonalUiState())
    val seasonal: StateFlow<SeasonalUiState> = _seasonal.asStateFlow()

    private val _genre = MutableStateFlow(GenreUiState())
    val genre: StateFlow<GenreUiState> = _genre.asStateFlow()

    private val _detail = MutableStateFlow(DetailUiState())
    val detail: StateFlow<DetailUiState> = _detail.asStateFlow()

    private val _player = MutableStateFlow(PlayerUiState())
    val player: StateFlow<PlayerUiState> = _player.asStateFlow()

    private val _schedule = MutableStateFlow(ScheduleUiState())
    val schedule: StateFlow<ScheduleUiState> = _schedule.asStateFlow()

    private val _history = MutableStateFlow<List<WatchHistoryEntryDto>>(emptyList())
    val history: StateFlow<List<WatchHistoryEntryDto>> = _history.asStateFlow()
    private val _historyLoading = MutableStateFlow(true)
    val historyLoading: StateFlow<Boolean> = _historyLoading.asStateFlow()

    private val _library = MutableStateFlow<List<LibraryEntryDto>>(emptyList())
    val library: StateFlow<List<LibraryEntryDto>> = _library.asStateFlow()
    private val _categories = MutableStateFlow<List<LibraryCategoryDto>>(emptyList())
    val categories: StateFlow<List<LibraryCategoryDto>> = _categories.asStateFlow()
    private val _librarySettings = MutableStateFlow(LibrarySettingsDto())
    val librarySettings: StateFlow<LibrarySettingsDto> = _librarySettings.asStateFlow()
    private val _librarySyncing = MutableStateFlow(false)
    val librarySyncing: StateFlow<Boolean> = _librarySyncing.asStateFlow()
    private val _librarySyncProgress = MutableStateFlow(0)
    val librarySyncProgress: StateFlow<Int> = _librarySyncProgress.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<String>>(emptyList())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _titlePref = MutableStateFlow("romaji")
    val titlePref: StateFlow<String> = _titlePref.asStateFlow()

    private val _autoNext = MutableStateFlow(true)
    val autoNext: StateFlow<Boolean> = _autoNext.asStateFlow()

    private val _autoSync = MutableStateFlow(true)
    val autoSync: StateFlow<Boolean> = _autoSync.asStateFlow()

    private val _incognito = MutableStateFlow(false)
    val incognito: StateFlow<Boolean> = _incognito.asStateFlow()

    private val _discordToken = MutableStateFlow<String?>(null)
    val discordToken: StateFlow<String?> = _discordToken.asStateFlow()
    private val _discordRpcEnabled = MutableStateFlow(false)
    val discordRpcEnabled: StateFlow<Boolean> = _discordRpcEnabled.asStateFlow()
    private var discordRpc: DiscordRpc? = null
    private var lastPresenceKey: String? = null
    private val _rpcStatus = MutableStateFlow<String?>(null)
    val rpcStatus: StateFlow<String?> = _rpcStatus.asStateFlow()
    private val _rpcDebugInfo = MutableStateFlow(DiscordRpc.RpcDebugInfo())
    val rpcDebugInfo: StateFlow<DiscordRpc.RpcDebugInfo> = _rpcDebugInfo.asStateFlow()
    private var lastDiscordPosterUrl: String? = null
    private var rpcSuppressedByDebug: Boolean = false
    private var rpcSessionGeneration: Long = 0L
    private var rpcLastPlayingState: Boolean? = null

    private val _rpcSettings = MutableStateFlow(RpcSettings())
    val rpcSettings: StateFlow<RpcSettings> = _rpcSettings.asStateFlow()
    private val _rpcPreviewPlaying = MutableStateFlow(true)
    val rpcPreviewPlaying: StateFlow<Boolean> = _rpcPreviewPlaying.asStateFlow()
    private val _rpcForceSummary = MutableStateFlow<String?>(null)
    val rpcForceSummary: StateFlow<String?> = _rpcForceSummary.asStateFlow()
    private data class WatchPresence(
        val title: String,
        val episode: String,
        val poster: String?,
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val at: Long = System.currentTimeMillis()
    )
    private var lastWatchPresence: WatchPresence? = null
    private var rpcResendJob: kotlinx.coroutines.Job? = null
    private var rpcHiddenForPause = false
    private var rpcSettingsLoaded = false

    private val _user = MutableStateFlow<UserDto?>(null)
    val user: StateFlow<UserDto?> = _user.asStateFlow()
    private val _userLoading = MutableStateFlow(true)
    val userLoading: StateFlow<Boolean> = _userLoading.asStateFlow()

    private var bentoCandidates: List<GenresData.BentoCandidate> = emptyList()
    private var dailyUserId: String = "0"
    private val malSyncedKeys = mutableSetOf<String>()

    // Live title cache for Library/History
    private val _liveTitles = MutableStateFlow<Map<Int, Triple<String, String, String>>>(emptyMap())
    val liveTitles: StateFlow<Map<Int, Triple<String, String, String>>> = _liveTitles.asStateFlow()

    init {
        viewModelScope.launch {
            dailyUserId = store.getOrCreateDailyUserId()
        }
        viewModelScope.launch {
            store.titlePreference.collect { pref ->
                _titlePref.value = pref
                if (bentoCandidates.isNotEmpty()) {
                    _home.value = _home.value.copy(
                        bentoGenres = GenresData.pickBentoGenres(bentoCandidates, dailyUserId, pref)
                    )
                }
            }
        }
        viewModelScope.launch { store.autoNext.collect { _autoNext.value = it } }
        viewModelScope.launch { store.autoSync.collect { _autoSync.value = it } }
        viewModelScope.launch { store.incognito.collect { _incognito.value = it } }
        viewModelScope.launch { store.discordRpcEnabled.collect { _discordRpcEnabled.value = it } }
        viewModelScope.launch {
            // Load once; this app is the only writer, so later DataStore emissions are echoes of
            // our own writes and would race with the in-memory toggles.
            _rpcSettings.value = runCatching { store.rpcSettings.first() }.getOrDefault(_rpcSettings.value)
            rpcSettingsLoaded = true
        }
        viewModelScope.launch {
            store.discordToken.collect { token ->
                val clean = token?.trim()?.takeIf { it.isNotBlank() }
                if (clean == _discordToken.value && (clean == null) == (discordRpc == null)) return@collect
                bindDiscordRpc(clean)
            }
        }
        viewModelScope.launch { store.librarySettings.collect { _librarySettings.value = it } }
        viewModelScope.launch { store.searchHistory.collect { _searchHistory.value = it } }
        viewModelScope.launch {
            store.guestHistory.collect { local ->
                if (_user.value == null) {
                    _history.value = local
                    _historyLoading.value = false
                    enrichLiveTitles(local.mapNotNull { it.anilistId ?: it.animeId.toIntOrNull() })
                }
            }
        }
        viewModelScope.launch {
            store.library.collect { local ->
                if (_user.value == null) {
                    _library.value = local
                    enrichLiveTitles(local.mapNotNull { it.anilistId ?: it.animeId.toIntOrNull() })
                }
            }
        }
        viewModelScope.launch {
            store.categories.collect { local ->
                if (_user.value == null) _categories.value = local
            }
        }

        refreshHome()
        refreshUser()
        preloadSchedule()
        fetchSearchTags()
    }

    // ─── Home ────────────────────────────────────────────────────────
    fun refreshHome() {
        viewModelScope.launch {
            val s = currentSeasonName()
            val y = currentYearValue()
            val (ns, ny) = nextSeasonPair()
            _home.value = _home.value.copy(loading = true, error = null, currentSeason = s, currentYear = y, nextSeason = ns, nextYear = ny)

            try {
                // Hero & Current Season (12 items, releasing/finished popular)
                val seasonalList = fetchMediaList(seasonalQuery(s, y, 12), buildJsonObject {})
                val heroList = seasonalList.take(5)
                // Upcoming
                val upcomingList = fetchMediaList(upcomingQuery(ns, ny), buildJsonObject {})
                // Top Rated page 1 (50 items)
                val topRatedList = fetchMediaList(topRatedQuery(1), buildJsonObject {})

                _home.value = _home.value.copy(
                    loading = false,
                    hero = heroList,
                    seasonal = seasonalList,
                    upcoming = upcomingList,
                    topRated = topRatedList,
                    topRatedPage = 1,
                    topRatedVisibleCount = 12
                )
            } catch (e: Exception) {
                _home.value = _home.value.copy(loading = false, error = e.message ?: "Failed to load home")
            }

            // Recently updated from Cerydra API
            launch {
                when (val res = api.getRecentUpdates()) {
                    is ApiResult.Success -> {
                        val mapped = res.data.mapNotNull { it.toAnimeCardUi() }
                        _home.value = _home.value.copy(recentlyUpdated = mapped)
                    }
                    is ApiResult.Error -> Unit
                }
            }

            // Explore Genres daily bento picks
            launch {
                try {
                    val all = mutableListOf<GenresData.BentoCandidate>()
                    val seen = mutableSetOf<Int>()
                    for (p in 1..3) {
                        val res = api.aniProxy(bentoQuery(), buildJsonObject { put("page", p) })
                        if (res is ApiResult.Success) {
                            val media = res.data["data"].objOrNull()?.get("Page").objOrNull()?.get("media").arrOrNull() ?: continue
                            for (el in media) {
                                val obj = el.objOrNull() ?: continue
                                val id = obj["id"].intOrNull() ?: continue
                                if (!seen.add(id)) continue
                                val t = obj["title"].objOrNull()
                                val c = obj["coverImage"].objOrNull()
                                val tags = obj["tags"].arrOrNull()?.mapNotNull { it.objOrNull().string("name") } ?: emptyList()
                                val genres = obj["genres"].arrOrNull()?.mapNotNull { it.stringOrNull() } ?: emptyList()
                                all.add(
                                    GenresData.BentoCandidate(
                                        id = id,
                                        titleRomaji = t.string("romaji"),
                                        titleEnglish = t.string("english"),
                                        titleNative = t.string("native"),
                                        poster = c.string("extraLarge") ?: c.string("large"),
                                        banner = obj.string("bannerImage"),
                                        genres = genres,
                                        tags = tags
                                    )
                                )
                            }
                        }
                    }
                    bentoCandidates = all
                    if (all.isNotEmpty()) {
                        _home.value = _home.value.copy(
                            bentoGenres = GenresData.pickBentoGenres(all, dailyUserId, _titlePref.value)
                        )
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    fun loadMoreTopRated() {
        val current = _home.value
        if (current.topRatedLoadingMore) return
        val newVisible = current.topRatedVisibleCount + 12
        _home.value = current.copy(topRatedVisibleCount = newVisible)
        if (current.topRated.size < newVisible + 15) {
            viewModelScope.launch {
                _home.value = _home.value.copy(topRatedLoadingMore = true)
                try {
                    val nextPage = current.topRatedPage + 1
                    val more = fetchMediaList(topRatedQuery(nextPage), buildJsonObject {})
                    val combined = (_home.value.topRated + more).distinctBy { it.id }
                    _home.value = _home.value.copy(
                        topRated = combined,
                        topRatedPage = nextPage,
                        topRatedLoadingMore = false
                    )
                } catch (_: Exception) {
                    _home.value = _home.value.copy(topRatedLoadingMore = false)
                }
            }
        }
    }

    fun pickRandomAnime(onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val page = (1..50).random()
            val query = "query { Page(page: $page, perPage: 1) { media(sort: POPULARITY_DESC, type: ANIME, isAdult: false) { id } } }"
            val res = api.aniProxy(query, buildJsonObject {})
            if (res is ApiResult.Success) {
                val id = res.data["data"].objOrNull()?.get("Page").objOrNull()?.get("media").arrOrNull()
                    ?.firstOrNull()?.objOrNull()?.get("id").intOrNull()
                if (id != null) onResult(id)
            }
        }
    }

    // ─── Auth / User ─────────────────────────────────────────────────
    fun refreshUser() {
        viewModelScope.launch {
            _userLoading.value = true
            when (val result = api.currentUser()) {
                is ApiResult.Success -> {
                    val u = result.data
                    _user.value = u
                    _userLoading.value = false
                    if (u != null) {
                        loadServerHistory()
                        loadServerLibrary()
                        loadServerPreferences()
                    } else {
                        _history.value = store.guestHistory.first()
                        _historyLoading.value = false
                        _library.value = store.library.first()
                        _categories.value = store.categories.first()
                    }
                }
                is ApiResult.Error -> {
                    _userLoading.value = false
                    _historyLoading.value = false
                }
            }
        }
    }

    fun logout(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            api.logout()
            _user.value = null
            _history.value = store.guestHistory.first()
            _library.value = store.library.first()
            _categories.value = store.categories.first()
            onDone()
        }
    }

    fun disconnectMal() {
        viewModelScope.launch {
            api.disconnectMal()
            refreshUser()
        }
    }

    private fun loadServerHistory() {
        viewModelScope.launch {
            _historyLoading.value = true
            when (val res = api.getHistory()) {
                is ApiResult.Success -> {
                    val sorted = res.data.sortedByDescending { it.timestamp }
                    _history.value = sorted
                    enrichLiveTitles(sorted.mapNotNull { it.anilistId ?: it.animeId.toIntOrNull() })
                }
                is ApiResult.Error -> Unit
            }
            _historyLoading.value = false
        }
    }

    private fun loadServerLibrary() {
        viewModelScope.launch {
            // Merge guest entries if any exist
            val guestEntries = store.library.first()
            val guestCats = store.categories.first()
            if (guestEntries.isNotEmpty() || guestCats.isNotEmpty()) {
                val syncRes = api.syncLibrary(guestEntries, guestCats, "sync")
                if (syncRes is ApiResult.Success) {
                    store.clearGuestLibrary()
                }
            }
            when (val res = api.getLibrary()) {
                is ApiResult.Success -> {
                    _library.value = res.data.entries
                    _categories.value = res.data.categories.sortedBy { it.order }
                    enrichLiveTitles(res.data.entries.mapNotNull { it.anilistId ?: it.animeId.toIntOrNull() })
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    private fun loadServerPreferences() {
        viewModelScope.launch {
            when (val res = api.getPreferences()) {
                is ApiResult.Success -> {
                    _incognito.value = res.data.incognito
                    store.setIncognito(res.data.incognito)
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    private fun enrichLiveTitles(ids: List<Int>) {
        val missing = ids.distinct().filter { it > 0 && it !in _liveTitles.value }.take(100)
        if (missing.isEmpty()) return
        viewModelScope.launch {
            val query = """
                query(${"$"}ids: [Int]) {
                  Page(page: 1, perPage: 100) {
                    media(id_in: ${"$"}ids, type: ANIME) { id title { english romaji native } }
                  }
                }
            """.trimIndent()
            val vars = buildJsonObject { put("ids", buildJsonArray { missing.forEach { add(it) } }) }
            val res = api.aniProxy(query, vars)
            if (res is ApiResult.Success) {
                val map = _liveTitles.value.toMutableMap()
                res.data["data"].objOrNull()?.get("Page").objOrNull()?.get("media").arrOrNull()?.forEach { el ->
                    val o = el.objOrNull() ?: return@forEach
                    val id = o["id"].intOrNull() ?: return@forEach
                    val t = o["title"].objOrNull()
                    map[id] = Triple(t.string("english").orEmpty(), t.string("romaji").orEmpty(), t.string("native").orEmpty())
                }
                _liveTitles.value = map
            }
        }
    }

    // ─── Preferences ─────────────────────────────────────────────────
    fun setTitlePreference(pref: String) {
        viewModelScope.launch { store.setTitlePreference(pref) }
    }

    fun setAutoNext(enabled: Boolean) {
        viewModelScope.launch { store.setAutoNext(enabled) }
    }

    fun setAutoSync(enabled: Boolean) {
        viewModelScope.launch { store.setAutoSync(enabled) }
    }

    fun toggleIncognito() {
        viewModelScope.launch {
            val next = !_incognito.value
            _incognito.value = next
            store.setIncognito(next)
            if (_user.value != null) {
                api.updateIncognito(next)
            }
        }
    }

    private var rpcDebugJob: kotlinx.coroutines.Job? = null

    private fun bindDiscordRpc(token: String?) {
        val clean = token?.trim()?.takeIf { it.isNotBlank() }
        _discordToken.value = clean
        val app = getApplication<android.app.Application>()
        val durableDir = app.filesDir
        // Older builds kept the OAuth/session tokens in cacheDir; move them to durable storage.
        runCatching {
            listOf("discord_access.txt", DiscordRpc.SESSION_TOKENS_FILE).forEach { name ->
                val oldFile = app.cacheDir.resolve(name)
                val newFile = durableDir.resolve(name)
                if (!oldFile.exists()) return@forEach
                if (name == DiscordRpc.SESSION_TOKENS_FILE) {
                    val merged = (newFile.takeIf { it.exists() }?.readLines().orEmpty() + oldFile.readLines())
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    if (merged.isEmpty()) newFile.delete() else newFile.writeText(merged.joinToString("\n"))
                } else if (!newFile.exists()) {
                    oldFile.copyTo(newFile, overwrite = false)
                }
            }
        }
        discordRpc?.clearCachedToken()
        discordRpc = if (clean == null) null
        else DiscordRpc(clean, durableDir) {
            _rpcStatus.value = "Session RPC invalid, perlu connect ulang"
            _discordRpcEnabled.value = false
            viewModelScope.launch { store.setDiscordRpcEnabled(false) }
        }
        _rpcDebugInfo.value = discordRpc?.debugInfo?.value ?: DiscordRpc.RpcDebugInfo(
            hasToken = !clean.isNullOrBlank(),
            tokenTail = clean?.takeLast(6).orEmpty()
        )
        rpcDebugJob?.cancel()
        rpcDebugJob = discordRpc?.let { rpc ->
            viewModelScope.launch { rpc.debugInfo.collect { _rpcDebugInfo.value = it } }
        }
    }

    fun setDiscordToken(token: String?) {
        val clean = token?.trim()?.takeIf { it.isNotBlank() }
        bindDiscordRpc(clean)
        _rpcStatus.value = if (clean != null) "Token tersimpan" else null
        viewModelScope.launch {
            store.setDiscordToken(clean)
            // Auto‑enable RPC when a valid token is saved
            if (clean != null && !_discordRpcEnabled.value) {
                store.setDiscordRpcEnabled(true)
            }
        }
    }

    fun setDiscordRpcEnabled(enabled: Boolean) {
        _discordRpcEnabled.value = enabled
        if (!enabled) {
            rpcResendJob?.cancel()
            rpcHiddenForPause = false
            viewModelScope.launch {
                withContext(Dispatchers.IO) { runCatching { discordRpc?.clear() } }
                lastPresenceKey = null
                _rpcStatus.value = "RPC dimatikan"
            }
        } else {
            _rpcStatus.value = "RPC aktif"
        }
        viewModelScope.launch { store.setDiscordRpcEnabled(enabled) }
    }

    fun testDiscordPresence() {
        val rpc = discordRpc
        if (rpc == null || _discordToken.value.isNullOrBlank()) {
            _rpcStatus.value = "Belum connect Discord"
            return
        }
        sendDebugPresence(rpc, DiscordRpc.DEFAULT_IMG, "default")
    }

    fun testDiscordPresenceWithCurrentPoster() {
        val rpc = discordRpc
        if (rpc == null || _discordToken.value.isNullOrBlank()) {
            _rpcStatus.value = "Belum connect Discord"
            return
        }
        val poster = resolvePosterForRpc(lastDiscordPosterUrl ?: _detail.value.media?.poster)
        sendDebugPresence(rpc, poster, "poster saat ini")
    }

    fun testDiscordPresenceWithPublicImage() {
        val rpc = discordRpc
        if (rpc == null || _discordToken.value.isNullOrBlank()) {
            _rpcStatus.value = "Belum connect Discord"
            return
        }
        sendDebugPresence(
            rpc,
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/25.png",
            "gambar publik"
        )
    }

    fun testDiscordPresenceNoImage() {
        val rpc = discordRpc
        if (rpc == null || _discordToken.value.isNullOrBlank()) {
            _rpcStatus.value = "Belum connect Discord"
            return
        }
        rpcSuppressedByDebug = false
        viewModelScope.launch {
            _rpcStatus.value = "Mengirim test RPC (tanpa gambar)…"
            val result = withContext(Dispatchers.IO) {
                rpc.newActivity(
                    buildRpcActivity(
                        title = "MugenWatch",
                        episode = null,
                        posterUrl = DiscordRpc.DEFAULT_IMG,
                        isPlaying = true,
                        detailsOverride = "Testing Rich Presence (no image)",
                        stateOverride = "MugenWatch"
                    ),
                    source = "test"
                )
            }
            _rpcStatus.value = if (result.ok) "Test RPC (tanpa gambar) terkirim" else "Test RPC gagal: ${result.error ?: "unknown"}"
        }
    }

    fun clearDiscordPresenceForDebug() {
        val rpc = discordRpc
        if (rpc == null) {
            _rpcStatus.value = "Belum connect Discord"
            return
        }
        rpcSuppressedByDebug = true
        lastPresenceKey = null
        lastDiscordPosterUrl = null
        rpcLastPlayingState = null
        rpcSessionGeneration = rpc.bumpGeneration()
        val gen = rpcSessionGeneration
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { rpc.newActivity(null, expectedGeneration = gen, source = "debug-clear") }
            rpcSessionGeneration = rpc.currentGeneration()
            _rpcStatus.value = if (result.ok) "Presence dibersihkan" else "Clear gagal: ${result.error ?: "unknown"}"
        }
    }

    fun redactDebug(text: String?): String = discordRpc?.redact(text) ?: (text.orEmpty())

    fun rpcDebugText(): String {
        val d = _rpcDebugInfo.value
        return buildString {
            appendLine("== Discord RPC Debug ==")
            appendLine("version=${com.mugenwatch.app.BuildConfig.VERSION_NAME} (${com.mugenwatch.app.BuildConfig.VERSION_CODE})")
            appendLine("commit=${com.mugenwatch.app.BuildConfig.GIT_COMMIT}")
            appendLine("ciBuild=${com.mugenwatch.app.BuildConfig.CI_BUILD_NUMBER}")
            appendLine("hasToken=${d.hasToken}")
            appendLine("tokenTail=${d.tokenTail}")
            appendLine("rpcEnabled=${_discordRpcEnabled.value}")
            appendLine("suppressedByDebug=${rpcSuppressedByDebug}")
            appendLine("rpcSessionGeneration=${rpcSessionGeneration}")
            appendLine("activeSessionTokenCount=${d.activeSessionTokenCount}")
            appendLine("buttonsIncluded=${d.buttonsIncluded}")
            appendLine("buttonsInResponse=${d.buttonsInResponse}")
            appendLine("lastPosterUrl=${redactDebug(d.lastPosterUrl)}")
            appendLine("lastActivitySource=${d.lastActivitySource.ifBlank { "(none)" }}")
            appendLine("lastError=${redactDebug(d.lastError)}")
            appendLine("lastNote=${redactDebug(d.lastNote)}")
            appendLine()
            appendLine("[last activity - jalur nonton]")
            appendLine("posterUrl=${redactDebug(d.lastWatchPosterUrl)}")
            appendLine("before:")
            appendLine(redactDebug(d.lastWatchActivityBeforeJson).ifBlank { "(none)" })
            appendLine("after:")
            appendLine(redactDebug(d.lastWatchActivityAfterJson).ifBlank { "(none)" })
            appendLine()
            appendLine("[last activity - tombol test]")
            appendLine("posterUrl=${redactDebug(d.lastTestPosterUrl)}")
            appendLine("before:")
            appendLine(redactDebug(d.lastTestActivityBeforeJson).ifBlank { "(none)" })
            appendLine("after:")
            appendLine(redactDebug(d.lastTestActivityAfterJson).ifBlank { "(none)" })
            appendLine()
            appendLine("[external-assets]")
            appendLine("code=${d.externalAssets?.code} error=${redactDebug(d.externalAssets?.error)}")
            appendLine(redactDebug(d.externalAssets?.body).ifBlank { "(none)" })
            appendLine()
            appendLine("[headless-sessions]")
            appendLine("code=${d.headlessSessions?.code} error=${redactDebug(d.headlessSessions?.error)}")
            appendLine(redactDebug(d.headlessSessions?.body).ifBlank { "(none)" })
            appendLine()
            appendLine("[delete-session]")
            appendLine("code=${d.deleteSession?.code} error=${redactDebug(d.deleteSession?.error)}")
            appendLine(redactDebug(d.deleteSession?.body).ifBlank { "(none)" })
            appendLine()
            appendLine("[force disable RPC]")
            val forceSummary = redactDebug(d.forceClearSummary).ifBlank { "(none)" }
            appendLine("summary=$forceSummary")
            appendLine(redactDebug(d.forceClearResults).ifBlank { "(none)" })
            appendLine()
            appendLine("[oauth revoke]")
            appendLine("code=${d.oauthRevoke?.code} error=${redactDebug(d.oauthRevoke?.error)}")
            appendLine(redactDebug(d.oauthRevoke?.body).ifBlank { "(none)" })
        }.trim()
    }

    private fun resolvePosterForRpc(poster: String?): String {
        val candidate = poster?.takeIf { it.isNotBlank() }
            ?: lastDiscordPosterUrl?.takeIf { it.isNotBlank() }
            ?: _player.value.media?.poster?.takeIf { it.isNotBlank() }
            ?: _player.value.poster?.takeIf { it.isNotBlank() }
        if (!candidate.isNullOrBlank()) {
            lastDiscordPosterUrl = candidate
            return candidate
        }
        return DiscordRpc.DEFAULT_IMG
    }

    /**
     * Single source of truth for activity rendering: used by the watch path, the debug test
     * buttons and the RPC settings preview. Honors [RpcSettings].
     */
    fun buildRpcActivity(
        title: String,
        episode: String?,
        posterUrl: String?,
        largeImageOverride: String? = null,
        isPlaying: Boolean,
        start: Long? = null,
        end: Long? = null,
        detailsOverride: String? = null,
        stateOverride: String? = null,
    ): DiscordRpc.Activity {
        val cfg = _rpcSettings.value
        val large = largeImageOverride?.takeIf { it.isNotBlank() }
            ?: when (cfg.largeImageMode) {
                RpcSettings.LARGE_IMAGE_LOGO -> DiscordRpc.APP_LOGO_IMG
                else -> posterUrl?.takeIf { it.isNotBlank() } ?: DiscordRpc.DEFAULT_IMG
            }
        val details = (detailsOverride ?: title).take(128)
        val state = (stateOverride ?: (episode?.let { "Episode $it" } ?: "MugenWatch")).take(128)
        val small = when {
            cfg.showAppIcon -> DiscordRpc.APP_ICON_IMG
            cfg.showPlaybackStatus -> if (isPlaying) DiscordRpc.PLAY_IMG else DiscordRpc.PAUSE_IMG
            else -> null
        }
        val smallText = when {
            cfg.showAppIcon -> "MugenWatch"
            cfg.showPlaybackStatus -> if (isPlaying) "Playing" else "Paused"
            else -> null
        }
        // Timestamp ON = start only. OFF = start+end progress bar (end requires a known duration).
        val timestamps = when {
            !isPlaying || start == null -> null
            cfg.timestampsEnabled -> DiscordRpc.Activity.Timestamps(start, null)
            end != null && end > start -> DiscordRpc.Activity.Timestamps(start, end)
            else -> DiscordRpc.Activity.Timestamps(start, null)
        }
        val buttons = if (cfg.showWatchButton) {
            listOf(DiscordRpc.Activity.Button(DiscordRpc.WATCH_BUTTON_LABEL, DiscordRpc.WATCH_BUTTON_URL))
        } else null
        return DiscordRpc.Activity(
            applicationId = DiscordRpc.APPLICATION_ID,
            name = "MugenWatch",
            platform = "android",
            type = 3, // Watching
            details = details,
            state = state,
            assets = DiscordRpc.Activity.Assets(
                largeImage = large,
                largeText = title.take(128),
                smallImage = small,
                smallText = smallText
            ),
            timestamps = timestamps,
            buttons = buttons
        )
    }

    private fun sendDebugPresence(rpc: DiscordRpc, posterUrl: String?, label: String) {
        rpcSuppressedByDebug = false
        val poster = resolvePosterForRpc(posterUrl)
        viewModelScope.launch {
            _rpcStatus.value = "Mengirim test RPC ($label)…"
            val result = withContext(Dispatchers.IO) {
                rpc.newActivity(
                    buildRpcActivity(
                        title = "MugenWatch",
                        episode = null,
                        posterUrl = poster,
                        isPlaying = true,
                        detailsOverride = "Testing Rich Presence ($label)",
                        stateOverride = "MugenWatch"
                    ),
                    source = "test"
                )
            }
            _rpcStatus.value = if (result.ok) "Test RPC ($label) terkirim" else "Test RPC gagal: ${result.error ?: "unknown"}"
        }
    }

    /** Push "watching" activity to Discord. Called from the player on play/state change. */
    fun beginDiscordPlaybackSession(poster: String? = null) {
        rpcSuppressedByDebug = false
        rpcHiddenForPause = false
        rpcResendJob?.cancel()
        lastPresenceKey = null
        rpcLastPlayingState = null
        lastWatchPresence = null
        if (!poster.isNullOrBlank()) lastDiscordPosterUrl = poster
        val rpc = discordRpc ?: return
        rpcSessionGeneration = rpc.bumpGeneration()
        if (_discordRpcEnabled.value && _discordToken.value != null) {
            _rpcStatus.value = "RPC menunggu playback..."
        }
    }

    fun updateDiscordPresence(
        title: String,
        episode: String,
        poster: String?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long
    ) {
        val effectivePoster = resolvePosterForRpc(poster)
        val now = System.currentTimeMillis()
        val previous = lastWatchPresence
        // A seek moves the position far from where playback would be by now.
        val positionDrifted = previous != null && previous.isPlaying && isPlaying &&
            previous.title == title && previous.episode == episode &&
            kotlin.math.abs(positionMs - (previous.positionMs + (now - previous.at))) > 5_000L
        lastWatchPresence = WatchPresence(
            title = title,
            episode = episode,
            poster = effectivePoster,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            at = now
        )
        if (!_discordRpcEnabled.value || discordRpc == null) return
        if (rpcSuppressedByDebug) {
            val resumed = isPlaying && rpcLastPlayingState != true
            rpcLastPlayingState = isPlaying
            if (!resumed) return
            // New playback/user-initiated play after debug-clear: resume RPC updates.
            rpcSuppressedByDebug = false
            lastPresenceKey = null
            val rpc = discordRpc ?: return
            rpcSessionGeneration = rpc.bumpGeneration()
        } else {
            rpcLastPlayingState = isPlaying
        }
        val cfg = _rpcSettings.value
        if (!isPlaying && cfg.hideOnPause) {
            // Hide-on-pause: clear once, the next play event re-sends.
            if (rpcHiddenForPause) return
            rpcHiddenForPause = true
            val rpc = discordRpc ?: return
            lastPresenceKey = null
            rpcSessionGeneration = rpc.bumpGeneration()
            val gen = rpcSessionGeneration
            viewModelScope.launch {
                withContext(Dispatchers.IO) { rpc.newActivity(null, expectedGeneration = gen, source = "watch-pause") }
                rpcSessionGeneration = rpc.currentGeneration()
            }
            return
        }
        rpcHiddenForPause = false
        // Include whether a duration is known so the progress bar is re-sent once it arrives.
        val key = listOf(title, episode, isPlaying, effectivePoster.orEmpty(), durationMs > 0).joinToString("|")
        if (key == lastPresenceKey && !positionDrifted) return
        lastPresenceKey = key
        val rpc = discordRpc ?: return
        val gen = rpcSessionGeneration
        viewModelScope.launch {
            try {
                if (gen != rpcSessionGeneration || rpcSuppressedByDebug) {
                    if (lastPresenceKey == key) lastPresenceKey = null
                    return@launch
                }
                // Use the AniList cover URL directly (same source as the debug test buttons).
                // Do NOT upload to tmpfiles.org / DiscordImageUploader here; that host can delete
                // files or be blocked by Discord's proxy, leaving large_image unresolvable.
                val start = if (isPlaying) System.currentTimeMillis() - positionMs.coerceAtLeast(0L) else null
                val end = if (isPlaying && durationMs > 0) (start ?: 0L) + durationMs else null
                val activity = buildRpcActivity(
                    title = title,
                    episode = episode,
                    posterUrl = effectivePoster,
                    isPlaying = isPlaying,
                    start = start,
                    end = end
                )
                val result = withContext(Dispatchers.IO) {
                    if (gen != rpcSessionGeneration || rpcSuppressedByDebug) null
                    else rpc.newActivity(activity, expectedGeneration = gen, source = "watch")
                }
                val error = result?.error
                val skippedAsStale = result == null || error?.contains("stale", ignoreCase = true) == true
                if (skippedAsStale && lastPresenceKey == key) {
                    // Allow the next player tick to retry instead of being blocked by the key.
                    lastPresenceKey = null
                }
            } catch (_: Exception) {
                // RPC must never crash playback
            }
        }
    }

    fun setRpcPreviewPlaying(playing: Boolean) {
        _rpcPreviewPlaying.value = playing
    }

    fun updateRpcSettings(transform: (RpcSettings) -> RpcSettings) {
        if (!rpcSettingsLoaded) return
        val previous = _rpcSettings.value
        val updated = transform(previous)
        if (updated == previous) return
        _rpcSettings.value = updated
        viewModelScope.launch {
            runCatching { store.setRpcSettings(updated) }.onFailure {
                // Only roll back if no newer toggle replaced this value.
                if (_rpcSettings.value == updated) _rpcSettings.value = previous
            }
        }
        scheduleRpcResend()
    }

    /** Debounced re-send (~1s) so toggling settings while watching updates Discord. */
    private fun scheduleRpcResend() {
        val last = lastWatchPresence ?: return
        if (!_discordRpcEnabled.value || discordRpc == null) return
        rpcResendJob?.cancel()
        rpcResendJob = viewModelScope.launch {
            delay(1000)
            lastPresenceKey = null
            val position = if (last.isPlaying) {
                last.positionMs + (System.currentTimeMillis() - last.at).coerceAtLeast(0L)
            } else {
                last.positionMs
            }
            updateDiscordPresence(last.title, last.episode, last.poster, last.isPlaying, position, last.durationMs)
        }
    }

    /** Activity for the live preview sheet, rendered by the same [buildRpcActivity]. */
    fun buildRpcPreviewActivity(): DiscordRpc.Activity {
        val last = lastWatchPresence
        val title = last?.title?.takeIf { it.isNotBlank() } ?: "MugenWatch"
        val episode = last?.episode?.takeIf { it.isNotBlank() } ?: "Preview"
        val poster = resolvePosterForRpc(last?.poster ?: _detail.value.media?.poster ?: _player.value.poster)
        val playing = _rpcPreviewPlaying.value
        val start = System.currentTimeMillis() - 60_000L
        val end = System.currentTimeMillis() + 22 * 60_000L
        return buildRpcActivity(
            title = title,
            episode = episode,
            posterUrl = poster,
            isPlaying = playing,
            start = start,
            end = end
        )
    }

    fun forceDisableRpc() {
        // Stop observers/updates from the player for this RPC instance immediately.
        rpcSuppressedByDebug = true
        rpcHiddenForPause = false
        lastPresenceKey = null
        lastDiscordPosterUrl = null
        rpcLastPlayingState = null
        lastWatchPresence = null
        rpcResendJob?.cancel()
        _discordRpcEnabled.value = false
        viewModelScope.launch { store.setDiscordRpcEnabled(false) }

        val rpc = discordRpc ?: run {
            val msg = "Discord belum terhubung. RPC dimatikan."
            _rpcForceSummary.value = msg
            _rpcStatus.value = msg
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { rpc.forceDisableSessions() }
            rpcSessionGeneration = rpc.currentGeneration()
            val summary = "${result.deleted} sesi dihapus, ${result.failed} gagal. " +
                "Catatan: sesi yatim tanpa token mungkin tidak bisa dihapus dari app."
            _rpcForceSummary.value = summary
            _rpcStatus.value = summary
        }
    }

    fun clearDiscordPresence() {
        rpcResendJob?.cancel()
        rpcHiddenForPause = false
        lastWatchPresence = null
        val rpc = discordRpc ?: run {
            lastPresenceKey = null
            return
        }
        // Normal exit clear: do NOT set rpcSuppressedByDebug (debug-only flag).
        lastPresenceKey = null
        rpcLastPlayingState = null
        // Bump local+RPC generation so any in-flight watch update becomes stale.
        rpcSessionGeneration = rpc.bumpGeneration()
        val gen = rpcSessionGeneration
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { rpc.newActivity(null, expectedGeneration = gen, source = "watch-clear") }
            rpcSessionGeneration = rpc.currentGeneration()
            if (!result.ok) {
                _rpcStatus.value = "Clear gagal: ${result.error ?: "unknown"}"
            }
        }
    }

    // ─── Search (tokenized hybrid search like SearchPage.tsx) ───────
    private fun fetchSearchTags() {
        viewModelScope.launch {
            val res = api.aniProxy("query { MediaTagCollection { name } }", buildJsonObject {})
            if (res is ApiResult.Success) {
                val tags = res.data["data"].objOrNull()?.get("MediaTagCollection").arrOrNull()
                    ?.mapNotNull { it.objOrNull().string("name")?.lowercase()?.replace(" ", "_") } ?: emptyList()
                _search.value = _search.value.copy(tags = tags)
            }
        }
    }

    fun setSearchInput(value: String) {
        _search.value = _search.value.copy(currentInput = value)
    }

    fun addSearchToken(token: String) {
        val clean = token.trim()
        if (clean.isBlank()) return
        val cur = _search.value
        val nextTokens = if (cur.tokens.any { it.equals(clean, true) }) cur.tokens else cur.tokens + clean
        _search.value = cur.copy(tokens = nextTokens, currentInput = "")
    }

    fun removeSearchToken(index: Int) {
        val cur = _search.value
        if (index !in cur.tokens.indices) return
        _search.value = cur.copy(tokens = cur.tokens.toMutableList().apply { removeAt(index) })
    }

    fun toggleSearchFilterChip(prefix: String, value: String) {
        val token = "${prefix.lowercase()}:${value.lowercase().replace(Regex("\\s+"), "_")}"
        val cur = _search.value
        val exact = cur.tokens.indexOfFirst { it.equals(token, true) }
        val samePrefix = cur.tokens.indexOfFirst { it.lowercase().startsWith("${prefix.lowercase()}:") }
        val next = when {
            exact >= 0 -> cur.tokens.filterIndexed { i, _ -> i != exact }
            samePrefix >= 0 -> cur.tokens.mapIndexed { i, t -> if (i == samePrefix) token else t }
            else -> cur.tokens + token
        }
        _search.value = cur.copy(tokens = next)
        executeSearch(resetPage = true)
    }

    fun updateSearchSort(sort: String) {
        _search.value = _search.value.copy(sort = sort)
        if (_search.value.hasSearched) executeSearch(resetPage = true)
    }

    fun applySearchString(raw: String) {
        val parts = raw.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        _search.value = _search.value.copy(tokens = parts, currentInput = "")
        executeSearch(resetPage = true)
    }

    fun removeSearchHistory(item: String) {
        viewModelScope.launch { store.removeSearchHistory(item) }
    }

    fun executeSearch(resetPage: Boolean = true) {
        val st = _search.value
        val allTokens = if (st.currentInput.isNotBlank()) st.tokens + st.currentInput.trim() else st.tokens
        val rawQuery = allTokens.joinToString(" ").trim()
        if (rawQuery.isBlank()) {
            _search.value = st.copy(results = emptyList(), loading = false, error = null, hasSearched = false, hasNextPage = false)
            return
        }

        val targetPage = if (resetPage) 1 else st.page + 1
        if (!resetPage && (st.loading || st.loadingMore || !st.hasNextPage)) return

        viewModelScope.launch {
            if (resetPage) {
                store.addSearchHistory(rawQuery)
                _search.value = _search.value.copy(loading = true, error = null, page = 1, hasSearched = true)
            } else {
                _search.value = _search.value.copy(loadingMore = true, error = null)
            }

            try {
                // Parse tokens matching SearchPage.tsx tagRegex
                val genreIn = mutableListOf<String>()
                val tagIn = mutableListOf<String>()
                val genreNot = mutableListOf<String>()
                val tagNot = mutableListOf<String>()
                var format: String? = null
                var formatNot: String? = null
                var season: String? = null
                var year: Int? = null
                var status: String? = null
                var statusNot: String? = null
                var region: String? = null

                val filterRegex = Regex("^(-?)(genre|tag|format|season|year|status|region):(.+)$", RegexOption.IGNORE_CASE)
                val textParts = mutableListOf<String>()
                for (tok in allTokens) {
                    val m = filterRegex.matchEntire(tok)
                    if (m == null) {
                        textParts.add(tok)
                        continue
                    }
                    val neg = m.groupValues[1] == "-"
                    val k = m.groupValues[2].lowercase()
                    var v = m.groupValues[3].replace('-', ' ').replace('_', ' ')
                    when (k) {
                        "genre" -> {
                            v = v.lowercase().split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                            if (v.equals("Sci fi", true)) v = "Sci-Fi"
                            if (v.equals("Slice of life", true)) v = "Slice of Life"
                            if (neg) genreNot.add(v) else genreIn.add(v)
                        }
                        "tag" -> {
                            v = v.lowercase().split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                            if (neg) tagNot.add(v) else tagIn.add(v)
                        }
                        "format" -> if (neg) formatNot = v.uppercase() else format = v.uppercase()
                        "season" -> if (!neg) season = v.uppercase()
                        "year" -> if (!neg) year = v.toIntOrNull()
                        "status" -> {
                            val mapped = when (v.uppercase().replace(" ", "_")) {
                                "UPCOMING" -> "NOT_YET_RELEASED"
                                "ONGOING" -> "RELEASING"
                                "COMPLETED" -> "FINISHED"
                                else -> v.uppercase().replace(" ", "_")
                            }
                            if (neg) statusNot = mapped else status = mapped
                        }
                        "region" -> if (!neg) region = v.uppercase()
                    }
                }

                val parsedSearch = textParts.joinToString(" ").trim()
                val hasFilters = genreIn.isNotEmpty() || tagIn.isNotEmpty() || genreNot.isNotEmpty() || tagNot.isNotEmpty() ||
                    format != null || formatNot != null || season != null || year != null || status != null || statusNot != null || region != null

                if (parsedSearch.isNotBlank() && !hasFilters) {
                    // Hybrid search: Cerydra search + AniList enrichment
                    val edges = (api.searchAnime(parsedSearch, targetPage) as? ApiResult.Success)?.data?.data?.shows?.edges ?: emptyList()
                    val ids = edges.mapNotNull { it.aniListId }
                    val query = """
                        query(${"$"}ids: [Int], ${"$"}search: String, ${"$"}sort: [MediaSort], ${"$"}searchSort: [MediaSort], ${"$"}page: Int) {
                          FromIds: Page(page: 1, perPage: 40) {
                            media(id_in: ${"$"}ids, type: ANIME, isAdult: false, sort: ${"$"}sort) {
                              id idMal title { english romaji native } coverImage { extraLarge large } averageScore episodes format status seasonYear genres
                            }
                          }
                          FromSearch: Page(page: ${"$"}page, perPage: 30) {
                            pageInfo { hasNextPage }
                            media(search: ${"$"}search, type: ANIME, isAdult: false, sort: ${"$"}searchSort) {
                              id idMal title { english romaji native } coverImage { extraLarge large } averageScore episodes format status seasonYear genres
                            }
                          }
                        }
                    """.trimIndent()
                    val vars = buildJsonObject {
                        put("ids", buildJsonArray { if (ids.isEmpty()) add(-1) else ids.forEach { add(it) } })
                        put("search", parsedSearch)
                        put("sort", buildJsonArray { add(st.sort) })
                        put("searchSort", buildJsonArray { add("SEARCH_MATCH"); add(st.sort) })
                        put("page", targetPage)
                    }
                    val aniRes = api.aniProxy(query, vars)
                    if (aniRes is ApiResult.Success) {
                        val data = aniRes.data["data"].objOrNull()
                        val fromIds = data?.get("FromIds").objOrNull()?.get("media").arrOrNull()?.mapNotNull { it.objOrNull()?.toAnimeCardUi() } ?: emptyList()
                        val fromSearchObj = data?.get("FromSearch").objOrNull()
                        val fromSearch = fromSearchObj?.get("media").arrOrNull()?.mapNotNull { it.objOrNull()?.toAnimeCardUi() } ?: emptyList()
                        val hasNext = (fromSearchObj?.get("pageInfo").objOrNull()?.get("hasNextPage") as? JsonPrimitive)?.contentOrNull?.toBoolean() ?: false
                        val merged = (fromIds + fromSearch).distinctBy { it.id }
                        val finalResults = if (resetPage) merged else (_search.value.results + merged).distinctBy { it.id }
                        _search.value = _search.value.copy(loading = false, loadingMore = false, results = finalResults, page = targetPage, hasNextPage = hasNext)
                        return@launch
                    }
                    // Fallback to raw edges
                    val fallback = edges.map { e ->
                        AnimeCardUi(
                            id = e.aniListId ?: 0,
                            title = e.name ?: "Untitled",
                            poster = e.thumbnail,
                            episodes = e.availableEpisodes?.sub ?: e.availableEpisodes?.dub,
                            animeIdOverride = e.id
                        )
                    }
                    _search.value = _search.value.copy(
                        loading = false,
                        loadingMore = false,
                        results = if (resetPage) fallback else _search.value.results + fallback,
                        page = targetPage,
                        hasNextPage = edges.size == 40
                    )
                    return@launch
                }

                // Filter-based AniList query
                val query = """
                    query(${"$"}page: Int, ${"$"}search: String, ${"$"}genre_in: [String], ${"$"}tag_in: [String], ${"$"}format: MediaFormat, ${"$"}season: MediaSeason, ${"$"}seasonYear: Int, ${"$"}status: MediaStatus, ${"$"}countryOfOrigin: CountryCode, ${"$"}genre_not_in: [String], ${"$"}tag_not_in: [String], ${"$"}format_not: MediaFormat, ${"$"}status_not: MediaStatus, ${"$"}sort: [MediaSort]) {
                      Page(page: ${"$"}page, perPage: 30) {
                        pageInfo { hasNextPage }
                        media(search: ${"$"}search, genre_in: ${"$"}genre_in, tag_in: ${"$"}tag_in, format: ${"$"}format, season: ${"$"}season, seasonYear: ${"$"}seasonYear, status: ${"$"}status, countryOfOrigin: ${"$"}countryOfOrigin, genre_not_in: ${"$"}genre_not_in, tag_not_in: ${"$"}tag_not_in, format_not: ${"$"}format_not, status_not: ${"$"}status_not, type: ANIME, isAdult: false, sort: ${"$"}sort) {
                          id idMal title { english romaji native } coverImage { extraLarge large } averageScore episodes format status seasonYear genres
                        }
                      }
                    }
                """.trimIndent()
                val vars = buildJsonObject {
                    put("page", targetPage)
                    if (parsedSearch.isNotBlank()) {
                        put("search", parsedSearch)
                        put("sort", buildJsonArray { add("SEARCH_MATCH"); add(st.sort) })
                    } else {
                        put("sort", buildJsonArray { add(st.sort) })
                    }
                    if (genreIn.isNotEmpty()) put("genre_in", buildJsonArray { genreIn.forEach { add(it) } })
                    if (tagIn.isNotEmpty()) put("tag_in", buildJsonArray { tagIn.forEach { add(it) } })
                    if (genreNot.isNotEmpty()) put("genre_not_in", buildJsonArray { genreNot.forEach { add(it) } })
                    if (tagNot.isNotEmpty()) put("tag_not_in", buildJsonArray { tagNot.forEach { add(it) } })
                    format?.let { put("format", it) }
                    formatNot?.let { put("format_not", it) }
                    season?.let { put("season", it) }
                    year?.let { put("seasonYear", it) }
                    status?.let { put("status", it) }
                    statusNot?.let { put("status_not", it) }
                    region?.let { put("countryOfOrigin", it) }
                }
                val aniRes = api.aniProxy(query, vars)
                if (aniRes is ApiResult.Success) {
                    val pageObj = aniRes.data["data"].objOrNull()?.get("Page").objOrNull()
                    val list = pageObj?.get("media").arrOrNull()?.mapNotNull { it.objOrNull()?.toAnimeCardUi() } ?: emptyList()
                    val hasNext = (pageObj?.get("pageInfo").objOrNull()?.get("hasNextPage") as? JsonPrimitive)?.contentOrNull?.toBoolean() ?: false
                    _search.value = _search.value.copy(
                        loading = false,
                        loadingMore = false,
                        results = if (resetPage) list else (_search.value.results + list).distinctBy { it.id },
                        page = targetPage,
                        hasNextPage = hasNext
                    )
                } else {
                    _search.value = _search.value.copy(loading = false, loadingMore = false, error = "Search failed")
                }
            } catch (e: Exception) {
                _search.value = _search.value.copy(loading = false, loadingMore = false, error = e.message ?: "Search failed")
            }
        }
    }

    // ─── Seasonal Page ───────────────────────────────────────────────
    fun loadSeasonal(season: String, year: Int, sort: String = _seasonal.value.sort, query: String = _seasonal.value.searchQuery, reset: Boolean = true) {
        val targetPage = if (reset) 1 else _seasonal.value.page + 1
        viewModelScope.launch {
            _seasonal.value = _seasonal.value.copy(
                season = season, year = year, sort = sort, searchQuery = query,
                loading = reset, loadingMore = !reset, error = null
            )
            val gql = """
                query(${"$"}page: Int, ${"$"}season: MediaSeason, ${"$"}seasonYear: Int, ${"$"}sort: [MediaSort], ${"$"}search: String) {
                  Page(page: ${"$"}page, perPage: 24) {
                    pageInfo { hasNextPage }
                    media(search: ${"$"}search, season: ${"$"}season, seasonYear: ${"$"}seasonYear, sort: ${"$"}sort, type: ANIME, isAdult: false) {
                      id idMal title { english romaji native } coverImage { extraLarge large } averageScore episodes format status seasonYear genres
                    }
                  }
                }
            """.trimIndent()
            val vars = buildJsonObject {
                put("page", targetPage)
                put("season", season)
                put("seasonYear", year)
                put("sort", buildJsonArray { add(sort) })
                if (query.isNotBlank()) put("search", query.trim())
            }
            when (val res = api.aniProxy(gql, vars)) {
                is ApiResult.Success -> {
                    val pageObj = res.data["data"].objOrNull()?.get("Page").objOrNull()
                    val list = pageObj?.get("media").arrOrNull()?.mapNotNull { it.objOrNull()?.toAnimeCardUi() } ?: emptyList()
                    val hasNext = (pageObj?.get("pageInfo").objOrNull()?.get("hasNextPage") as? JsonPrimitive)?.contentOrNull?.toBoolean() ?: false
                    _seasonal.value = _seasonal.value.copy(
                        loading = false, loadingMore = false, page = targetPage, hasNextPage = hasNext,
                        results = if (reset) list else (_seasonal.value.results + list).distinctBy { it.id }
                    )
                }
                is ApiResult.Error -> _seasonal.value = _seasonal.value.copy(loading = false, loadingMore = false, error = res.message)
            }
        }
    }

    // ─── Genre Page ──────────────────────────────────────────────────
    fun loadGenre(slug: String, sort: String = _genre.value.sort, reset: Boolean = true) {
        val genreName = GenresData.resolveGenreName(slug)
        val isOfficial = genreName in GenresData.OFFICIAL_GENRES
        val targetPage = if (reset) 1 else _genre.value.page + 1
        viewModelScope.launch {
            _genre.value = _genre.value.copy(
                genreSlug = slug, genreName = genreName, sort = sort,
                loading = reset, loadingMore = !reset, error = null
            )
            val gql = """
                query(${"$"}page: Int, ${"$"}genre: String, ${"$"}tag: String, ${"$"}sort: [MediaSort]) {
                  Page(page: ${"$"}page, perPage: 30) {
                    pageInfo { hasNextPage }
                    media(type: ANIME, genre: ${"$"}genre, tag: ${"$"}tag, sort: ${"$"}sort, isAdult: false, countryOfOrigin: "JP") {
                      id idMal title { english romaji native } coverImage { extraLarge large } bannerImage description(asHtml: false) averageScore episodes status genres format seasonYear
                    }
                  }
                }
            """.trimIndent()
            val vars = buildJsonObject {
                put("page", targetPage)
                if (isOfficial) put("genre", genreName) else put("tag", genreName)
                put("sort", buildJsonArray { add(sort); add("ID_DESC") })
            }
            when (val res = api.aniProxy(gql, vars)) {
                is ApiResult.Success -> {
                    val pageObj = res.data["data"].objOrNull()?.get("Page").objOrNull()
                    val list = pageObj?.get("media").arrOrNull()?.mapNotNull { it.objOrNull()?.toAnimeCardUi() } ?: emptyList()
                    val hasNext = (pageObj?.get("pageInfo").objOrNull()?.get("hasNextPage") as? JsonPrimitive)?.contentOrNull?.toBoolean() ?: false
                    val hero = if (reset) list.firstOrNull() else _genre.value.hero ?: list.firstOrNull()
                    _genre.value = _genre.value.copy(
                        loading = false, loadingMore = false, page = targetPage, hasNextPage = hasNext,
                        hero = hero,
                        results = if (reset) list else (_genre.value.results + list).distinctBy { it.id }
                    )
                }
                is ApiResult.Error -> _genre.value = _genre.value.copy(loading = false, loadingMore = false, error = res.message)
            }
        }
    }

    // ─── Schedule (all 7 days, Sunday..Saturday) ─────────────────────
    private fun preloadSchedule() {
        val days = listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday")
        days.forEach { loadScheduleDay(it) }
    }

    fun loadScheduleDay(day: String, force: Boolean = false) {
        if (!force && _schedule.value.map.containsKey(day)) return
        viewModelScope.launch {
            _schedule.value = _schedule.value.copy(loadingDays = _schedule.value.loadingDays + day)
            when (val res = api.getSchedule(day)) {
                is ApiResult.Success -> {
                    val order = mapOf("aired" to 0, "waiting" to 1, "delayed" to 2)
                    val sorted = res.data.sortedBy { order[it.status] ?: 1 }
                    _schedule.value = _schedule.value.copy(
                        map = _schedule.value.map + (day to sorted),
                        loadingDays = _schedule.value.loadingDays - day
                    )
                }
                is ApiResult.Error -> {
                    _schedule.value = _schedule.value.copy(
                        map = _schedule.value.map + (day to emptyList()),
                        loadingDays = _schedule.value.loadingDays - day
                    )
                }
            }
        }
    }

    fun setScheduleDay(day: String) {
        _schedule.value = _schedule.value.copy(activeDay = day)
        loadScheduleDay(day)
    }

    fun setScheduleSearch(q: String) {
        _schedule.value = _schedule.value.copy(searchQuery = q)
    }

    // ─── Detail Page ─────────────────────────────────────────────────
    fun loadDetail(anilistId: Int) {
        viewModelScope.launch {
            _detail.value = DetailUiState(loading = true, anilistId = anilistId)
            val data = fetchDetail(anilistId)
            _detail.value = data
            val media = data.media
            if (media != null) {
                launch { resolveEpisodes(anilistId, media.romajiTitle ?: media.title, media.englishTitle, media.year) }
                launch { loadDetailComments(anilistId.toString()) }
                data.malId?.let { malId ->
                    launch { fetchJikanDetails(malId) }
                    if (_user.value?.malUsername != null) {
                        launch { loadMalTracking(malId) }
                    }
                }
            }
        }
    }

    private suspend fun fetchJikanDetails(malId: Int) {
        val fullRes = api.getJikanFull(malId)
        if (fullRes is ApiResult.Success) {
            _detail.value = _detail.value.copy(jikan = fullRes.data.data)
        }
    }

    fun loadMalTracking(malId: Int) {
        viewModelScope.launch {
            when (val res = api.getMalAnimeStatus(malId)) {
                is ApiResult.Success -> _detail.value = _detail.value.copy(malTracking = res.data)
                is ApiResult.Error -> Unit
            }
        }
    }

    fun updateMalEntry(malId: Int, status: String, episode: Int?, score: Int?, totalEpisodes: Int?) {
        viewModelScope.launch {
            _detail.value = _detail.value.copy(malSaving = true)
            api.updateMalEntry(malId, status, episode, score, totalEpisodes)
            loadMalTracking(malId)
            _detail.value = _detail.value.copy(malSaving = false)
        }
    }

    fun loadDetailComments(animeId: String) {
        viewModelScope.launch {
            _detail.value = _detail.value.copy(commentsLoading = true)
            when (val res = api.getComments(animeId, null)) {
                is ApiResult.Success -> _detail.value = _detail.value.copy(comments = res.data, commentsLoading = false)
                is ApiResult.Error -> _detail.value = _detail.value.copy(commentsLoading = false)
            }
        }
    }

    fun postComment(animeId: String, episode: String?, content: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            when (val res = api.postComment(animeId, episode, content)) {
                is ApiResult.Success -> {
                    if (episode == null) {
                        _detail.value = _detail.value.copy(comments = listOf(res.data) + _detail.value.comments)
                    } else {
                        _player.value = _player.value.copy(comments = listOf(res.data) + _player.value.comments)
                    }
                    onDone(null)
                }
                is ApiResult.Error -> onDone(res.message)
            }
        }
    }

    fun deleteComment(commentId: String, isEpisode: Boolean) {
        viewModelScope.launch {
            val res = api.deleteComment(commentId)
            if (res is ApiResult.Success) {
                if (!isEpisode) {
                    _detail.value = _detail.value.copy(comments = _detail.value.comments.filterNot { it.id == commentId })
                } else {
                    _player.value = _player.value.copy(comments = _player.value.comments.filterNot { it.id == commentId })
                }
            }
        }
    }

    private suspend fun resolveEpisodes(anilistId: Int, romaji: String?, english: String?, year: Int?) {
        _detail.value = _detail.value.copy(mappingLoading = true)
        val mapping = api.resolveMapping(ResolveMappingRequest(anilistId = anilistId, titleRomaji = romaji, titleEnglish = english, year = year))
        val allanimeId = (mapping as? ApiResult.Success)?.data?.allanimeId
        if (allanimeId == null) {
            _detail.value = _detail.value.copy(mappingLoading = false, allanimeId = null, episodes = emptyList())
            return
        }
        when (val eps = api.getEpisodes(allanimeId)) {
            is ApiResult.Success -> {
                val list = eps.data.data?.show?.availableEpisodesDetail?.sub?.distinct()?.sortedBy { it.toFloatOrNull() ?: 9999f } ?: emptyList()
                _detail.value = _detail.value.copy(mappingLoading = false, allanimeId = allanimeId, episodes = list)
            }
            is ApiResult.Error -> _detail.value = _detail.value.copy(mappingLoading = false, allanimeId = allanimeId, episodes = emptyList())
        }
    }

    // ─── Watch Player ────────────────────────────────────────────────
    fun loadPlayer(
        animeName: String,
        poster: String?,
        anilistId: Int?,
        allanimeId: String?,
        episode: String,
        mode: String = "sub"
    ) {
        viewModelScope.launch {
            _player.value = _player.value.copy(
                loading = true,
                error = null,
                animeId = allanimeId.orEmpty(),
                anilistId = anilistId,
                title = animeName,
                poster = poster,
                episode = episode,
                mode = mode,
                videoUrl = null,
                embedUrl = null,
                externalUrl = null,
                useMegaPlayFallback = false,
                subtitles = emptyList(),
                subtitleUrl = null,
                subtitleLabel = "Subtitle"
            )

            // Resolve allanimeId if missing and we have anilistId
            var resolvedId = allanimeId?.takeIf { it.isNotBlank() }
            if (resolvedId == null && anilistId != null && anilistId > 0) {
                val m = api.resolveMapping(ResolveMappingRequest(anilistId = anilistId, titleRomaji = animeName, titleEnglish = animeName))
                resolvedId = (m as? ApiResult.Success)?.data?.allanimeId
            }

            // Load episode list & detail metadata in parallel
            if (anilistId != null && anilistId > 0) {
                launch {
                    val d = fetchDetail(anilistId)
                    _player.value = _player.value.copy(
                        media = d.media,
                        recommendations = d.recommendations
                    )
                }
                launch {
                    _player.value = _player.value.copy(commentsLoading = true)
                    when (val c = api.getComments(anilistId.toString(), episode)) {
                        is ApiResult.Success -> _player.value = _player.value.copy(comments = c.data, commentsLoading = false)
                        is ApiResult.Error -> _player.value = _player.value.copy(commentsLoading = false)
                    }
                }
            }

            if (!resolvedId.isNullOrBlank()) {
                launch {
                    when (val eps = api.getEpisodes(resolvedId)) {
                        is ApiResult.Success -> {
                            val list = eps.data.data?.show?.availableEpisodesDetail?.sub?.distinct()?.sortedBy { it.toFloatOrNull() ?: 9999f } ?: emptyList()
                            _player.value = _player.value.copy(episodeList = list)
                        }
                        is ApiResult.Error -> Unit
                    }
                }
            }

            if (resolvedId.isNullOrBlank()) {
                _player.value = _player.value.copy(
                    loading = false,
                    error = if (anilistId != null) null else "No playable source mapping found",
                    useMegaPlayFallback = anilistId != null
                )
                return@launch
            }

            when (val result = api.servers(id = resolvedId, episode = episode, mode = mode, anilistId = anilistId?.toString(), nocache = false, probe = false)) {
                is ApiResult.Success -> {
                    val allServers = result.data.servers
                    val servers = serversForMode(allServers, mode)
                    val selected = pickServer(allServers, mode)
                    val resolved = resolveServerSelection(selected, anilistId, episode, mode)
                    val video = resolveMediafireOnDevice(resolved.videoUrl)
                    _player.value = _player.value.copy(
                        loading = false,
                        animeId = resolvedId,
                        servers = servers,
                        selectedServer = selected,
                        videoUrl = video,
                        headers = selected?.headers ?: emptyMap(),
                        embedUrl = resolved.embedUrl,
                        externalUrl = resolved.externalUrl,
                        episodeSynopsis = result.data.episodeSynopsis ?: result.data.synopsis ?: "",
                        error = if (selected == null) "No playable server available" else null,
                        useMegaPlayFallback = false
                    )
                    _player.value = applySubtitleState(_player.value, resolved.subtitles)
                }
                is ApiResult.Error -> {
                    _player.value = _player.value.copy(
                        loading = false,
                        error = result.message,
                        useMegaPlayFallback = false
                    )
                }
            }
        }
    }

    private val mediafireClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /** MediaFire bind token download ke IP yang membuka halaman file. Resolve ulang di device
     * supaya IP device = IP yang ambil token (server-side resolve selalu kena download_repair). */
    private suspend fun resolveMediafireOnDevice(url: String?): String? {
        if (url.isNullOrBlank()) return null
        if (!url.contains("mediafire.com", ignoreCase = true)) return url
        val fileKey = Regex("""/([a-z0-9]{10,20})/[^/]*\.mp4""", RegexOption.IGNORE_CASE)
            .find(url)?.groupValues?.getOrNull(1)
            ?: Regex("""/file/([a-z0-9]+)/""", RegexOption.IGNORE_CASE).find(url)?.groupValues?.getOrNull(1)
            ?: return url
        return withContext(Dispatchers.IO) {
            try {
                val pageUrl = "https://www.mediafire.com/file/$fileKey/file"
                val req = Request.Builder().url(pageUrl).header("User-Agent", "Mozilla/5.0").build()
                mediafireClient.newCall(req).execute().use { resp ->
                    val html = resp.body?.string().orEmpty()
                    val direct = Regex("""https://download\d+\.mediafire\.com/[^"'\s<>]+""")
                        .find(html)?.value?.replace("&amp;", "&")
                    direct ?: url
                }
            } catch (_: Exception) {
                url
            }
        }
    }

    fun selectServer(server: ServerDto) {
        viewModelScope.launch {
            val p = _player.value
            val resolved = resolveServerSelection(server, p.anilistId, p.episode, p.mode)
            val video = resolveMediafireOnDevice(resolved.videoUrl)
            val next = p.copy(
                selectedServer = server,
                videoUrl = video,
                headers = server.headers,
                embedUrl = resolved.embedUrl,
                externalUrl = resolved.externalUrl,
                useMegaPlayFallback = false,
                error = null
            )
            _player.value = applySubtitleState(next, resolved.subtitles)
        }
    }

    fun switchPlayerMode(mode: String) {
        val p = _player.value
        if (p.mode == mode) return
        loadPlayer(p.title, p.poster, p.anilistId, p.animeId.ifBlank { null }, p.episode, mode)
    }

    fun setSubtitleUrl(url: String?) {
        val clean = url?.trim()?.takeIf { it.isNotBlank() }
        val p = _player.value
        _player.value = if (clean == null) {
            p.copy(subtitleUrl = null, subtitleMode = "OFF")
        } else {
            val match = p.subtitles.firstOrNull { it.url == clean }
            val isCustom = match == null && clean == p.customSubtitleUrl
            p.copy(
                subtitleUrl = clean,
                subtitleMode = if (isCustom) "CUSTOM" else "BUILTIN",
                subtitleLabel = when {
                    match != null -> match.label ?: match.lang ?: "Subtitle"
                    isCustom -> p.customSubtitleLabel ?: "Custom"
                    else -> "Subtitle"
                }
            )
        }
    }

    fun setCustomSubtitle(url: String, label: String = "Custom") {
        val clean = url.trim()
        if (clean.isBlank()) return
        val p = _player.value
        _player.value = p.copy(
            customSubtitleUrl = clean,
            customSubtitleLabel = label,
            subtitleUrl = clean,
            subtitleMode = "CUSTOM",
            subtitleLabel = label
        )
    }

    fun clearCustomSubtitle() {
        val p = _player.value
        val next = p.copy(customSubtitleUrl = null, customSubtitleLabel = null)
        _player.value = if (p.subtitleMode == "CUSTOM") applySubtitleState(next.copy(subtitleMode = "BUILTIN", subtitleUrl = null), next.subtitles) else next
    }

    fun toggleSubtitleOff() {
        val p = _player.value
        _player.value = if (p.subtitleMode == "OFF") {
            val fallback = p.customSubtitleUrl?.takeIf { it.isNotBlank() }?.let { it to (p.customSubtitleLabel ?: "Custom") }
                ?: p.subtitles.firstOrNull()?.let { it.url to (it.label ?: it.lang ?: "Subtitle") }
            if (fallback != null) p.copy(subtitleUrl = fallback.first, subtitleLabel = fallback.second, subtitleMode = if (p.customSubtitleUrl == fallback.first) "CUSTOM" else "BUILTIN")
            else p
        } else {
            p.copy(subtitleMode = "OFF", subtitleUrl = null)
        }
    }

    private fun applySubtitleState(state: PlayerUiState, subtitles: List<SubtitleTrackDto>): PlayerUiState {
        val custom = state.customSubtitleUrl?.takeIf { it.isNotBlank() }
        val activeUrl = when (state.subtitleMode) {
            "OFF" -> null
            "CUSTOM" -> custom
            else -> subtitles.firstOrNull()?.url
        }
        val label = when {
            activeUrl == null -> "Off"
            state.subtitleMode == "CUSTOM" -> state.customSubtitleLabel ?: "Custom"
            else -> subtitles.firstOrNull { it.url == activeUrl }?.let { it.label ?: it.lang ?: "Subtitle" } ?: "Subtitle"
        }
        val mode = when {
            activeUrl == null -> "OFF"
            state.subtitleMode == "CUSTOM" && custom != null -> "CUSTOM"
            subtitles.isNotEmpty() -> "BUILTIN"
            else -> "OFF"
        }
        return state.copy(subtitles = subtitles, subtitleUrl = activeUrl, subtitleLabel = label, subtitleMode = mode)
    }

    fun enableMegaPlayFallback() {
        val p = _player.value
        // Never cross EN <-> Sub ID. MegaPlay fallback is only for EN modes.
        if (p.mode == "sub-id") {
            _player.value = p.copy(error = "No playable Sub ID server available")
            return
        }
        _player.value = p.copy(
            useMegaPlayFallback = true,
            videoUrl = null,
            embedUrl = null,
            externalUrl = null,
            error = null
        )
    }

    fun tryNextServerOrFallback() {
        val p = _player.value
        val candidates = serversForMode(p.servers, p.mode)
        val idx = candidates.indexOfFirst { it.id == p.selectedServer?.id }
        val next = candidates.drop((idx + 1).coerceAtLeast(0)).firstOrNull { !it.deviceUrl.isNullOrBlank() || !it.proxyUrl.isNullOrBlank() || !it.embedUrl.isNullOrBlank() }
        if (next != null) {
            selectServer(next)
        } else if (p.mode != "sub-id" && p.anilistId != null && !p.useMegaPlayFallback) {
            enableMegaPlayFallback()
        } else {
            _player.value = p.copy(error = if (p.mode == "sub-id") "No playable Sub ID server available" else "No playable server available")
        }
    }

    // ─── History ─────────────────────────────────────────────────────
    fun saveProgress(
        animeName: String,
        poster: String?,
        anilistId: Int?,
        animeId: String,
        episode: String,
        currentTime: Double,
        duration: Double
    ) {
        if (_incognito.value) return // Honor incognito mode!
        viewModelScope.launch {
            val genres = _player.value.media?.genres
            val entry = WatchHistoryEntryDto(
                animeId = animeId.ifBlank { anilistId?.toString() ?: return@launch },
                anilistId = anilistId,
                animeName = animeName,
                thumbnail = poster ?: "",
                episode = episode,
                timestamp = System.currentTimeMillis(),
                currentTime = currentTime,
                duration = duration,
                progressSeconds = currentTime.toInt(),
                genres = genres
            )
            if (_user.value != null) {
                api.saveHistory(listOf(entry))
                // Update in-memory list smoothly
                val cur = _history.value.toMutableList()
                val idx = cur.indexOfFirst { it.animeId == entry.animeId && it.episode == entry.episode }
                if (idx >= 0) cur[idx] = entry else cur.add(0, entry)
                _history.value = cur.sortedByDescending { it.timestamp }
            } else {
                store.saveGuestHistory(entry)
            }

            // Auto-sync MAL progress at >= 80%
            val malId = _detail.value.malId
            val syncKey = "$animeId|$episode"
            if (_autoSync.value && _user.value?.malUsername != null && malId != null && duration > 0 && currentTime / duration >= 0.8 && syncKey !in malSyncedKeys) {
                malSyncedKeys.add(syncKey)
                episode.toIntOrNull()?.let { epNum -> api.syncMalProgress(malId, epNum) }
            }
        }
    }

    fun deleteHistoryEntries(animeIds: Set<String>) {
        viewModelScope.launch {
            if (_user.value != null) {
                api.deleteHistory(ids = animeIds.map { "$it|1" })
                loadServerHistory()
            } else {
                store.removeGuestHistory(animeIds)
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            if (_user.value != null) {
                api.deleteHistory()
                _history.value = emptyList()
            } else {
                store.clearGuestHistory()
            }
        }
    }

    // ─── Library ─────────────────────────────────────────────────────
    fun toggleLibrary(entry: LibraryEntryDto) {
        viewModelScope.launch {
            val current = _library.value
            val exists = current.any { it.animeId == entry.animeId || (entry.anilistId != null && it.anilistId == entry.anilistId) }
            val updated = if (exists) {
                current.filterNot { it.animeId == entry.animeId || (entry.anilistId != null && it.anilistId == entry.anilistId) }
            } else {
                current + entry
            }
            _library.value = updated
            if (_user.value != null) {
                if (exists) api.deleteLibrary(animeId = entry.animeId)
                else api.syncLibrary(entries = listOf(entry), action = "sync")
            } else {
                store.saveLibrary(updated)
            }
        }
    }

    fun removeFromLibrary(animeIds: Set<String>) {
        viewModelScope.launch {
            val updated = _library.value.filterNot { it.animeId in animeIds }
            _library.value = updated
            if (_user.value != null) {
                api.deleteLibrary(animeIds = animeIds.toList())
            } else {
                store.saveLibrary(updated)
            }
        }
    }

    fun clearLibrary() {
        removeFromLibrary(_library.value.map { it.animeId }.toSet())
    }

    fun setCategoriesForEntries(animeIds: Set<String>, categoryIds: List<String>) {
        viewModelScope.launch {
            val updated = _library.value.map { entry ->
                if (entry.animeId in animeIds) entry.copy(categoryIds = categoryIds) else entry
            }
            _library.value = updated
            if (_user.value != null) {
                api.syncLibrary(entries = updated.filter { it.animeId in animeIds }, action = "sync")
            } else {
                store.saveLibrary(updated)
            }
        }
    }

    fun addCategory(name: String): String {
        val clean = name.trim()
        val id = "cat_${System.currentTimeMillis().toString(36)}"
        val cat = LibraryCategoryDto(id = id, name = clean, order = _categories.value.size)
        val updated = _categories.value + cat
        _categories.value = updated
        viewModelScope.launch {
            if (_user.value != null) api.syncLibrary(categories = listOf(cat), action = "sync")
            else store.saveCategories(updated)
        }
        return id
    }

    fun renameCategory(id: String, newName: String) {
        val updated = _categories.value.map { if (it.id == id) it.copy(name = newName.trim()) else it }
        _categories.value = updated
        viewModelScope.launch {
            if (_user.value != null) api.syncLibrary(categories = updated, action = "sync")
            else store.saveCategories(updated)
        }
    }

    fun removeCategory(id: String) {
        val updatedCats = _categories.value.filterNot { it.id == id }
        val updatedEntries = _library.value.map { it.copy(categoryIds = it.categoryIds.filterNot { cid -> cid == id }) }
        _categories.value = updatedCats
        _library.value = updatedEntries
        viewModelScope.launch {
            if (_user.value != null) {
                api.deleteLibrary(categoryId = id)
                api.syncLibrary(entries = updatedEntries, action = "sync")
            } else {
                store.saveCategories(updatedCats)
                store.saveLibrary(updatedEntries)
            }
        }
    }

    fun updateLibrarySettings(settings: LibrarySettingsDto) {
        _librarySettings.value = settings
        viewModelScope.launch { store.saveLibrarySettings(settings) }
    }

    fun syncLibraryMetadata() {
        if (_librarySyncing.value || _library.value.isEmpty()) return
        viewModelScope.launch {
            _librarySyncing.value = true
            _librarySyncProgress.value = 0
            val list = _library.value.toMutableList()
            list.forEachIndexed { idx, entry ->
                val res = api.searchJikanOne(entry.animeName)
                if (res is ApiResult.Success) {
                    val item = res.data["data"].arrOrNull()?.firstOrNull()?.objOrNull()
                    if (item != null) {
                        list[idx] = entry.copy(
                            englishName = item.string("title_english") ?: item.string("title") ?: entry.englishName,
                            score = item["score"].doubleOrNull() ?: entry.score,
                            popularity = item["popularity"].intOrNull() ?: entry.popularity,
                            episodeCount = item["episodes"].intOrNull() ?: entry.episodeCount,
                            lastUpdated = System.currentTimeMillis()
                        )
                    }
                }
                _librarySyncProgress.value = (((idx + 1).toFloat() / list.size) * 100).toInt()
                delay(400)
            }
            _library.value = list
            if (_user.value != null) api.syncLibrary(entries = list, action = "sync")
            else store.saveLibrary(list)
            _librarySyncing.value = false
            _librarySyncProgress.value = 0
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────
    private data class ResolvedServer(
        val videoUrl: String? = null,
        val embedUrl: String? = null,
        val externalUrl: String? = null,
        val subtitles: List<SubtitleTrackDto> = emptyList()
    )

    private fun cleanUrl(url: String?): String? {
        val v = url?.trim()?.replace("\t", "")?.replace("\r", "")?.replace("\n", "")?.trim()
        return v?.takeIf { it.isNotBlank() }
    }

    private fun resolveServerSelection(server: ServerDto?, anilistId: Int?, episode: String, mode: String): ResolvedServer {
        if (server == null) return ResolvedServer()
        val videoUrl = cleanUrl(if (server.kind == "direct") server.deviceUrl ?: server.proxyUrl else null)
        val embedUrl = cleanUrl(if (server.kind == "iframe") server.embedUrl ?: server.proxyUrl else null)
        val externalUrl = cleanUrl(if (server.kind == "external") server.embedUrl else null)
        val cleanSubs = server.subtitles.mapNotNull { s ->
            val u = cleanUrl(s.url) ?: return@mapNotNull null
            s.copy(url = u)
        }
        return ResolvedServer(videoUrl = videoUrl, embedUrl = embedUrl, externalUrl = externalUrl, subtitles = cleanSubs)
    }

    private fun isIdProvider(server: ServerDto): Boolean {
        val n = server.name.lowercase()
        val id = server.id.lowercase()
        return n.contains("samehadaku") || n.contains("otakudesu") || n.contains("anichin") ||
            id.contains("samehadaku") || id.contains("otakudesu")
    }

    private fun isEnMegaPlayForSubId(server: ServerDto): Boolean {
        val all = listOfNotNull(server.embedUrl, server.proxyUrl, server.deviceUrl, server.id, server.name).joinToString(" ").lowercase()
        val hasEnModePath = Regex("/(sub|dub)(\\b|/|\\?)").containsMatchIn(all)
        return all.contains("megaplay") && hasEnModePath && !all.contains("sub-id")
    }

    private fun serversForMode(servers: List<ServerDto>, mode: String): List<ServerDto> {
        return if (mode == "sub-id") {
            servers.filterNot { isEnMegaPlayForSubId(it) }
        } else {
            servers.filterNot { isIdProvider(it) || it.name.contains("samehadaku", true) || it.name.contains("otakudesu", true) }
        }
    }

    private fun pickServer(servers: List<ServerDto>, mode: String = "sub"): ServerDto? {
        val filtered = serversForMode(servers, mode)
        val nonMega = filtered.filterNot { it.name.contains("megaplay", ignoreCase = true) }
        fun pick(list: List<ServerDto>): ServerDto? =
            list.firstOrNull { it.kind == "direct" && !it.deviceUrl.isNullOrBlank() }
                ?: list.firstOrNull { it.kind == "direct" && !it.proxyUrl.isNullOrBlank() }
                ?: list.firstOrNull { it.kind == "iframe" && !it.embedUrl.isNullOrBlank() }
                ?: list.firstOrNull { !it.proxyUrl.isNullOrBlank() }
                ?: list.firstOrNull { !it.embedUrl.isNullOrBlank() }
                ?: list.firstOrNull()
        return pick(nonMega) ?: pick(filtered)
    }

    private suspend fun fetchMediaList(query: String, variables: JsonObject): List<AnimeCardUi> {
        return when (val result = api.aniProxy(query, variables)) {
            is ApiResult.Success -> {
                val media = result.data["data"].objOrNull()?.get("Page").objOrNull()?.get("media").arrOrNull() ?: return emptyList()
                media.mapNotNull { it.objOrNull()?.toAnimeCardUi() }
            }
            is ApiResult.Error -> throw Exception(result.message)
        }
    }

    private suspend fun fetchDetail(anilistId: Int): DetailUiState {
        val query = """
            query(${"$"}id: Int) {
              Media(id: ${"$"}id, type: ANIME) {
                id idMal
                title { romaji english native }
                coverImage { extraLarge large }
                bannerImage
                description(asHtml: false)
                episodes format status season seasonYear averageScore popularity duration source
                genres
                startDate { year month day }
                studios(isMain: true) { edges { node { name } } }
                nextAiringEpisode { episode airingAt }
                trailer { id site thumbnail }
                characters(sort: ROLE, perPage: 24) {
                  edges { role node { name { full } image { large } } }
                }
                recommendations(perPage: 12, sort: RATING_DESC) {
                  nodes { mediaRecommendation { id idMal title { romaji english native } coverImage { extraLarge large } averageScore episodes format status seasonYear genres } }
                }
                relations {
                  edges { relationType node { id idMal title { romaji english native } coverImage { extraLarge large } averageScore episodes format status seasonYear genres type } }
                }
              }
            }
        """.trimIndent()
        val vars = buildJsonObject { put("id", anilistId) }
        return when (val result = api.aniProxy(query, vars)) {
            is ApiResult.Success -> {
                val m = result.data["data"].objOrNull()?.get("Media").objOrNull()
                    ?: return DetailUiState(loading = false, anilistId = anilistId, error = "Anime not found")
                val card = m.toAnimeCardUi() ?: return DetailUiState(loading = false, anilistId = anilistId, error = "Anime not found")
                val studios = m["studios"].objOrNull()?.get("edges").arrOrNull()
                    ?.mapNotNull { it.objOrNull()?.get("node").objOrNull().string("name") } ?: emptyList()
                val next = m["nextAiringEpisode"].objOrNull()
                val nextEp = next?.get("episode").intOrNull()
                val nextAt = next?.get("airingAt").longOrNull()
                val trailerObj = m["trailer"].objOrNull()
                val trailerUrl = if (trailerObj.string("site").equals("youtube", true) && !trailerObj.string("id").isNullOrBlank()) {
                    "https://www.youtube.com/watch?v=${trailerObj.string("id")}"
                } else null
                val startObj = m["startDate"].objOrNull()
                val startText = formatStartDate(startObj?.get("year").intOrNull(), startObj?.get("month").intOrNull(), startObj?.get("day").intOrNull())
                val characters = m["characters"].objOrNull()?.get("edges").arrOrNull()?.mapNotNull { edge ->
                    val eo = edge.objOrNull() ?: return@mapNotNull null
                    val node = eo["node"].objOrNull() ?: return@mapNotNull null
                    CharacterUi(
                        name = node["name"].objOrNull().string("full") ?: return@mapNotNull null,
                        role = eo.string("role") ?: "",
                        image = node["image"].objOrNull().string("large")
                    )
                } ?: emptyList()
                val recs = m["recommendations"].objOrNull()?.get("nodes").arrOrNull()
                    ?.mapNotNull { it.objOrNull()?.get("mediaRecommendation").objOrNull()?.toAnimeCardUi() } ?: emptyList()
                val rels = m["relations"].objOrNull()?.get("edges").arrOrNull()?.mapNotNull {
                    val node = it.objOrNull()?.get("node").objOrNull() ?: return@mapNotNull null
                    if (node.string("type") != "ANIME") return@mapNotNull null
                    node.toAnimeCardUi()
                } ?: emptyList()
                DetailUiState(
                    loading = false,
                    anilistId = anilistId,
                    malId = m["idMal"].intOrNull(),
                    media = card,
                    synopsis = card.synopsis.orEmpty(),
                    banner = card.banner,
                    startDateText = startText,
                    studios = studios,
                    trailerUrl = trailerUrl,
                    nextAiringEpisode = nextEp,
                    nextAiringAt = nextAt,
                    characters = characters,
                    recommendations = recs,
                    relations = rels
                )
            }
            is ApiResult.Error -> DetailUiState(loading = false, anilistId = anilistId, error = result.message)
        }
    }

    private fun seasonalQuery(season: String, year: Int, perPage: Int) = """
        query {
          Page(page: 1, perPage: $perPage) {
            media(season: $season, seasonYear: $year, sort: POPULARITY_DESC, type: ANIME, isAdult: false, status_in: [RELEASING, FINISHED]) {
              id idMal title { english romaji native } coverImage { extraLarge large } bannerImage description(asHtml: false)
              averageScore popularity episodes format status season seasonYear genres
            }
          }
        }
    """.trimIndent()

    private fun upcomingQuery(season: String, year: Int) = """
        query {
          Page(page: 1, perPage: 12) {
            media(season: $season, seasonYear: $year, sort: POPULARITY_DESC, type: ANIME, isAdult: false, status: NOT_YET_RELEASED) {
              id idMal title { english romaji native } coverImage { extraLarge large }
              averageScore episodes format status seasonYear genres
            }
          }
        }
    """.trimIndent()

    private fun topRatedQuery(page: Int) = """
        query {
          Page(page: $page, perPage: 50) {
            media(type: ANIME, sort: SCORE_DESC, isAdult: false, countryOfOrigin: "JP", format: TV) {
              id idMal title { english romaji native } coverImage { extraLarge large }
              averageScore episodes format status seasonYear genres
            }
          }
        }
    """.trimIndent()

    private fun bentoQuery() = """
        query(${"$"}page: Int) {
          Page(page: ${"$"}page, perPage: 50) {
            media(sort: POPULARITY_DESC, type: ANIME, isAdult: false) {
              id title { english romaji native } coverImage { extraLarge large } bannerImage genres tags { name }
            }
          }
        }
    """.trimIndent()
}

private fun JsonElement?.objOrNull(): JsonObject? = this as? JsonObject
private fun JsonElement?.arrOrNull(): JsonArray? = this as? JsonArray
private fun JsonElement?.stringOrNull(): String? = (this as? JsonPrimitive)?.contentOrNull
private fun JsonElement?.intOrNull(): Int? = (this as? JsonPrimitive)?.intOrNull
private fun JsonElement?.doubleOrNull(): Double? = (this as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()
private fun JsonElement?.longOrNull(): Long? = (this as? JsonPrimitive)?.contentOrNull?.toLongOrNull()
private fun JsonObject?.string(key: String): String? = this?.get(key).stringOrNull()

private fun JsonObject.toAnimeCardUi(): AnimeCardUi? {
    val id = this["id"].intOrNull() ?: return null
    val t = this["title"].objOrNull()
    val romaji = t.string("romaji")
    val english = t.string("english")
    val native = t.string("native")
    val title = english ?: romaji ?: native ?: "Untitled"
    val cover = this["coverImage"].objOrNull()
    val rawDesc = this.string("description")?.replace(Regex("<[^>]*>"), "")?.trim()
    return AnimeCardUi(
        id = id,
        idMal = this["idMal"].intOrNull(),
        title = title,
        romajiTitle = romaji,
        englishTitle = english,
        nativeTitle = native,
        poster = cover.string("extraLarge") ?: cover.string("large"),
        banner = this.string("bannerImage"),
        synopsis = rawDesc,
        score = this["averageScore"].intOrNull()?.let { it / 10.0 },
        popularity = this["popularity"].intOrNull(),
        episodes = this["episodes"].intOrNull(),
        format = this.string("format"),
        status = this.string("status"),
        genres = this["genres"].arrOrNull()?.mapNotNull { it.stringOrNull() } ?: emptyList(),
        year = this["seasonYear"].intOrNull(),
        season = this.string("season"),
        duration = this["duration"].intOrNull(),
        source = this.string("source")
    )
}

private fun RecentUpdateDto.toAnimeCardUi(): AnimeCardUi? {
    val rawId = id?.jsonPrimitive?.contentOrNull ?: return null
    val intId = rawId.toIntOrNull()
    val epInt = episode?.toInt()?.takeIf { it > 0 }
    return AnimeCardUi(
        id = intId ?: 0,
        title = title,
        romajiTitle = romajiTitle,
        englishTitle = englishTitle,
        nativeTitle = nativeTitle,
        poster = thumbnail,
        score = score,
        updatedAt = updatedAt,
        episodeText = epInt?.let { "Ep $it" },
        animeIdOverride = if (intId == null) rawId else null
    )
}

private fun formatStartDate(year: Int?, month: Int?, day: Int?): String? {
    if (year == null) return null
    if (month == null) return year.toString()
    val months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    val m = months.getOrNull(month - 1) ?: return year.toString()
    return if (day == null) "$m $year" else "$m $day, $year"
}

private fun currentYearValue(): Int = Calendar.getInstance().get(Calendar.YEAR)

private fun currentSeasonName(): String = when (Calendar.getInstance().get(Calendar.MONTH)) {
    in 0..2 -> "WINTER"
    in 3..5 -> "SPRING"
    in 6..8 -> "SUMMER"
    else -> "FALL"
}

private fun nextSeasonPair(): Pair<String, Int> {
    val order = listOf("WINTER", "SPRING", "SUMMER", "FALL")
    val cur = currentSeasonName()
    val idx = order.indexOf(cur)
    val next = order[(idx + 1) % 4]
    val year = if (next == "WINTER" && idx == 3) currentYearValue() + 1 else currentYearValue()
    return next to year
}

private fun currentDayName(): String = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> "monday"
    Calendar.TUESDAY -> "tuesday"
    Calendar.WEDNESDAY -> "wednesday"
    Calendar.THURSDAY -> "thursday"
    Calendar.FRIDAY -> "friday"
    Calendar.SATURDAY -> "saturday"
    else -> "sunday"
}
