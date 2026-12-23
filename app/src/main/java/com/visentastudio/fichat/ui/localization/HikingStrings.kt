package com.visentastudio.fichat.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf

data class HikingStrings(
    val sectionHiking: String,
    // Row titles & subtitles
    val toolWhistleTitle: String,
    val toolWhistleSubtitle: String,
    val toolPackingTitle: String,
    val toolPackingSubtitle: String,
    val toolCheckInTitle: String,
    val toolCheckInSubtitleIdle: String,
    val toolCheckInSubtitleActive: (String) -> String,
    val toolPlannerTitle: String,
    val toolPlannerSubtitle: String,
    val toolNightVisionTitle: String,
    val toolNightVisionSubtitle: String,
    val toolHikeLogTitle: String,
    val toolHikeLogSubtitle: (Int) -> String,

    // Emergency Whistle
    val whistleTitle: String,
    val whistleSubtitle: String,
    val whistleModeSos: String,
    val whistleModeContinuous: String,
    val whistlePlay: String,
    val whistleStop: String,
    val whistleNote: String,

    // Packing List
    val packingTitle: String,
    val packingProgress: (Int, Int) -> String,
    val packingAddHint: String,
    val packingAddButton: String,
    val packingResetChecks: String,
    val packingDefaults: List<String>,

    // Safety Check-In Timer
    val checkInTitle: String,
    val checkInDesc: String,
    val checkInIntervalLabel: String,
    val checkInMinutesOption: (Int) -> String,
    val checkInAutoSosLabel: String,
    val checkInStart: String,
    val checkInStop: String,
    val checkInImSafe: String,
    val checkInSafeToast: String,
    val checkInExpiredTitle: String,
    val checkInAlertSentToast: String,
    val checkInRemainingLabel: String,

    // Hike Planner
    val plannerTitle: String,
    val plannerDistanceLabel: String,
    val plannerElevationLabel: String,
    val plannerStartHourLabel: String,
    val plannerSunsetHourLabel: String,
    val plannerHotWeatherLabel: String,
    val plannerAscentLabel: String,
    val plannerRoundTripLabel: String,
    val plannerWaterLabel: String,
    val plannerTurnaroundLabel: String,
    val plannerSunsetWarning: String,
    val plannerDurationFormat: (Int, Int) -> String,
    val plannerWaterFormat: (String) -> String,

    // Night Vision Red Light
    val nightTitle: String,
    val nightHint: String,
    val nightLevelLow: String,
    val nightLevelMed: String,
    val nightLevelHigh: String,
    val nightBrightnessLabel: String,
    val nightClose: String,

    // Hike Log
    val logTitle: String,
    val logSummary: (Int, String, Int) -> String,
    val logEmpty: String,
    val logAddButton: String,
    val logTrailNameLabel: String,
    val logDistanceLabel: String,
    val logMaxElevLabel: String,
    val logDurationLabel: String,
    val logNotesLabel: String,
    val logSave: String,
    val logSavedToast: String
)

val LocalHikingStrings = staticCompositionLocalOf {
    hikingStringsFor("en")
}

fun hikingStringsFor(languageCode: String): HikingStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> hikingStringsId
        "ms" -> hikingStringsMs
        "es" -> hikingStringsEs
        "pt" -> hikingStringsPt
        "fr" -> hikingStringsFr
        "de" -> hikingStringsDe
        "ru" -> hikingStringsRu
        "tr" -> hikingStringsTr
        "zh" -> hikingStringsZh
        "ja" -> hikingStringsJa
        "ko" -> hikingStringsKo
        "th" -> hikingStringsTh
        "vi" -> hikingStringsVi
        "hi" -> hikingStringsHi
        "ar" -> hikingStringsAr
        else -> hikingStringsEn
    }
}
