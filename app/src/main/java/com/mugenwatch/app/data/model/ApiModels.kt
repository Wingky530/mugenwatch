package com.mugenwatch.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchResponse(val data: SearchData? = null)

@Serializable
data class SearchData(val shows: Shows? = null)

@Serializable
data class Shows(val edges: List<SearchEdge> = emptyList())

@Serializable
data class SearchEdge(
    @SerialName("_id") val id: String,
    val name: String? = null,
    val thumbnail: String? = null,
    @SerialName("aniListId") val aniListId: Int? = null
)

@Serializable
data class EpisodesResponse(val data: EpisodesData? = null)

@Serializable
data class EpisodesData(val show: ShowDto? = null)

@Serializable
data class ShowDto(
    @SerialName("_id") val id: String? = null,
    val name: String? = null,
    val englishName: String? = null,
    val thumbnail: String? = null,
    val availableEpisodesDetail: AvailableEpisodesDetail? = null
)

@Serializable
data class AvailableEpisodesDetail(
    val sub: List<String> = emptyList(),
    val dub: List<String> = emptyList()
)

@Serializable
data class ServersResponse(
    val episode: String? = null,
    val title: String? = null,
    val synopsis: String? = null,
    val episodeSynopsis: String? = null,
    val thumbnail: String? = null,
    val mode: String? = null,
    val servers: List<ServerDto> = emptyList()
)

@Serializable
data class ServerDto(
    val id: String,
    val name: String,
    val kind: String,
    val quality: String? = null,
    val priority: Int = 0,
    val deviceUrl: String? = null,
    val proxyUrl: String? = null,
    val embedUrl: String? = null,
    val needsBrowser: Boolean = false,
    val headers: Map<String, String> = emptyMap(),
    val probe: ProbeDto? = null
)

@Serializable
data class ProbeDto(
    val ok: Boolean? = null,
    val status: Int? = null,
    val latencyMs: Long? = null
)

@Serializable
data class ResolveMappingRequest(
    val anilistId: Int,
    val titleRomaji: String? = null,
    val titleEnglish: String? = null,
    val year: Int? = null
)

@Serializable
data class ResolveMappingResponse(
    val allanimeId: String? = null
)

@Serializable
data class UserDto(
    val username: String,
    val isAdmin: Boolean = false,
    @SerialName("mal_username") val malUsername: String? = null
)

@Serializable
data class WatchHistoryEntryDto(
    val animeId: String,
    val anilistId: Int? = null,
    val animeName: String,
    val thumbnail: String = "",
    val episode: String,
    val timestamp: Long = 0L,
    val progressSeconds: Int? = null,
    val currentTime: Double? = null,
    val duration: Double? = null,
    val genres: List<String>? = null
)

@Serializable
data class ScheduleItem(
    val id: Int? = null,
    val title: ScheduleTitle? = null,
    val coverImage: ScheduleCover? = null,
    val episode: Int? = null,
    val airingAt: Long? = null
)

@Serializable
data class ScheduleTitle(
    val romaji: String? = null,
    val english: String? = null,
    val native: String? = null
)

@Serializable
data class ScheduleCover(
    val large: String? = null,
    val extraLarge: String? = null,
    val medium: String? = null
)
