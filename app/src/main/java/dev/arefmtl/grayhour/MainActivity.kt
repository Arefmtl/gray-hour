package dev.arefmtl.grayhour

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.arefmtl.grayhour.data.AppListStore
import dev.arefmtl.grayhour.data.Daltonizer
import dev.arefmtl.grayhour.data.UsageTracker
import dev.arefmtl.grayhour.data.hasUsageAccess
import dev.arefmtl.grayhour.service.GrayHourService
import dev.arefmtl.grayhour.ui.AppsScreen
import dev.arefmtl.grayhour.ui.HomeScreen
import dev.arefmtl.grayhour.ui.SetupScreen
import dev.arefmtl.grayhour.ui.theme.BrutalButton
import dev.arefmtl.grayhour.ui.theme.GrayHourColors
import dev.arefmtl.grayhour.ui.theme.GrayHourTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PermissionState(
    val usageAccess: Boolean = false,
    val adbGrant: Boolean = false,
    val notifications: Boolean = false,
    val batteryIgnored: Boolean = false
)

class GrayHourViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val tracker = UsageTracker(context)
    private val powerManager =
        context.getSystemService(Application.POWER_SERVICE) as PowerManager

    val monitoredApps: StateFlow<Set<String>> =
        AppListStore.monitoredAppsFlow(context)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppListStore.DEFAULT_APPS)

    val serviceEnabled: StateFlow<Boolean> =
        AppListStore.serviceEnabledFlow(context)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val thresholdMinutes: StateFlow<Int> =
        AppListStore.thresholdMinutesFlow(context)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppListStore.DEFAULT_THRESHOLD_MINUTES)

    private val _usage = MutableStateFlow<Map<String, Long>>(emptyMap())
    val usage: StateFlow<Map<String, Long>> = _usage.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionState())
    val permissions: StateFlow<PermissionState> = _permissions.asStateFlow()

    private val _grayscaleOn = MutableStateFlow(false)
    val grayscaleOn: StateFlow<Boolean> = _grayscaleOn.asStateFlow()

    private val _testMessage = MutableStateFlow<String?>(null)
    val testMessage: StateFlow<String?> = _testMessage.asStateFlow()

    private var refreshJob: Job? = null

    init {
        refreshAll()
        refreshJob = viewModelScope.launch {
            while (isActive) {
                delay(20_000)
                refreshUsage()
                _grayscaleOn.value = Daltonizer.isGrayscaleOn(context)
            }
        }
    }

    fun refreshAll() {
        refreshUsage()
        refreshPermissions()
        _grayscaleOn.value = Daltonizer.isGrayscaleOn(context)
    }

    fun refreshUsage() {
        viewModelScope.launch {
            _usage.value = tracker.todayUsageMillisFor(monitoredApps.value)
        }
    }

    fun refreshPermissions() {
        val notificationsGranted =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        _permissions.value = PermissionState(
            usageAccess = hasUsageAccess(context),
            adbGrant = Daltonizer.hasPermission(context),
            notifications = notificationsGranted,
            batteryIgnored = powerManager.isIgnoringBatteryOptimizations(context.packageName)
        )
    }

    fun appLabel(packageName: String): String = tracker.appLabel(packageName)

    fun launchableApps(): List<UsageTracker.LaunchableApp> = tracker.launchableApps()

    fun addApp(packageName: String) {
        viewModelScope.launch {
            AppListStore.addApp(context, packageName)
            refreshUsage()
        }
    }

    fun removeApp(packageName: String) {
        viewModelScope.launch {
            AppListStore.removeApp(context, packageName)
            refreshUsage()
        }
    }

    fun setServiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            AppListStore.setServiceEnabled(context, enabled)
            if (enabled) GrayHourService.start(context) else GrayHourService.stop(context)
        }
    }

    /** 5-second grayscale test from the Setup screen. */
    fun testGrayscale() {
        if (!Daltonizer.hasPermission(context)) {
            _testMessage.value = "missing"
            return
        }
        val ok = Daltonizer.setGrayscale(context, true)
        if (!ok) {
            _testMessage.value = "missing"
            return
        }
        _testMessage.value = "on"
        _grayscaleOn.value = true
        Handler(Looper.getMainLooper()).postDelayed({
            Daltonizer.setGrayscale(context, false)
            _grayscaleOn.value = false
            _testMessage.value = "done"
        }, 5_000)
    }

    fun clearTestMessage() {
        _testMessage.value = null
    }
}

class MainActivity : ComponentActivity() {

    private val viewModel: GrayHourViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refreshPermissions()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GrayHourTheme {
                MainScreen(
                    viewModel = viewModel,
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
    }
}

private sealed class Destination(val route: String, val labelRes: Int) {
    object Today : Destination("today", R.string.nav_today)
    object Apps : Destination("apps", R.string.nav_apps)
    object Setup : Destination("setup", R.string.nav_setup)
}

private val DESTINATIONS = listOf(
    Destination.Today, Destination.Apps, Destination.Setup
)

@Composable
private fun MainScreen(
    viewModel: GrayHourViewModel,
    onRequestNotifications: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Custom brutalist bottom bar: three square buttons, black when selected.
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GrayHourColors.Paper)
                    .padding(12.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                for (destination in DESTINATIONS) {
                    val selected = currentRoute == destination.route
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        BrutalButton(
                            text = androidx.compose.ui.res.stringResource(destination.labelRes).uppercase(),
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            inverted = !selected
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = GrayHourColors.Paper
        ) {
            NavHost(
                navController = navController,
                startDestination = Destination.Today.route
            ) {
                composable(Destination.Today.route) { HomeScreen(viewModel) }
                composable(Destination.Apps.route) { AppsScreen(viewModel) }
                composable(Destination.Setup.route) {
                    SetupScreen(viewModel, onRequestNotifications)
                }
            }
        }
    }
}
