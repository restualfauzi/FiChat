package com.visentastudio.fichat.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf

data class LocationBubbleStrings(
    val sosTitle: String,
    val sosBadge: String,
    val locationTitle: String,
    val gpsBadge: String,
    val copyCoords: String,
    val coordsCopied: String,
    val openMap: String,
    val noMapApp: String,
    val batteryLabel: (Int) -> String,
    val altitudeLabel: (String) -> String
)

val LocalLocationBubbleStrings = staticCompositionLocalOf {
    locationBubbleStringsFor("en")
}

fun locationBubbleStringsFor(languageCode: String): LocationBubbleStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> LocationBubbleStrings("Sinyal Darurat SOS", "DARURAT", "Lokasi Dibagikan", "GPS", "Salin", "Koordinat disalin", "Buka Peta", "Aplikasi peta tidak ditemukan", { "$it%" }, { "$it m" })
        "ms" -> LocationBubbleStrings("Isyarat Kecemasan SOS", "CEMAS", "Lokasi Dikongsi", "GPS", "Salin", "Koordinat disalin", "Buka Peta", "Tiada aplikasi peta", { "$it%" }, { "$it m" })
        "es" -> LocationBubbleStrings("Señal SOS de Emergencia", "URGENTE", "Ubicación Compartida", "GPS", "Copiar", "Coordenadas copiadas", "Abrir Mapa", "Sin app de mapas", { "$it%" }, { "$it m" })
        "pt" -> LocationBubbleStrings("Sinal SOS de Emergência", "URGENTE", "Localização Partilhada", "GPS", "Copiar", "Coordenadas copiadas", "Abrir Mapa", "Sem app de mapas", { "$it%" }, { "$it m" })
        "fr" -> LocationBubbleStrings("Signal SOS d'Urgence", "URGENCE", "Position Partagée", "GPS", "Copier", "Coordonnées copiées", "Ouvrir Carte", "Aucune app de carte", { "$it%" }, { "$it m" })
        "de" -> LocationBubbleStrings("SOS-Notsignal", "NOTFALL", "Standort Geteilt", "GPS", "Kopieren", "Koordinaten kopiert", "Karte öffnen", "Keine Karten-App", { "$it%" }, { "$it m" })
        "ru" -> LocationBubbleStrings("Сигнал SOS", "ТРЕВОГА", "Геопозиция", "GPS", "Копия", "Координаты скопированы", "Карта", "Нет приложения карт", { "$it%" }, { "$it м" })
        "tr" -> LocationBubbleStrings("SOS Acil Sinyali", "ACİL", "Paylaşılan Konum", "GPS", "Kopyala", "Koordinatlar kopyalandı", "Haritayı Aç", "Harita uygulaması yok", { "%$it" }, { "$it m" })
        "zh" -> LocationBubbleStrings("SOS 紧急求救信号", "紧急", "已共享位置", "GPS", "复制", "坐标已复制", "打开地图", "未找到地图应用", { "$it%" }, { "$it 米" })
        "ja" -> LocationBubbleStrings("SOS 緊急ビーコン", "緊急", "共有された位置情報", "GPS", "コピー", "座標をコピーしました", "地図を開く", "地図アプリが見つかりません", { "$it%" }, { "$it m" })
        "ko" -> LocationBubbleStrings("SOS 긴급 신호", "긴급", "공유된 위치", "GPS", "복사", "좌표가 복사됨", "지도 열기", "지도 앱이 없습니다", { "$it%" }, { "$it m" })
        "th" -> LocationBubbleStrings("สัญญาณฉุกเฉิน SOS", "ฉุกเฉิน", "ตำแหน่งที่แชร์", "GPS", "คัดลอก", "คัดลอกพิกัดแล้ว", "เปิดแผนที่", "ไม่พบแอปแผนที่", { "$it%" }, { "$it ม." })
        "vi" -> LocationBubbleStrings("Tín hiệu khẩn cấp SOS", "KHẨN CẤP", "Vị trí đã chia sẻ", "GPS", "Sao chép", "Đã sao chép tọa độ", "Mở bản đồ", "Không tìm thấy ứng dụng bản đồ", { "$it%" }, { "$it m" })
        "hi" -> LocationBubbleStrings("SOS आपातकालीन संकेत", "आपातकाल", "साझा स्थान", "GPS", "कॉपी", "निर्देशांक कॉपी हुए", "मानचित्र खोलें", "कोई मैप ऐप नहीं मिला", { "$it%" }, { "$it m" })
        "ar" -> LocationBubbleStrings("إشارة طوارئ SOS", "طوارئ", "موقع مشترك", "GPS", "نسخ", "تم نسخ الإحداثيات", "فتح الخريطة", "لا يوجد تطبيق خرائط", { "$it%" }, { "$it م" })
        else -> LocationBubbleStrings("SOS Emergency Beacon", "EMERGENCY", "Shared Location", "GPS", "Copy", "Coordinates copied", "Open Map", "No map app found", { "$it%" }, { "$it m" })
    }
}
