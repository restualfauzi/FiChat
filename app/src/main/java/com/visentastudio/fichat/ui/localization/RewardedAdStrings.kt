package com.visentastudio.fichat.ui.localization

data class RewardedAdStrings(
    val watchAdCta: String,
    val watchAdLoading: String,
    val watchAdSubtitle: String,
    val rewardEarnedToast: String,
    val adUnavailableToast: String,
    val adFailedToast: String,
    val rewardedPassActiveLabel: String,
    val extendPassCta: String,
    val dailyLimitReached: String,
    val dailyLimitToast: String,
    val orDivider: String
) {
    fun formatRemaining(remainingMs: Long): String {
        val totalMinutes = (remainingMs / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }

    fun quotaLine(remaining: Int, max: Int, languageCode: String): String {
        return when (LanguageManager.resolveEffectiveCode(languageCode)) {
            "id" -> "Sisa hari ini: $remaining/$max • $watchAdSubtitle"
            "ms" -> "Baki hari ini: $remaining/$max • $watchAdSubtitle"
            else -> "Left today: $remaining/$max • $watchAdSubtitle"
        }
    }
}

fun rewardedAdStringsFor(languageCode: String): RewardedAdStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> RewardedAdStrings(
            watchAdCta = "Tonton Iklan • Gratis 2 Jam Pro",
            watchAdLoading = "Menyiapkan iklan...",
            watchAdSubtitle = "Opsional. Tidak ada pop-up & SOS/Mesh tetap gratis.",
            rewardEarnedToast = "FiChat Pro Pass aktif selama 2 jam!",
            adUnavailableToast = "Iklan belum tersedia (cek koneksi internet). Coba lagi sebentar.",
            adFailedToast = "Gagal menampilkan iklan. Silakan coba lagi.",
            rewardedPassActiveLabel = "Pro Pass Iklan Aktif",
            extendPassCta = "Tonton Iklan • +2 Jam",
            dailyLimitReached = "Batas harian tercapai (coba lagi besok)",
            dailyLimitToast = "Batas 2x iklan hari ini sudah tercapai. Coba lagi besok atau berlangganan Pro.",
            orDivider = "ATAU"
        )
        "ms" -> RewardedAdStrings(
            watchAdCta = "Tonton Iklan • Percuma 2 Jam Pro",
            watchAdLoading = "Menyediakan iklan...",
            watchAdSubtitle = "Pilihan. Tiada pop-up & SOS/Mesh kekal percuma.",
            rewardEarnedToast = "FiChat Pro Pass aktif selama 2 jam!",
            adUnavailableToast = "Iklan belum tersedia (semak sambungan internet). Cuba sebentar lagi.",
            adFailedToast = "Gagal memaparkan iklan. Sila cuba lagi.",
            rewardedPassActiveLabel = "Pro Pass Iklan Aktif",
            extendPassCta = "Tonton Iklan • +2 Jam",
            dailyLimitReached = "Had harian dicapai (cuba lagi esok)",
            dailyLimitToast = "Had 2x iklan hari ini telah dicapai. Cuba lagi esok atau langgan Pro.",
            orDivider = "ATAU"
        )
        else -> RewardedAdStrings(
            watchAdCta = "Watch Ad • Free 2h Pro Pass",
            watchAdLoading = "Loading ad...",
            watchAdSubtitle = "Optional. No pop-up ads & offline SOS/Mesh stays free.",
            rewardEarnedToast = "FiChat Pro Pass unlocked for 2 hours!",
            adUnavailableToast = "Ad isn't ready yet (check internet connection). Please try again shortly.",
            adFailedToast = "Couldn't show ad. Please try again.",
            rewardedPassActiveLabel = "Rewarded Pro Pass Active",
            extendPassCta = "Watch Ad • +2h Pass",
            dailyLimitReached = "Daily limit reached (try again tomorrow)",
            dailyLimitToast = "You've reached today's 2-ad limit. Try again tomorrow or subscribe to Pro.",
            orDivider = "OR"
        )
    }
}
