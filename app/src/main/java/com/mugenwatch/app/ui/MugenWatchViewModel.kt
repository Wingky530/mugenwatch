package com.mugenwatch.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mugenwatch.app.data.ApiResult
import com.mugenwatch.app.data.LibraryEntry
import com.mugenwatch.app.data.LocalStore
import com.mugenwatch.app.data.MugenApi
import com.mugenwatch.app.data.model.ResolveMappingRequest
import com.mugenwatch.app.data.model.ScheduleItem
import com.mugenwatch.app.data.model.ServerDto
import com.mugenwatch.app.data.model.ShowDto
import com.mugenwatch.app.data.model.UserDto
import com.mugenwatch.app.data.model.WatchHistoryEntryDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

data class AnimeCardUi(
    val id: Int,
    val title: String,
    val poster: String? = null,
    val banner: String? = null,
    val score: Double? = null,
    val episodes: Int? = null,
    val format: String? = null,
    val status: String? = null,
    val genres: List<String> = emptyList(),
    val year: Int? = null
)

data class HomeUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val hero: List<AnimeCardUi> = emptyList(),
    val trending: List<AnimeCardUi> = emptyList(),
    val seasonal: List<AnimeCardUi> = emptyList(),
    val topRated: List<AnimeCardUi> = emptyList(),
    val recentlyUpdated: List<AnimeCardUi> = emptyList()
)

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val results: List<AnimeCardUi> = emptyList()
)

data class DetailUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val media: AnimeCardUi? = null,
    val synopsis: String = "",
    val banner: String? = null,
    val studios: List<String> = emptyList(),
    val nextAiringEpisode: Int? = null,
    val nextAiringAt: Long? = null,
    val allanimeId: String? = null,
    val episodes: List<String> = emptyList(),
    val mappingLoading: Boolean = false
)

data class PlayerUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val title: String = "",
    val episode: String = "",
    val servers: List<ServerDto> = emptyList(),
    val selectedServer: ServerDto? = null,
    val videoUrl: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val embedUrl: String? = null
)

data class ScheduleUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val day: String = currentDayName(),
    val items: List<ScheduleItem> = emptyList()
)

class MugenWatchViewModel(application: Application) : AndroidViewModel(application) {
    private val api = MugenApi(application)
    private val store = LocalStore(application)

    private val _home = MutableStateFlow(HomeUiState())
    val home: StateFlow<HomeUiState> = _home.asStateFlow()

    private val _search = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    private val _detail = MutableStateFlow(DetailUiState())
    val detail: StateFlow<DetailUiState> = _detail.asStateFlow()

    private val _player = MutableStateFlow(PlayerUiState())
    val player: StateFlow<PlayerUiState> = _player.asStateFlow()

    private val _schedule = MutableStateFlow(ScheduleUiState())
    val schedule: StateFlow<ScheduleUiState> = _schedule.asStateFlow()

    private val _history = MutableStateFlow<List<WatchHistoryEntryDto>>(emptyList())
    val history: StateFlow<List<WatchHistoryEntryDto>> = _history.asStateFlow()

    private val _library = MutableStateFlow<List<LibraryEntry>>(emptyList())
    val library: StateFlow<List<LibraryEntry>> = _library.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<String>>(emptyList())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _user = MutableStateFlow<UserDto?>(null)
    val user: StateFlow<UserDto?> = _user.asStateFlow()

    init {
        viewModelScope.launch { store.guestHistory.collectLatest { if (_user.value == null) _history.value = it } }
        viewModelScope.launch { store.library.collectLatest { _library.value = it } }
        viewModelScope.launch { store.searchHistory.collectLatest { _searchHistory.value = it } }
        refreshHome()
        refreshUser()
        refreshSchedule(_schedule.value.day)
    }

    fun refreshHome() {
        viewModelScope.launch {
            _home.value = _home.value.copy(loading = true, error = null)
            try {
                val trending = fetchMediaList(trendingQuery(), trendingVars())
                val seasonal = fetchMediaList(seasonalQuery(), seasonalVars())
                val topRated = fetchMediaList(topRatedQuery(), topRatedVars())
                val recentlyUpdated = fetchMediaList(recentlyUpdatedQuery(), recentlyUpdatedVars())
                _home.value = HomeUiState(
                    loading = false,
                    hero = trending.take(8),
                    trending = trending,
                    seasonal = seasonal,
                    topRated = topRated,
                    recentlyUpdated = recentlyUpdated
                )
            } catch (e: Exception) {
                _home.value = _home.value.copy(loading = false, error = e.message ?: "Failed to load home")
            }
        }
    }

