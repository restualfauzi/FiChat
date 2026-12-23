package com.visentastudio.fichat.ui.localization

data class VoiceNoteFeedbackStrings(
    val tooShortToast: String,
    val recordFailedToast: String,
    val maxDurationToast: String,
    val sendVoiceNoteDesc: String,
    val discardVoiceNoteDesc: String
)

fun voiceNoteFeedbackFor(languageCode: String): VoiceNoteFeedbackStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> VoiceNoteFeedbackStrings(
            tooShortToast = "Pesan suara terlalu singkat (minimal 1 detik).",
            recordFailedToast = "Gagal merekam pesan suara. Coba lagi.",
            maxDurationToast = "Batas 60 detik tercapai. Mengirim pesan suara...",
            sendVoiceNoteDesc = "Kirim pesan suara",
            discardVoiceNoteDesc = "Batalkan rekaman"
        )
        "ms" -> VoiceNoteFeedbackStrings(
            tooShortToast = "Nota suara terlalu pendek (minimum 1 saat).",
            recordFailedToast = "Gagal merakam nota suara. Cuba lagi.",
            maxDurationToast = "Had 60 saat dicapai. Menghantar nota suara...",
            sendVoiceNoteDesc = "Hantar nota suara",
            discardVoiceNoteDesc = "Batal rakaman"
        )
        else -> VoiceNoteFeedbackStrings(
            tooShortToast = "Voice note is too short (minimum 1 second).",
            recordFailedToast = "Couldn't record voice note. Please try again.",
            maxDurationToast = "60-second limit reached. Sending voice note...",
            sendVoiceNoteDesc = "Send voice note",
            discardVoiceNoteDesc = "Discard recording"
        )
    }
}
