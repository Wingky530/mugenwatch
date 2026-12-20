package com.mugenwatch.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.io.encoding.Base64
import kotlin.random.Random

/**
 * Discord Rich Presence via Discord "headless sessions" (the PreMiD method).
 * Works on Android: no local IPC needed. Uses the Discord user token captured
 * from discord.com WebView, silently authorizes PreMiD's client with
 * activities.write via PKCE, then pushes activities to the headless-sessions API.
 *
 * Based on https://github.com/brahmkshatriya/echo-discord
 */
class DiscordRpc(
    authToken: String,
    private val filesDir: File,
    private val onUnauthorized: (() -> Unit)? = null
) {
    private val authToken = authToken.trim().removeSurrounding("\"").removeSurrounding("'")
    private val client = OkHttpClient()
    private val tokenManager = TokenManager(this.authToken, filesDir, onUnauthorized)
    private var activityToken: String? = null
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }
    private val resolvedImageCache = mutableMapOf<String, String>()
    private val imageCacheMutex = Mutex()

    suspend fun getUserDetails(): JsonObject? {
        val req = Request.Builder()
            .url("https://discord.com/api/v9/oauth2/authorize?client_id=${TokenManager.CLIENT_ID}")
            .header("Authorization", authToken)
            .build()
        return try {
            val res = client.newCall(req).execute()
            val body = res.body?.string().orEmpty()
            json.decodeFromString<JsonObject>(body)["user"]?.jsonObject
        } catch (_: Exception) {
            null
        }
    }

    data class RpcResult(val ok: Boolean, val error: String? = null)

    private suspend fun resolveImage(url: String): String? {
        val clean = url.trim()
        if (clean.isBlank()) return null
        if (clean.startsWith("mp:")) return clean
        imageCacheMutex.withLock {
            resolvedImageCache[clean]?.let { return it }
        }
        val resolved = withContext(Dispatchers.IO) {
            try {
                val bodyJson = buildJsonObject {
                    put("urls", buildJsonArray { add(clean) })
                }
                val req = Request.Builder()
                    .url("https://discord.com/api/v9/applications/$APPLICATION_ID/external-assets")
                    .header("Authorization", authToken)
                    .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(req).execute().use { res ->
                    val body = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        Log.e("DiscordRpc", "resolveImage failed ${res.code} $body")
                        return@withContext null
                    }
                    val path = json.decodeFromString<kotlinx.serialization.json.JsonArray>(body)
                        .firstOrNull()?.jsonObject
                        ?.get("external_asset_path")?.jsonPrimitive?.content
                    if (path.isNullOrBlank()) {
                        Log.e("DiscordRpc", "resolveImage missing path ${res.code} $body")
                        null
                    } else {
                        "mp:$path"
                    }
                }
            } catch (e: Exception) {
                Log.e("DiscordRpc", "resolveImage error: ${e.message}", e)
                null
            }
        }
        if (resolved != null) {
            imageCacheMutex.withLock { resolvedImageCache[clean] = resolved }
        }
        return resolved
    }

    suspend fun newActivity(activity: Activity?): RpcResult {
        return try {
            if (activity == null) {
                clearSession()
                return RpcResult(true)
            }
            val resolvedActivity = activity.assets?.let { assets ->
                val large = assets.largeImage?.let { resolveImage(it) }
                val small = assets.smallImage?.let { resolveImage(it) }
                activity.copy(
                    assets = assets.copy(
                        largeImage = large,
                        smallImage = small
                    )
                )
            } ?: activity

            val auth = tokenManager.getToken() ?: return RpcResult(false, "Token Discord tidak valid / gagal authorize")
            val session = Session(activities = listOf(resolvedActivity), token = activityToken)
            val req = Request.Builder()
                .url("https://discord.com/api/v10/users/@me/headless-sessions")
                .header("Authorization", "Bearer $auth")
                .post(json.encodeToString(Session.serializer(), session).toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty()
                Log.d("DiscordRpc", "headless-sessions ${res.code} $body")
                if (res.isSuccessful) {
                    val obj = json.decodeFromString<JsonObject>(body)
                    activityToken = obj["token"]?.jsonPrimitive?.content
                    RpcResult(true)
                } else if (res.code == 401) {
                    tokenManager.clear()
                    onUnauthorized?.invoke()
                    RpcResult(false, "Unauthorized (401)")
                } else {
                    val msg = runCatching {
                        json.decodeFromString<JsonObject>(body)["message"]?.jsonPrimitive?.content
                    }.getOrNull()
                    RpcResult(false, "HTTP ${res.code}${if (!msg.isNullOrBlank()) ": $msg" else ""}")
                }
            }
        } catch (e: Exception) {
            Log.e("DiscordRpc", "newActivity error: ${e.message}", e)
            RpcResult(false, e.message ?: e.javaClass.simpleName)
        }
    }

    private suspend fun clearSession() {
        val token = activityToken ?: return
        val auth = tokenManager.getToken() ?: return
        val body = buildJsonObject { put("token", token) }
        val req = Request.Builder()
            .url("https://discord.com/api/v10/users/@me/headless-sessions/delete")
            .header("Authorization", "Bearer $auth")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        try {
            client.newCall(req).execute().close()
        } catch (_: Exception) {
        }
        activityToken = null
    }

    suspend fun clear() = clearSession()

    fun clearCachedToken() = tokenManager.clear()

    @Serializable
    data class Session(
        val activities: List<Activity>? = null,
        val token: String? = null
    )

    @Serializable
    data class Activity(
        @SerialName("application_id") val applicationId: String? = null,
        val name: String? = null,
        val platform: String? = null,
        val type: Int? = null,
        @SerialName("status_display_type") val statusDisplayType: Int? = null,
        val details: String? = null,
        @SerialName("details_url") val detailsUrl: String? = null,
        val state: String? = null,
        @SerialName("state_url") val stateUrl: String? = null,
        val assets: Assets? = null,
        val timestamps: Timestamps? = null,
        val buttons: List<Button>? = null
    ) {
        @Serializable
        data class Assets(
            @SerialName("large_text") val largeText: String? = null,
            @SerialName("large_image") val largeImage: String? = null,
            @SerialName("large_url") val largeUrl: String? = null,
            @SerialName("small_image") val smallImage: String? = null,
            @SerialName("small_url") val smallUrl: String? = null,
            @SerialName("small_text") val smallText: String? = null
        )

        @Serializable
        data class Button(val label: String? = null, val url: String? = null)

        @Serializable
        data class Timestamps(val start: Long? = null, val end: Long? = null)
    }

    private class TokenManager(
        private val authToken: String,
        private val filesDir: File,
        private val onUnauthorized: (() -> Unit)?
    ) {
        private val client = OkHttpClient()
        private val mutex = Mutex()
        private var accessToken: String? = null
        private val json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }

        fun clear() {
            accessToken = null
            filesDir.resolve("discord_access.txt").delete()
        }

        suspend fun getToken(): String? = mutex.withLock {
            if (accessToken == null) {
                accessToken = runCatching {
                    val cached = filesDir.resolve("discord_access.txt").readText()
                    testAccessToken(cached)
                    cached
                }.getOrElse { createRefreshToken() }
            }
            accessToken
        }

        private suspend fun testAccessToken(token: String) {
            val req = Request.Builder()
                .url("https://discord.com/api/v10/users/@me")
                .header("Authorization", "Bearer $token")
                .head()
                .build()
            val res = client.newCall(req).execute()
            if (!res.isSuccessful) throw IllegalStateException("Invalid token")
        }

        @Serializable
        private data class TokenResponse(
            @SerialName("access_token") val accessToken: String? = null,
            @SerialName("refresh_token") val refreshToken: String? = null,
            val scope: String? = null
        )

        private suspend fun createRefreshToken(): String? {
            val verifier = randomString()
            val challenge = challenge(verifier)
            val httpUrl = "https://discord.com/api/v9/oauth2/authorize".toHttpUrl().newBuilder()
                .addQueryParameter("client_id", CLIENT_ID)
                .addQueryParameter("response_type", "code")
                .addQueryParameter("redirect_uri", REDIRECT_URI)
                .addQueryParameter("code_challenge", challenge)
                .addQueryParameter("code_challenge_method", "S256")
                .addQueryParameter("scope", SCOPES.joinToString(" "))
                .addQueryParameter("state", "undefined")
                .build()

            val authorizeReq = Request.Builder()
                .url(httpUrl)
                .header("Authorization", authToken)
                .post("{\"authorize\":true}".toRequestBody("application/json".toMediaType()))
                .build()

            val authorizeRes = client.newCall(authorizeReq).execute()
            val body = authorizeRes.body?.string().orEmpty()
            if (!authorizeRes.isSuccessful) {
                onUnauthorized?.invoke()
                return null
            }
            val location = json.decodeFromString<JsonObject>(body)["location"]?.jsonPrimitive?.content ?: return null
            val code = location.toHttpUrl().queryParameter("code") ?: return null

            val form = FormBody.Builder()
                .add("client_id", CLIENT_ID)
                .add("code", code)
                .add("code_verifier", verifier)
                .add("grant_type", "authorization_code")
                .add("redirect_uri", REDIRECT_URI)
                .build()
            val tokenReq = Request.Builder().url("https://discord.com/api/v10/oauth2/token").post(form).build()
            val tokenRes = client.newCall(tokenReq).execute()
            val tokenBody = tokenRes.body?.string().orEmpty()
            val token = runCatching { json.decodeFromString<TokenResponse>(tokenBody).accessToken }.getOrNull()
            if (token != null) {
                val file = filesDir.resolve("discord_access.txt")
                file.parentFile?.mkdirs()
                file.writeText(token)
            }
            return token
        }

        private fun randomString(length: Int = 128): String = buildString {
            val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
            repeat(length) { append(chars[Random.nextInt(chars.length)]) }
        }

        @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
        private fun challenge(code: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(code.toByteArray(StandardCharsets.UTF_8))
            return Base64.encode(digest).replace("=", "").replace("+", "-").replace("/", "_")
        }

        companion object {
            const val CLIENT_ID = "503557087041683458"
            const val REDIRECT_URI = "https://login.premid.app"
            val SCOPES = listOf("identify", "activities.write")
        }
    }

    companion object {
        const val APPLICATION_ID = "503557087041683458"
        const val PLAY_IMG = "https://files.catbox.moe/7ajka9.gif"
        const val PAUSE_IMG = "https://files.catbox.moe/8hopuj.png"
    }
}

/** Upload an image to a public host so Discord can render it as an asset. */
class DiscordImageUploader {
    private val client = OkHttpClient()

    suspend fun upload(bytes: ByteArray): String? {
        return try {
            val body = okhttp3.MultipartBody.Builder().setType(okhttp3.MultipartBody.FORM)
                .addFormDataPart("file", "image.png", bytes.toRequestBody("image/*".toMediaType()))
                .build()
            val req = Request.Builder().url("https://tmpfiles.org/api/v1/upload").post(body).build()
            val res = client.newCall(req).execute()
            val text = res.body?.string().orEmpty()
            Json.decodeFromString<UploadResponse>(text).data?.url?.replace("org/", "org/dl/")
        } catch (_: Exception) {
            null
        }
    }

    @Serializable
    private data class UploadResponse(val status: String? = null, val data: UploadData? = null)
    @Serializable
    private data class UploadData(val url: String? = null)
}
