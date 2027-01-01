package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HabitBadge
import com.example.domain.DayBarPoint
import com.example.domain.HabitBreakdownItem
import com.example.domain.MonthHeatmapCell
import com.example.domain.TimeSlotActivity
import com.example.ui.InsightsRange
import com.example.ui.InsightsUiState
import com.example.ui.components.CrispCard
import com.example.ui.components.PopIconBadge
import com.example.ui.components.SegmentedPillSwitch
import com.example.ui.components.ThinPopProgressBar
import com.example.ui.theme.HabitAccent
import com.example.ui.theme.StayOnTrackDefaults
import com.example.util.DateUtils
import com.example.util.TimeBucket

@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onSelectRange: (InsightsRange) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StayOnTrackDefaults.colors
    val isDark = colors.isDark
    val snapshot = state.snapshot

    val periodLabel = if (state.range == InsightsRange.WEEKLY) {
        DateUtils.formatWeekRange(state.weekMondayEpochDay)
    } else {
        DateUtils.formatMonthYear(state.monthYear, state.monthNumber)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "insights_header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.insights_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.insights_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "range_toggle") {
                SegmentedPillSwitch(
                    options = listOf(
                        InsightsRange.WEEKLY to stringResource(R.string.insights_range_weekly),
                        InsightsRange.MONTHLY to stringResource(R.string.insights_range_monthly)
                    ),
                    selected = state.range,
                    onSelect = onSelectRange,
                    testTagPrefix = "insights_range"
                )
            }

            item(key = "period_nav") {
                CrispCard(cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onShiftPeriod(-1) },
                            modifier = Modifier.testTag("insights_prev_period")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = stringResource(
                                    if (state.range == InsightsRange.WEEKLY) R.string.cd_prev_week
                                    else R.string.cd_prev_month
                                ),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = { onShiftPeriod(1) },
                            modifier = Modifier.testTag("insights_next_period")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = stringResource(
                                    if (state.range == InsightsRange.WEEKLY) R.string.cd_next_week
                                    else R.string.cd_next_month
                                ),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2x2 KPI Bento Grid
            item(key = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile(
                            title = stringResource(R.string.insights_kpi_rate),
                            value = "${snapshot.completionRatePercent}%",
                            icon = Icons.Rounded.Bolt,
                            accent = HabitAccent.MINT,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            title = stringResource(R.string.insights_kpi_streak),
                            value = "${snapshot.bestStreakDays}d",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accent = HabitAccent.TANGERINE,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiTile(
                            title = stringResource(R.string.insights_kpi_done),
                            value = snapshot.totalDoneCount.toString(),
                            icon = Icons.Rounded.CheckCircleOutline,
                            accent = HabitAccent.SKY,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            title = stringResource(R.string.insights_kpi_peak),
                            value = snapshot.peakTimeBucket?.label
                                ?: stringResource(R.string.insights_no_peak),
                            icon = Icons.Rounded.Schedule,
                            accent = HabitAccent.VIOLET,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (!snapshot.hasAnyLogsInRange && snapshot.habitBreakdown.isEmpty()) {
                item(key = "insights_empty") {
                    CrispCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PopIconBadge(
                                icon = Icons.Rounded.BarChart,
                                accentColor = colors.violet,
                                containerColor = HabitAccent.VIOLET.containerColor(isDark),
                                size = 56.dp,
                                iconSize = 26.dp
                            )
                            Text(
                                text = stringResource(R.string.insights_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.insights_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Weekly Bar Chart OR Monthly Heatmap Card
                item(key = "main_chart") {
                    if (state.range == InsightsRange.WEEKLY) {
                        WeeklyBarChartCard(bars = snapshot.weeklyBars)
                    } else {
                        MonthlyHeatmapCard(
                            leadingEmpty = snapshot.monthLeadingEmptyCells,
                            cells = snapshot.monthCells
                        )
                    }
                }

                // Time-of-Day Distribution Card
                item(key = "time_of_day_chart") {
                    TimeOfDayChartCard(
                        activities = snapshot.timeOfDayActivity,
                        isDark = isDark
                    )
                }

                // Habit Consistency Breakdown
                if (snapshot.habitBreakdown.isNotEmpty()) {
                    item(key = "breakdown_header") {
                        Text(
                            text = stringResource(R.string.insights_top_habits_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                        )
                    }
                    items(snapshot.habitBreakdown, key = { "breakdown_${it.habit.id}" }) { entry ->
                        HabitBreakdownCard(item = entry, isDark = isDark)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: HabitAccent,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    CrispCard(modifier = modifier, cornerRadius = 22.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PopIconBadge(
                icon = icon,
                accentColor = accent.color,
                containerColor = accent.containerColor(isDark),
                size = 38.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WeeklyBarChartCard(bars: List<DayBarPoint>) {
    val colors = StayOnTrackDefaults.colors
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val today = DateUtils.todayEpochDay()

    CrispCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.insights_weekly_chart_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${bars.sumOf { it.doneCount }} done",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.mint
                )
            }

            // Static CPU-friendly Compose Canvas chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                val count = bars.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                bars.forEachIndexed { idx, point ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius
                    )
                    // Fill
                    if (point.rate > 0f) {
                        val fillHeight = (size.height * point.rate).coerceAtLeast(barWidth)
                        val barColor = when {
                            point.epochDay == today -> colors.sky
                            point.rate >= 0.8f -> colors.mint
                            point.rate >= 0.4f -> colors.tangerine
                            else -> colors.coral
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, size.height - fillHeight),
                            size = Size(barWidth, fillHeight),
                            cornerRadius = radius
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                bars.forEach { point ->
                    val isToday = point.epochDay == today
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium
                            ),
                            color = if (isToday) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${point.doneCount}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = StayOnTrackDefaults.colors.inkSubtle
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyHeatmapCard(
    leadingEmpty: Int,
    cells: List<MonthHeatmapCell>
) {
    val colors = StayOnTrackDefaults.colors
    val today = DateUtils.todayEpochDay()
    val totalSlots = leadingEmpty + cells.size
    val rows = (totalSlots + 6) / 7

    CrispCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.insights_monthly_chart_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Weekday header
            Row(modifier = Modifier.fillMaxWidth()) {
                DateUtils.WEEKDAY_INITIAL.forEach { initial ->
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSubtle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Grid rows
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (c in 0 until 7) {
                            val idx = r * 7 + c - leadingEmpty
                            if (idx !in cells.indices) {
                                Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val cell = cells[idx]
                                val cellColor = when {
                                    cell.isFuture -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    cell.rate <= 0f -> MaterialTheme.colorScheme.surfaceVariant
                                    cell.rate < 0.4f -> colors.mint.copy(alpha = 0.28f)
                                    cell.rate < 0.75f -> colors.mint.copy(alpha = 0.62f)
                                    else -> colors.mint
                                }
                                val isToday = cell.epochDay == today
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cellColor)
                                        .border(
                                            width = if (isToday) 2.dp else 0.dp,
                                            color = if (isToday) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cell.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (cell.rate >= 0.75f) Color.White
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeOfDayChartCard(
    activities: List<TimeSlotActivity>,
    isDark: Boolean
) {
    CrispCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.insights_time_chart_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.insights_time_chart_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                activities.forEach { entry ->
                    val accent = when (entry.bucket) {
                        TimeBucket.MORNING -> HabitAccent.TANGERINE
                        TimeBucket.AFTERNOON -> HabitAccent.SKY
                        TimeBucket.EVENING -> HabitAccent.VIOLET
                        TimeBucket.NIGHT -> HabitAccent.CORAL
                    }
                    val pct = (entry.share * 100).toInt()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.bucket.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${entry.count} (${pct}%)",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (entry.count > 0) accent.color
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ThinPopProgressBar(
                            progress = entry.share,
                            fillColor = accent.color,
                            trackColor = accent.containerColor(isDark),
                            height = 10.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitBreakdownCard(
    item: HabitBreakdownItem,
    isDark: Boolean
) {
    val accent = HabitAccent.fromKey(item.habit.accentColorKey)
    val badge = HabitBadge.fromKey(item.habit.iconKey)
    val pct = (item.completionRate * 100).toInt()

    CrispCard(cornerRadius = 20.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PopIconBadge(
                    icon = badge.icon,
                    accentColor = accent.color,
                    containerColor = accent.containerColor(isDark),
                    size = 42.dp,
                    iconSize = 21.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.insights_habit_counts,
                            item.doneCount,
                            item.missedCount
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = accent.color
                )
            }
            ThinPopProgressBar(
                progress = item.completionRate,
                fillColor = accent.color,
                trackColor = accent.containerColor(isDark),
                height = 7.dp
            )
        }
    }
}
