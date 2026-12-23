package com.visentastudio.fichat.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf

data class ProFeaturesStrings(
    val sectionProSuite: String,
    // Row titles & subtitles
    val rowGpxTitle: String,
    val rowGpxSubtitle: (Int) -> String,
    val rowMedicalTitle: String,
    val rowMedicalSubtitle: String,
    val rowRepeaterTitle: String,
    val rowRepeaterSubtitleActive: (Int) -> String,
    val rowRepeaterSubtitleIdle: String,
    val rowThemesTitle: String,
    val rowThemesSubtitle: String,
    val rowVaultTitle: String,
    val rowVaultSubtitle: (Int) -> String,
    val exportShareButton: String,
    // GPX Dialog
    val gpxTitle: String,
    val gpxDesc: String,
    val gpxImportButton: String,
    val gpxSaveCurrentButton: String,
    val gpxRouteNameHint: String,
    val gpxEmpty: String,
    val gpxImportedToast: (String, Int) -> String,
    val gpxImportFailedToast: String,
    val gpxSavedToast: String,
    val gpxPointsLabel: (Int) -> String,
    // Medical ID Dialog
    val medTitle: String,
    val medDesc: String,
    val medBloodTypeLabel: String,
    val medAllergiesLabel: String,
    val medEmergencyContactLabel: String,
    val medCustomSosLabel: String,
    val medIncludeToggle: String,
    val medSave: String,
    val medSavedToast: String,
    // Repeater & Scheduled Broadcast
    val repTitle: String,
    val repDesc: String,
    val repEnableToggle: String,
    val repIntervalLabel: String,
    val repMinutesOption: (Int) -> String,
    val repMessageLabel: String,
    val repSendNow: String,
    val repSentToast: String,
    val repDefaultMessage: String,
    // Theme Picker
    val themeDialogTitle: String,
    val themeFreeGroup: String,
    val themeProGroup: String,
    val themeAmoled: String,
    val themeTacticalOlive: String,
    val themeSlateNight: String,
    // Chat Vault
    val vaultTitle: String,
    val vaultDesc: String,
    val vaultEmpty: String,
    val vaultLockAction: String,
    val vaultUnlockAction: String,
    val vaultLockedToast: String,
    val vaultUnlockedToast: String,
    val vaultAuthTitle: String,
    val vaultShowProBadge: String,
    // Shared Pro badge & common
    val proGateNotice: String,
    val close: String
)

val LocalProFeaturesStrings = staticCompositionLocalOf {
    proFeaturesStringsFor("en")
}

fun proFeaturesStringsFor(languageCode: String): ProFeaturesStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> proFeaturesStringsId
        "ms" -> proFeaturesStringsMs
        "es" -> proFeaturesStringsEs
        "pt" -> proFeaturesStringsPt
        "fr" -> proFeaturesStringsFr
        "de" -> proFeaturesStringsDe
        "ru" -> proFeaturesStringsRu
        "tr" -> proFeaturesStringsTr
        "zh" -> proFeaturesStringsZh
        "ja" -> proFeaturesStringsJa
        "ko" -> proFeaturesStringsKo
        "th" -> proFeaturesStringsTh
        "vi" -> proFeaturesStringsVi
        "hi" -> proFeaturesStringsHi
        "ar" -> proFeaturesStringsAr
        else -> proFeaturesStringsEn
    }
}
