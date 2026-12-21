package com.visentastudio.fichat.ui.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Onboarding : Screen("onboarding")
    object Main : Screen("main")
    object ContactList : Screen("contact_list")
    object OfflineAiChat : Screen("offline_ai_chat")
    object PrivateChat : Screen("private_chat/{contactId}/{contactName}") {
        fun createRoute(contactId: String, contactName: String) = "private_chat/$contactId/$contactName"
    }
}
