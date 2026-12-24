package com.visentastudio.fichat.ui.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Onboarding : Screen("onboarding")
    object Main : Screen("main")
    object ContactList : Screen("contact_list")
    object OfflineAiChat : Screen("offline_ai_chat")
    object PublicChat : Screen("public_chat/{isCloud}") {
        fun createRoute(isCloud: Boolean): String = "public_chat/$isCloud"
    }
    object PrivateChat : Screen("private_chat/{contactId}/{contactName}") {
        fun createRoute(contactId: String, contactName: String): String {
            val safeId = android.net.Uri.encode(contactId.trim())
            val safeName = android.net.Uri.encode(contactName.ifBlank { "User" })
            return "private_chat/$safeId/$safeName"
        }
    }
}
