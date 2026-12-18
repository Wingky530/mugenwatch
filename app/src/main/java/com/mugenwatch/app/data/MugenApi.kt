package com.mugenwatch.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed interface ApiResult<out T> {
    data class Success<out T>(val data: T) : ApiResult<T>
    data class Error(val message: String) : ApiResult<Nothing>
}

private fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> {
    return when (this) {
        is ApiResult.Success -> ApiResult.Success(transform(data))
        is ApiResult.Error -> ApiResult.Error(message)
    }
}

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

data class SearchItem(
    val id: String,
    val title: String,
    val poster: String?,
    val anilistId: Int?
)

@Serializable
data class ServersResponse(
    val title: String? = null,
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
data class UserDto(
    val username: String,
    val isAdmin: Boolean = false,
    @SerialName("mal_username") val malUsername: String? = null
)

class MugenApi(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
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

    suspend fun search(query: String, page: Int = 1): ApiResult<List<SearchItem>> = withContext(Dispatchers.IO) {
        val url = "${ApiConfig.BASE_URL}/api/anime/search?q=${encode(query)}&page=$page"
        getJson<SearchResponse>(url).map { response ->
            response.data?.shows?.edges.orEmpty().map { edge ->
                SearchItem(
                    id = edge.id,
                    title = edge.name ?: "Untitled",
                    poster = edge.thumbnail,
                    anilistId = edge.aniListId
                )
            }
        }
    }

    suspend fun servers(
        id: String,
        episode: String,
        mode: String = "sub-id",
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
        getJson<ServersResponse>("${ApiConfig.BASE_URL}/api/anime/servers?${params.joinToString("&")}")
    }

    suspend fun currentUser(): ApiResult<UserDto?> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${ApiConfig.BASE_URL}/api/auth/me")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.code == 401) return@use ApiResult.Success(null)
                if (!response.isSuccessful) return@use ApiResult.Error("Server returned ${response.code}")
                val body = response.body?.string() ?: return@use ApiResult.Error("Empty response")
                ApiResult.Success(json.decodeFromString<UserDto>(body))
            }
        } catch (e: SerializationException) {
            ApiResult.Error("Invalid response: ${e.message ?: "unknown error"}")
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    private inline fun <reified T> getJson(url: String): ApiResult<T> {
        val request = Request.Builder().url(url).get().build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return ApiResult.Error("Server returned ${response.code}")
                val body = response.body?.string() ?: return ApiResult.Error("Empty response")
                ApiResult.Success(json.decodeFromString<T>(body))
            }
        } catch (e: SerializationException) {
            ApiResult.Error("Invalid response: ${e.message ?: "unknown error"}")
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
