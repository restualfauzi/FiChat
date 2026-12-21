package com.visentastudio.fichat.ui.subscription

import com.visentastudio.fichat.data.billing.SubscriptionPlan
import java.util.Locale

data class SubscriptionStrings(
    val brandTitle: String,
    val brandSubtitle: String,
    val activeTitle: String,
    val activeSubtitle: String,
    val proBadge: String,
    val lockedLabel: String,
    val unlockWithPro: String,
    val plan1Month: String,
    val plan3Months: String,
    val plan1Year: String,
    val perMonthSuffix: String,
    val per3MonthsSuffix: String,
    val perYearSuffix: String,
    val saveBadge: (Int) -> String,
    val bestValueBadge: String,
    val subscribeCta: String,
    val restorePurchases: String,
    val manageInPlayStore: String,
    val playStoreDisclaimer: String,
    val playNotConfiguredError: String,
    val restoreSuccess: String,
    val restoreNoneFound: String,
    val freeLimitHistoryNotice: String,
    val benefitsTitle: String,
    val benefits: List<Pair<String, String>>,
    val profileCardFreeTitle: String,
    val profileCardFreeSubtitle: String,
    val profileCardUpgradeCta: String,
    val profileCardActiveSubtitle: (String) -> String,
    val closeContentDescription: String,
    val useIdrFallback: Boolean
)

