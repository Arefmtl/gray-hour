package dev.arefmtl.grayhour.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.arefmtl.grayhour.GrayHourViewModel
import dev.arefmtl.grayhour.R
import dev.arefmtl.grayhour.ui.theme.BrutalButton
import dev.arefmtl.grayhour.ui.theme.BrutalCard
import dev.arefmtl.grayhour.ui.theme.GrayHourColors

@Composable
fun AppsScreen(viewModel: GrayHourViewModel) {
    val monitored by viewModel.monitoredApps.collectAsState()
    val usage by viewModel.usage.collectAsState()
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.apps_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.apps_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = GrayHourColors.Ash
        )
        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.fillMaxWidth().height(52.dp)) {
            BrutalButton(
                text = stringResource(R.string.apps_add),
                onClick = { showPicker = true }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (monitored.isEmpty()) {
            Text(
                text = stringResource(R.string.apps_empty),
                style = MaterialTheme.typography.bodyLarge
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(monitored.sorted()) { packageName ->
                BrutalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(packageName, Modifier.size(44.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = viewModel.appLabel(packageName),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = stringResource(R.string.today_used) + ": " +
                                    Format.minutesOf(usage[packageName] ?: 0L).toString() + " " +
                                    stringResource(R.string.min_unit),
                                style = MaterialTheme.typography.bodyMedium,
                                color = GrayHourColors.Ash
                            )
                        }
                        Box(modifier = Modifier.width(96.dp).height(40.dp)) {
                            BrutalButton(
                                text = stringResource(R.string.apps_remove),
                                onClick = { viewModel.removeApp(packageName) },
                                inverted = true
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        AddAppDialog(
            viewModel = viewModel,
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun AddAppDialog(
    viewModel: GrayHourViewModel,
    onDismiss: () -> Unit
) {
    val monitored by viewModel.monitoredApps.collectAsState()
    var query by remember { mutableStateOf("") }
    val allApps = remember { viewModel.launchableApps() }
    val filtered = remember(query, allApps) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allApps
        else allApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = GrayHourColors.Paper,
        title = {
            Text(
                text = stringResource(R.string.apps_add),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.apps_search_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GrayHourColors.Ink,
                        unfocusedBorderColor = GrayHourColors.Ink,
                        cursorColor = GrayHourColors.Ink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered) { app ->
                        val inList = monitored.contains(app.packageName)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AppIcon(app.packageName, Modifier.size(36.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GrayHourColors.Ash
                                )
                            }
                            if (inList) {
                                Text(
                                    text = stringResource(R.string.apps_in_list),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GrayHourColors.Ash
                                )
                            } else {
                                Box(modifier = Modifier.width(72.dp).height(36.dp)) {
                                    BrutalButton(
                                        text = "+",
                                        onClick = { viewModel.addApp(app.packageName) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            Box(modifier = Modifier.width(96.dp).height(44.dp)) {
                BrutalButton(
                    text = stringResource(R.string.close),
                    onClick = onDismiss,
                    inverted = true
                )
            }
        }
    )
}
