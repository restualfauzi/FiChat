package com.visentastudio.fichat.ui.localization

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LanguageManager {
    fun enforceEnglishLocale() {
        val localeList = LocaleListCompat.forLanguageTags("en")
        AppCompatDelegate.setApplicationLocales(localeList)
    }
}
