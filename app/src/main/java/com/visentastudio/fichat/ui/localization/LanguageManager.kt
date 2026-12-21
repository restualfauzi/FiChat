package com.visentastudio.fichat.ui.localization

import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

data class SupportedLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val badge: String,
    val isRtl: Boolean = false
)

object LanguageManager {

    const val SYSTEM_CODE = "SYSTEM"

    val supportedLanguages: List<SupportedLanguage> = listOf(
        SupportedLanguage("en", "English", "English", "EN"),
        SupportedLanguage("id", "Bahasa Indonesia", "Indonesian", "ID"),
        SupportedLanguage("ms", "Bahasa Melayu", "Malay", "MS"),
        SupportedLanguage("es", "Español", "Spanish", "ES"),
        SupportedLanguage("pt", "Português", "Portuguese", "PT"),
        SupportedLanguage("fr", "Français", "French", "FR"),
        SupportedLanguage("de", "Deutsch", "German", "DE"),
        SupportedLanguage("ru", "Русский", "Russian", "RU"),
        SupportedLanguage("tr", "Türkçe", "Turkish", "TR"),
        SupportedLanguage("zh", "中文 (简体)", "Chinese (Simplified)", "ZH"),
        SupportedLanguage("ja", "日本語", "Japanese", "JA"),
        SupportedLanguage("ko", "한국어", "Korean", "KO"),
        SupportedLanguage("th", "ภาษาไทย", "Thai", "TH"),
        SupportedLanguage("vi", "Tiếng Việt", "Vietnamese", "VI"),
        SupportedLanguage("hi", "हिन्दी", "Hindi", "HI"),
        SupportedLanguage("ar", "العربية", "Arabic", "AR", isRtl = true)
    )

    private val supportedCodeSet: Set<String> = supportedLanguages.map { it.code }.toSet()

    fun normalizeCode(rawCode: String): String {
        val lower = rawCode.trim().lowercase(Locale.ROOT)
        return when {
            lower == "in" || lower.startsWith("id-") || lower.startsWith("in-") -> "id"
            lower.startsWith("zh") -> "zh"
            lower.contains("-") -> lower.substringBefore("-")
            lower.contains("_") -> lower.substringBefore("_")
            else -> lower
        }
    }

    fun resolveEffectiveCode(savedCode: String): String {
        if (savedCode != SYSTEM_CODE && savedCode.isNotBlank()) {
            val normalized = normalizeCode(savedCode)
            if (normalized in supportedCodeSet) return normalized
        }
        val systemLang = try {
            Resources.getSystem().configuration.locales[0]?.language ?: Locale.getDefault().language
        } catch (_: Exception) {
            Locale.getDefault().language
        }
        val normalizedSystem = normalizeCode(systemLang)
        return if (normalizedSystem in supportedCodeSet) normalizedSystem else "en"
    }

    fun findLanguage(code: String): SupportedLanguage {
        val effective = resolveEffectiveCode(code)
        return supportedLanguages.firstOrNull { it.code == effective } ?: supportedLanguages.first()
    }

    fun isRtl(savedCode: String): Boolean {
        return findLanguage(savedCode).isRtl
    }

    fun applyLocale(savedCode: String) {
        try {
            val locales = if (savedCode == SYSTEM_CODE || savedCode.isBlank()) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(resolveEffectiveCode(savedCode))
            }
            AppCompatDelegate.setApplicationLocales(locales)
        } catch (_: Exception) {
            // Safe fallback: Compose LocalAppStrings still updates immediately
        }
    }
}
