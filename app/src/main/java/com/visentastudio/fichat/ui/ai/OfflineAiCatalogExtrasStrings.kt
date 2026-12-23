package com.visentastudio.fichat.ui.ai

import com.visentastudio.fichat.ui.localization.LanguageManager

data class OfflineAiCatalogExtrasStrings(
    val tagFast: String,
    val tagLightweight: String,
    val tagMultilingual: String,
    val tagReasoning: String,
    val tagCoding: String,
    val tagFlagship: String,
    val filterReasoning: String,
    val filterCoding: String,
    val filterLightweight: String,
    val ramFits: String,
    val ramHeavy: (Int) -> String,
    val deviceRamLabel: (Int) -> String,
    val descSmolLm: String,
    val descDeepSeek: String,
    val descCoder: String,
    val descQwen3Medium: String
)

fun offlineAiCatalogExtrasFor(languageCode: String): OfflineAiCatalogExtrasStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> OfflineAiCatalogExtrasStrings(
            tagFast = "Cepat", tagLightweight = "Ringan", tagMultilingual = "Multibahasa",
            tagReasoning = "Penalaran", tagCoding = "Kode", tagFlagship = "Flagship",
            filterReasoning = "Penalaran", filterCoding = "Kode", filterLightweight = "Ringan",
            ramFits = "Cocok RAM", ramHeavy = { "Berat ($it GB RAM)" }, deviceRamLabel = { "RAM $it GB" },
            descSmolLm = "Sangat ringan untuk HP spesifikasi hemat & balasan instan",
            descDeepSeek = "Model penalaran langkah demi langkah (DeepSeek-R1)",
            descCoder = "Spesialis coding, skrip & tanya-jawab teknis offline",
            descQwen3Medium = "Penalaran lebih tajam & multibahasa untuk HP RAM 8 GB+"
        )
        "ms" -> OfflineAiCatalogExtrasStrings(
            tagFast = "Pantas", tagLightweight = "Ringan", tagMultilingual = "Pelbagai Bahasa",
            tagReasoning = "Penaakulan", tagCoding = "Kod", tagFlagship = "Flagship",
            filterReasoning = "Penaakulan", filterCoding = "Kod", filterLightweight = "Ringan",
            ramFits = "Sesuai RAM", ramHeavy = { "Berat ($it GB RAM)" }, deviceRamLabel = { "RAM $it GB" },
            descSmolLm = "Sangat ringan untuk telefon spesifikasi rendah & balasan pantas",
            descDeepSeek = "Model penaakulan langkah demi langkah (DeepSeek-R1)",
            descCoder = "Pakar pengaturcaraan, skrip & teknikal luar talian",
            descQwen3Medium = "Penaakulan & pelbagai bahasa lebih baik untuk RAM 8 GB+"
        )
        "es" -> OfflineAiCatalogExtrasStrings(
            tagFast = "Rápido", tagLightweight = "Ligero", tagMultilingual = "Multilingüe",
            tagReasoning = "Razonamiento", tagCoding = "Código", tagFlagship = "Gama alta",
            filterReasoning = "Razonamiento", filterCoding = "Código", filterLightweight = "Ligero",
            ramFits = "Apto RAM", ramHeavy = { "Pesado ($it GB)" }, deviceRamLabel = { "$it GB RAM" },
            descSmolLm = "Ultraligero para teléfonos básicos y respuestas rápidas",
            descDeepSeek = "Modelo de razonamiento paso a paso (DeepSeek-R1)",
            descCoder = "Especialista offline en código y soporte técnico",
            descQwen3Medium = "Mejor razonamiento multilingüe para equipos de 8 GB+"
        )
        "pt" -> OfflineAiCatalogExtrasStrings(
            tagFast = "Rápido", tagLightweight = "Leve", tagMultilingual = "Multilíngue",
            tagReasoning = "Raciocínio", tagCoding = "Código", tagFlagship = "Avançado",
            filterReasoning = "Raciocínio", filterCoding = "Código", filterLightweight = "Leve",
            ramFits = "RAM OK", ramHeavy = { "Pesado ($it GB)" }, deviceRamLabel = { "$it GB RAM" },
            descSmolLm = "Ultraleve para celulares básicos e respostas instantâneas",
            descDeepSeek = "Modelo de raciocínio passo a passo (DeepSeek-R1)",
            descCoder = "Especialista offline em código e suporte técnico",
            descQwen3Medium = "Raciocínio aprimorado e multilíngue para 8 GB+ RAM"
        )
        "fr" -> OfflineAiCatalogExtrasStrings(
            tagFast = "Rapide", tagLightweight = "Léger", tagMultilingual = "Multilingue",
            tagReasoning = "Raisonnement", tagCoding = "Code", tagFlagship = "Haut de gamme",
            filterReasoning = "Raisonnement", filterCoding = "Code", filterLightweight = "Léger",
            ramFits = "RAM OK", ramHeavy = { "Lourd ($it Go)" }, deviceRamLabel = { "$it Go RAM" },
            descSmolLm = "Ultraléger pour téléphones modestes et réponses rapides",
            descDeepSeek = "Modèle de raisonnement étape par étape (DeepSeek-R1)",
            descCoder = "Spécialiste hors ligne du code et de la technique",
            descQwen3Medium = "Raisonnement multilingue avancé pour 8 Go+ RAM"
        )
        "de" -> OfflineAiCatalogExtrasStrings(
            tagFast = "Schnell", tagLightweight = "Leicht", tagMultilingual = "Mehrsprachig",
            tagReasoning = "Denken", tagCoding = "Code", tagFlagship = "Flaggschiff",
            filterReasoning = "Denken", filterCoding = "Code", filterLightweight = "Leicht",
            ramFits = "RAM passt", ramHeavy = { "Schwer ($it GB)" }, deviceRamLabel = { "$it GB RAM" },
            descSmolLm = "Ultraleicht für einfache Geräte & sofortige Antworten",
            descDeepSeek = "Schritt-für-Schritt-Denkmodell (DeepSeek-R1)",
            descCoder = "Offline-Spezialist für Code, Skripte & Technik",
            descQwen3Medium = "Stärkeres Denken & Mehrsprachigkeit für 8 GB+ RAM"
        )
        "ru" -> OfflineAiCatalogExtrasStrings(
            tagFast = "Быстрый", tagLightweight = "Лёгкий", tagMultilingual = "Мультиязыч.",
            tagReasoning = "Логика", tagCoding = "Код", tagFlagship = "Флагман",
            filterReasoning = "Логика", filterCoding = "Код", filterLightweight = "Лёгкий",
            ramFits = "ОЗУ OK", ramHeavy = { "Тяжёлый ($it ГБ)" }, deviceRamLabel = { "$it ГБ ОЗУ" },
            descSmolLm = "Ультралёгкая модель для бюджетных телефонов",
            descDeepSeek = "Пошаговое рассуждение и логика (DeepSeek-R1)",
            descCoder = "Офлайн-помощник по коду и техническим вопросам",
            descQwen3Medium = "Улучшенная логика и языки для устройств 8 ГБ+"
        )
        "tr" -> OfflineAiCatalogExtrasStrings(
            tagFast = "Hızlı", tagLightweight = "Hafif", tagMultilingual = "Çok dilli",
            tagReasoning = "Muhakeme", tagCoding = "Kod", tagFlagship = "Üst seviye",
            filterReasoning = "Muhakeme", filterCoding = "Kod", filterLightweight = "Hafif",
            ramFits = "RAM Uygun", ramHeavy = { "Ağır ($it GB)" }, deviceRamLabel = { "$it GB RAM" },
            descSmolLm = "Giriş seviyesi telefonlar için çok hafif ve hızlı",
            descDeepSeek = "Adım adım akıl yürütme modeli (DeepSeek-R1)",
            descCoder = "Çevrimdışı kodlama ve teknik soru uzmanı",
            descQwen3Medium = "8 GB+ RAM için gelişmiş muhakeme ve çoklu dil"
        )
        "zh" -> OfflineAiCatalogExtrasStrings(
            tagFast = "快速", tagLightweight = "轻量", tagMultilingual = "多语言",
            tagReasoning = "推理", tagCoding = "编程", tagFlagship = "旗舰",
            filterReasoning = "推理", filterCoding = "编程", filterLightweight = "轻量",
            ramFits = "内存合适", ramHeavy = { "偏重 ($it GB)" }, deviceRamLabel = { "$it GB 内存" },
            descSmolLm = "超轻量模型，适合入门手机与极速回复",
            descDeepSeek = "分步思考与逻辑推理模型 (DeepSeek-R1)",
            descCoder = "离线代码、脚本与技术问答专家",
            descQwen3Medium = "面向 8 GB+ 内存设备的增强推理与多语言模型"
        )
        "ja" -> OfflineAiCatalogExtrasStrings(
            tagFast = "高速", tagLightweight = "軽量", tagMultilingual = "多言語",
            tagReasoning = "推論", tagCoding = "コード", tagFlagship = "上位",
            filterReasoning = "推論", filterCoding = "コード", filterLightweight = "軽量",
            ramFits = "RAM適合", ramHeavy = { "重い ($it GB)" }, deviceRamLabel = { "RAM $it GB" },
            descSmolLm = "エントリー端末向けの超軽量・高速応答モデル",
            descDeepSeek = "段階的思考・推論モデル (DeepSeek-R1)",
            descCoder = "オフラインでのコード・技術サポート向け",
            descQwen3Medium = "8 GB+端末向けの強化された推論・多言語モデル"
        )
        "ko" -> OfflineAiCatalogExtrasStrings(
            tagFast = "빠름", tagLightweight = "가벼움", tagMultilingual = "다국어",
            tagReasoning = "추론", tagCoding = "코딩", tagFlagship = "고성능",
            filterReasoning = "추론", filterCoding = "코딩", filterLightweight = "가벼움",
            ramFits = "RAM 적합", ramHeavy = { "무거움 ($it GB)" }, deviceRamLabel = { "RAM $it GB" },
            descSmolLm = "보급형 기기용 초경량·즉시 응답 모델",
            descDeepSeek = "단계별 사고·추론 모델 (DeepSeek-R1)",
            descCoder = "오프라인 코딩 및 기술 질문 특화",
            descQwen3Medium = "8 GB+ 기기용 향상된 추론 및 다국어 모델"
        )
        "th" -> OfflineAiCatalogExtrasStrings(
            tagFast = "เร็ว", tagLightweight = "เบา", tagMultilingual = "หลายภาษา",
            tagReasoning = "ใช้เหตุผล", tagCoding = "โค้ด", tagFlagship = "เรือธง",
            filterReasoning = "ใช้เหตุผล", filterCoding = "โค้ด", filterLightweight = "เบา",
            ramFits = "RAM เหมาะสม", ramHeavy = { "หนัก ($it GB)" }, deviceRamLabel = { "RAM $it GB" },
            descSmolLm = "เบาพิเศษสำหรับเครื่องสเปกประหยัดและตอบทันใจ",
            descDeepSeek = "โมเดลคิดวิเคราะห์ทีละขั้นตอน (DeepSeek-R1)",
            descCoder = "ผู้เชี่ยวชาญโค้ดและคำถามเทคนิคแบบออฟไลน์",
            descQwen3Medium = "เก่งเหตุผลและหลายภาษาสำหรับ RAM 8 GB+"
        )
        "vi" -> OfflineAiCatalogExtrasStrings(
            tagFast = "Nhanh", tagLightweight = "Nhẹ", tagMultilingual = "Đa ngôn ngữ",
            tagReasoning = "Suy luận", tagCoding = "Lập trình", tagFlagship = "Cao cấp",
            filterReasoning = "Suy luận", filterCoding = "Lập trình", filterLightweight = "Nhẹ",
            ramFits = "RAM phù hợp", ramHeavy = { "Nặng ($it GB)" }, deviceRamLabel = { "RAM $it GB" },
            descSmolLm = "Siêu nhẹ cho máy phổ thông và phản hồi tức thì",
            descDeepSeek = "Mô hình suy luận từng bước (DeepSeek-R1)",
            descCoder = "Chuyên gia code và kỹ thuật ngoại tuyến",
            descQwen3Medium = "Suy luận và đa ngôn ngữ tốt hơn cho RAM 8 GB+"
        )
        "hi" -> OfflineAiCatalogExtrasStrings(
            tagFast = "तेज़", tagLightweight = "हल्का", tagMultilingual = "बहुभाषी",
            tagReasoning = "तर्क", tagCoding = "कोड", tagFlagship = "फ्लैगशिप",
            filterReasoning = "तर्क", filterCoding = "कोड", filterLightweight = "हल्का",
            ramFits = "RAM उपयुक्त", ramHeavy = { "भारी ($it GB)" }, deviceRamLabel = { "RAM $it GB" },
            descSmolLm = "बजट फ़ोन और तुरंत जवाब के लिए बेहद हल्का",
            descDeepSeek = "चरण-दर-चरण तर्क मॉडल (DeepSeek-R1)",
            descCoder = "ऑफ़लाइन कोडिंग और तकनीकी सहायता विशेषज्ञ",
            descQwen3Medium = "8 GB+ RAM के लिए बेहतर तर्क व बहुभाषी मॉडल"
        )
        "ar" -> OfflineAiCatalogExtrasStrings(
            tagFast = "سريع", tagLightweight = "خفيف", tagMultilingual = "متعدد اللغات",
            tagReasoning = "استدلال", tagCoding = "برمجة", tagFlagship = "رائد",
            filterReasoning = "استدلال", filterCoding = "برمجة", filterLightweight = "خفيف",
            ramFits = "ذاكرة مناسبة", ramHeavy = { "ثقيل ($it ج.ب)" }, deviceRamLabel = { "RAM $it ج.ب" },
            descSmolLm = "خفيف للغاية للهواتف الاقتصادية والردود الفورية",
            descDeepSeek = "نموذج استدلال وتفكير خطوة بخطوة (DeepSeek-R1)",
            descCoder = "متخصص البرمجة والدعم التقني دون إنترنت",
            descQwen3Medium = "استدلال ولغات متعددة محسّنة لأجهزة 8 ج.ب+"
        )
        else -> OfflineAiCatalogExtrasStrings(
            tagFast = "Fast", tagLightweight = "Light", tagMultilingual = "Multilingual",
            tagReasoning = "Reasoning", tagCoding = "Coding", tagFlagship = "Flagship",
            filterReasoning = "Reasoning", filterCoding = "Coding", filterLightweight = "Light",
            ramFits = "Fits RAM", ramHeavy = { "Heavy ($it GB)" }, deviceRamLabel = { "$it GB RAM" },
            descSmolLm = "Ultra-light for entry-level phones & instant replies",
            descDeepSeek = "Step-by-step reasoning & logic model (DeepSeek-R1)",
            descCoder = "Offline coding, scripting & technical Q&A specialist",
            descQwen3Medium = "Upgraded reasoning & multilingual chat for 8 GB+ phones"
        )
    }
}
