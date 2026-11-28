package dev.mobileide.core.settings

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class AppSettingsStoreTest {

    private val directory: File = Files.createTempDirectory("app-settings-test").toFile()
    private val file = File(directory, "app-settings.properties")

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun `defaults to english, system theme and the bundled editor size`() {
        val settings = AppSettingsStore(file).settings.value

        assertEquals(AppLanguage.ENGLISH, settings.language)
        assertEquals(AppTheme.SYSTEM, settings.theme)
        assertEquals(AppSettings.DEFAULT_EDITOR_FONT_SIZE_SP, settings.editorFontSizeSp, 0.01f)
        assertTrue(settings.editorLineNumbers)
    }

    @Test
    fun `values survive a reload`() {
        val store = AppSettingsStore(file)
        store.setLanguage(AppLanguage.CHINESE)
        store.setTheme(AppTheme.DARK)
        store.setEditorFontSize(18f)
        store.setEditorLineNumbers(false)

        val reloaded = AppSettingsStore(file).settings.value
        assertEquals(AppLanguage.CHINESE, reloaded.language)
        assertEquals(AppTheme.DARK, reloaded.theme)
        assertEquals(18f, reloaded.editorFontSizeSp, 0.01f)
        assertTrue(!reloaded.editorLineNumbers)
    }

    @Test
    fun `unknown stored values fall back to defaults and font size is clamped`() {
        file.writeText(
            """
            language=klingon
            theme=sepia
            editor.fontSizeSp=99
            editor.lineNumbers=perhaps
            """.trimIndent()
        )

        val settings = AppSettingsStore(file).settings.value
        assertEquals(AppLanguage.ENGLISH, settings.language)
        assertEquals(AppTheme.SYSTEM, settings.theme)
        assertEquals(AppSettings.MAX_EDITOR_FONT_SIZE_SP, settings.editorFontSizeSp, 0.01f)
        assertTrue(settings.editorLineNumbers)
    }

    @Test
    fun `a corrupted file does not break startup`() {
        file.writeBytes(byteArrayOf(0, 1, 2, 3))

        val settings = AppSettingsStore(file).settings.value
        assertEquals(AppLanguage.ENGLISH, settings.language)
    }
}
