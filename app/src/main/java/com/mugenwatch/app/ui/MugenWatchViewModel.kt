package com.mugenwatch.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mugenwatch.app.data.ApiResult
import com.mugenwatch.app.data.MugenApi
import com.mugenwatch.app.data.SourceStore
import com.mugenwatch.app.data.model.EnabledSource
import com.mugenwatch.app.data.model.MergedSearchResult
import com.mugenwatch.app.data.model.SourceDefinitionDto
import com.mugenwatch.app.data.model.SourceDetailDto
import com.mugenwatch.app.data.model.SourceEpisodeDto
import com.mugenwatch.app.data.model.SourceSearchItemDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val results: List<MergedSearchResult> = emptyList()
)

data class DetailUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val detail: SourceDetailDto? = null
)

data class PlayerUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val title: String = "",
    val videoUrl: String? = null,
    val embedUrl: String? = null,
    val headers: Map<String, String> = emptyMap()
)

class MugenWatchViewModel(application: Application) : AndroidViewModel(application) {
    private val api = MugenApi(application)
    private val sourceStore = SourceStore(application)

    private val _catalog = MutableStateFlow<List<SourceDefinitionDto>>(emptyList())
    val catalog: StateFlow<List<SourceDefinitionDto>> = _catalog.asStateFlow()

    private val _sources = MutableStateFlow<List<EnabledSource>>(emptyList())
    val sources: StateFlow<List<EnabledSource>> = _sources.asStateFlow()

    private val _search = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    private val _detail = MutableStateFlow(DetailUiState())
    val detail: StateFlow<DetailUiState> = _detail.asStateFlow()

    private val _player = MutableStateFlow(PlayerUiState())
    val player: StateFlow<PlayerUiState> = _player.asStateFlow()

    init {
        viewModelScope.launch {
            sourceStore.sources.collectLatest { _sources.value = it }
        }
        refreshCatalog()
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            when (val result = api.sourceCatalog()) {
                is ApiResult.Success -> {
                    _catalog.value = result.data
                    sourceStore.syncDefaults(result.data)
                }
                is ApiResult.Error -> {
                    if (_catalog.value.isEmpty()) {
                        _catalog.value = defaultCatalog()
                        sourceStore.syncDefaults(defaultCatalog())
                    }
                }
            }
        }
    }

    private fun defaultCatalog(): List<SourceDefinitionDto> {
        return listOf(
            SourceDefinitionDto(
                id = "otakudesu",
                name = "Otakudesu",
                language = "id",
                defaultBaseUrl = "https://otakudesu.blog",
                domains = listOf("otakudesu.blog"),
                capabilities = listOf("search", "detail", "episodes", "servers", "sub-id")
            ),
            SourceDefinitionDto(
                id = "animepahe",
                name = "AnimePahe",
                language = "en",
                defaultBaseUrl = "https://animepahe.pw",
                domains = listOf("animepahe.pw", "animepahe.org", "animepahe.com"),
                capabilities = listOf("search", "detail", "episodes", "servers", "sub")
            )
        )
    }

    fun setEnabled(sourceId: String, enabled: Boolean) {
        viewModelScope.launch { sourceStore.setEnabled(sourceId, enabled) }
    }

    fun updateBaseUrl(sourceId: String, baseUrl: String) {
        viewModelScope.launch { sourceStore.updateBaseUrl(sourceId, baseUrl) }
    }

    fun moveUp(sourceId: String) {
        viewModelScope.launch { sourceStore.moveUp(sourceId) }
    }

    fun moveDown(sourceId: String) {
        viewModelScope.launch { sourceStore.moveDown(sourceId) }
    }

    fun updateQuery(query: String) {
        _search.value = _search.value.copy(query = query)
    }

    fun search() {
        val query = _search.value.query.trim()
        val enabled = _sources.value.filter { it.enabled }.sortedBy { it.order }
        if (query.isBlank()) {
            _search.value = _search.value.copy(results = emptyList(), error = null, loading = false)
            return
        }
        if (enabled.isEmpty()) {
            _search.value = _search.value.copy(results = emptyList(), error = "No sources enabled", loading = false)
            return
        }

        viewModelScope.launch {
            _search.value = _search.value.copy(loading = true, error = null)
            val merged = mutableListOf<MergedSearchResult>()
            val seen = mutableSetOf<String>()
            for (source in enabled) {
                when (val result = api.searchSource(source.id, source.baseUrl, query)) {
                    is ApiResult.Success -> {
                        result.data.forEach { item ->
                            val key = normalizeTitle(item.title)
                            if (key.isBlank() || seen.add(key)) {
                                merged.add(
                                    MergedSearchResult(
                                        sourceId = source.id,
                                        sourceName = source.name,
                                        sourceLanguage = source.language,
                                        baseUrl = source.baseUrl,
                                        item = item
                                    )
                                )
                            }
                        }
                    }
                    is ApiResult.Error -> Unit
                }
            }
            _search.value = _search.value.copy(loading = false, results = merged, error = if (merged.isEmpty()) "No results found" else null)
        }
    }

    fun loadDetail(sourceId: String, baseUrl: String, id: String, title: String?, poster: String?) {
        viewModelScope.launch {
            _detail.value = DetailUiState(loading = true)
            when (val result = api.sourceDetail(sourceId, baseUrl, id, title, poster)) {
                is ApiResult.Success -> _detail.value = DetailUiState(detail = result.data)
                is ApiResult.Error -> _detail.value = DetailUiState(error = result.message)
            }
        }
    }

    fun clearDetail() {
        _detail.value = DetailUiState()
    }

    fun loadPlayer(sourceId: String, baseUrl: String, id: String, episode: String, title: String, poster: String?) {
        viewModelScope.launch {
            _player.value = PlayerUiState(loading = true, title = "$title - Episode $episode")
            val mode = if (sourceId == "otakudesu") "sub-id" else "sub"
            when (val result = api.servers(
                id = id,
                episode = episode,
                mode = mode,
                source = sourceId,
                baseUrl = baseUrl,
                title = title,
                nocache = true,
                probe = true
            )) {
                is ApiResult.Success -> {
                    val server = result.data.servers.firstOrNull { it.kind == "direct" && (it.deviceUrl != null || it.proxyUrl != null) }
                        ?: result.data.servers.firstOrNull { it.kind != "external" && (it.proxyUrl != null || it.deviceUrl != null) }
                        ?: result.data.servers.firstOrNull()
                    if (server == null) {
                        _player.value = PlayerUiState(error = "No playable server found", title = "$title - Episode $episode")
                    } else {
                        val videoUrl = server.deviceUrl ?: server.proxyUrl
                        _player.value = PlayerUiState(
                            title = "$title - Episode $episode",
                            videoUrl = videoUrl,
                            embedUrl = if (videoUrl == null) server.embedUrl else null,
                            headers = server.headers
                        )
                    }
                }
                is ApiResult.Error -> _player.value = PlayerUiState(error = result.message, title = "$title - Episode $episode")
            }
        }
    }

    fun clearPlayer() {
        _player.value = PlayerUiState()
    }

    private fun normalizeTitle(title: String): String {
        return title.lowercase()
            .replace(Regex("\\(.*?\\)"), " ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }
}
