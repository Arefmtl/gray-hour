package dev.arefmtl.grayhour.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.arefmtl.grayhour.data.AppListStore
import dev.arefmtl.grayhour.service.GrayHourService
import kotlinx.coroutines.runBlocking

/**
 * Restarts the watcher after a reboot — but only if the user had it on.
 * (The flag lives in DataStore, on the device.)
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = runBlocking { AppListStore.isServiceEnabled(context) }
        if (enabled) {
            GrayHourService.start(context)
        }
    }
}
