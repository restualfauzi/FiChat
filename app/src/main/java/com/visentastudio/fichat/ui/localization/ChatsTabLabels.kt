package com.visentastudio.fichat.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf

data class ChatsTabLabels(
    val tabOffline: String,
    val tabOnline: String,
    val publicRoomSection: String,
    val offlineRoomTitle: String,
    val onlineRoomTitle: String
)

val LocalChatsTabLabels = staticCompositionLocalOf {
    chatsTabLabelsFor("en")
}

fun chatsTabLabelsFor(languageCode: String): ChatsTabLabels {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> ChatsTabLabels("Offline", "Online", "Ruang Publik", "Chat Sekitar (Mesh)", "Chat Global (Cloud)")
        "ms" -> ChatsTabLabels("Luar Talian", "Dalam Talian", "Bilik Awam", "Sembang Berdekatan (Mesh)", "Sembang Global (Cloud)")
        "es" -> ChatsTabLabels("Sin conexión", "En línea", "Sala pública", "Chat cercano (Mesh)", "Chat global (Cloud)")
        "pt" -> ChatsTabLabels("Offline", "Online", "Sala pública", "Chat próximo (Mesh)", "Chat global (Cloud)")
        "fr" -> ChatsTabLabels("Hors ligne", "En ligne", "Salon public", "Chat à proximité (Mesh)", "Chat global (Cloud)")
        "de" -> ChatsTabLabels("Offline", "Online", "Öffentlicher Raum", "Chat in der Nähe (Mesh)", "Globaler Chat (Cloud)")
        "ru" -> ChatsTabLabels("Офлайн", "Онлайн", "Общий чат", "Чат рядом (Mesh)", "Глобальный чат (Cloud)")
        "tr" -> ChatsTabLabels("Çevrimdışı", "Çevrimiçi", "Herkese Açık Oda", "Yakın Sohbet (Mesh)", "Küresel Sohbet (Cloud)")
        "zh" -> ChatsTabLabels("离线", "在线", "公共聊天室", "附近聊天 (Mesh)", "全球聊天 (Cloud)")
        "ja" -> ChatsTabLabels("オフライン", "オンライン", "公開ルーム", "近くのチャット (Mesh)", "グローバルチャット (Cloud)")
        "ko" -> ChatsTabLabels("오프라인", "온라인", "공개 채팅방", "주변 채팅 (Mesh)", "글로벌 채팅 (Cloud)")
        "th" -> ChatsTabLabels("ออฟไลน์", "ออนไลน์", "ห้องสาธารณะ", "แชทใกล้เคียง (Mesh)", "แชททั่วโลก (Cloud)")
        "vi" -> ChatsTabLabels("Ngoại tuyến", "Trực tuyến", "Phòng công khai", "Chat gần đây (Mesh)", "Chat toàn cầu (Cloud)")
        "hi" -> ChatsTabLabels("ऑफ़लाइन", "ऑनलाइन", "सार्वजनिक कक्ष", "आसपास की चैट (Mesh)", "ग्लोबल चैट (Cloud)")
        "ar" -> ChatsTabLabels("دون إنترنت", "متصل", "غرفة عامة", "دردشة قريبة (Mesh)", "دردشة عالمية (Cloud)")
        else -> ChatsTabLabels("Offline", "Online", "Public Room", "Nearby Chat (Mesh)", "Global Chat (Cloud)")
    }
}
