package com.mugenwatch.app.data

import android.content.Context
import com.mugenwatch.app.data.model.EpisodesResponse
import com.mugenwatch.app.data.model.ResolveMappingRequest
import com.mugenwatch.app.data.model.ResolveMappingResponse
import com.mugenwatch.app.data.model.ScheduleItem
import com.mugenwatch.app.data.model.SearchResponse
import com.mugenwatch.app.data.model.ServersResponse
import com.mugenwatch.app.data.model.UserDto
import com.mugenwatch.app.data.model.WatchHistoryEntryDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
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

fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> {
    return when (this) {
        is ApiResult.Success -> ApiResult.Success(transform(data))
        is ApiResult.Error -> ApiResult.Error(message)
    }
}

class MugenApi(context: Context) {
    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(PersistentCookieJar(context))
        .callTimeout(60, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", ApiConfig.USER_AGENT)
                .build()
            chain.proceed(request)
        }
        .build()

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
        val body = payload.toString().toRequestBody("application/json".toMediaType())
        postJson("${ApiConfig.BASE_URL}/api/anime/ani-proxy", body)
    }

    suspend fun resolveMapping(request: ResolveMappingRequest): ApiResult<ResolveMappingResponse> = withContext(Dispatchers.IO) {
        val body = json.encodeToString(ResolveMappingRequest.serializer(), request).toRequestBody("application/json".toMediaType())
        postJson("${ApiConfig.BASE_URL}/api/mapping/resolve", body)
    }

    suspend fun getSchedule(day: String): ApiResult<List<ScheduleItem>> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/schedule?day=${encode(day)}")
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
                ApiResult.Success(json.decodeFromString<UserDto>(body))
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getHistory(): ApiResult<List<WatchHistoryEntryDto>> = withContext(Dispatchers.IO) {
        getJson("${ApiConfig.BASE_URL}/api/history")
    }

    suspend fun saveHistory(entries: List<WatchHistoryEntryDto>): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val body = json.encodeToString(entries).toRequestBody("application/json".toMediaType())
        postUnit("${ApiConfig.BASE_URL}/api/history", body)
    }

    suspend fun deleteHistory(animeId: String? = null): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val payload = if (animeId != null) buildJsonObject { put("animeId", animeId) }.toString() else "{}"
        val body = payload.toRequestBody("application/json".toMediaType())
        postUnit("${ApiConfig.BASE_URL}/api/history?_method=delete", body)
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
