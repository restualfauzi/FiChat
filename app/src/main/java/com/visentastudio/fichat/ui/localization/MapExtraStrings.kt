package com.visentastudio.fichat.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf

data class MapExtraStrings(
    // Existing hardcoded leftovers
    val youLabel: String,
    val zoomInDesc: String,
    val zoomOutDesc: String,
    val modeDual: String,
    val modeCloud: String,
    val modeMesh: String,
    val dirN: String,
    val dirNE: String,
    val dirE: String,
    val dirSE: String,
    val dirS: String,
    val dirSW: String,
    val dirW: String,
    val dirNW: String,

    // Layer filters & style
    val filterAll: String,
    val filterMesh: String,
    val filterCloud: String,
    val filterSos: String,
    val filterWaypoint: String,
    val styleStandard: String,
    val styleTopo: String,
    val toggleTileStyleDesc: String,
    val privacyVisibleToast: String,
    val privacyHiddenToast: String,
    val privacyToggleDesc: String,

    // Summary & quick actions
    val summarySosCount: (Int) -> String,
    val summaryWaypointsCount: (Int) -> String,
    val actionShareLocation: String,
    val actionSos: String,
    val actionOfflineMap: String,
    val actionWaypoints: String,
    val locationSharedToast: String,
    val locationUnavailableToast: String,

    // Track recording (breadcrumb)
    val trackRecord: String,
    val trackStop: String,
    val trackClear: String,
    val trackClearedToast: String,
    val trackPointsAndDist: (Int, String) -> String,
    val trackRecordingActive: String,

    // Waypoints
    val addWaypointTitle: String,
    val addWaypointDesc: String,
    val waypointNameLabel: String,
    val waypointNameHint: String,
    val waypointNoteLabel: String,
    val waypointNoteHint: String,
    val waypointCategoryLabel: String,
    val catCamp: String,
    val catWater: String,
    val catMeeting: String,
    val catPost: String,
    val catDanger: String,
    val saveWaypoint: String,
    val waypointSavedToast: String,
    val waypointDeletedToast: String,
    val waypointsListTitle: String,
    val waypointsEmpty: String,
    val longPressHint: String,
    val focusOnMap: String,
    val deleteWaypoint: String,

    // Selected item detail sheet
    val detailDistance: String,
    val detailBearing: String,
    val detailSignal: String,
    val detailConnection: String,
    val detailLastSeen: String,
    val detailBattery: (String) -> String,
    val detailJustNow: String,
    val detailMinutesAgo: (Long) -> String,
    val detailPrivateChat: String,
    val detailCopyCoords: String,
    val coordsCopiedToast: String,
    val sosBadgeTitle: String,
    val sosFallbackNote: String,

    // SOS confirm dialog
    val sosConfirmTitle: String,
    val sosConfirmDesc: String,
    val sosSendButton: String,
    val sosSentToast: String,

    // Offline tile cache dialog
    val cacheDialogTitle: String,
    val cacheDialogDesc: String,
    val cacheRadiusLabel: String,
    val cacheRadiusOption: (Int) -> String,
    val cacheZoomInfo: String,
    val cacheEstimatedTiles: (Int) -> String,
    val cacheStartButton: String,
    val cacheCancelButton: String,
    val cacheDownloading: (Int, Int) -> String,
    val cacheCompletedToast: (Int) -> String,
    val cachePartialToast: (Int, Int) -> String,
    val cacheErrorToast: String
)

val LocalMapExtraStrings = staticCompositionLocalOf {
    mapExtraStringsFor("en")
}

fun mapExtraStringsFor(languageCode: String): MapExtraStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> mapExtraStringsId
        "ms" -> mapExtraStringsMs
        "es" -> mapExtraStringsEs
        "pt" -> mapExtraStringsPt
        "fr" -> mapExtraStringsFr
        "de" -> mapExtraStringsDe
        "ru" -> mapExtraStringsRu
        "tr" -> mapExtraStringsTr
        "zh" -> mapExtraStringsZh
        "ja" -> mapExtraStringsJa
        "ko" -> mapExtraStringsKo
        "th" -> mapExtraStringsTh
        "vi" -> mapExtraStringsVi
        "hi" -> mapExtraStringsHi
        "ar" -> mapExtraStringsAr
        else -> mapExtraStringsEn
    }
}
