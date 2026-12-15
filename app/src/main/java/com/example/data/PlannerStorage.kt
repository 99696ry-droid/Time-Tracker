package com.example.data

import android.content.Context
import java.util.UUID
import org.json.JSONObject

class PlannerStorage(context: Context) {
    private val prefs = context.getSharedPreferences("civil_je_planner_prefs", Context.MODE_PRIVATE)
    private val sessionPrefs = context.getSharedPreferences("dual_user_session_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_ACTIVE_SESSION = "dual_user_active_session_v1"
        private const val KEY_DEVICE_ID = "dual_user_device_id_v1"
        private const val KEY_CLOUD_SYNC_ID = "civilJeCloudSyncId"
        private const val KEY_CHAT_STATE = "dual_user_planner_chat_v5"
        private const val DEFAULT_CLOUD_SYNC_ID = "civil_je_default_user"
    }

    fun getOrCreateDeviceId(): String {
        val existing = sessionPrefs.getString(KEY_DEVICE_ID, null)?.takeIf { it.isNotBlank() }
        if (existing != null) return existing
        val created = "dev_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        sessionPrefs.edit().putString(KEY_DEVICE_ID, created).commit()
        return created
    }

    fun getActiveSessionUser(): String? {
        val saved = sessionPrefs.getString(KEY_ACTIVE_SESSION, null)
            ?: prefs.getString(KEY_ACTIVE_SESSION, null)?.also { legacyUser ->
                // Migrate legacy session into isolated sessionPrefs once
                sessionPrefs.edit().putString(KEY_ACTIVE_SESSION, legacyUser).commit()
            }
        return if (saved == AuthCredentials.USER_RAHUL || saved == AuthCredentials.USER_AKSHANSHI) {
            saved
        } else {
            null
        }
    }

    fun saveActiveSessionUser(userName: String?) {
        if (userName == null) {
            sessionPrefs.edit().remove(KEY_ACTIVE_SESSION).commit()
            prefs.edit().remove(KEY_ACTIVE_SESSION).commit()
        } else {
            sessionPrefs.edit().putString(KEY_ACTIVE_SESSION, userName).commit()
        }
    }

    fun getCloudSyncId(): String {
        return prefs.getString(KEY_CLOUD_SYNC_ID, DEFAULT_CLOUD_SYNC_ID)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_CLOUD_SYNC_ID
    }

    fun saveCloudSyncId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[.#$\\[\\]/]"), "_").ifBlank { DEFAULT_CLOUD_SYNC_ID }
        prefs.edit().putString(KEY_CLOUD_SYNC_ID, cleaned).commit()
        return cleaned
    }

    private fun userStorageKey(userName: String): String {
        return "civilJePlannerV6_user_${AuthCredentials.slugOf(userName)}"
    }

    fun loadUserPlanner(userName: String): PlannerAppData {
        val rawStr = prefs.getString(userStorageKey(userName), null) ?: return DefaultCivilData.createUserState(userName)
        return runCatching {
            PlannerJsonCodec.plannerFromJson(JSONObject(rawStr), userName)
        }.getOrElse {
            DefaultCivilData.createUserState(userName)
        }
    }

    fun saveUserPlanner(userName: String, data: PlannerAppData) {
        val json = PlannerJsonCodec.plannerToJson(data).toString()
        prefs.edit().putString(userStorageKey(userName), json).apply()
    }

    fun loadChatState(): ChatState {
        val rawStr = prefs.getString(KEY_CHAT_STATE, null) ?: return ChatState()
        return runCatching {
            PlannerJsonCodec.chatFromJson(JSONObject(rawStr))
        }.getOrElse {
            ChatState()
        }
    }

    fun saveChatState(state: ChatState) {
        val json = PlannerJsonCodec.chatToJson(state).toString()
        prefs.edit().putString(KEY_CHAT_STATE, json).apply()
    }

    fun loadPartnerPhoto(partnerName: String): String {
        val key = "partner_photo_${AuthCredentials.slugOf(partnerName)}"
        return prefs.getString(key, "") ?: ""
    }

    fun savePartnerPhoto(partnerName: String, photoDataUrl: String) {
        val key = "partner_photo_${AuthCredentials.slugOf(partnerName)}"
        prefs.edit().putString(key, photoDataUrl).apply()
    }

    fun loadAuthConfig(): AuthConfig {
        val rawStr = prefs.getString("dual_user_auth_config_v1", null) ?: return AuthConfig()
        return runCatching {
            PlannerJsonCodec.authConfigFromJson(JSONObject(rawStr)) ?: AuthConfig()
        }.getOrElse { AuthConfig() }
    }

    fun saveAuthConfig(config: AuthConfig) {
        val json = PlannerJsonCodec.authConfigToJson(config).toString()
        prefs.edit().putString("dual_user_auth_config_v1", json).commit()
    }

    fun loadLastActivityAt(): Long {
        return sessionPrefs.getLong("dual_user_last_activity_ms_v1", 0L)
    }

    fun saveLastActivityAt(millis: Long) {
        sessionPrefs.edit().putLong("dual_user_last_activity_ms_v1", millis).apply()
    }

    fun isInitialCleanResetDone(): Boolean {
        return prefs.getBoolean("dual_user_clean_reset_20261214_v1", false)
    }

    fun markInitialCleanResetDone() {
        prefs.edit().putBoolean("dual_user_clean_reset_20261214_v1", true).commit()
    }
}
