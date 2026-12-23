package com.visentastudio.fichat.data.local.preference

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.visentastudio.fichat.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class UserPreferencesRepository(private val context: Context) {

    private object PreferencesKeys {
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USERNAME = stringPreferencesKey("username")
        val PHOTO_URL = stringPreferencesKey("photo_url")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val POWER_SAVER_ENABLED = booleanPreferencesKey("power_saver_enabled")
        val IS_PREMIUM = booleanPreferencesKey("is_premium")
        val PREMIUM_PLAN_ID = stringPreferencesKey("premium_plan_id")
        val REWARDED_PRO_EXPIRY_MS = longPreferencesKey("rewarded_pro_expiry_ms")
        val REWARDED_DAILY_COUNT = intPreferencesKey("rewarded_daily_count")
        val REWARDED_DAILY_DAY = intPreferencesKey("rewarded_daily_day")
        
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val DARK_MODE_PREF = stringPreferencesKey("dark_mode_pref") // SYSTEM, LIGHT, DARK
        val APP_LANGUAGE = stringPreferencesKey("app_language") // SYSTEM or BCP-47 language code
        val NOTIF_PUBLIC_ENABLED = booleanPreferencesKey("notif_public_enabled")
        val NOTIF_PRIVATE_ENABLED = booleanPreferencesKey("notif_private_enabled")
        val NOTIF_SOUND_ENABLED = booleanPreferencesKey("notif_sound_enabled")

        // Outdoor & Mesh Settings
        val MESH_TRANSMIT_POWER = stringPreferencesKey("mesh_transmit_power") // LOW, NORMAL, HIGH
        val MESH_BATTERY_MODE = stringPreferencesKey("mesh_battery_mode") // HIGH_PERFORMANCE, BALANCED, STEALTH
        val AUTO_RESPONDER_MESSAGE = stringPreferencesKey("auto_responder_message") // Null/Empty = disabled
        
        val AUTO_GPS_BROADCAST = booleanPreferencesKey("auto_gps_broadcast")
        val SHOW_ON_MAP_ENABLED = booleanPreferencesKey("show_on_map_enabled")
        val GPS_INTERVAL_MINUTES = intPreferencesKey("gps_interval_minutes")
        val MESSAGE_EXPIRATION_DAYS = intPreferencesKey("message_expiration_days")

        val PINNED_CHAT_PARTNER_IDS = stringSetPreferencesKey("pinned_chat_partner_ids")
        val DELETED_CONVERSATIONS_JSON = stringPreferencesKey("deleted_conversations_json")
        val DELETED_MESSAGE_IDS = stringSetPreferencesKey("deleted_message_ids")
        val COACH_MARKS_COMPLETED = booleanPreferencesKey("coach_marks_completed")
    }

    private fun getPersistentHardwareId(): String {
        val rawId = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        } catch (_: Exception) {
            null
        }
        val fallback = if (!rawId.isNullOrBlank() && rawId != "9774d56d682e549c") {
            rawId
        } else {
            "${Build.MANUFACTURER}_${Build.MODEL}_${Build.FINGERPRINT}"
        }
        val hashBytes = MessageDigest.getInstance("SHA-256").digest(fallback.toByteArray(Charsets.UTF_8))
        val hex = hashBytes.joinToString("") { "%02X".format(it) }
        return "FC-${hex.take(8)}"
    }

    val userProfileFlow: Flow<UserProfile> = context.dataStore.data.map { preferences ->
        val persistentUid = preferences[PreferencesKeys.USER_ID] ?: getPersistentHardwareId()
        val storedName = preferences[PreferencesKeys.USER_NAME]
        val name = if (!storedName.isNullOrBlank()) storedName.trim() else "User_${persistentUid.takeLast(4)}"
        val storedUsername = preferences[PreferencesKeys.USERNAME]
        val rawUsername = if (!storedUsername.isNullOrBlank()) storedUsername.trim() else "@user_${persistentUid.takeLast(4).lowercase()}"
        val username = if (rawUsername.startsWith("@")) rawUsername else "@$rawUsername"
        val photoUrl = preferences[PreferencesKeys.PHOTO_URL]
        UserProfile(id = persistentUid, name = name, username = username, photoUrl = photoUrl)
    }

    val isOnboardingCompletedFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.ONBOARDING_COMPLETED] ?: false
    }

    val hasPaidSubscriptionFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.IS_PREMIUM] ?: false
    }

    val rewardedProExpiryMsFlow: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.REWARDED_PRO_EXPIRY_MS] ?: 0L
    }

    val isPremiumFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        val paid = preferences[PreferencesKeys.IS_PREMIUM] ?: false
        val passExpiry = preferences[PreferencesKeys.REWARDED_PRO_EXPIRY_MS] ?: 0L
        paid || passExpiry > System.currentTimeMillis()
    }

    val premiumPlanIdFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.PREMIUM_PLAN_ID]
    }

    private fun currentLocalDayKey(): Int {
        val cal = java.util.Calendar.getInstance()
        return cal.get(java.util.Calendar.YEAR) * 10000 +
            (cal.get(java.util.Calendar.MONTH) + 1) * 100 +
            cal.get(java.util.Calendar.DAY_OF_MONTH)
    }

    val rewardedDailyUsedFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        val today = currentLocalDayKey()
        val storedDay = preferences[PreferencesKeys.REWARDED_DAILY_DAY] ?: 0
        if (storedDay == today) {
            (preferences[PreferencesKeys.REWARDED_DAILY_COUNT] ?: 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    suspend fun grantRewardedProPass(durationMs: Long) {
        context.dataStore.edit { preferences ->
            val now = System.currentTimeMillis()
            val currentExpiry = preferences[PreferencesKeys.REWARDED_PRO_EXPIRY_MS] ?: 0L
            val base = maxOf(now, currentExpiry)
            preferences[PreferencesKeys.REWARDED_PRO_EXPIRY_MS] = base + durationMs

            val today = currentLocalDayKey()
            val storedDay = preferences[PreferencesKeys.REWARDED_DAILY_DAY] ?: 0
            val nextCount = if (storedDay == today) {
                (preferences[PreferencesKeys.REWARDED_DAILY_COUNT] ?: 0) + 1
            } else {
                1
            }
            preferences[PreferencesKeys.REWARDED_DAILY_DAY] = today
            preferences[PreferencesKeys.REWARDED_DAILY_COUNT] = nextCount
        }
    }

    suspend fun setPremium(isPremium: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_PREMIUM] = isPremium
            if (!isPremium) {
                preferences.remove(PreferencesKeys.PREMIUM_PLAN_ID)
            }
        }
    }

    suspend fun setPremiumPlan(isPremium: Boolean, planId: String?) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_PREMIUM] = isPremium
            if (isPremium && !planId.isNullOrBlank()) {
                preferences[PreferencesKeys.PREMIUM_PLAN_ID] = planId
            } else if (!isPremium) {
                preferences.remove(PreferencesKeys.PREMIUM_PLAN_ID)
            }
        }
    }

    val isPowerSaverEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.POWER_SAVER_ENABLED] ?: false
    }

    val appLockEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.APP_LOCK_ENABLED] ?: false
    }

    val darkModePrefFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DARK_MODE_PREF] ?: "LIGHT"
    }

    val appLanguageFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.APP_LANGUAGE] ?: "SYSTEM"
    }

    val notifPublicEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.NOTIF_PUBLIC_ENABLED] ?: true
    }

    val notifPrivateEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.NOTIF_PRIVATE_ENABLED] ?: true
    }

    val notifSoundEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.NOTIF_SOUND_ENABLED] ?: true
    }

    val meshTransmitPowerFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.MESH_TRANSMIT_POWER] ?: "HIGH"
    }

    val meshBatteryModeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.MESH_BATTERY_MODE] ?: "BALANCED"
    }

    val autoResponderMessageFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AUTO_RESPONDER_MESSAGE]
    }

    val autoGpsBroadcastFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AUTO_GPS_BROADCAST] ?: false
    }
    
    val showOnMapEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.SHOW_ON_MAP_ENABLED] ?: true
    }

    val gpsIntervalMinutesFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.GPS_INTERVAL_MINUTES] ?: 5
    }

    val messageExpirationDaysFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.MESSAGE_EXPIRATION_DAYS] ?: 7
    }

    val pinnedChatPartnerIdsFlow: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.PINNED_CHAT_PARTNER_IDS] ?: emptySet()
    }

    val deletedConversationsMapFlow: Flow<Map<String, Long>> = context.dataStore.data.map { preferences ->
        val raw = preferences[PreferencesKeys.DELETED_CONVERSATIONS_JSON] ?: ""
        parseDeletedConversationsMap(raw)
    }

    val isCoachMarksCompletedFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.COACH_MARKS_COMPLETED] ?: false
    }

    suspend fun setCoachMarksCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.COACH_MARKS_COMPLETED] = completed
        }
    }

    suspend fun setPowerSaverEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.POWER_SAVER_ENABLED] = enabled
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.APP_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setDarkModePref(pref: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DARK_MODE_PREF] = pref
        }
    }

    suspend fun setAppLanguage(languageCode: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.APP_LANGUAGE] = languageCode
        }
    }

    suspend fun setNotifPublicEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIF_PUBLIC_ENABLED] = enabled
        }
    }

    suspend fun setNotifPrivateEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIF_PRIVATE_ENABLED] = enabled
        }
    }

    suspend fun setNotifSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIF_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setMeshTransmitPower(power: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MESH_TRANSMIT_POWER] = power
        }
    }

    suspend fun setMeshBatteryMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MESH_BATTERY_MODE] = mode
        }
    }

    suspend fun setAutoResponderMessage(message: String?) {
        context.dataStore.edit { preferences ->
            if (message.isNullOrBlank()) {
                preferences.remove(PreferencesKeys.AUTO_RESPONDER_MESSAGE)
            } else {
                preferences[PreferencesKeys.AUTO_RESPONDER_MESSAGE] = message
            }
        }
    }

    suspend fun setAutoGpsBroadcast(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.AUTO_GPS_BROADCAST] = enabled
        }
    }

    suspend fun setShowOnMapEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SHOW_ON_MAP_ENABLED] = enabled
        }
    }

    suspend fun setGpsIntervalMinutes(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.GPS_INTERVAL_MINUTES] = minutes
        }
    }

    suspend fun setMessageExpirationDays(days: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MESSAGE_EXPIRATION_DAYS] = days
        }
    }

    suspend fun togglePinChat(partnerId: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.PINNED_CHAT_PARTNER_IDS] ?: emptySet()
            if (current.contains(partnerId)) {
                preferences[PreferencesKeys.PINNED_CHAT_PARTNER_IDS] = current - partnerId
            } else {
                preferences[PreferencesKeys.PINNED_CHAT_PARTNER_IDS] = current + partnerId
            }
        }
    }

    val deletedMessageIdsFlow: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DELETED_MESSAGE_IDS] ?: emptySet()
    }

    suspend fun recordDeletedMessageId(messageId: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.DELETED_MESSAGE_IDS] ?: emptySet()
            preferences[PreferencesKeys.DELETED_MESSAGE_IDS] = current + messageId
        }
    }

    suspend fun recordDeletedConversation(partnerId: String, timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit { preferences ->
            val raw = preferences[PreferencesKeys.DELETED_CONVERSATIONS_JSON] ?: ""
            val currentMap = parseDeletedConversationsMap(raw).toMutableMap()
            currentMap[partnerId] = timestamp
            preferences[PreferencesKeys.DELETED_CONVERSATIONS_JSON] = serializeDeletedConversationsMap(currentMap)
        }
    }

    private fun parseDeletedConversationsMap(raw: String): Map<String, Long> {
        if (raw.isBlank()) return emptyMap()
        return try {
            raw.split(",").mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val partnerId = parts[0]
                    val ts = parts[1].toLongOrNull()
                    if (partnerId.isNotBlank() && ts != null) partnerId to ts else null
                } else null
            }.toMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeDeletedConversationsMap(map: Map<String, Long>): String {
        return map.entries.joinToString(",") { "${it.key}:${it.value}" }
    }

    suspend fun saveUserProfile(name: String, username: String, photoUrl: String? = null, userId: String? = null) {
        val persistentUid = if (!userId.isNullOrBlank()) userId else getPersistentHardwareId()
        val cleanName = name.trim()
        val cleanUsername = username.trim()
        val formattedUsername = if (cleanUsername.isBlank()) "" else if (cleanUsername.startsWith("@")) cleanUsername else "@$cleanUsername"
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_ID] = persistentUid
            if (cleanName.isNotBlank()) {
                preferences[PreferencesKeys.USER_NAME] = cleanName
            }
            if (formattedUsername.isNotBlank()) {
                preferences[PreferencesKeys.USERNAME] = formattedUsername
            }
            if (!photoUrl.isNullOrBlank()) {
                preferences[PreferencesKeys.PHOTO_URL] = photoUrl
            } else if (photoUrl == "") {
                preferences.remove(PreferencesKeys.PHOTO_URL)
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun clearAllPreferences(preserveUserId: Boolean = true) {
        context.dataStore.edit { preferences ->
            val currentUid = if (preserveUserId) preferences[PreferencesKeys.USER_ID] else null
            preferences.clear()
            if (currentUid != null) {
                preferences[PreferencesKeys.USER_ID] = currentUid
            }
        }
    }
}
