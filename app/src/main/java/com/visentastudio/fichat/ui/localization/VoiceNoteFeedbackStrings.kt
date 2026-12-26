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
        "es" -> VoiceNoteFeedbackStrings(
            tooShortToast = "La nota de voz es demasiado corta (mínimo 1 segundo).",
            recordFailedToast = "No se pudo grabar la nota de voz. Inténtalo de nuevo.",
            maxDurationToast = "Límite de 60 segundos alcanzado. Enviando nota de voz...",
            sendVoiceNoteDesc = "Enviar nota de voz",
            discardVoiceNoteDesc = "Descartar grabación"
        )
        "pt" -> VoiceNoteFeedbackStrings(
            tooShortToast = "Mensagem de voz muito curta (mínimo 1 segundo).",
            recordFailedToast = "Não foi possível gravar o áudio. Tente novamente.",
            maxDurationToast = "Limite de 60 segundos atingido. Enviando áudio...",
            sendVoiceNoteDesc = "Enviar mensagem de voz",
            discardVoiceNoteDesc = "Descartar gravação"
        )
        "fr" -> VoiceNoteFeedbackStrings(
            tooShortToast = "Message vocal trop court (minimum 1 seconde).",
            recordFailedToast = "Impossible d'enregistrer le message vocal. Réessayez.",
            maxDurationToast = "Limite de 60 secondes atteinte. Envoi du message vocal...",
            sendVoiceNoteDesc = "Envoyer le message vocal",
            discardVoiceNoteDesc = "Annuler l'enregistrement"
        )
        "de" -> VoiceNoteFeedbackStrings(
            tooShortToast = "Sprachnachricht zu kurz (mindestens 1 Sekunde).",
            recordFailedToast = "Sprachnachricht konnte nicht aufgenommen werden. Erneut versuchen.",
            maxDurationToast = "60-Sekunden-Limit erreicht. Sprachnachricht wird gesendet...",
            sendVoiceNoteDesc = "Sprachnachricht senden",
            discardVoiceNoteDesc = "Aufnahme verwerfen"
        )
        "ru" -> VoiceNoteFeedbackStrings(
            tooShortToast = "Голосовое сообщение слишком короткое (мин. 1 сек).",
            recordFailedToast = "Не удалось записать голосовое сообщение. Повторите попытку.",
            maxDurationToast = "Достигнут лимит 60 секунд. Отправка сообщения...",
            sendVoiceNoteDesc = "Отправить голосовое",
            discardVoiceNoteDesc = "Удалить запись"
        )
        "tr" -> VoiceNoteFeedbackStrings(
            tooShortToast = "Sesli mesaj çok kısa (en az 1 saniye).",
            recordFailedToast = "Sesli mesaj kaydedilemedi. Lütfen tekrar deneyin.",
            maxDurationToast = "60 saniye sınırına ulaşıldı. Sesli mesaj gönderiliyor...",
            sendVoiceNoteDesc = "Sesli mesaj gönder",
            discardVoiceNoteDesc = "Kaydı iptal et"
        )
        "zh" -> VoiceNoteFeedbackStrings(
            tooShortToast = "语音消息太短（至少 1 秒）。",
            recordFailedToast = "无法录制语音消息，请重试。",
            maxDurationToast = "已达到 60 秒上限，正在发送语音...",
            sendVoiceNoteDesc = "发送语音消息",
            discardVoiceNoteDesc = "取消录音"
        )
        "ja" -> VoiceNoteFeedbackStrings(
            tooShortToast = "ボイスメッセージが短すぎます（最短1秒）。",
            recordFailedToast = "音声を録音できませんでした。もう一度お試しください。",
            maxDurationToast = "60秒の上限に達しました。送信中...",
            sendVoiceNoteDesc = "ボイスメッセージを送信",
            discardVoiceNoteDesc = "録音を破棄"
        )
        "ko" -> VoiceNoteFeedbackStrings(
            tooShortToast = "음성 메시지가 너무 짧습니다 (최소 1초).",
            recordFailedToast = "음성 메시지를 녹음할 수 없습니다. 다시 시도해 주세요.",
            maxDurationToast = "60초 제한에 도달했습니다. 전송 중...",
            sendVoiceNoteDesc = "음성 메시지 보내기",
            discardVoiceNoteDesc = "녹음 취소"
        )
        "th" -> VoiceNoteFeedbackStrings(
            tooShortToast = "ข้อความเสียงสั้นเกินไป (อย่างน้อย 1 วินาที)",
            recordFailedToast = "ไม่สามารถบันทึกข้อความเสียงได้ โปรดลองอีกครั้ง",
            maxDurationToast = "ครบกำหนด 60 วินาทีแล้ว กำลังส่งข้อความเสียง...",
            sendVoiceNoteDesc = "ส่งข้อความเสียง",
            discardVoiceNoteDesc = "ยกเลิกการบันทึก"
        )
        "vi" -> VoiceNoteFeedbackStrings(
            tooShortToast = "Tin nhắn thoại quá ngắn (tối thiểu 1 giây).",
            recordFailedToast = "Không thể ghi âm tin nhắn thoại. Vui lòng thử lại.",
            maxDurationToast = "Đã đạt giới hạn 60 giây. Đang gửi tin nhắn thoại...",
            sendVoiceNoteDesc = "Gửi tin nhắn thoại",
            discardVoiceNoteDesc = "Hủy bản ghi"
        )
        "hi" -> VoiceNoteFeedbackStrings(
            tooShortToast = "वॉयस नोट बहुत छोटा है (कम से कम 1 सेकंड)।",
            recordFailedToast = "वॉयस नोट रिकॉर्ड नहीं हो सका। कृपया फिर से प्रयास करें।",
            maxDurationToast = "60 सेकंड की सीमा पूरी हुई। वॉयस नोट भेजा जा रहा है...",
            sendVoiceNoteDesc = "वॉयस नोट भेजें",
            discardVoiceNoteDesc = "रिकॉर्डिंग हटाएं"
        )
        "ar" -> VoiceNoteFeedbackStrings(
            tooShortToast = "الرسالة الصوتية قصيرة جدًا (ثانية واحدة على الأقل).",
            recordFailedToast = "تعذر تسجيل الرسالة الصوتية. يرجى المحاولة مرة أخرى.",
            maxDurationToast = "تم بلوغ حد 60 ثانية. جارٍ إرسال الرسالة الصوتية...",
            sendVoiceNoteDesc = "إرسال الرسالة الصوتية",
            discardVoiceNoteDesc = "تجاهل التسجيل"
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
