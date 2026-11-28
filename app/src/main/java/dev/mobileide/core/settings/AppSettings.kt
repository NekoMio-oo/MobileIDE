package dev.mobileide.core.settings

import java.util.Locale

/**
 * UI language. English is forced when the user never picked one, even if the
 * device runs in another language: the app's default is English by product
 * decision, not "follow the system".
 */
enum class AppLanguage(val tag: String, val locale: Locale) {
    ENGLISH("en", Locale.ENGLISH),
    CHINESE("zh-CN", Locale.SIMPLIFIED_CHINESE);

    companion object {
        fun fromStorage(value: String?): AppLanguage =
            entries.firstOrNull { it.tag.equals(value, ignoreCase = true) || it.name == value }
                ?: ENGLISH
    }
}

/** Light/dark preference; SYSTEM follows the device setting. */
enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromStorage(value: String?): AppTheme =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

/** User preferences that live outside the database. */
data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val theme: AppTheme = AppTheme.SYSTEM,
    val editorFontSizeSp: Float = DEFAULT_EDITOR_FONT_SIZE_SP,
    val editorLineNumbers: Boolean = true
) {
    fun normalized(): AppSettings = copy(
        editorFontSizeSp = editorFontSizeSp.coerceIn(MIN_EDITOR_FONT_SIZE_SP, MAX_EDITOR_FONT_SIZE_SP)
    )

    companion object {
        const val DEFAULT_EDITOR_FONT_SIZE_SP = 14.5f
        const val MIN_EDITOR_FONT_SIZE_SP = 10f
        const val MAX_EDITOR_FONT_SIZE_SP = 28f
    }
}
