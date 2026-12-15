package com.example.data

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class FirebaseRtdbClient(
    private val baseUrl: String = RTDB_BASE_URL
) {
    companion object {
        const val RTDB_BASE_URL = "https://time-tracker-8591d-default-rtdb.firebaseio.com"
    }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private fun buildUrl(path: String): String {
        val trimmedBase = baseUrl.trimEnd('/')
        val trimmedPath = path.trimStart('/')
        return "$trimmedBase/$trimmedPath.json"
    }

    suspend fun getJson(path: String): Result<JSONObject?> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(buildUrl(path))
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                val body = response.body?.string()?.trim().orEmpty()
                if (body.isEmpty() || body == "null") null else JSONObject(body)
            }
        }
    }

    suspend fun putJson(path: String, json: JSONObject): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(buildUrl(path))
                .put(json.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
            }
        }
    }

    suspend fun fetchPlanner(syncId: String, userName: String): Result<PlannerAppData?> {
        val path = "planners/$syncId/${AuthCredentials.slugOf(userName)}"
        return getJson(path).map { json ->
            json?.let { PlannerJsonCodec.plannerFromJson(it, userName) }
        }
    }

    suspend fun savePlanner(syncId: String, userName: String, data: PlannerAppData): Result<Unit> {
        val path = "planners/$syncId/${AuthCredentials.slugOf(userName)}"
        return putJson(path, PlannerJsonCodec.plannerToJson(data))
    }

    suspend fun fetchUserProfile(syncId: String, userName: String): Result<UserProfile?> {
        val path = "planners/$syncId/${AuthCredentials.slugOf(userName)}/profile"
        return getJson(path).map { json ->
            json?.let {
                UserProfile(
                    name = it.optString("name").ifBlank { userName },
                    photo = it.optString("photo", "")
                )
            }
        }
    }

    suspend fun fetchChat(): Result<ChatState?> {
        return getJson("chats/shared_dual_chat").map { json ->
            json?.let { PlannerJsonCodec.chatFromJson(it) }
        }
    }

    suspend fun saveChat(state: ChatState): Result<Unit> {
        return putJson("chats/shared_dual_chat", PlannerJsonCodec.chatToJson(state))
    }

    suspend fun setChatPresence(userName: String, deviceId: String, open: Boolean): Result<Unit> {
        val slug = AuthCredentials.slugOf(userName)
        val now = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("open", open)
            put("updatedAt", now)
        }
        return putJson("chats/chat_open_presence/$slug/devices/$deviceId", payload)
    }

    suspend fun fetchPartnerPresence(partnerName: String): Result<Boolean> {
        val slug = AuthCredentials.slugOf(partnerName)
        val now = System.currentTimeMillis()
        return getJson("chats/chat_open_presence/$slug").map { json ->
            if (json == null) return@map false
            val devicesObj = json.optJSONObject("devices")
            if (devicesObj != null) {
                var anyOnline = false
                val keys = devicesObj.keys()
                while (keys.hasNext()) {
                    val devObj = devicesObj.optJSONObject(keys.next())
                    if (devObj != null &&
                        devObj.optBoolean("open", false) &&
                        (now - devObj.optLong("updatedAt", 0L)) <= 60_000L
                    ) {
                        anyOnline = true
                        break
                    }
                }
                if (anyOnline) return@map true
            }
            json.optBoolean("open", false) && (now - json.optLong("updatedAt", 0L)) <= 60_000L
        }
    }

    suspend fun fetchCallSignal(): Result<CallSignal?> {
        return getJson("chats/call_session").map { json ->
            PlannerJsonCodec.callSignalFromJson(json)
        }
    }

    suspend fun saveCallSignal(signal: CallSignal): Result<Unit> {
        return putJson("chats/call_session", PlannerJsonCodec.callSignalToJson(signal))
    }

    suspend fun fetchAuthConfig(): Result<AuthConfig?> {
        return getJson("auth/credentials_config").map { json ->
            PlannerJsonCodec.authConfigFromJson(json)
        }
    }

    suspend fun saveAuthConfig(config: AuthConfig): Result<Unit> {
        return putJson("auth/credentials_config", PlannerJsonCodec.authConfigToJson(config))
    }
}
