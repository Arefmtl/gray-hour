package dev.arefmtl.grayhour.data

import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings

/**
 * Writes the Android monochrome (daltonizer) secure settings.
 *
 * Honest note: Android has NO per-app grayscale API. What this does is
 * toggle the *system-wide* monochrome mode, and GrayHour only turns it on
 * while a listed app is in the foreground, then restores color on exit.
 *
 * Writing these settings requires WRITE_SECURE_SETTINGS, which Android
 * grants only to system apps — or to any app through a one-time ADB grant
 * from a computer (no root):
 *   adb shell pm grant dev.arefmtl.grayhour android.permission.WRITE_SECURE_SETTINGS
 *
 * Secure settings keys (AOSP Settings.Secure):
 * - accessibility_display_daltonizer_enabled: 1 = on, 0 = off
 * - accessibility_display_daltonizer: 0 = monochrome, 11/12/13 = color-blindness
 *   simulations. 0 is the grayscale mode GrayHour uses.
 */
object Daltonizer {

    private const val KEY_ENABLED = "accessibility_display_daltonizer_enabled"
    private const val KEY_MODE = "accessibility_display_daltonizer"
    private const val MODE_MONOCHROME = 0

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(
            "android.permission.WRITE_SECURE_SETTINGS"
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Turns system monochrome on or off. Returns false when the ADB grant
     * is missing (SecurityException) — the caller shows the setup screen.
     */
    fun setGrayscale(context: Context, on: Boolean): Boolean {
        return try {
            val resolver = context.contentResolver
            Settings.Secure.putInt(resolver, KEY_ENABLED, if (on) 1 else 0)
            // Always pin the mode to monochrome, so a stale simulation
            // value from another tool can never leak in.
            Settings.Secure.putInt(resolver, KEY_MODE, MODE_MONOCHROME)
            true
        } catch (e: SecurityException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /** Best-effort read of the current state (0 when unreadable). */
    fun isGrayscaleOn(context: Context): Boolean {
        return try {
            val resolver = context.contentResolver
            val enabled = Settings.Secure.getInt(resolver, KEY_ENABLED, 0) == 1
            val mode = Settings.Secure.getInt(resolver, KEY_MODE, MODE_MONOCHROME)
            enabled && mode == MODE_MONOCHROME
        } catch (e: Settings.SettingNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }
}

/** Usage-access (PACKAGE_USAGE_STATS) is granted in Settings, not at runtime. */
fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (android.os.Build.VERSION.SDK_INT >=
        android.os.Build.VERSION_CODES.Q
    ) {
        appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
    } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
    }
    return mode == AppOpsManager.MODE_ALLOWED
}
