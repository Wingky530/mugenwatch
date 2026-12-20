package com.mugenwatch.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
import kotlin.jvm.Volatile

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
    private val sessionMutex = Mutex()
    private val knownSessionTokens = linkedSetOf<String>()
    @Volatile private var presenceGeneration: Long = 0L

    private fun persistSessionTokens() {
        runCatching {
            val file = filesDir.resolve(SESSION_TOKENS_FILE)
            if (knownSessionTokens.isEmpty()) file.delete()
            else file.writeText(knownSessionTokens.joinToString("\n"))
        }
    }
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }

    fun currentGeneration(): Long = presenceGeneration
    fun bumpGeneration(): Long = ++presenceGeneration
    private val prettyJson = Json { prettyPrint = true; encodeDefaults = true; explicitNulls = false }
    private val resolvedImageCache = mutableMapOf<String, String>()
    private val imageCacheMutex = Mutex()
    private val _debugInfo = MutableStateFlow(
        RpcDebugInfo(
            hasToken = authToken.isNotBlank(),
            tokenTail = authToken.takeLast(6)
        )
    )
    val debugInfo: StateFlow<RpcDebugInfo> = _debugInfo.asStateFlow()

    init {
        // Restore session tokens from disk so "force disable RPC" can clean orphans from earlier runs.
        runCatching {
            filesDir.resolve(SESSION_TOKENS_FILE).readLines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { knownSessionTokens.add(it) }
        }
        _debugInfo.update { it.copy(activeSessionTokenCount = knownSessionTokens.size) }
    }

    fun redact(text: String?): String {
        if (text.isNullOrEmpty()) return ""
        var out = text
        if (authToken.isNotBlank()) out = out.replace(authToken, "***${authToken.takeLast(6)}")
        out = out.replace(Regex("(?i)(authorization\\s*[:=]\\s*)(bearer\\s+)?[^\\s,;\"\\n]+")) { m ->
            val prefix = m.groupValues[1]
            val bearer = m.groupValues.getOrNull(2).orEmpty()
            "${prefix}${bearer}REDACTED"
        }
        out = out.replace(Regex("(?i)(\"?(access_token|refresh_token|token|activity_token)\"?\\s*[:=]\\s*\"?)([^\"\\s,}]+)")) { m ->
            "${m.groupValues[1]}REDACTED"
        }
        return out
    }

    private fun truncateDebug(text: String?, max: Int = 500): String {
        val clean = redact(text).replace("\n", " ").trim()
        return if (clean.length <= max) clean else clean.take(max) + "…"
    }

    private fun updateDebug(transform: (RpcDebugInfo) -> RpcDebugInfo) {
        _debugInfo.update { transform(it) }
    }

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

    data class RpcRequestDebug(
        val code: Int? = null,
        val body: String = "",
        val error: String? = null,
        val at: Long = System.currentTimeMillis()
    )

    data class RpcDebugInfo(
        val hasToken: Boolean = false,
        val tokenTail: String = "",
        val lastPosterUrl: String? = null,
        val lastActivitySource: String = "",
        val lastActivityBeforeJson: String = "",
        val lastActivityAfterJson: String = "",
        val lastWatchPosterUrl: String? = null,
        val lastWatchActivityBeforeJson: String = "",
        val lastWatchActivityAfterJson: String = "",
        val lastTestPosterUrl: String? = null,
        val lastTestActivityBeforeJson: String = "",
        val lastTestActivityAfterJson: String = "",
        val externalAssets: RpcRequestDebug? = null,
        val headlessSessions: RpcRequestDebug? = null,
        val deleteSession: RpcRequestDebug? = null,
        val activeSessionTokenCount: Int = 0,
        val lastError: String? = null,
        val lastNote: String? = null,
        val buttonsIncluded: Boolean = false,
        val buttonsInResponse: Boolean = false,
        val forceClearSummary: String? = null,
        val forceClearResults: String = "",
        val oauthRevoke: RpcRequestDebug? = null
    )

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
                    val reqDebug = RpcRequestDebug(
                        code = res.code,
                        body = truncateDebug(body),
                        error = if (res.isSuccessful) null else "HTTP ${res.code}"
                    )
                    updateDebug { it.copy(externalAssets = reqDebug, lastError = reqDebug.error ?: it.lastError) }
                    if (!res.isSuccessful) {
                        Log.e("DiscordRpc", "resolveImage failed ${res.code} ${truncateDebug(body)}")
                        return@withContext null
                    }
                    val path = json.decodeFromString<kotlinx.serialization.json.JsonArray>(body)
                        .firstOrNull()?.jsonObject
                        ?.get("external_asset_path")?.jsonPrimitive?.content
                    if (path.isNullOrBlank()) {
                        val err = "missing external_asset_path"
                        updateDebug { it.copy(externalAssets = reqDebug.copy(error = err), lastError = err) }
                        Log.e("DiscordRpc", "resolveImage missing path ${res.code} ${truncateDebug(body)}")
                        null
                    } else {
                        "mp:$path"
                    }
                }
            } catch (e: Exception) {
                val err = e.message ?: e.javaClass.simpleName
                updateDebug { it.copy(externalAssets = RpcRequestDebug(body = "", error = err), lastError = err) }
                Log.e("DiscordRpc", "resolveImage error: $err", e)
                null
            }
        }
        if (resolved != null) {
            imageCacheMutex.withLock { resolvedImageCache[clean] = resolved }
        }
        return resolved
    }

    /** POST a headless session and return raw (HTTP code, body). Caller holds [sessionMutex]. */
    private fun postSession(auth: String, activity: Activity): Pair<Int, String> {
        val session = Session(activities = listOf(activity), token = activityToken)
        val req = Request.Builder()
            .url("https://discord.com/api/v10/users/@me/headless-sessions")
            .header("Authorization", "Bearer $auth")
            .post(json.encodeToString(Session.serializer(), session).toRequestBody("application/json".toMediaType()))
            .build()
        return client.newCall(req).execute().use { res ->
            res.code to (res.body?.string().orEmpty())
        }
    }

    suspend fun newActivity(activity: Activity?, expectedGeneration: Long? = null, source: String = "unknown"): RpcResult {
        return sessionMutex.withLock {
            if (expectedGeneration != null && expectedGeneration != presenceGeneration) {
                val note = "skip stale RPC update ($source, expected=$expectedGeneration, current=$presenceGeneration)"
                Log.w("DiscordRpc", note)
                updateDebug { it.copy(lastError = note, lastNote = note) }
                return@withLock RpcResult(false, "stale generation")
            }
            try {
                if (activity == null) {
                    updateDebug {
                        val cleared = "(clear presence)"
                        it.copy(
                            lastActivitySource = source,
                            lastPosterUrl = null,
                            lastActivityBeforeJson = "",
                            lastActivityAfterJson = cleared,
                            lastError = null,
                            lastNote = "clear requested ($source)"
                        ).let { d ->
                            if (source == "test") d.copy(lastTestPosterUrl = null, lastTestActivityBeforeJson = "", lastTestActivityAfterJson = cleared)
                            else d.copy(lastWatchPosterUrl = null, lastWatchActivityBeforeJson = "", lastWatchActivityAfterJson = cleared)
                        }
                    }
                    return@withLock clearSessionLocked(clearAll = true)
                }

                val beforeJson = runCatching { prettyJson.encodeToString(Activity.serializer(), activity) }.getOrDefault("{}")
                val posterUrl = activity.assets?.largeImage
                val beforeTrunc = truncateDebug(beforeJson, 4000)
                updateDebug {
                    val base = it.copy(
                        lastActivitySource = source,
                        lastPosterUrl = posterUrl,
                        lastActivityBeforeJson = beforeTrunc,
                        lastActivityAfterJson = "",
                        lastError = null,
                        lastNote = "sending activity ($source)"
                    )
                    if (source == "test") base.copy(lastTestPosterUrl = posterUrl, lastTestActivityBeforeJson = beforeTrunc, lastTestActivityAfterJson = "")
                    else base.copy(lastWatchPosterUrl = posterUrl, lastWatchActivityBeforeJson = beforeTrunc, lastWatchActivityAfterJson = "")
                }

                val resolvedActivity = activity.assets?.let { assets ->
                    val large = assets.largeImage?.let { resolveImage(it) } ?: DEFAULT_IMG
                    val small = assets.smallImage?.let { resolveImage(it) } // null if resolve fails
                    activity.copy(
                        assets = assets.copy(
                            largeImage = large,
                            smallImage = small
                        )
                    )
                } ?: activity
                val afterJson = runCatching { prettyJson.encodeToString(Activity.serializer(), resolvedActivity) }.getOrDefault("{}")
                val afterTrunc = truncateDebug(afterJson, 4000)
                updateDebug {
                    val base = it.copy(lastActivityAfterJson = afterTrunc)
                    if (source == "test") base.copy(lastTestActivityAfterJson = afterTrunc) else base.copy(lastWatchActivityAfterJson = afterTrunc)
                }

                val auth = tokenManager.getToken() ?: run {
                    val err = "Token Discord tidak valid / gagal authorize"
                    updateDebug { it.copy(lastError = err) }
                    return@withLock RpcResult(false, err)
                }
                var buttonsIncluded = !resolvedActivity.buttons.isNullOrEmpty()
                var buttonsFallbackNote: String? = null
                var post = postSession(auth, resolvedActivity)
                Log.d("DiscordRpc", "headless-sessions ${post.first} ${truncateDebug(post.second)}")
                if (buttonsIncluded && post.first in setOf(400, 422)) {
                    // The endpoint may reject the buttons field; retry once without it instead of failing.
                    // Do not retry 429/5xx: that would double traffic while Discord is throttling/failing.
                    val firstCode = post.first
                    val firstBody = truncateDebug(post.second)
                    buttonsFallbackNote = "buttons rejected ($firstCode $firstBody); retried without buttons"
                    Log.w("DiscordRpc", buttonsFallbackNote)
                    post = postSession(auth, resolvedActivity.copy(buttons = null))
                    buttonsIncluded = false
                    updateDebug { it.copy(lastNote = buttonsFallbackNote) }
                }
                val code = post.first
                val body = post.second
                val reqDebug = RpcRequestDebug(code = code, body = truncateDebug(body))
                if (code in 200..299) {
                    val obj = json.decodeFromString<JsonObject>(body)
                    val newToken = obj["token"]?.jsonPrimitive?.content
                    val responseActivities = runCatching { json.decodeFromString<Session>(body).activities }.getOrNull()
                    val responseHasActivities = responseActivities != null
                    val responseHasButtons = !responseActivities?.firstOrNull()?.buttons.isNullOrEmpty()
                    if (expectedGeneration != null && expectedGeneration != presenceGeneration) {
                        val note = "stale after headless-sessions response ($source, expected=$expectedGeneration, current=$presenceGeneration); deleting created session token"
                        Log.w("DiscordRpc", note)
                        var deleteDebug: RpcRequestDebug? = null
                        var deleteOk = true
                        if (!newToken.isNullOrBlank()) {
                            val del = deleteSessionToken(auth, newToken)
                            deleteDebug = del.first
                            deleteOk = del.second
                            if (!deleteOk) {
                                // Do not make it active; keep only as orphan for future cleanup retry.
                                knownSessionTokens.add(newToken)
                            }
                        }
                        persistSessionTokens()
                        updateDebug {
                            it.copy(
                                headlessSessions = reqDebug,
                                deleteSession = deleteDebug ?: it.deleteSession,
                                activeSessionTokenCount = knownSessionTokens.size,
                                lastError = if (deleteOk) note else "$note (delete failed)",
                                lastNote = if (deleteOk) note else "$note (delete failed)",
                                buttonsIncluded = buttonsIncluded,
                                buttonsInResponse = responseHasButtons
                            )
                        }
                        return@withLock RpcResult(false, "stale generation (post-response)")
                    }
                    if (!newToken.isNullOrBlank()) {
                        activityToken = newToken
                        knownSessionTokens.add(newToken)
                        persistSessionTokens()
                    }
                    var finalCode = code
                    var finalBody = body
                    var finalButtonsIncluded = buttonsIncluded
                    var finalButtonsInResponse = responseHasButtons
                    if (finalButtonsIncluded && responseHasActivities && !responseHasButtons && activityToken != null) {
                        // The session was accepted but the buttons were not echoed back: update the
                        // same session once without buttons instead of leaving an unsupported field.
                        val retry = postSession(auth, resolvedActivity.copy(buttons = null))
                        Log.w("DiscordRpc", "buttons not echoed; retry without buttons: ${retry.first} ${truncateDebug(retry.second)}")
                        if (retry.first in 200..299) {
                            val retryToken = runCatching {
                                json.decodeFromString<JsonObject>(retry.second)["token"]?.jsonPrimitive?.content
                            }.getOrNull()
                            if (!retryToken.isNullOrBlank()) {
                                activityToken = retryToken
                                knownSessionTokens.add(retryToken)
                                persistSessionTokens()
                            }
                            finalCode = retry.first
                            finalBody = retry.second
                            finalButtonsIncluded = false
                            finalButtonsInResponse = false
                            buttonsFallbackNote = "buttons not echoed; re-sent without buttons"
                        } else {
                            buttonsFallbackNote =
                                "buttons not echoed; retry without buttons failed (${retry.first} ${truncateDebug(retry.second)})"
                        }
                    } else if (finalButtonsIncluded && responseHasActivities && !responseHasButtons) {
                        buttonsFallbackNote = "buttons not echoed; no session token to retry safely"
                    } else if (finalButtonsIncluded && !responseHasActivities) {
                        buttonsFallbackNote = "buttons unverified (response has no activities)"
                    }
                    val finalReqDebug = RpcRequestDebug(code = finalCode, body = truncateDebug(finalBody))
                    updateDebug {
                        it.copy(
                            headlessSessions = finalReqDebug,
                            activeSessionTokenCount = knownSessionTokens.size,
                            lastError = null,
                            lastNote = buttonsFallbackNote ?: "activity sent ($source)",
                            buttonsIncluded = finalButtonsIncluded,
                            buttonsInResponse = finalButtonsInResponse
                        )
                    }
                    RpcResult(true)
                } else if (code == 401) {
                    tokenManager.clear()
                    onUnauthorized?.invoke()
                    val err = "Unauthorized (401)"
                    updateDebug { it.copy(headlessSessions = reqDebug.copy(error = err), lastError = err, buttonsIncluded = buttonsIncluded) }
                    RpcResult(false, err)
                } else {
                    val msg = runCatching {
                        json.decodeFromString<JsonObject>(body)["message"]?.jsonPrimitive?.content
                    }.getOrNull()
                    val err = "HTTP $code${if (!msg.isNullOrBlank()) ": $msg" else ""}"
                    updateDebug { it.copy(headlessSessions = reqDebug.copy(error = err), lastError = err, buttonsIncluded = buttonsIncluded) }
                    RpcResult(false, err)
                }
            } catch (e: Exception) {
                val err = e.message ?: e.javaClass.simpleName
                updateDebug { it.copy(lastError = err, headlessSessions = RpcRequestDebug(body = "", error = err)) }
                Log.e("DiscordRpc", "newActivity error: $err", e)
                RpcResult(false, err)
            }
        }
    }

    private suspend fun clearSessionLocked(clearAll: Boolean): RpcResult {
        presenceGeneration++
        val auth = tokenManager.getToken() ?: run {
            val err = "Token Discord tidak valid / gagal authorize"
            updateDebug { it.copy(lastError = err, deleteSession = RpcRequestDebug(body = "", error = err), lastNote = err) }
            return RpcResult(false, err)
        }
        val tokens = if (clearAll) {
            buildSet {
                addAll(knownSessionTokens)
                activityToken?.let { add(it) }
            }.toList()
        } else {
            listOfNotNull(activityToken)
        }
        if (tokens.isEmpty()) {
            activityToken = null
            updateDebug { it.copy(activeSessionTokenCount = 0, deleteSession = null, lastError = null) }
            return RpcResult(true)
        }

        var lastError: String? = null
        var lastDebug: RpcRequestDebug? = null
        val remaining = linkedSetOf<String>().apply { addAll(knownSessionTokens); activityToken?.let { add(it) } }
        for (token in tokens) {
            val result = deleteSessionToken(auth, token)
            lastDebug = result.first
            if (result.second) {
                remaining.remove(token)
                if (activityToken == token) activityToken = remaining.lastOrNull()
            } else {
                lastError = result.first.error ?: "delete failed"
            }
        }
        knownSessionTokens.clear()
        knownSessionTokens.addAll(remaining)
        if (activityToken != null && activityToken !in knownSessionTokens) {
            activityToken = remaining.lastOrNull()
        }
        persistSessionTokens()
        val ok = remaining.isEmpty()
        if (ok) activityToken = null
        updateDebug {
            it.copy(
                deleteSession = lastDebug,
                activeSessionTokenCount = knownSessionTokens.size,
                lastError = lastError
            )
        }
        return if (ok) RpcResult(true) else RpcResult(false, lastError ?: "Gagal menghapus session")
    }

    private fun deleteSessionToken(auth: String, token: String): Pair<RpcRequestDebug, Boolean> {
        val body = buildJsonObject { put("token", token) }.toString()
        val req = Request.Builder()
            .url("https://discord.com/api/v10/users/@me/headless-sessions/delete")
            .header("Authorization", "Bearer $auth")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        return try {
            client.newCall(req).execute().use { res ->
                val resBody = res.body?.string().orEmpty()
                val debug = RpcRequestDebug(
                    code = res.code,
                    body = truncateDebug(resBody),
                    error = if (res.isSuccessful || res.code == 404) null else "HTTP ${res.code}"
                )
                Log.d("DiscordRpc", "delete-session ${res.code} ${truncateDebug(resBody)}")
                val ok = res.isSuccessful || res.code == 404
                if (!ok) {
                    Log.e("DiscordRpc", "delete-session failed ${res.code} ${truncateDebug(resBody)}")
                }
                debug to ok
            }
        } catch (e: Exception) {
            val err = e.message ?: e.javaClass.simpleName
            Log.e("DiscordRpc", "delete-session error: $err", e)
            RpcRequestDebug(body = "", error = err) to false
        }
    }

    suspend fun clear(): RpcResult = sessionMutex.withLock { clearSessionLocked(clearAll = true) }

    fun clearCachedToken() = tokenManager.clear()

    data class ForceClearResult(
        val deleted: Int,
        val failed: Int,
        val details: String,
        val oauthRevoke: RpcRequestDebug? = null
    )

    /**
     * Hard-stop RPC: delete every known session token (memory + disk), wipe the session/OAuth
     * token caches, then try (experimentally) to revoke the OAuth access token. Never claims a
     * revoke succeeded; results are reported verbatim.
     */
    suspend fun forceDisableSessions(): ForceClearResult = sessionMutex.withLock {
        presenceGeneration++
        val auth = runCatching { tokenManager.getToken() }.getOrNull()
        val all = buildSet {
            addAll(knownSessionTokens)
            activityToken?.let { add(it) }
        }
        var deleted = 0
        var failed = 0
        val lines = mutableListOf<String>()
        for (token in all) {
            if (auth == null) {
                failed++
                lines += "token ${token.takeLast(4)}: no OAuth token"
                continue
            }
            val (dbg, ok) = deleteSessionToken(auth, token)
            if (ok) {
                deleted++
                lines += "token ${token.takeLast(4)}: delete ${dbg.code ?: "?"} ok"
            } else {
                failed++
                lines += "token ${token.takeLast(4)}: delete ${dbg.code ?: "err"} ${dbg.error ?: "failed"}"
            }
        }
        knownSessionTokens.clear()
        activityToken = null
        persistSessionTokens()
        // Clear session token storage + OAuth token cache (discord_access.txt).
        tokenManager.clear()
        // Experimental revoke; only the result is logged, never treated as proof of cleanup.
        val revoke = auth?.let { revokeOAuthToken(it) }
        val summary = "$deleted sesi dihapus, $failed gagal"
        val details = (lines + listOfNotNull(revoke?.let { "oauth revoke ${it.code ?: "err"} ${it.error ?: ""}".trim() }))
            .joinToString("\n")
        updateDebug {
            it.copy(
                activeSessionTokenCount = 0,
                forceClearSummary = summary,
                forceClearResults = details,
                oauthRevoke = revoke,
                lastNote = "force disable RPC: $summary"
            )
        }
        ForceClearResult(deleted = deleted, failed = failed, details = details, oauthRevoke = revoke)
    }

    /**
     * Experimental OAuth token revocation. Discord usually requires client credentials here, so
     * this may fail; the HTTP code/body is recorded as-is.
     */
    private fun revokeOAuthToken(accessToken: String): RpcRequestDebug {
        return try {
            val body = FormBody.Builder()
                .add("client_id", TokenManager.CLIENT_ID)
                .add("token", accessToken)
                .add("token_type_hint", "access_token")
                .build()
            val req = Request.Builder()
                .url("https://discord.com/api/v10/oauth2/token/revoke")
                .post(body)
                .build()
            client.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                RpcRequestDebug(
                    code = res.code,
                    body = truncateDebug(text),
                    error = if (res.isSuccessful) null else "HTTP ${res.code}"
                )
            }
        } catch (e: Exception) {
            RpcRequestDebug(body = "", error = e.message ?: e.javaClass.simpleName)
        }
    }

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
        const val DEFAULT_IMG = "https://raw.githubusercontent.com/Wingky530/mugenwatch/main/docs/assets/mugenwatch-rpc-default.png"
        const val PLAY_IMG = "https://raw.githubusercontent.com/Wingky530/mugenwatch/main/docs/assets/mugenwatch-rpc-play.png"
        const val PAUSE_IMG = "https://raw.githubusercontent.com/Wingky530/mugenwatch/main/docs/assets/mugenwatch-rpc-pause.png"
        /** Launcher icon export, used as the small "app icon" asset. */
        const val APP_ICON_IMG = DEFAULT_IMG
        /** Large-image "Logo" option. */
        const val APP_LOGO_IMG = DEFAULT_IMG
        const val WATCH_BUTTON_LABEL = "Watch on MugenWatch"
        const val WATCH_BUTTON_URL = "https://github.com/Wingky530/mugenwatch/releases/latest"
        const val SESSION_TOKENS_FILE = "discord_session_tokens.txt"
    }
}
