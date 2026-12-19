package com.mugenwatch.app.data

import android.content.Context
import com.mugenwatch.app.data.model.CommentDto
import com.mugenwatch.app.data.model.EpisodesResponse
import com.mugenwatch.app.data.model.JikanFullResponse
import com.mugenwatch.app.data.model.JikanRecsResponse
import com.mugenwatch.app.data.model.LibraryCategoryDto
import com.mugenwatch.app.data.model.LibraryEntryDto
import com.mugenwatch.app.data.model.LibraryResponseDto
import com.mugenwatch.app.data.model.LibrarySyncRequest
import com.mugenwatch.app.data.model.MalTrackingDto
import com.mugenwatch.app.data.model.PreferencesDto
import com.mugenwatch.app.data.model.RecentUpdateDto
import com.mugenwatch.app.data.model.ResolveMappingRequest
import com.mugenwatch.app.data.model.ResolveMappingResponse
import com.mugenwatch.app.data.model.ScheduleEntryDto
import com.mugenwatch.app.data.model.SearchResponse
import com.mugenwatch.app.data.model.ServersResponse
import com.mugenwatch.app.data.model.UserDto
import com.mugenwatch.app.data.model.WatchHistoryEntryDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed interface ApiResult<out T> {
    data class Success<out T>(val data: T) : ApiResult<T>
    data class Error(val message: String) : ApiResult<Nothing>
}

class MugenApi(context: Context) {
    val cookieJar = PersistentCookieJar(context)

