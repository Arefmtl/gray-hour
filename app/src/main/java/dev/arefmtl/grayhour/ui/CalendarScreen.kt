package dev.arefmtl.grayhour.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.arefmtl.grayhour.GrayHourViewModel
import dev.arefmtl.grayhour.R
import dev.arefmtl.grayhour.ui.theme.BrutalButton
import dev.arefmtl.grayhour.ui.theme.BrutalCard
import dev.arefmtl.grayhour.ui.theme.GrayHourColors
import java.util.Calendar
import java.util.Locale

/**
 * Calendar view (v2): a month grid where each day shows the total minutes
 * spent in the listed apps that day. Tapping a day shows the per-app
 * breakdown for that day below the grid. Future days are not tappable.
 * Usage history comes from UsageStatsManager — no local persistence.
 */
@Composable
fun CalendarScreen(viewModel: GrayHourViewModel) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales.get(0) ?: Locale.getDefault()

    val todayCal = remember { Calendar.getInstance() }
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayMonth = todayCal.get(Calendar.MONTH)
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = todayCal.firstDayOfWeek

    var shownYear by remember { mutableStateOf(todayYear) }
    var shownMonth by remember { mutableStateOf(todayMonth) }

    val monthUsage by viewModel.monthUsage.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedUsage by viewModel.selectedUsage.collectAsState()
    val monitored by viewModel.monitoredApps.collectAsState()

    LaunchedEffect(shownYear, shownMonth) {
        viewModel.loadMonth(shownYear, shownMonth)
    }
    // First open: select today.
    LaunchedEffect(Unit) {
        viewModel.selectDay(todayYear, todayMonth, todayDay)
    }

    val monthCal = remember(shownYear, shownMonth) {
        Calendar.getInstance().apply { set(shownYear, shownMonth, 1) }
    }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val offset = (monthCal.get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7
    val totalCells = offset + daysInMonth
    val rows = (totalCells + 6) / 7
    val monthName = monthCal.getDisplayName(Calendar.MONTH, Calendar.LONG, locale) ?: ""
    val isCurrentMonth = shownYear == todayYear && shownMonth == todayMonth

    val weekdayOrder = remember(firstDayOfWeek) {
        (0 until 7).map { (firstDayOfWeek - 1 + it) % 7 + 1 }
    }
    val weekdayNames = remember(firstDayOfWeek, locale) {
        weekdayOrder.map { dow ->
            Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, dow) }
                .getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, locale) ?: ""
        }
    }

    fun isFuture(year: Int, month: Int, day: Int): Boolean {
        if (year != todayYear) return year > todayYear
        if (month != todayMonth) return month > todayMonth
        return day > todayDay
    }

    fun shiftMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            set(shownYear, shownMonth, 1)
            add(Calendar.MONTH, delta)
        }
        shownYear = cal.get(Calendar.YEAR)
        shownMonth = cal.get(Calendar.MONTH)
        viewModel.clearDaySelection()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.calendar_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Month navigation.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.width(88.dp).height(44.dp)) {
                BrutalButton(
                    text = stringResource(R.string.calendar_prev),
                    onClick = { shiftMonth(-1) },
                    inverted = true
                )
            }
            Text(
                text = Format.localizeDigits(context, "$monthName $shownYear"),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Box(modifier = Modifier.width(88.dp).height(44.dp)) {
                BrutalButton(
                    text = stringResource(R.string.calendar_next),
                    onClick = { shiftMonth(1) },
                    enabled = !isCurrentMonth,
                    inverted = true
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Weekday header.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (name in weekdayNames) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium,
                    color = GrayHourColors.Ash,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        // Month grid.
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 0 until 7) {
                    val day = row * 7 + col - offset + 1
                    if (day < 1 || day > daysInMonth) {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val future = isFuture(shownYear, shownMonth, day)
                        val selected = selectedDate?.let {
                            it.first == shownYear && it.second == shownMonth && it.third == day
                        } == true
                        val isToday = isCurrentMonth && day == todayDay
                        val minutes = monthUsage[day]?.let { Format.minutesOf(it) } ?: 0
                        val bg = when {
                            selected -> GrayHourColors.Ink
                            future -> GrayHourColors.Concrete
                            else -> GrayHourColors.Paper
                        }
                        val borderColor = when {
                            selected || isToday -> GrayHourColors.Ink
                            else -> GrayHourColors.Hairline
                        }
                        val textColor = when {
                            selected -> GrayHourColors.Paper
                            future -> GrayHourColors.Ash
                            else -> GrayHourColors.Ink
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(bg)
                                .border(2.dp, borderColor)
                                .then(
                                    if (future) Modifier
                                    else Modifier.clickable {
                                        viewModel.selectDay(shownYear, shownMonth, day)
                                    }
                                )
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = Format.localizeDigits(context, day.toString()),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                if (minutes > 0) {
                                    Text(
                                        text = Format.localizeDigits(context, minutes.toString()),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (selected) GrayHourColors.Paper else GrayHourColors.Ash
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Detail for the selected day.
        if (selectedDate != null) {
            val (year, month, day) = selectedDate!!
            val detailCal = Calendar.getInstance().apply { set(year, month, day) }
            val weekdayName = detailCal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, locale) ?: ""
            val detailMonthName = detailCal.getDisplayName(Calendar.MONTH, Calendar.LONG, locale) ?: ""
            val separator = if (Format.isPersian(context)) "، " else ", "
            val dateText = Format.localizeDigits(
                context,
                "$weekdayName$separator$day $detailMonthName $year"
            )
            val totalMinutes = Format.minutesOf(selectedUsage.values.sum())
            val perApp = monitored
                .map { pkg -> pkg to (selectedUsage[pkg] ?: 0L) }
                .filter { it.second > 0L }
                .sortedByDescending { it.second }

            BrutalCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = Format.localizeDigits(context, totalMinutes.toString()),
                            style = MaterialTheme.typography.displayMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.min_unit),
                            style = MaterialTheme.typography.bodyMedium,
                            color = GrayHourColors.Ash,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(R.string.calendar_total).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = GrayHourColors.Ash,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    if (perApp.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.calendar_no_usage),
                            style = MaterialTheme.typography.bodyMedium,
                            color = GrayHourColors.Ash
                        )
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        for ((packageName, millis) in perApp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                AppIcon(packageName, Modifier.size(36.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = viewModel.appLabel(packageName),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = Format.localizeDigits(
                                        context,
                                        Format.minutesOf(millis).toString()
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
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
                        }
                    }
                }
            }
        } else {
            Text(
                text = stringResource(R.string.calendar_tap_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = GrayHourColors.Ash
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
