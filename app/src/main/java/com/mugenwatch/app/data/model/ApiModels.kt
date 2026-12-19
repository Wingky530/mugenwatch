package com.mugenwatch.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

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
    @SerialName("aniListId") val aniListId: Int? = null,
    val availableEpisodes: AvailableEpisodesCount? = null
)

@Serializable
data class AvailableEpisodesCount(
    val sub: Int? = null,
    val dub: Int? = null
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
data class SubtitleTrackDto(
    val url: String,
    val lang: String? = null,
    val label: String? = null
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
    val probe: ProbeDto? = null,
    val subtitles: List<SubtitleTrackDto> = emptyList()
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
    @SerialName("user_id") val userId: String = "",
    val username: String = "",
    @SerialName("avatar_hash") val avatarHash: String? = null,
    val isAdmin: Boolean = false,
    @SerialName("mal_username") val malUsername: String? = null
) {
    fun avatarUrl(size: Int = 128): String? =
        if (!avatarHash.isNullOrBlank() && userId.isNotBlank()) {
            "https://cdn.discordapp.com/avatars/$userId/$avatarHash.png?size=$size"
        } else null
}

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
data class LibraryEntryDto(
    val animeId: String,
    val anilistId: Int? = null,
    val animeName: String,
    val thumbnail: String = "",
    val categoryIds: List<String> = emptyList(),
    val dateAdded: Long = System.currentTimeMillis(),
    val score: Double? = null,
    val popularity: Int? = null,
    val episodeCount: Int? = null,
    val englishName: String? = null,
    val romajiName: String? = null,
    val nativeName: String? = null,
    val lastUpdated: Long? = null
)

@Serializable
data class LibraryCategoryDto(
    val id: String,
    val name: String,
    val order: Int = 0
)

@Serializable
data class LibraryResponseDto(
    val entries: List<LibraryEntryDto> = emptyList(),
    val categories: List<LibraryCategoryDto> = emptyList()
)

@Serializable
data class LibrarySyncRequest(
    val action: String = "sync",
    val entries: List<LibraryEntryDto>? = null,
    val categories: List<LibraryCategoryDto>? = null
)

@Serializable
data class LibrarySettingsDto(
    val sortBy: String = "last_added",
    val sortOrder: String = "desc",
    val displayMode: String = "grid",
    val showCategoryTabs: Boolean = true,
    val showItemCount: Boolean = true,
    val showRating: Boolean = true,
    val showEpisode: Boolean = true,
    val showPopularity: Boolean = false
)

// Exact match to /api/schedule?day=... (ScheduleEntry in cerydra/src/lib/schedule/types.ts)
@Serializable
data class ScheduleEntryDto(
    @SerialName("anime_id") val animeId: String = "",
    val title: String = "",
    @SerialName("romaji_title") val romajiTitle: String? = null,
    val episode: Int? = null,
    @SerialName("airing_timestamp") val airingTimestamp: Long? = null,
    @SerialName("media_status") val mediaStatus: String? = null,
    @SerialName("air_time_jst") val airTimeJst: String? = null,
    @SerialName("air_time_wib") val airTimeWib: String? = null,
    val status: String = "waiting", // aired | waiting | delayed
    val score: Double? = null,
    val watchers: Int? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("banner_url") val bannerUrl: String? = null,
    val source: String = "anilist",
    @SerialName("available_on_cerydra") val availableOnCerydra: Boolean? = null
)

// Exact match to /api/anime/recent-updates
@Serializable
data class RecentUpdateDto(
    val id: JsonElement? = null,
    val title: String = "",
    val romajiTitle: String? = null,
    val englishTitle: String? = null,
    val nativeTitle: String? = null,
    val thumbnail: String? = null,
    val episode: Double? = null,
    val updatedAt: Long? = null,
    val score: Double? = null
)

// Exact match to /api/comments
@Serializable
data class CommentUserDto(
    val username: String = "",
    val avatar: String? = null
)

@Serializable
data class CommentDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("anime_id") val animeId: String = "",
    val episode: String? = null,
    val content: String = "",
    @SerialName("created_at") val createdAt: Long = 0L,
    val user: CommentUserDto = CommentUserDto()
)

@Serializable
data class PreferencesDto(
    val incognito: Boolean = false
)

@Serializable
data class MalTrackingDto(
    val tracked: Boolean = false,
    val status: String? = null,
    @SerialName("num_watched_episodes") val numWatchedEpisodes: Int = 0,
    val score: Int = 0
)

@Serializable
data class JikanFullResponse(val data: JikanAnimeFullDto? = null)

@Serializable
data class JikanAnimeFullDto(
    @SerialName("mal_id") val malId: Int? = null,
    val title: String? = null,
    @SerialName("title_english") val titleEnglish: String? = null,
    @SerialName("title_japanese") val titleJapanese: String? = null,
    val synopsis: String? = null,
    val score: Double? = null,
    val rank: Int? = null,
    val popularity: Int? = null,
    val members: Int? = null,
    val episodes: Int? = null,
    val status: String? = null,
    val type: String? = null,
    val source: String? = null,
    val duration: String? = null,
    val year: Int? = null,
    val season: String? = null,
    val aired: JikanAiredDto? = null,
    val trailer: JikanTrailerDto? = null,
    val studios: List<JikanNamedItem> = emptyList(),
    val genres: List<JikanNamedItem> = emptyList(),
    val themes: List<JikanNamedItem> = emptyList(),
    val theme: JikanThemeSongsDto? = null
)

@Serializable
data class JikanAiredDto(val string: String? = null)

@Serializable
data class JikanTrailerDto(val url: String? = null)

@Serializable
data class JikanNamedItem(val name: String = "")

@Serializable
data class JikanThemeSongsDto(
    val openings: List<String> = emptyList(),
    val endings: List<String> = emptyList()
)

@Serializable
data class JikanRecsResponse(val data: List<JikanRecItem> = emptyList())

@Serializable
data class JikanRecItem(val entry: JikanRecEntry? = null)

@Serializable
data class JikanRecEntry(@SerialName("mal_id") val malId: Int? = null)
