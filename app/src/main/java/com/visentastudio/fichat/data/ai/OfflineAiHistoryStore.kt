package com.visentastudio.fichat.data.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class OfflineAiRole {
    USER,
    ASSISTANT
}

data class OfflineAiMessage(
    val id: String,
    val role: OfflineAiRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val modelName: String? = null,
    val isStreaming: Boolean = false
)

data class OfflineAiChatSession(
    val id: String,
    val title: String,
    val messages: List<OfflineAiMessage>,
    val updatedAt: Long = System.currentTimeMillis(),
    val modelName: String? = null
)

enum class OfflineAiBackendChoice {
    GPU,
    CPU
}

class OfflineAiHistoryStore(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val legacyHistoryFile = File(context.filesDir, LEGACY_HISTORY_FILE_NAME)
    private val sessionsFile = File(context.filesDir, SESSIONS_FILE_NAME)

    fun getLastSelectedModelId(): String? = prefs.getString(KEY_LAST_MODEL_ID, null)

    fun setLastSelectedModelId(modelId: String?) {
        prefs.edit().putString(KEY_LAST_MODEL_ID, modelId).apply()
    }

    fun getPreferredBackend(): OfflineAiBackendChoice {
        val currentVersion = prefs.getInt(KEY_BACKEND_POLICY_VERSION, 1)
        if (currentVersion < BACKEND_POLICY_VERSION) {
            prefs.edit()
                .putInt(KEY_BACKEND_POLICY_VERSION, BACKEND_POLICY_VERSION)
                .putString(KEY_BACKEND, OfflineAiBackendChoice.GPU.name)
                .apply()
            return OfflineAiBackendChoice.GPU
        }
        val raw = prefs.getString(KEY_BACKEND, OfflineAiBackendChoice.GPU.name)
        return runCatching { OfflineAiBackendChoice.valueOf(raw ?: OfflineAiBackendChoice.GPU.name) }
            .getOrDefault(OfflineAiBackendChoice.GPU)
    }

    fun setPreferredBackend(choice: OfflineAiBackendChoice) {
        prefs.edit()
            .putInt(KEY_BACKEND_POLICY_VERSION, BACKEND_POLICY_VERSION)
            .putString(KEY_BACKEND, choice.name)
            .apply()
    }

    fun loadSessions(): List<OfflineAiChatSession> {
        if (sessionsFile.exists()) {
            val parsed = parseSessionsFile()
            if (parsed.isNotEmpty()) return parsed
        }
        // Seamless one-time migration from legacy single-session history file
        val legacyMessages = loadLegacyMessages()
        if (legacyMessages.isNotEmpty()) {
            val migrated = listOf(
                OfflineAiChatSession(
                    id = UUID.randomUUID().toString(),
                    title = buildSessionTitle(legacyMessages),
                    messages = legacyMessages,
                    updatedAt = legacyMessages.last().timestamp,
                    modelName = legacyMessages.lastOrNull { it.role == OfflineAiRole.ASSISTANT }?.modelName
                )
            )
            saveSessions(migrated)
            runCatching { legacyHistoryFile.delete() }
            return migrated
        }
        return emptyList()
    }

    fun saveSessions(sessions: List<OfflineAiChatSession>) {
        try {
            val root = JSONArray()
            sessions
                .map { session ->
                    session.copy(
                        messages = session.messages
                            .filter { !it.isStreaming && it.content.isNotBlank() }
                            .takeLast(MAX_SAVED_MESSAGES_PER_SESSION)
                    )
                }
                .filter { it.messages.isNotEmpty() }
                .sortedByDescending { it.updatedAt }
                .take(MAX_SAVED_SESSIONS)
                .forEach { session ->
                    val msgArray = JSONArray()
                    session.messages.forEach { msg ->
                        msgArray.put(
                            JSONObject().apply {
                                put("id", msg.id)
                                put("role", msg.role.name)
                                put("content", msg.content)
                                put("timestamp", msg.timestamp)
                                put("modelName", msg.modelName ?: "")
                            }
                        )
                    }
                    root.put(
                        JSONObject().apply {
                            put("id", session.id)
                            put("title", session.title)
                            put("updatedAt", session.updatedAt)
                            put("modelName", session.modelName ?: "")
                            put("messages", msgArray)
                        }
                    )
                }
            sessionsFile.writeText(root.toString())
        } catch (_: Exception) {
            // Ignore persistence write error to avoid disrupting chat
        }
    }

    private fun parseSessionsFile(): List<OfflineAiChatSession> {
        return try {
            val root = JSONArray(sessionsFile.readText())
            buildList {
                for (i in 0 until root.length()) {
                    val obj = root.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val msgArray = obj.optJSONArray("messages") ?: JSONArray()
                    val messages = parseMessagesArray(msgArray)
                    if (messages.isEmpty()) continue
                    val title = obj.optString("title").takeIf { it.isNotBlank() }
                        ?: buildSessionTitle(messages)
                    add(
                        OfflineAiChatSession(
                            id = id,
                            title = title,
                            messages = messages,
                            updatedAt = obj.optLong("updatedAt", messages.last().timestamp),
                            modelName = obj.optString("modelName").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun loadLegacyMessages(): List<OfflineAiMessage> {
        if (!legacyHistoryFile.exists()) return emptyList()
        return try {
            parseMessagesArray(JSONArray(legacyHistoryFile.readText()))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseMessagesArray(array: JSONArray): List<OfflineAiMessage> {
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val role = runCatching { OfflineAiRole.valueOf(obj.optString("role")) }
                    .getOrNull() ?: continue
                add(
                    OfflineAiMessage(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        role = role,
                        content = obj.optString("content"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        modelName = obj.optString("modelName").takeIf { it.isNotBlank() },
                        isStreaming = false
                    )
                )
            }
        }
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        runCatching { if (legacyHistoryFile.exists()) legacyHistoryFile.delete() }
        runCatching { if (sessionsFile.exists()) sessionsFile.delete() }
    }

    companion object {
        private const val PREFS_NAME = "offline_ai_prefs"
        private const val KEY_LAST_MODEL_ID = "last_model_id"
        private const val KEY_BACKEND = "preferred_backend"
        private const val KEY_BACKEND_POLICY_VERSION = "preferred_backend_policy_version"
        private const val BACKEND_POLICY_VERSION = 2
        private const val LEGACY_HISTORY_FILE_NAME = "offline_ai_chat_history.json"
        private const val SESSIONS_FILE_NAME = "offline_ai_chat_sessions.json"
        private const val MAX_SAVED_MESSAGES_PER_SESSION = 80
        private const val MAX_SAVED_SESSIONS = 30

        fun buildSessionTitle(messages: List<OfflineAiMessage>): String {
            val firstPrompt = messages.firstOrNull { it.role == OfflineAiRole.USER }?.content?.trim()
                ?.replace(Regex("\\s+"), " ")
                ?: return "Chat Baru"
            return if (firstPrompt.length > 44) firstPrompt.take(44).trimEnd() + "…" else firstPrompt
        }
    }
}
