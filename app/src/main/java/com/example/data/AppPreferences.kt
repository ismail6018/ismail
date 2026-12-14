package com.example.data

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLanguage(val code: String, val shortLabel: String, val displayLabel: String) {
    BN("BN", "বাংলা", "বাংলা"),
    EN("EN", "EN", "English");

    fun pick(bn: String, en: String): String = if (this == BN) bn else en

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BN
    }
}

enum class AppThemeMode(val code: String, val labelBn: String, val labelEn: String) {
    LIGHT("LIGHT", "লাইট / ডে মোড", "Light / Day"),
    DARK("DARK", "ডার্ক / নাইট মোড", "Dark / Night"),
    SYSTEM("SYSTEM", "অটো (ফোন অনুযায়ী)", "Auto (System)");

    fun label(lang: AppLanguage): String = lang.pick(labelBn, labelEn)

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: LIGHT
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.BN }

@Composable
fun tr(bn: String, en: String): String = LocalAppLanguage.current.pick(bn, en)

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.BN.code))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.code))
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        _language.value = lang
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
        setLanguage(next)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
        _themeMode.value = mode
    }

    fun toggleLightDark(isCurrentlyDark: Boolean) {
        setThemeMode(if (isCurrentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK)
    }

    companion object {
        private const val PREFS_NAME = "khuchra_hishab_app_prefs"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_THEME_MODE = "app_theme_mode"
    }
}
