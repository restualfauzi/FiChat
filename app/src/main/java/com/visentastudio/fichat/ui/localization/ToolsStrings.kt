package com.visentastudio.fichat.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf

data class SurvivalGuideEntry(
    val title: String,
    val tag: String,
    val steps: List<String>
)

data class ToolsStrings(
    // Common
    val close: String,
    val delete: String,
    val searchPlaceholder: String,
    val active: String,
    val inactive: String,
    val hourShort: String,
    val minShort: String,

    // ToolsScreen new sections & rows
    val sectionFieldUtilities: String,
    val sectionMeshAndSurvival: String,
    val toolSignalTitle: String,
    val toolSignalSubtitleActive: (Int) -> String,
    val toolSignalSubtitleIdle: String,
    val toolMorseTitle: String,
    val toolMorseSubtitle: String,
    val toolFieldNavTitle: String,
    val toolFieldNavSubtitle: String,
    val toolOfflineDropTitle: String,
    val toolOfflineDropSubtitle: String,
    val toolDiagnosticsTitle: String,
    val toolDiagnosticsSubtitle: (String, Int) -> String,
    val toolSurvivalTitle: String,
    val toolSurvivalSubtitle: String,
    val altitudeAslFormat: (Int) -> String,
    val loraPresetLongFast: String,
    val loraPresetLongSlow: String,
    val loraPresetMediumFast: String,
    val loraPresetShortFast: String,

    // SignalRangeToolDialog
    val signalDialogTitle: String,
    val signalNodesCount: (Int) -> String,
    val signalNoNodesTitle: String,
    val signalNoNodesDesc: String,
    val signalStrong: String,
    val signalMedium: String,
    val signalWeak: String,
    val signalEstDistance: (String) -> String,
    val signalDisclaimer: String,
    val signalRescanButton: String,

    // MorseToolDialog
    val morseDialogTitle: String,
    val morseTransmitting: String,
    val morseSubtitleIdle: String,
    val morseTabTransmit: String,
    val morseTabDecode: String,
    val morseTextInputLabel: String,
    val morseWaterPreset: String,
    val morseToggleTorch: String,
    val morseToggleSound: String,
    val morseToggleVibrate: String,
    val morseStopSignal: String,
    val morseTransmitButton: String,
    val morseInputLabel: String,
    val morseInputPlaceholder: String,
    val morseTranslationLabel: (String) -> String,
    val morseSpaceKey: String,
    val morseRefTitle: String,

    // FieldNavToolsDialog
    val fieldNavDialogTitle: String,
    val fieldNavSubtitle: String,
    val fieldNavTabBarometer: String,
    val fieldNavTabLeveler: String,
    val fieldNavTabSun: String,
    val baroUnavailableTitle: String,
    val baroUnavailableDesc: String,
    val baroReading: String,
    val baroReadingHint: String,
    val baroStorm: String,
    val baroStormHint: String,
    val baroLow: String,
    val baroLowHint: String,
    val baroClear: String,
    val baroClearHint: String,
    val baroNormal: String,
    val baroNormalHint: String,
    val baroDeltaLabel: String,
    val baroEstAltLabel: String,
    val levelUnavailable: String,
    val levelPerfect: String,
    val levelTilted: String,
    val levelPitchLabel: String,
    val levelRollLabel: String,
    val sunNoGpsTitle: String,
    val sunNoGpsDesc: String,
    val sunSunriseLabel: String,
    val sunSunsetLabel: String,
    val sunNoonLabel: (String) -> String,
    val sunDurationLabel: (String) -> String,
    val sunOfflineFoot: (String) -> String,

    // OfflineDropDialog
    val dropTitle: String,
    val dropSubtitle: String,
    val dropConnectedDesc: (Int) -> String,
    val dropIdleDesc: String,
    val dropPhotoSent: (Int) -> String,
    val dropPhotoFailed: String,
    val dropFileSent: (Int) -> String,
    val dropFileFailed: String,
    val dropCompressing: String,
    val dropSendingVia: (String, Int) -> String,
    val dropSendPhotoButton: String,
    val dropSendFileButton: String,
    val meshFileTooLarge1Mb: String,
    val meshFileTooLargeKb: (Int) -> String,

    // MeshDiagnosticsDialog
    val diagTitle: String,
    val diagStatusLabel: (String) -> String,
    val diagLocationLabel: String,
    val diagPermissionsLabel: String,
    val diagBleNodesLabel: String,
    val diagCloudNodesLabel: String,
    val diagActiveCount: (Int) -> String,
    val diagOnlineCount: (Int) -> String,
    val diagTransferPathLabel: String,
    val diagBleStandby: String,
    val diagRecentOfflineTitle: (Int) -> String,
    val diagEmptyHistory: String,
    val diagPreviewFile: String,
    val diagPreviewPhoto: String,
    val diagPreviewVoice: String,
    val diagPreviewSos: String,
    val diagPreviewE2ee: String,
    val diagResendToast: String,
    val diagResendDesc: String,

    // SurvivalGuideDialog
    val survivalTitle: String,
    val survivalSubtitle: String,
    val survivalSearchHint: String,

    // Onboarding & Splash
    val eyebrowMesh: String,
    val eyebrowHybrid: String,
    val eyebrowPrivacy: String,
    val eyebrowEmergency: String,
    val splashTakesSeconds: String,
    val splashPoweredBy: String,

    // Chat / Message / Guide leftovers
    val viewAll: String,
    val chatOptions: String,
    val pinChat: String,
    val unpinChat: String,
    val deleteChat: String,
    val pinnedDesc: String,
    val replyDesc: String,
    val loadingPhoto: String,
    val deletePhoto: String,
    val fullScreenPhoto: String,
    val youLabel: String,
    val encryptedMessageLabel: String,
    val voiceNoteLabel: String,
    val playingVoiceNoteLabel: String,
    val tapToListenOffline: String,
    val photoLabel: String,
    val locationShareLabel: String,
    val fileDocumentLabel: String,
    val sosSignalLabel: String,
    val radioIntercomLabel: String,
    val photoAttachmentLabel: String,
    val sendingLabel: String,
    val receivingLabel: String,
    val offlineMeshMessageDesc: String,
    val relayedViaHops: (Int) -> String,
    val chatImageDesc: String,
    val playVoiceNoteDesc: String,
    val stopVoiceNoteDesc: String,
    val cloudLabel: String,
    val offlineLabel: String,
    val seenDesc: String,
    val deliveredDesc: String,
    val sentDesc: String,
    val guidesAndToolsTitle: String,
    val offlineArticlesTab: String,
    val outdoorToolsTab: String,
    val searchGuidesHint: String,
    val noMatchingArticles: String,
    val openGuide: String,
    val readTimeMinShort: (Int) -> String,
    val readTimeFull: (Int) -> String,
    val offlineGuideTitle: String,
    val articleNotFound: String,
    val availableOffline: String,
    val summaryDesc: String,
    val warningDesc: String,
    val catAll: String,
    val catFirstAid: String,
    val catNavigation: String,
    val catMeshTech: String,
    val catSurvival: String
)

val LocalToolsStrings = staticCompositionLocalOf {
    toolsStringsFor("en")
}

fun toolsStringsFor(languageCode: String): ToolsStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> toolsStringsId
        "ms" -> toolsStringsMs
        "es" -> toolsStringsEs
        "pt" -> toolsStringsPt
        "fr" -> toolsStringsFr
        "de" -> toolsStringsDe
        "ru" -> toolsStringsRu
        "tr" -> toolsStringsTr
        "zh" -> toolsStringsZh
        "ja" -> toolsStringsJa
        "ko" -> toolsStringsKo
        "th" -> toolsStringsTh
        "vi" -> toolsStringsVi
        "hi" -> toolsStringsHi
        "ar" -> toolsStringsAr
        else -> toolsStringsEn
    }
}