    fun refreshUser() {
        viewModelScope.launch {
            when (val result = api.currentUser()) {
                is ApiResult.Success -> {
                    _user.value = result.data
                    if (result.data != null) loadServerHistory() else _history.value = emptyList()
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    private fun loadServerHistory() {
        viewModelScope.launch {
            when (val result = api.getHistory()) {
                is ApiResult.Success -> _history.value = result.data.sortedByDescending { it.timestamp }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun updateQuery(query: String) { _search.value = _search.value.copy(query = query) }

    fun search() {
        val query = _search.value.query.trim()
        if (query.isBlank()) {
            _search.value = _search.value.copy(results = emptyList(), loading = false, error = null)
            return
        }
        viewModelScope.launch {
            store.addSearchHistory(query)
            _search.value = _search.value.copy(loading = true, error = null)
            try {
                val results = fetchMediaList(searchQuery(), searchVars(query))
                _search.value = _search.value.copy(loading = false, results = results, error = if (results.isEmpty()) "No results found" else null)
            } catch (e: Exception) {
                _search.value = _search.value.copy(loading = false, error = e.message ?: "Search failed")
            }
        }
    }

    fun removeSearchHistory(query: String) { viewModelScope.launch { store.removeSearchHistory(query) } }

    fun loadDetail(anilistId: Int) {
        viewModelScope.launch {
            _detail.value = DetailUiState(loading = true)
            try {
                val data = fetchDetail(anilistId)
                _detail.value = data
                resolveEpisodes(anilistId, data.media?.title ?: "", data.media?.year)
            } catch (e: Exception) {
                _detail.value = DetailUiState(loading = false, error = e.message ?: "Failed to load detail")
            }
        }
    }

    private fun resolveEpisodes(anilistId: Int, title: String, year: Int?) {
        viewModelScope.launch {
            _detail.value = _detail.value.copy(mappingLoading = true)
            val mapping = api.resolveMapping(ResolveMappingRequest(anilistId = anilistId, titleRomaji = title, titleEnglish = title, year = year))
            val allanimeId = (mapping as? ApiResult.Success)?.data?.allanimeId
            if (allanimeId == null) {
                _detail.value = _detail.value.copy(mappingLoading = false, allanimeId = null, episodes = emptyList())
                return@launch
            }
            when (val eps = api.getEpisodes(allanimeId)) {
                is ApiResult.Success -> {
                    val list = eps.data.data?.show?.availableEpisodesDetail?.sub?.distinct()?.sortedBy { it.toFloatOrNull() ?: 9999f } ?: emptyList()
                    _detail.value = _detail.value.copy(mappingLoading = false, allanimeId = allanimeId, episodes = list)
                }
                is ApiResult.Error -> _detail.value = _detail.value.copy(mappingLoading = false, allanimeId = allanimeId, episodes = emptyList())
            }
        }
    }

    fun loadPlayer(animeName: String, poster: String?, anilistId: Int?, allanimeId: String?, episode: String) {
        viewModelScope.launch {
            _player.value = PlayerUiState(loading = true, title = animeName, episode = episode)
            val id = allanimeId
            if (id.isNullOrBlank()) {
                _player.value = PlayerUiState(loading = false, error = "No playable source mapping found", title = animeName, episode = episode)
                return@launch
            }
            val mode = "sub"
            when (val result = api.servers(id = id, episode = episode, mode = mode, anilistId = anilistId?.toString(), nocache = true, probe = true)) {
                is ApiResult.Success -> {
                    val servers = result.data.servers
                    val selected = pickServer(servers)
                    val videoUrl = selected?.deviceUrl ?: selected?.proxyUrl
                    _player.value = PlayerUiState(
                        loading = false,
                        title = animeName,
                        episode = episode,
                        servers = servers,
                        selectedServer = selected,
                        videoUrl = videoUrl,
                        headers = selected?.headers ?: emptyMap(),
                        embedUrl = if (videoUrl == null) selected?.embedUrl else null,
                        error = if (selected == null) "No server available" else null
                    )
                    saveProgress(animeName, poster, anilistId, id, episode, 0.0, 0.0)
                }
                is ApiResult.Error -> _player.value = PlayerUiState(loading = false, error = result.message, title = animeName, episode = episode)
            }
        }
    }

    fun selectServer(server: ServerDto) {
        val videoUrl = server.deviceUrl ?: server.proxyUrl
        _player.value = _player.value.copy(
            selectedServer = server,
            videoUrl = videoUrl,
            headers = server.headers,
            embedUrl = if (videoUrl == null) server.embedUrl else null,
            error = null
        )
    }

    fun saveProgress(animeName: String, poster: String?, anilistId: Int?, animeId: String, episode: String, currentTime: Double, duration: Double) {
        viewModelScope.launch {
            val entry = WatchHistoryEntryDto(
                animeId = animeId,
                anilistId = anilistId,
                animeName = animeName,
                thumbnail = poster ?: "",
                episode = episode,
                timestamp = System.currentTimeMillis(),
                currentTime = currentTime,
                duration = duration,
                progressSeconds = currentTime.toInt()
            )
            if (_user.value != null) {
                api.saveHistory(listOf(entry))
                loadServerHistory()
            } else {
                store.saveGuestHistory(entry)
            }
        }
    }

    fun deleteHistory(animeId: String? = null) {
        viewModelScope.launch {
            if (_user.value != null) {
                api.deleteHistory(animeId)
                loadServerHistory()
            } else {
                if (animeId == null) store.clearGuestHistory() else store.removeGuestHistory(animeId)
            }
        }
    }

    fun toggleLibrary(entry: LibraryEntry) { viewModelScope.launch { store.toggleLibrary(entry) } }

    fun loadSchedule(day: String) {
        viewModelScope.launch {
            _schedule.value = _schedule.value.copy(loading = true, error = null, day = day)
            when (val result = api.getSchedule(day)) {
                is ApiResult.Success -> _schedule.value = ScheduleUiState(loading = false, day = day, items = result.data.sortedBy { it.airingAt ?: Long.MAX_VALUE })
                is ApiResult.Error -> _schedule.value = _schedule.value.copy(loading = false, error = result.message)
            }
        }
    }

    private fun pickServer(servers: List<ServerDto>): ServerDto? {
        return servers.firstOrNull { it.kind == "direct" && !it.deviceUrl.isNullOrBlank() }
            ?: servers.firstOrNull { it.kind == "direct" && !it.proxyUrl.isNullOrBlank() }
            ?: servers.firstOrNull { !it.proxyUrl.isNullOrBlank() }
            ?: servers.firstOrNull { !it.embedUrl.isNullOrBlank() }
            ?: servers.firstOrNull()
    }

    private suspend fun fetchMediaList(query: String, variables: JsonObject): List<AnimeCardUi> {
        return when (val result = api.aniProxy(query, variables)) {
            is ApiResult.Success -> parseMediaList(result.data)
            is ApiResult.Error -> throw Exception(result.message)
        }
    }

    private fun parseMediaList(root: JsonObject): List<AnimeCardUi> {
        val data = root["data"]?.jsonObject ?: return emptyList()
        val page = data["Page"]?.jsonObject ?: return emptyList()
        val media = page["media"]?.jsonArray ?: return emptyList()
        return media.mapNotNull { el ->
            val obj = el.jsonObject
            val id = obj["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
            val titleObj = obj["title"]?.jsonObject
            val title = titleObj?.get("english")?.jsonPrimitive?.contentOrNull
                ?: titleObj?.get("romaji")?.jsonPrimitive?.contentOrNull
                ?: titleObj?.get("native")?.jsonPrimitive?.contentOrNull
                ?: "Untitled"
            val cover = obj["coverImage"]?.jsonObject
            val poster = cover?.get("extraLarge")?.jsonPrimitive?.contentOrNull ?: cover?.get("large")?.jsonPrimitive?.contentOrNull
            val banner = obj["bannerImage"]?.jsonPrimitive?.contentOrNull
            val score = obj["averageScore"]?.jsonPrimitive?.intOrNull?.let { it / 10.0 }
            val episodes = obj["episodes"]?.jsonPrimitive?.intOrNull
            val format = obj["format"]?.jsonPrimitive?.contentOrNull
            val status = obj["status"]?.jsonPrimitive?.contentOrNull
            val year = obj["seasonYear"]?.jsonPrimitive?.intOrNull
            val genres = obj["genres"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
            AnimeCardUi(id, title, poster, banner, score, episodes, format, status, genres, year)
        }
    }

    private suspend fun fetchDetail(anilistId: Int): DetailUiState {
        val query = """
            query(${"$"}id: Int) {
              Media(id: ${"$"}id, type: ANIME) {
                id
                title { romaji english native }
                coverImage { extraLarge large }
                bannerImage
                description(asHtml: false)
                episodes
                format
                status
                seasonYear
                averageScore
                genres
                studios(isMain: true) { nodes { name } }
                nextAiringEpisode { episode airingAt }
              }
            }
        """.trimIndent()
        val vars = buildJsonObject { put("id", anilistId) }
        return when (val result = api.aniProxy(query, vars)) {
            is ApiResult.Success -> {
                val media = result.data["data"]?.jsonObject?.get("Media")?.jsonObject
                    ?: return DetailUiState(loading = false, error = "Anime not found")
                val titleObj = media["title"]?.jsonObject
                val title = titleObj?.get("english")?.jsonPrimitive?.contentOrNull
                    ?: titleObj?.get("romaji")?.jsonPrimitive?.contentOrNull
                    ?: "Untitled"
                val cover = media["coverImage"]?.jsonObject
                val poster = cover?.get("extraLarge")?.jsonPrimitive?.contentOrNull ?: cover?.get("large")?.jsonPrimitive?.contentOrNull
                val banner = media["bannerImage"]?.jsonPrimitive?.contentOrNull
                val description = media["description"]?.jsonPrimitive?.contentOrNull?.replace(Regex("<[^>]*>"), "") ?: ""
                val genres = media["genres"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
                val studios = media["studios"]?.jsonObject?.get("nodes")?.jsonArray?.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull } ?: emptyList()
                val next = media["nextAiringEpisode"]?.jsonObject
                val nextEp = next?.get("episode")?.jsonPrimitive?.intOrNull
                val nextAt = next?.get("airingAt")?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                val card = AnimeCardUi(
                    id = anilistId,
                    title = title,
                    poster = poster,
                    banner = banner,
                    score = media["averageScore"]?.jsonPrimitive?.intOrNull?.let { it / 10.0 },
                    episodes = media["episodes"]?.jsonPrimitive?.intOrNull,
                    format = media["format"]?.jsonPrimitive?.contentOrNull,
                    status = media["status"]?.jsonPrimitive?.contentOrNull,
                    genres = genres,
                    year = media["seasonYear"]?.jsonPrimitive?.intOrNull
                )
                DetailUiState(loading = false, media = card, synopsis = description, banner = banner, studios = studios, nextAiringEpisode = nextEp, nextAiringAt = nextAt)
            }
            is ApiResult.Error -> DetailUiState(loading = false, error = result.message)
        }
    }

    private fun trendingQuery() = """
        query {
          Page(page: 1, perPage: 20) {
            media(sort: TRENDING_DESC, type: ANIME, isAdult: false) {
              id title { romaji english } coverImage { extraLarge large } bannerImage
              averageScore episodes format status seasonYear genres
            }
          }
        }
    """.trimIndent()

    private fun seasonalQuery() = """
        query {
          Page(page: 1, perPage: 20) {
            media(season: ${currentSeason()}, seasonYear: ${currentYear()}, sort: POPULARITY_DESC, type: ANIME, isAdult: false) {
              id title { romaji english } coverImage { extraLarge large } bannerImage
              averageScore episodes format status seasonYear genres
            }
          }
        }
    """.trimIndent()

    private fun topRatedQuery() = """
        query {
          Page(page: 1, perPage: 20) {
            media(sort: SCORE_DESC, type: ANIME, isAdult: false) {
              id title { romaji english } coverImage { extraLarge large } bannerImage
              averageScore episodes format status seasonYear genres
            }
          }
        }
    """.trimIndent()

    private fun recentlyUpdatedQuery() = """
        query {
          Page(page: 1, perPage: 20) {
            media(sort: POPULARITY_DESC, status: RELEASING, type: ANIME, isAdult: false) {
              id title { romaji english } coverImage { extraLarge large } bannerImage
              averageScore episodes format status seasonYear genres
            }
          }
        }
    """.trimIndent()

    private fun searchQuery() = """
        query(${"$"}search: String) {
          Page(page: 1, perPage: 24) {
            media(search: ${"$"}search, type: ANIME, isAdult: false, sort: POPULARITY_DESC) {
              id title { romaji english } coverImage { extraLarge large } bannerImage
              averageScore episodes format status seasonYear genres
            }
          }
        }
    """.trimIndent()

    private fun trendingVars() = buildJsonObject { }
    private fun seasonalVars() = buildJsonObject { }
    private fun topRatedVars() = buildJsonObject { }
    private fun recentlyUpdatedVars() = buildJsonObject { }
    private fun searchVars(query: String) = buildJsonObject { put("search", query) }
}

private fun currentYear(): Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
private fun currentSeason(): String {
    return when (java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1) {
        in 1..3 -> "WINTER"
        in 4..6 -> "SPRING"
        in 7..9 -> "SUMMER"
        else -> "FALL"
    }
}

private fun currentDayName(): String {
    return when (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)) {
        java.util.Calendar.MONDAY -> "monday"
        java.util.Calendar.TUESDAY -> "tuesday"
        java.util.Calendar.WEDNESDAY -> "wednesday"
        java.util.Calendar.THURSDAY -> "thursday"
        java.util.Calendar.FRIDAY -> "friday"
        java.util.Calendar.SATURDAY -> "saturday"
        else -> "sunday"
    }
}
