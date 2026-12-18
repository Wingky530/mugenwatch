package com.mugenwatch.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SourceCatalogResponse(val sources: List<SourceDefinitionDto> = emptyList())

@Serializable
data class SourceDefinitionDto(
    val id: String,
    val name: String,
    val language: String,
    val defaultBaseUrl: String,
    val domains: List<String> = emptyList(),
    val capabilities: List<String> = emptyList()
)

@Serializable
data class SourceSearchResponse(
    val source: String? = null,
    val baseUrl: String? = null,
    val query: String? = null,
    val results: List<SourceSearchItemDto> = emptyList()
)

@Serializable
data class SourceSearchItemDto(
    val id: String,
    val title: String,
    val poster: String? = null,
    val url: String? = null,
    val episodes: Int? = null,
    val source: String? = null
)

@Serializable
data class SourceDetailResponse(
    val source: String? = null,
    val baseUrl: String? = null,
    val detail: SourceDetailDto? = null
)

@Serializable
data class SourceEpisodesResponse(
    val source: String? = null,
    val baseUrl: String? = null,
    val episodes: List<SourceEpisodeDto> = emptyList()
)

@Serializable
data class SourceDetailDto(
    val title: String = "",
    val synopsis: String = "",
    val poster: String? = null,
    val genres: List<String> = emptyList(),
    val episodes: List<SourceEpisodeDto> = emptyList()
)

@Serializable
data class SourceEpisodeDto(
    val number: String,
    val title: String = "",
    val url: String = "",
    val session: String? = null
)

@Serializable
data class EnabledSource(
    val id: String,
    val name: String,
    val language: String,
    val baseUrl: String,
    val enabled: Boolean = false,
    val order: Int = 0
)

data class MergedSearchResult(
    val sourceId: String,
    val sourceName: String,
    val sourceLanguage: String,
    val baseUrl: String,
    val item: SourceSearchItemDto
)