fun subscriptionStringsFor(languageCode: String): SubscriptionStrings {
    val resolved = if (languageCode.equals("system", ignoreCase = true) || languageCode.isBlank()) {
        Locale.getDefault().language.lowercase(Locale.ROOT)
    } else {
        languageCode.lowercase(Locale.ROOT)
    }

    return when {
        resolved.startsWith("id") || resolved.startsWith("in") -> SubscriptionStrings(
            brandTitle = "FiChat Pro",
            brandSubtitle = "Buka semua fitur AI offline premium, radio taktis, dan keamanan lanjutan.",
            activeTitle = "FiChat Pro Aktif",
            activeSubtitle = "Semua fitur premium & model AI offline sudah terbuka di perangkat ini.",
            proBadge = "PRO",
            lockedLabel = "Pro",
            unlockWithPro = "Buka Pro",
            plan1Month = "1 Bulan",
            plan3Months = "3 Bulan",
            plan1Year = "1 Tahun",
            perMonthSuffix = "/ bulan",
            per3MonthsSuffix = "/ 3 bulan",
            perYearSuffix = "/ tahun",
            saveBadge = { "Hemat $it%" },
            bestValueBadge = "Paling Hemat",
            subscribeCta = "Langganan Sekarang",
            restorePurchases = "Pulihkan Pembelian",
            manageInPlayStore = "Kelola di Google Play",
            playStoreDisclaimer = "Pembayaran ditagih melalui akun Google Play dan diperpanjang otomatis kecuali dibatalkan minimal 24 jam sebelum periode berakhir. Status Pro tetap aktif saat offline.",
            playNotConfiguredError = "Paket langganan belum tersedia di Google Play untuk build ini. Pastikan Product ID \"fichat_pro\" (base plan: fichat-pro-1m, fichat-pro-3m, fichat-pro-1y) sudah aktif di Play Console.",
            restoreSuccess = "Langganan FiChat Pro berhasil dipulihkan.",
            restoreNoneFound = "Tidak ada langganan FiChat Pro aktif di akun Google Play ini.",
            freeLimitHistoryNotice = "Paket gratis menyimpan hingga 3 sesi chat AI. Upgrade ke FiChat Pro untuk riwayat tanpa batas.",
            benefitsTitle = "Yang Kamu Dapatkan di Pro",
            benefits = listOf(
                "Semua Model AI Offline" to "Buka Gemma, DeepSeek, Llama, Mistral, Phi & akselerasi GPU",
                "Walkie-Talkie & LoRa Radio" to "Interkom suara PTT offline & jembatan transceiver LoRa jarak jauh",
                "Privasi & Keamanan Maksimal" to "Kunci Biometrik, Pesan Hancur Otomatis, dan Auto-Responder",
                "Kirim File & Riwayat AI Tanpa Batas" to "Kirim dokumen tanpa batas & simpan semua sesi FiChat Assistance"
            ),
            profileCardFreeTitle = "Upgrade ke FiChat Pro",
            profileCardFreeSubtitle = "1 Bulan • 3 Bulan • 1 Tahun — Buka semua model AI, Radio & Keamanan",
            profileCardUpgradeCta = "Lihat Paket",
            profileCardActiveSubtitle = { planLabel -> "Paket aktif: $planLabel • Semua fitur terbuka" },
            closeContentDescription = "Tutup",
            useIdrFallback = true
        )

        resolved.startsWith("ms") -> SubscriptionStrings(
            brandTitle = "FiChat Pro",
            brandSubtitle = "Buka semua model AI luar talian, radio taktikal dan privasi lanjutan.",
            activeTitle = "FiChat Pro Aktif",
            activeSubtitle = "Semua ciri premium dan model AI luar talian telah dibuka.",
            proBadge = "PRO",
            lockedLabel = "Pro",
            unlockWithPro = "Buka Pro",
            plan1Month = "1 Bulan",
            plan3Months = "3 Bulan",
            plan1Year = "1 Tahun",
            perMonthSuffix = "/ bulan",
            per3MonthsSuffix = "/ 3 bulan",
            perYearSuffix = "/ tahun",
            saveBadge = { "Jimat $it%" },
            bestValueBadge = "Nilai Terbaik",
            subscribeCta = "Langgan Sekarang",
            restorePurchases = "Pulihkan Pembelian",
            manageInPlayStore = "Urus di Google Play",
            playStoreDisclaimer = "Bayaran dicaj melalui Google Play dan diperbaharui secara automatik kecuali dibatalkan sekurang-kurangnya 24 jam sebelum tempoh tamat.",
            playNotConfiguredError = "Pelan langganan belum tersedia di Google Play untuk binaan ini. Aktifkan produk \"fichat_pro\" di Google Play Console.",
            restoreSuccess = "Langganan FiChat Pro berjaya dipulihkan.",
            restoreNoneFound = "Tiada langganan FiChat Pro aktif pada akaun Google Play ini.",
            freeLimitHistoryNotice = "Pelan percuma menyimpan sehingga 3 sesi sembang AI. Naik taraf ke FiChat Pro untuk sejarah tanpa had.",
            benefitsTitle = "Termasuk dalam FiChat Pro",
            benefits = listOf(
                "Semua Model AI Luar Talian" to "Akses Gemma, DeepSeek, Llama, Mistral, Phi & tetapan GPU",
                "Walkie-Talkie & Radio LoRa" to "Interkom suara PTT luar talian & jambatan radio LoRa jarak jauh",
                "Privasi & Keselamatan Lanjutan" to "Kunci Biometrik, Mesej Padam Automatik & Auto-Balas",
                "Fail & Sejarah AI Tanpa Had" to "Hantar dokumen tanpa had dan simpan semua sesi AI"
            ),
            profileCardFreeTitle = "Naik Taraf ke FiChat Pro",
            profileCardFreeSubtitle = "1 Bulan • 3 Bulan • 1 Tahun — Buka semua ciri premium",
            profileCardUpgradeCta = "Lihat Pelan",
            profileCardActiveSubtitle = { planLabel -> "Pelan aktif: $planLabel • Semua ciri dibuka" },
            closeContentDescription = "Tutup",
            useIdrFallback = false
        )

        else -> SubscriptionStrings(
            brandTitle = "FiChat Pro",
            brandSubtitle = "Unlock all offline AI models, tactical radio tools, and advanced privacy.",
            activeTitle = "FiChat Pro Active",
            activeSubtitle = "All premium features and offline AI models are unlocked on this device.",
            proBadge = "PRO",
            lockedLabel = "Pro",
            unlockWithPro = "Unlock Pro",
            plan1Month = "1 Month",
            plan3Months = "3 Months",
            plan1Year = "1 Year",
            perMonthSuffix = "/ month",
            per3MonthsSuffix = "/ 3 months",
            perYearSuffix = "/ year",
            saveBadge = { "Save $it%" },
            bestValueBadge = "Best Value",
            subscribeCta = "Subscribe Now",
            restorePurchases = "Restore Purchases",
            manageInPlayStore = "Manage in Google Play",
            playStoreDisclaimer = "Payment is billed through Google Play and renews automatically unless canceled at least 24 hours before the current period ends. Pro stays active offline.",
            playNotConfiguredError = "Subscription products are not yet available in Google Play for this build. Activate product \"fichat_pro\" (base plans: fichat-pro-1m, fichat-pro-3m, fichat-pro-1y) in Play Console.",
            restoreSuccess = "FiChat Pro subscription restored.",
            restoreNoneFound = "No active FiChat Pro subscription found on this Google Play account.",
            freeLimitHistoryNotice = "Free plan keeps up to 3 AI chat sessions. Upgrade to FiChat Pro for unlimited history.",
            benefitsTitle = "Included in FiChat Pro",
            benefits = listOf(
                "All Offline AI Models" to "Unlock Gemma, DeepSeek, Llama, Mistral, Phi & GPU acceleration",
                "Walkie-Talkie & LoRa Radio" to "Offline PTT voice intercom & long-range LoRa transceiver bridge",
                "Advanced Privacy & Security" to "Biometric App Lock, Self-Destruct Messages & Auto-Responder",
                "Files & Unlimited AI History" to "Share documents & save unlimited FiChat Assistance sessions"
            ),
            profileCardFreeTitle = "Upgrade to FiChat Pro",
            profileCardFreeSubtitle = "1 Month • 3 Months • 1 Year — Unlock all AI, Radio & Privacy tools",
            profileCardUpgradeCta = "View Plans",
            profileCardActiveSubtitle = { planLabel -> "Active plan: $planLabel • All features unlocked" },
            closeContentDescription = "Close",
            useIdrFallback = false
        )
    }
}

fun SubscriptionPlan.displayTitle(strings: SubscriptionStrings): String = when (this) {
    SubscriptionPlan.MONTHLY -> strings.plan1Month
    SubscriptionPlan.QUARTERLY -> strings.plan3Months
    SubscriptionPlan.YEARLY -> strings.plan1Year
}

fun SubscriptionPlan.periodSuffix(strings: SubscriptionStrings): String = when (this) {
    SubscriptionPlan.MONTHLY -> strings.perMonthSuffix
    SubscriptionPlan.QUARTERLY -> strings.per3MonthsSuffix
    SubscriptionPlan.YEARLY -> strings.perYearSuffix
}

fun SubscriptionPlan.fallbackPrice(strings: SubscriptionStrings): String =
    if (strings.useIdrFallback) fallbackPriceIdr else fallbackPriceUsd
