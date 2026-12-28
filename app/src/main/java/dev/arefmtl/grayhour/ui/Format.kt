package dev.arefmtl.grayhour.ui

import android.content.Context
import dev.arefmtl.grayhour.R
import java.util.Locale

/**
 * Small formatting helpers. Durations are shown in the UI language;
 * in Persian the digits are Persian digits (۱۲۳), in English Latin (123).
 */
object Format {

    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun isPersian(context: Context): Boolean {
        val lang = context.resources.configuration.locales.get(0)?.language
            ?: Locale.getDefault().language
        return lang == "fa"
    }

    fun localizeDigits(context: Context, text: String): String {
        if (!isPersian(context)) return text
        val out = StringBuilder(text.length)
        for (ch in text) {
            out.append(if (ch in '0'..'9') PERSIAN_DIGITS[ch - '0'] else ch)
        }
        return out.toString()
    }

    /** "1h 05m" / "42 min" / "12 s" — short, for the notification. */
    fun formatDurationShort(context: Context, millis: Long): String {
        val totalMinutes = (millis / 60_000L).toInt()
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        val raw = if (hours > 0) {
            context.getString(R.string.hour_min_format, hours, minutes)
        } else if (totalMinutes > 0) {
            context.getString(R.string.min_format, totalMinutes)
        } else {
            context.getString(R.string.sec_format, (millis / 1_000L).toInt())
        }
        return localizeDigits(context, raw)
    }

    /** Big-number form: "42" with a unit label next to it. Returns minutes used. */
    fun minutesOf(millis: Long): Int = (millis / 60_000L).toInt()
}
