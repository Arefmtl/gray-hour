package dev.arefmtl.grayhour.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import dev.arefmtl.grayhour.GrayHourViewModel
import dev.arefmtl.grayhour.R
import dev.arefmtl.grayhour.ui.theme.BrutalButton
import dev.arefmtl.grayhour.ui.theme.BrutalCard
import dev.arefmtl.grayhour.ui.theme.BrutalProgress
import dev.arefmtl.grayhour.ui.theme.GrayHourColors

@Composable
fun AppIcon(packageName: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(packageName) {
        try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(96, 96).asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier)
    } else {
        Box(
            modifier = modifier
                .background(GrayHourColors.Concrete)
                .border(2.dp, GrayHourColors.Ink)
        )
    }
}

@Composable
fun HomeScreen(viewModel: GrayHourViewModel) {
    val monitored by viewModel.monitoredApps.collectAsState()
    val usage by viewModel.usage.collectAsState()
    val serviceEnabled by viewModel.serviceEnabled.collectAsState()
    val threshold by viewModel.thresholdMinutes.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val grayscaleOn by viewModel.grayscaleOn.collectAsState()
    val context = LocalContext.current

    val totalMillis = monitored.sumOf { usage[it] ?: 0L }
    val totalMinutes = Format.minutesOf(totalMillis)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.today_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                // Grayscale status chip: solid black = gray now.
                Box(
                    modifier = Modifier
                        .background(if (grayscaleOn) GrayHourColors.Ink else GrayHourColors.Paper)
                        .border(2.dp, GrayHourColors.Ink)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (grayscaleOn) R.string.today_gray_on else R.string.today_gray_off
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (grayscaleOn) GrayHourColors.Paper else GrayHourColors.Ink
                    )
                }
            }
        }

        item {
            BrutalCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = stringResource(R.string.today_total).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = GrayHourColors.Ash
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = Format.localizeDigits(context, totalMinutes.toString()),
                            style = MaterialTheme.typography.displayLarge,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.min_unit),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GrayHourColors.Ash
                    )
                }
            }
        }

        if (!permissions.usageAccess) {
            item {
                BrutalCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.today_usage_access_missing),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }

        if (!serviceEnabled) {
            item {
                BrutalCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = stringResource(R.string.today_service_off),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            BrutalButton(
                                text = stringResource(R.string.today_turn_on),
                                onClick = { viewModel.setServiceEnabled(true) }
                            )
                        }
                    }
                }
            }
        }

        if (monitored.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.today_no_apps),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        items(monitored.sorted()) { packageName ->
            val usedMillis = usage[packageName] ?: 0L
            val usedMinutes = Format.minutesOf(usedMillis)
            val leftMinutes = (threshold - usedMinutes).coerceAtLeast(0)
            val fraction = usedMillis.toFloat() / (threshold * 60_000L).toFloat()
            val isGray = usedMinutes >= threshold
            BrutalCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(packageName, Modifier.size(44.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = viewModel.appLabel(packageName),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = packageName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = GrayHourColors.Ash
                            )
                        }
                        Text(
                            text = Format.localizeDigits(context, usedMinutes.toString()),
                            style = MaterialTheme.typography.displayMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.min_unit),
                            style = MaterialTheme.typography.bodyMedium,
                            color = GrayHourColors.Ash
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    BrutalProgress(
                        fraction = fraction,
                        modifier = Modifier.fillMaxWidth().height(14.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isGray) {
                            stringResource(R.string.today_gray_on)
                        } else {
                            stringResource(R.string.today_left) + ": " +
                                Format.localizeDigits(context, leftMinutes.toString()) + " " +
                                stringResource(R.string.min_unit)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isGray) GrayHourColors.Ink else GrayHourColors.Ash
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