    @OptIn(ExperimentalSerializationApi::class)
    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", ApiConfig.USER_AGENT)
                .build()
            chain.proceed(request)
        }
        .build()

    private val jsonMedia = "application/json".toMediaType()

    suspend fun searchAnime(query: String, page: Int = 1): ApiResult<SearchResponse> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/anime/search?q=${encode(query)}&page=$page")
    }

    suspend fun getEpisodes(showId: String): ApiResult<EpisodesResponse> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/anime/episodes?id=${encode(showId)}")
    }

    suspend fun aniProxy(query: String, variables: JsonObject): ApiResult<JsonObject> = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("query", query)
            put("variables", variables)
        }
        val body = payload.toString().toRequestBody(jsonMedia)
        postJson("${ApiConfig.BASE_URL}/api/anime/ani-proxy", body)
    }

    suspend fun resolveMapping(request: ResolveMappingRequest): ApiResult<ResolveMappingResponse> = withContext(Dispatchers.IO) {
        val body = json.encodeToString(ResolveMappingRequest.serializer(), request).toRequestBody(jsonMedia)
        postJson("${ApiConfig.BASE_URL}/api/mapping/resolve", body)
    }

    suspend fun getSchedule(day: String): ApiResult<List<ScheduleEntryDto>> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/schedule?day=${encode(day)}")
    }

    suspend fun getRecentUpdates(): ApiResult<List<RecentUpdateDto>> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/anime/recent-updates")
    }

    suspend fun servers(
        id: String,
        episode: String,
        mode: String = "sub",
        anilistId: String? = null,
        nocache: Boolean = false,
        probe: Boolean = false
    ): ApiResult<ServersResponse> = withContext(Dispatchers.IO) {
        val params = mutableListOf(
            "id=${encode(id)}",
            "episode=${encode(episode)}",
            "mode=${encode(mode)}"
        )
        anilistId?.let { params.add("anilistId=${encode(it)}") }
        if (nocache) params.add("nocache=1")
        if (probe) params.add("probe=1")
        getJson("${ApiConfig.BASE_URL}/api/anime/servers?${params.joinToString("&")}")
    }

    suspend fun currentUser(): ApiResult<UserDto?> = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("${ApiConfig.BASE_URL}/api/auth/me").get().build()
        try {
            client.newCall(request).execute().use { response ->
                if (response.code == 401) return@use ApiResult.Success(null)
                if (!response.isSuccessful) return@use ApiResult.Error("Server returned ${response.code}")
                val body = response.body?.string() ?: return@use ApiResult.Error("Empty response")
                val user = runCatching { json.decodeFromString<UserDto>(body) }.getOrNull()
                if (user == null || user.userId.isBlank()) ApiResult.Success(null) else ApiResult.Success(user)
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun logout(): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val result = postUnit("${ApiConfig.BASE_URL}/api/auth/logout", "{}".toRequestBody(jsonMedia))
        cookieJar.clear()
        result
    }

    suspend fun getHistory(): ApiResult<List<WatchHistoryEntryDto>> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/history")
    }

    suspend fun saveHistory(entries: List<WatchHistoryEntryDto>): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val body = json.encodeToString(entries).toRequestBody(jsonMedia)
        postUnit("${ApiConfig.BASE_URL}/api/history", body)
    }

    suspend fun deleteHistory(animeId: String? = null, ids: List<String>? = null): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            if (animeId != null) put("animeId", animeId)
            if (!ids.isNullOrEmpty()) {
                put("ids", buildJsonArray { ids.forEach { add(it) } })
            }
        }.toString()
        postUnit("${ApiConfig.BASE_URL}/api/history?_method=delete", payload.toRequestBody(jsonMedia))
    }

    suspend fun getLibrary(): ApiResult<LibraryResponseDto> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/library")
    }

    suspend fun syncLibrary(
        entries: List<LibraryEntryDto>? = null,
        categories: List<LibraryCategoryDto>? = null,
        action: String = "sync"
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val body = json.encodeToString(LibrarySyncRequest(action = action, entries = entries, categories = categories))
            .toRequestBody(jsonMedia)
        postUnit("${ApiConfig.BASE_URL}/api/library", body)
    }

    suspend fun deleteLibrary(
        animeId: String? = null,
        animeIds: List<String>? = null,
        categoryId: String? = null
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            if (animeId != null) put("animeId", animeId)
            if (categoryId != null) put("categoryId", categoryId)
            if (!animeIds.isNullOrEmpty()) {
                put("animeIds", buildJsonArray { animeIds.forEach { add(it) } })
            }
        }.toString()
        val request = Request.Builder()
            .url("${ApiConfig.BASE_URL}/api/library")
            .delete(payload.toRequestBody(jsonMedia))
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) ApiResult.Error("Server returned ${response.code}")
                else ApiResult.Success(Unit)
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getComments(animeId: String, episode: String? = null): ApiResult<List<CommentDto>> = withContext(Dispatchers.IO) {
        val epParam = if (!episode.isNullOrBlank()) "&episode=${encode(episode)}" else ""
        getJson("${ApiConfig.BASE_URL}/api/comments?animeId=${encode(animeId)}$epParam")
    }

    suspend fun postComment(animeId: String, episode: String?, content: String): ApiResult<CommentDto> = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("animeId", animeId)
            if (!episode.isNullOrBlank()) put("episode", episode)
            put("content", content)
        }.toString()
        postJson("${ApiConfig.BASE_URL}/api/comments", payload.toRequestBody(jsonMedia))
    }

    suspend fun deleteComment(commentId: String): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val payload = buildJsonObject { put("id", commentId) }.toString()
        postUnit("${ApiConfig.BASE_URL}/api/comments?_method=delete", payload.toRequestBody(jsonMedia))
    }

    suspend fun getPreferences(): ApiResult<PreferencesDto> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/user/preferences")
    }

    suspend fun updateIncognito(incognito: Boolean): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val payload = buildJsonObject { put("incognito", incognito) }.toString()
        val request = Request.Builder()
            .url("${ApiConfig.BASE_URL}/api/user/preferences")
            .patch(payload.toRequestBody(jsonMedia))
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) ApiResult.Error("Server returned ${response.code}")
                else ApiResult.Success(Unit)
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getMalAnimeStatus(malId: Int): ApiResult<MalTrackingDto> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/mal/anime-status?malId=$malId")
    }

    suspend fun updateMalEntry(
        malId: Int,
        status: String,
        episode: Int? = null,
        score: Int? = null,
        totalEpisodes: Int? = null
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("malId", malId)
            put("status", status)
            if (episode != null) put("episode", episode)
            if (score != null && score > 0) put("score", score)
            if (totalEpisodes != null) put("totalEpisodes", totalEpisodes)
        }.toString()
        postUnit("${ApiConfig.BASE_URL}/api/mal/update-entry", payload.toRequestBody(jsonMedia))
    }

    suspend fun syncMalProgress(malId: Int, episode: Int): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("malId", malId)
            put("episode", episode)
        }.toString()
        postUnit("${ApiConfig.BASE_URL}/api/mal/sync-progress", payload.toRequestBody(jsonMedia))
    }

    suspend fun disconnectMal(): ApiResult<Unit> = withContext(Dispatchers.IO) {
        postUnit("${ApiConfig.BASE_URL}/api/auth/mal/disconnect", "{}".toRequestBody(jsonMedia))
    }

    suspend fun getJikanFull(malId: Int): ApiResult<JikanFullResponse> = withContext(Dispatchers.IO) {
        getJson("https://api.jikan.moe/v4/anime/$malId/full")
    }

    suspend fun getJikanRecommendations(malId: Int): ApiResult<JikanRecsResponse> = withContext(Dispatchers.IO) {
        getJson("https://api.jikan.moe/v4/anime/$malId/recommendations")
    }

    suspend fun searchJikanOne(title: String): ApiResult<JsonObject> = withContext(Dispatchers.IO) {
        getJson("https://api.jikan.moe/v4/anime?q=${encode(title)}&limit=1")
    }

    private inline fun <reified T> getJson(url: String): ApiResult<T> {
        val request = Request.Builder().url(url).get().build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return ApiResult.Error("Server returned ${response.code}")
                val body = response.body?.string() ?: return ApiResult.Error("Empty response")
                ApiResult.Success(json.decodeFromString<T>(body))
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    private inline fun <reified T> postJson(url: String, body: okhttp3.RequestBody): ApiResult<T> {
        val request = Request.Builder().url(url).post(body).build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return ApiResult.Error("Server returned ${response.code}")
                val raw = response.body?.string() ?: return ApiResult.Error("Empty response")
                ApiResult.Success(json.decodeFromString<T>(raw))
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    private fun postUnit(url: String, body: okhttp3.RequestBody): ApiResult<Unit> {
        val request = Request.Builder().url(url).post(body).build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return ApiResult.Error("Server returned ${response.code}")
                ApiResult.Success(Unit)
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
