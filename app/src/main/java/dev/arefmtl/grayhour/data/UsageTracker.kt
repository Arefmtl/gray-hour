package dev.arefmtl.grayhour.data

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.util.Calendar

/**
 * Reads app usage through UsageStatsManager (PACKAGE_USAGE_STATS).
 * Everything is computed on the device; nothing is uploaded anywhere.
 */
class UsageTracker(context: Context) {

    private val appContext = context.applicationContext
    private val usageStatsManager =
        appContext.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val packageManager: PackageManager = appContext.packageManager

    /** Milliseconds [packageName] spent in the foreground since midnight today. */
    fun todayUsageMillis(packageName: String): Long {
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, startOfDay, now
        ) ?: return 0L
        return stats.firstOrNull { it.packageName == packageName }
            ?.totalTimeInForeground ?: 0L
    }

    /** Daily foreground time for every package in [packageNames], in one query. */
    fun todayUsageMillisFor(packageNames: Set<String>): Map<String, Long> {
        if (packageNames.isEmpty()) return emptyMap()
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, startOfDay, now
        ) ?: return packageNames.associateWith { 0L }
        val byPackage = stats.associate { it.packageName to it.totalTimeInForeground }
        return packageNames.associateWith { byPackage[it] ?: 0L }
    }

    /**
     * Foreground time for every package in [packageNames] on a given date.
     * [month] is 0-based, like [Calendar.MONTH]. Queries the daily bucket
     * for that date only: from midnight to midnight, capped at now for today.
     * Future dates return zeros without querying. UsageStatsManager already
     * keeps daily history, so no local persistence is needed.
     */
    fun usageMillisForDate(
        packageNames: Set<String>,
        year: Int,
        month: Int,
        day: Int
    ): Map<String, Long> {
        if (packageNames.isEmpty()) return emptyMap()
        val startOfDay = Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val startOfNextDay = startOfDay + 24L * 60L * 60L * 1000L
        val end = minOf(System.currentTimeMillis(), startOfNextDay)
        if (end <= startOfDay) return packageNames.associateWith { 0L }
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, startOfDay, end
        ) ?: return packageNames.associateWith { 0L }
        val byPackage = stats.associate { it.packageName to it.totalTimeInForeground }
        return packageNames.associateWith { byPackage[it] ?: 0L }
    }

    /**
     * The package currently in the foreground, from the last
     * MOVE_TO_FOREGROUND event in the past 60 seconds. Null when unknown
     * (screen off, no events, or no usage access).
     */
    fun currentForegroundApp(): String? {
        val now = System.currentTimeMillis()
        val events = usageStatsManager.queryEvents(now - 60_000L, now)
        val event = UsageEvents.Event()
        var lastForeground: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                lastForeground = event.packageName
            }
        }
        return lastForeground
    }

    /** Display label for a package, falling back to the package name. */
    fun appLabel(packageName: String): String {
        return try {
            val info = if (android.os.Build.VERSION.SDK_INT >=
                android.os.Build.VERSION_CODES.TIRAMISU
            ) {
                packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            packageManager.getApplicationLabel(info).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
    }

    /** All launchable installed apps (label + package), for the add-app picker.
     *  Uses a launcher-intent query, so QUERY_ALL_PACKAGES is not needed. */
    fun launchableApps(): List<LaunchableApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (android.os.Build.VERSION.SDK_INT >=
            android.os.Build.VERSION_CODES.TIRAMISU
        ) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
        return resolveInfos
            .mapNotNull { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName
                if (pkg == appContext.packageName) return@mapNotNull null
                val label = resolveInfo.loadLabel(packageManager).toString()
                LaunchableApp(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    data class LaunchableApp(val packageName: String, val label: String)
}
