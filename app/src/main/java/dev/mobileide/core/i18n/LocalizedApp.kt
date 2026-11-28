package dev.mobileide.core.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import dev.mobileide.core.settings.AppLanguage

/**
 * Applies the selected language without recreating the activity.
 *
 * `stringResource` resolves against `LocalContext.resources`, so the context
 * handed to the composition returns resources configured for [language]. It
 * still wraps the activity instead of a detached context, so dialogs, popups
 * and the IME keep their window token and theme.
 */
@Composable
fun LocalizedApp(language: AppLanguage, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val locale = language.locale
    val configuration = remember(base, locale) {
        Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
    val localized = remember(base, configuration) {
        val localizedResources = base.createConfigurationContext(configuration).resources
        object : ContextWrapper(base) {
            override fun getResources(): Resources = localizedResources
            override fun getAssets(): AssetManager = localizedResources.assets
        }
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides configuration
    ) {
        content()
    }
}
