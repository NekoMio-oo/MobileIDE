package dev.mobileide.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.mobileide.R

/**
 * Locale-aware "time ago" label for list rows. Uses plurals so Chinese and
 * English both read naturally; the previous hardcoded English formatter could
 * not follow the app language.
 */
@Composable
fun relativeTimeLabel(
    timestampMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val elapsedMinutes = (nowMillis - timestampMillis).coerceAtLeast(0L) / 60_000L
    return when {
        elapsedMinutes < 1L -> stringResource(R.string.time_just_now)

        elapsedMinutes < 60L -> {
            val minutes = elapsedMinutes.toInt()
            pluralStringResource(R.plurals.time_minutes_ago, minutes, minutes)
        }

        elapsedMinutes < 24L * 60L -> {
            val hours = (elapsedMinutes / 60L).toInt()
            pluralStringResource(R.plurals.time_hours_ago, hours, hours)
        }

        elapsedMinutes < 48L * 60L -> stringResource(R.string.time_yesterday)

        elapsedMinutes < 7L * 24L * 60L -> {
            val days = (elapsedMinutes / (24L * 60L)).toInt()
            pluralStringResource(R.plurals.time_days_ago, days, days)
        }

        else -> {
            val weeks = (elapsedMinutes / (7L * 24L * 60L)).toInt()
            pluralStringResource(R.plurals.time_weeks_ago, weeks, weeks)
        }
    }
}
