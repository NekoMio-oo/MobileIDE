package dev.mobileide.core.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/**
 * Preferences in the app's private storage. Same Properties + atomic replace
 * pattern as the terminal, build and LSP settings, so the app keeps one
 * persistence style and no extra dependency.
 *
 * Reads and writes are tolerant: a missing, unreadable or corrupted file falls
 * back to defaults instead of failing app start.
 */
class AppSettingsStore(private val file: File) {

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setLanguage(value: AppLanguage) = update { it.copy(language = value) }

    fun setTheme(value: AppTheme) = update { it.copy(theme = value) }

    fun setEditorFontSize(sp: Float) = update { it.copy(editorFontSizeSp = sp) }

    fun setEditorLineNumbers(enabled: Boolean) = update { it.copy(editorLineNumbers = enabled) }

    @Synchronized
    private fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value).normalized()
        _settings.value = next
        runCatching { write(next) }
    }

    private fun load(): AppSettings {
        if (!file.isFile) return AppSettings()
        return runCatching {
            val properties = Properties()
            FileInputStream(file).use { properties.load(InputStreamReader(it, Charsets.UTF_8)) }
            AppSettings(
                language = AppLanguage.fromStorage(properties.getProperty(KEY_LANGUAGE)),
                theme = AppTheme.fromStorage(properties.getProperty(KEY_THEME)),
                editorFontSizeSp = properties.getProperty(KEY_EDITOR_FONT_SIZE)
                    ?.toFloatOrNull()
                    ?: AppSettings.DEFAULT_EDITOR_FONT_SIZE_SP,
                editorLineNumbers = properties.getProperty(KEY_EDITOR_LINE_NUMBERS)
                    ?.toBooleanStrictOrNull()
                    ?: true
            ).normalized()
        }.getOrDefault(AppSettings())
    }

    private fun write(settings: AppSettings) {
        val properties = Properties()
        properties.setProperty(KEY_LANGUAGE, settings.language.tag)
        properties.setProperty(KEY_THEME, settings.theme.name)
        properties.setProperty(KEY_EDITOR_FONT_SIZE, settings.editorFontSizeSp.toString())
        properties.setProperty(KEY_EDITOR_LINE_NUMBERS, settings.editorLineNumbers.toString())

        val parent = file.parentFile ?: return
        parent.mkdirs()
        val temp = File(parent, "${file.name}.tmp")
        try {
            FileOutputStream(temp).use { properties.store(it, null) }
            try {
                Files.move(
                    temp.toPath(),
                    file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Exception) {
                Files.move(
                    temp.toPath(),
                    file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    private companion object {
        const val KEY_LANGUAGE = "language"
        const val KEY_THEME = "theme"
        const val KEY_EDITOR_FONT_SIZE = "editor.fontSizeSp"
        const val KEY_EDITOR_LINE_NUMBERS = "editor.lineNumbers"
    }
}
