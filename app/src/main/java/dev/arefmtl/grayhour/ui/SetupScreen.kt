package dev.arefmtl.grayhour.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.arefmtl.grayhour.GrayHourViewModel
import dev.arefmtl.grayhour.R
import dev.arefmtl.grayhour.ui.theme.BrutalButton
import dev.arefmtl.grayhour.ui.theme.BrutalCard
import dev.arefmtl.grayhour.ui.theme.GrayHourColors

@Composable
private fun SetupStep(
    title: String,
    description: String,
    done: Boolean,
    content: @Composable () -> Unit = {}
) {
    BrutalCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.background(
                        if (done) GrayHourColors.Ink else GrayHourColors.Concrete
                    )
                ) {
                    Text(
                        text = stringResource(
                            if (done) R.string.status_done else R.string.status_missing
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (done) GrayHourColors.Paper else GrayHourColors.Ink,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = GrayHourColors.Ash
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SetupScreen(
    viewModel: GrayHourViewModel,
    onRequestNotifications: () -> Unit
) {
    val context = LocalContext.current
    val permissions by viewModel.permissions.collectAsState()
    val serviceEnabled by viewModel.serviceEnabled.collectAsState()
    val testMessage by viewModel.testMessage.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            Column {
                Text(
                    text = stringResource(R.string.setup_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.setup_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = GrayHourColors.Ash
                )
            }
        }

        item {
            SetupStep(
                title = stringResource(R.string.setup_step_usage),
                description = stringResource(R.string.setup_step_usage_desc),
                done = permissions.usageAccess
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    BrutalButton(
                        text = stringResource(R.string.setup_step_usage_btn),
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                            )
                        }
                    )
                }
            }
        }

        item {
            SetupStep(
                title = stringResource(R.string.setup_step_adb),
                description = stringResource(R.string.setup_step_adb_desc),
                done = permissions.adbGrant
            ) {
                Column {
                    // The exact command, in monospace, selectable.
                    Text(
                        text = stringResource(R.string.setup_step_adb_cmd),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = GrayHourColors.Ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f).height(48.dp)) {
                            BrutalButton(
                                text = stringResource(R.string.setup_step_adb_copy),
                                onClick = {
                                    val clipboard = context.getSystemService(
                                        Context.CLIPBOARD_SERVICE
                                    ) as ClipboardManager
                                    clipboard.setPrimaryClip(
                                        ClipData.newPlainText(
                                            "adb",
                                            context.getString(R.string.setup_step_adb_cmd)
                                        )
                                    )
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.setup_step_adb_copied),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                        Box(modifier = Modifier.weight(1f).height(48.dp)) {
                            BrutalButton(
                                text = stringResource(R.string.setup_step_adb_test),
                                onClick = { viewModel.testGrayscale() },
                                enabled = permissions.adbGrant,
                                inverted = true
                            )
                        }
                    }
                    when (testMessage) {
                        "missing" -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.setup_step_adb_test_missing),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        "on" -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.setup_step_adb_test_on),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        "done" -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.setup_step_adb_test_done),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.setup_step_adb_how),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GrayHourColors.Ash
                    )
                }
            }
        }

        item {
            SetupStep(
                title = stringResource(R.string.setup_step_notif),
                description = stringResource(R.string.setup_step_notif_desc),
                done = permissions.notifications
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    BrutalButton(
                        text = stringResource(R.string.setup_step_notif_btn),
                        onClick = onRequestNotifications,
                        enabled = !permissions.notifications
                    )
                }
            }
        }

        item {
            SetupStep(
                title = stringResource(R.string.setup_step_battery),
                description = stringResource(R.string.setup_step_battery_desc),
                done = permissions.batteryIgnored
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    BrutalButton(
                        text = stringResource(R.string.setup_step_battery_btn),
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:" + context.packageName)
                            )
                            context.startActivity(intent)
                        },
                        enabled = !permissions.batteryIgnored
                    )
                }
            }
        }

        item {
            BrutalCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = stringResource(R.string.setup_watcher),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            if (serviceEnabled) R.string.setup_watcher_on
                            else R.string.setup_watcher_off
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = GrayHourColors.Ash
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        BrutalButton(
                            text = stringResource(
                                if (serviceEnabled) R.string.setup_watcher_btn_off
                                else R.string.setup_watcher_btn_on
                            ),
                            onClick = { viewModel.setServiceEnabled(!serviceEnabled) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
