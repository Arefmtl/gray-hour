package dev.arefmtl.grayhour.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import dev.arefmtl.grayhour.MainActivity
import dev.arefmtl.grayhour.R
import dev.arefmtl.grayhour.data.AppListStore
import dev.arefmtl.grayhour.data.Daltonizer
import dev.arefmtl.grayhour.data.UsageTracker
import dev.arefmtl.grayhour.data.hasUsageAccess
import dev.arefmtl.grayhour.ui.Format
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The watcher. Runs as a foreground service and, every [POLL_INTERVAL_MS],
 * while the screen is on:
 *  1. finds the foreground app,
 *  2. if it is a listed app and its daily foreground time is past the
 *     threshold (v1: 60 min), turns system monochrome ON,
 *  3. otherwise — different app, or back under the threshold — restores color.
 *
 * Daily totals come from UsageStatsManager, so the count resets at midnight
 * by itself. The service never turns grayscale on for an unlisted app and
 * always restores color when it stops.
 */
class GrayHourService : Service() {

    companion object {
        private const val CHANNEL_ID = "grayhour_watcher"
        private const val NOTIFICATION_ID = 1
        const val POLL_INTERVAL_MS = 15_000L

        fun start(context: Context) {
            val intent = Intent(context, GrayHourService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, GrayHourService::class.java)
            context.stopService(intent)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var tracker: UsageTracker
    private lateinit var powerManager: PowerManager

    private val handler = Handler(Looper.getMainLooper())
    private var grayscaleOn = false
    private var lastNotifiedText: String? = null

    private val pollRunnable = object : Runnable {
        override fun run() {
            tick()
            handler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        tracker = UsageTracker(this)
        powerManager = getSystemService(POWER_SERVICE) as PowerManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(null))
        handler.post(pollRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Keep running until explicitly stopped; the system may restart us.
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(pollRunnable)
        scope.cancel()
        // Never leave the phone gray when the watcher stops.
        if (grayscaleOn) {
            Daltonizer.setGrayscale(this, false)
            grayscaleOn = false
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun tick() {
        // Do nothing while the screen is off — saves battery and there is
        // nothing to gray out anyway.
        if (!powerManager.isInteractive) return
        if (!hasUsageAccess(this)) return

        scope.launch {
            val monitored = AppListStore.monitoredAppsFlow(this@GrayHourService).first()
            val threshold = AppListStore.thresholdMinutesFlow(this@GrayHourService).first()
            val foreground = tracker.currentForegroundApp()
            val thresholdMs = threshold * 60_000L

            if (foreground != null && monitored.contains(foreground)) {
                val used = tracker.todayUsageMillis(foreground)
                updateNotification(tracker.appLabel(foreground), used, threshold)
                if (used >= thresholdMs && !grayscaleOn) {
                    if (Daltonizer.setGrayscale(this@GrayHourService, true)) {
                        grayscaleOn = true
                    }
                } else if (used < thresholdMs && grayscaleOn) {
                    Daltonizer.setGrayscale(this@GrayHourService, false)
                    grayscaleOn = false
                }
            } else {
                updateNotification(null, 0L, threshold)
                if (grayscaleOn) {
                    Daltonizer.setGrayscale(this@GrayHourService, false)
                    grayscaleOn = false
                }
            }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_title),
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification(appLabel: String?, usedMillis: Long, thresholdMinutes: Int) {
        val text = if (appLabel != null) {
            getString(
                R.string.notif_text,
                appLabel,
                Format.formatDurationShort(this, usedMillis)
            )
        } else {
            getString(R.string.notif_title)
        }
        if (text == lastNotifiedText) return
        lastNotifiedText = text
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(text: String?): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(text ?: getString(R.string.tagline))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }
}
