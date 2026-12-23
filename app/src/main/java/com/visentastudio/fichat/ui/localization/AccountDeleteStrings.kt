package com.visentastudio.fichat.ui.localization

data class AccountDeleteFeedbackStrings(
    val deletingProgress: String,
    val requiresRecentLogin: String,
    val networkError: String,
    val genericFailed: String
)

fun accountDeleteFeedbackFor(languageCode: String): AccountDeleteFeedbackStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Menghapus akun & data...",
            requiresRecentLogin = "Demi keamanan, silakan keluar lalu masuk kembali sebelum menghapus akun.",
            networkError = "Tidak ada koneksi internet. Gagal menghapus akun dari server, data lokal tetap aman.",
            genericFailed = "Gagal menghapus akun dari server. Silakan coba lagi."
        )
        "ms" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Memadam akaun & data...",
            requiresRecentLogin = "Demi keselamatan, sila log keluar kemudian log masuk semula sebelum memadam akaun.",
            networkError = "Tiada sambungan internet. Gagal memadam akaun daripada pelayan, data tempatan dikekalkan.",
            genericFailed = "Gagal memadam akaun daripada pelayan. Sila cuba lagi."
        )
        else -> AccountDeleteFeedbackStrings(
            deletingProgress = "Deleting account & data...",
            requiresRecentLogin = "For security, please sign out and sign back in before deleting your account.",
            networkError = "No internet connection. Could not delete account from server; local data was kept safe.",
            genericFailed = "Failed to delete account from server. Please try again."
        )
    }
}
