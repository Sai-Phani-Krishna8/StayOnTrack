package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HabitEntity
import com.example.data.model.HabitBadge
import com.example.data.model.LogStatus
import com.example.data.model.TimeSlot
import com.example.ui.HabitDayUiItem
import com.example.ui.TodayUiState
import com.example.ui.components.CrispCard
import com.example.ui.components.PopIconBadge
import com.example.ui.components.PopPillTag
import com.example.ui.components.ThinPopProgressBar
import com.example.ui.theme.HabitAccent
import com.example.ui.theme.StayOnTrackDefaults
import com.example.util.DateUtils

@Composable
fun TodayScreen(
    state: TodayUiState,
    hapticsEnabled: Boolean,
    onSelectDate: (Long) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectSlotFilter: (TimeSlot?) -> Unit,
    onToggleDone: (HabitDayUiItem) -> Unit,
    onToggleMissed: (HabitDayUiItem) -> Unit,
    onAddHabitClick: () -> Unit,
    onEditHabitClick: (HabitEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isDark = StayOnTrackDefaults.colors.isDark
    val colors = StayOnTrackDefaults.colors

    val groupedItems = remember(state.items) {
        state.items.groupBy { TimeSlot.fromKey(it.habit.timeSlot) }
            .toSortedMap(compareBy { it.order })
    }

    val isToday = state.selectedDateEpochDay == state.todayEpochDay
    val progress = if (state.totalScheduledCount > 0) {
        state.doneCount.toFloat() / state.totalScheduledCount.toFloat()
    } else 0f

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial Top Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isToday) stringResource(R.string.nav_today)
                            else DateUtils.formatHeaderDate(state.selectedDateEpochDay),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isToday) DateUtils.formatHeaderDate(state.todayEpochDay)
                            else stringResource(R.string.app_name),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isToday) {
                        Surface(
                            onClick = onJumpToToday,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("jump_today_button")
                        ) {
                            Text(
                                text = stringResource(R.string.today_jump_today),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = colors.mintSoft,
                            border = BorderStroke(1.dp, colors.mint.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.mint)
                                )
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)
                                )
                            }
                        }
                    }
                }
            }

            // Crisp Progress Hero Card
            if (state.totalScheduledCount > 0) {
                item(key = "progress_card") {
                    CrispCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.today_progress_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (state.doneCount == state.totalScheduledCount) {
                                            stringResource(R.string.today_all_complete)
                                        } else {
                                            stringResource(
                                                R.string.today_subtitle_done,
                                                state.doneCount,
                                                state.totalScheduledCount
                                            )
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (progress >= 1f) colors.mint else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            ThinPopProgressBar(
                                progress = progress,
                                fillColor = colors.mint,
                                height = 10.dp
                            )
                            if (state.missedCount > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PopPillTag(
                                        text = "${state.doneCount} done",
                                        contentColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857),
                                        containerColor = colors.mintSoft,
                                        leadingDotColor = colors.mint
                                    )
                                    PopPillTag(
                                        text = "${state.missedCount} missed",
                                        contentColor = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                        containerColor = colors.coralSoft,
                                        leadingDotColor = colors.coral
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7-Day Horizontal Date Strip
            item(key = "date_strip") {
                CrispCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onShiftWeek(-1) },
                                modifier = Modifier.testTag("prev_week_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_prev_week),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = DateUtils.formatWeekRange(state.weekStartMonday),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { onShiftWeek(1) },
                                modifier = Modifier.testTag("next_week_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_week),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (0L..6L).forEach { offset ->
                                val epochDay = state.weekStartMonday + offset
                                val civil = DateUtils.fromEpochDay(epochDay)
                                val selected = epochDay == state.selectedDateEpochDay
                                val dayIsToday = epochDay == state.todayEpochDay
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else Color.Transparent
                                        )
                                        .border(
                                            width = if (!selected && dayIsToday) 1.5.dp else 0.dp,
                                            color = if (!selected && dayIsToday) colors.mint else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectDate(epochDay) }
                                        .padding(vertical = 10.dp)
                                        .testTag("date_pill_$offset"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = DateUtils.WEEKDAY_INITIAL[offset.toInt()],
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = civil.day.toString(),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (selected || dayIsToday) FontWeight.Bold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Time-of-Day Slot Filter Chips (only shown when user has habits)
            if (state.allActiveHabitsCount > 0) {
                item(key = "slot_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SlotFilterPill(
                            label = stringResource(R.string.today_filter_all),
                            selected = state.selectedSlotFilter == null,
                            onClick = { onSelectSlotFilter(null) },
                            testTag = "filter_all"
                        )
                        TimeSlot.entries.forEach { slot ->
                            SlotFilterPill(
                                label = slot.label,
                                selected = state.selectedSlotFilter == slot,
                                onClick = { onSelectSlotFilter(slot) },
                                testTag = "filter_${slot.key.lowercase()}"
                            )
                        }
                    }
                }
            }

            // Empty States vs Grouped Habit Cards
            if (state.allActiveHabitsCount == 0) {
                item(key = "empty_first_run") {
                    EmptyHabitsCard(
                        icon = Icons.Rounded.EventAvailable,
                        title = stringResource(R.string.today_empty_title),
                        subtitle = stringResource(R.string.today_empty_subtitle),
                        actionLabel = stringResource(R.string.today_add_habit),
                        onAction = onAddHabitClick
                    )
                }
            } else if (state.totalScheduledCount == 0) {
                item(key = "empty_rest_day") {
                    EmptyHabitsCard(
                        icon = Icons.Rounded.Spa,
                        title = stringResource(R.string.today_empty_day_title),
                        subtitle = stringResource(R.string.today_empty_day_subtitle),
                        actionLabel = stringResource(R.string.today_add_habit),
                        onAction = onAddHabitClick
                    )
                }
            } else if (state.items.isEmpty()) {
                item(key = "empty_filter") {
                    CrispCard(cornerRadius = 20.dp) {
                        Text(
                            text = stringResource(R.string.today_filter_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } else {
                groupedItems.forEach { (slot, slotItems) ->
                    item(key = "slot_header_${slot.key}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = slot.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${slotItems.count { it.status == LogStatus.DONE }}/${slotItems.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = StayOnTrackDefaults.colors.inkSubtle
                            )
                        }
                    }

                    items(slotItems, key = { "habit_${it.habit.id}" }) { item ->
                        HabitCheckInCard(
                            item = item,
                            isDark = isDark,
                            onToggleDone = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleDone(item)
                            },
                            onToggleMissed = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleMissed(item)
                            },
                            onEditClick = { onEditHabitClick(item.habit) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else StayOnTrackDefaults.colors.cardBorder
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HabitCheckInCard(
    item: HabitDayUiItem,
    isDark: Boolean,
    onToggleDone: () -> Unit,
    onToggleMissed: () -> Unit,
    onEditClick: () -> Unit
) {
    val accent = HabitAccent.fromKey(item.habit.accentColorKey)
    val badge = HabitBadge.fromKey(item.habit.iconKey)
    val colors = StayOnTrackDefaults.colors

    val isDone = item.status == LogStatus.DONE
    val isMissed = item.status == LogStatus.MISSED

    val borderColor by animateColorAsState(
        targetValue = when {
            isDone -> accent.color.copy(alpha = 0.55f)
            isMissed -> colors.coral.copy(alpha = 0.45f)
            else -> colors.cardBorder
        },
        animationSpec = tween(180),
        label = "habit_border"
    )

    CrispCard(
        borderColor = borderColor,
        containerColor = MaterialTheme.colorScheme.surface,
        cornerRadius = 22.dp,
        onClick = onEditClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_card_${item.habit.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PopIconBadge(
                icon = badge.icon,
                accentColor = if (isMissed) colors.coral else accent.color,
                containerColor = if (isMissed) colors.coralSoft else accent.containerColor(isDark),
                size = 46.dp,
                iconSize = 23.dp,
                contentDescription = badge.label
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (isMissed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isMissed) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.currentStreak > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = colors.tangerine,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.today_streak_days, item.currentStreak),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isDone && item.completedAtMinutes != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = accent.color,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = DateUtils.formatMinutes12h(item.completedAtMinutes),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent.color
                            )
                        }
                    } else if (item.habit.reminderEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = colors.inkSubtle,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = DateUtils.formatTime12h(
                                    item.habit.reminderHour,
                                    item.habit.reminderMinute
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.inkSubtle
                            )
                        }
                    }
                }
            }

            // Secondary Missed Toggle (48.dp touch target)
            IconButton(
                onClick = onToggleMissed,
                modifier = Modifier.testTag("habit_missed_${item.habit.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (isMissed) colors.coral else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_mark_missed, item.habit.title),
                        tint = if (isMissed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Primary Done Toggle (48.dp touch target)
            IconButton(
                onClick = onToggleDone,
                modifier = Modifier.testTag("habit_done_${item.habit.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDone) accent.color else Color.Transparent)
                        .border(
                            width = 2.dp,
                            color = if (isDone) accent.color else colors.cardBorder,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.cd_mark_done, item.habit.title),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHabitsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val isDark = StayOnTrackDefaults.colors.isDark
    val colors = StayOnTrackDefaults.colors

    CrispCard(cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PopIconBadge(
                icon = icon,
                accentColor = colors.mint,
                containerColor = if (isDark) colors.mintSoft else colors.mintSoft,
                size = 64.dp,
                iconSize = 30.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("empty_add_habit_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
