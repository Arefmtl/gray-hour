package dev.arefmtl.grayhour.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Local settings, stored on the device only. Nothing leaves the phone.
 *
 * - [monitoredApps]: package names the user wants GrayHour to watch.
 *   Instagram and X are pre-added; the user can add or remove any app.
 * - [thresholdMinutes]: daily foreground minutes in one listed app after
 *   which the screen goes grayscale while that app is open. v1: fixed 60.
 * - [serviceEnabled]: whether the watcher foreground service should run
 *   (also used to restart it after a reboot).
 */
object AppListStore {

    const val DEFAULT_THRESHOLD_MINUTES = 60

    /** Pre-added apps for v1: Instagram + X (Twitter). */
    val DEFAULT_APPS: Set<String> = setOf(
        "com.instagram.android", // Instagram
        "com.twitter.android"    // X (Twitter)
    )

    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
        name = "grayhour"
    )

    private val KEY_MONITORED_APPS = stringSetPreferencesKey("monitored_apps")
    private val KEY_THRESHOLD_MINUTES = intPreferencesKey("threshold_minutes")
    private val KEY_SERVICE_ENABLED = booleanPreferencesKey("service_enabled")

    fun monitoredAppsFlow(context: Context): Flow<Set<String>> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_MONITORED_APPS] ?: DEFAULT_APPS
        }

    fun thresholdMinutesFlow(context: Context): Flow<Int> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_THRESHOLD_MINUTES] ?: DEFAULT_THRESHOLD_MINUTES
        }

    fun serviceEnabledFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_SERVICE_ENABLED] ?: false
        }

    suspend fun isServiceEnabled(context: Context): Boolean =
        context.dataStore.data.first()[KEY_SERVICE_ENABLED] ?: false

    suspend fun addApp(context: Context, packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_MONITORED_APPS] ?: DEFAULT_APPS
            prefs[KEY_MONITORED_APPS] = current + packageName
        }
    }

    suspend fun removeApp(context: Context, packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_MONITORED_APPS] ?: DEFAULT_APPS
            prefs[KEY_MONITORED_APPS] = current - packageName
        }
    }

    suspend fun setServiceEnabled(context: Context, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SERVICE_ENABLED] = enabled
        }
    }
}
