package com.iaso.app.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iaso.app.R
import com.iaso.app.core.designsystem.IasoBrandMark
import com.iaso.app.core.designsystem.IasoThemeTokens
import com.iaso.app.core.designsystem.StatusBadge
import com.iaso.app.core.designsystem.SwissSectionHeader
import com.iaso.app.core.designsystem.SwissSurfaceCard
import com.iaso.app.core.model.DoseInstance
import com.iaso.app.core.model.DoseState
import com.iaso.app.core.util.Formatters
import com.iaso.app.core.util.HapticHelper
import java.time.LocalDate

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onAddMedicineClick: () -> Unit,
    onOpenRefills: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isToday = uiState.selectedDate == LocalDate.now()

    val onTakeDose: (String) -> Unit = { id ->
        if (uiState.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
        viewModel.recordTaken(id)
    }
    val onSnoozeDose: (String) -> Unit = { id ->
        if (uiState.hapticsEnabled) HapticHelper.vibrateSoftTick(context)
        viewModel.recordSnooze(id)
    }
    val onSkipDose: (String) -> Unit = { id ->
        if (uiState.hapticsEnabled) HapticHelper.vibrateSoftTick(context)
        viewModel.recordSkip(id)
    }

    val heroDose = uiState.nextDose
    val overdueRemainder = uiState.overdueDoses.filter { it.id != heroDose?.id }
    val dueNowRemainder = uiState.dueNowDoses.filter { it.id != heroDose?.id }
    val snoozedRemainder = uiState.snoozedDoses.filter { it.id != heroDose?.id }
    val upcomingRemainder = uiState.upcomingDoses.filter { it.id != heroDose?.id }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SwissTodayHeader(
                    selectedDate = uiState.selectedDate,
                    isToday = isToday,
                    onPreviousDay = {
                        if (uiState.hapticsEnabled) HapticHelper.vibrateSoftTick(context)
                        viewModel.selectPreviousDay()
                    },
                    onNextDay = {
                        if (uiState.hapticsEnabled) HapticHelper.vibrateSoftTick(context)
                        viewModel.selectNextDay()
                    },
                    onReturnToToday = {
                        if (uiState.hapticsEnabled) HapticHelper.vibrateSoftTick(context)
                        viewModel.returnToToday()
                    }
                )
            }

            if (uiState.lowStockAlerts.isNotEmpty()) {
                item {
                    val count = uiState.lowStockAlerts.size
                    val firstMedName = uiState.lowStockAlerts.first().medicine.name
                    val label = if (count == 1) {
                        "$firstMedName is running low — Check Refills"
                    } else {
                        "$count medicines are running low — Check Refills"
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenRefills),
                        color = IasoThemeTokens.extended.snoozedBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = IasoThemeTokens.extended.snoozedFg,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = IasoThemeTokens.extended.snoozedFg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (uiState.stats.totalScheduled > 0) {
                item {
                    DailyProgressStrip(stats = uiState.stats)
                }
            }

            if (heroDose != null) {
                item {
                    SwissSectionHeader(title = stringResource(R.string.today_next_up))
                    NextDoseHeroCard(
                        dose = heroDose,
                        isOverdue = heroDose in uiState.overdueDoses,
                        isDueNow = heroDose in uiState.dueNowDoses,
                        isSnoozed = heroDose.state == DoseState.SNOOZED,
                        snoozeMinutes = uiState.defaultSnoozeMinutes,
                        use24HourFormat = uiState.use24HourFormat,
                        onTake = { onTakeDose(heroDose.id) },
                        onSnooze = { onSnoozeDose(heroDose.id) },
                        onSkip = { onSkipDose(heroDose.id) }
                    )
                }
            }

            if (overdueRemainder.isNotEmpty()) {
                item {
                    SwissSectionHeader(
                        title = "Overdue (${overdueRemainder.size})",
                        color = IasoThemeTokens.extended.overdueFg
                    )
                }
                items(overdueRemainder, key = { "overdue_${it.id}" }) { dose ->
                    DoseCard(
                        dose = dose,
                        bucket = DoseCardBucket.OVERDUE,
                        snoozeMinutes = uiState.defaultSnoozeMinutes,
                        use24HourFormat = uiState.use24HourFormat,
                        onTake = { onTakeDose(dose.id) },
                        onSnooze = { onSnoozeDose(dose.id) },
                        onSkip = { onSkipDose(dose.id) }
                    )
                }
            }

            if (dueNowRemainder.isNotEmpty()) {
                item {
                    SwissSectionHeader(
                        title = "${stringResource(R.string.today_due_now_section)} (${dueNowRemainder.size})",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(dueNowRemainder, key = { "due_${it.id}" }) { dose ->
                    DoseCard(
                        dose = dose,
                        bucket = DoseCardBucket.DUE_NOW,
                        snoozeMinutes = uiState.defaultSnoozeMinutes,
                        use24HourFormat = uiState.use24HourFormat,
                        onTake = { onTakeDose(dose.id) },
                        onSnooze = { onSnoozeDose(dose.id) },
                        onSkip = { onSkipDose(dose.id) }
                    )
                }
            }

            if (snoozedRemainder.isNotEmpty()) {
                item {
                    SwissSectionHeader(
                        title = "${stringResource(R.string.today_snoozed_section)} (${snoozedRemainder.size})",
                        color = IasoThemeTokens.extended.snoozedFg
                    )
                }
                items(snoozedRemainder, key = { "snoozed_${it.id}" }) { dose ->
                    DoseCard(
                        dose = dose,
                        bucket = DoseCardBucket.SNOOZED,
                        snoozeMinutes = uiState.defaultSnoozeMinutes,
                        use24HourFormat = uiState.use24HourFormat,
                        onTake = { onTakeDose(dose.id) },
                        onSnooze = { onSnoozeDose(dose.id) },
                        onSkip = { onSkipDose(dose.id) }
                    )
                }
            }

            if (upcomingRemainder.isNotEmpty()) {
                item {
                    SwissSectionHeader(title = "${stringResource(R.string.today_upcoming_section)} (${upcomingRemainder.size})")
                }
                items(upcomingRemainder, key = { "upcoming_${it.id}" }) { dose ->
                    DoseCard(
                        dose = dose,
                        bucket = DoseCardBucket.UPCOMING,
                        snoozeMinutes = uiState.defaultSnoozeMinutes,
                        use24HourFormat = uiState.use24HourFormat,
                        onTake = { onTakeDose(dose.id) },
                        onSnooze = { onSnoozeDose(dose.id) },
                        onSkip = { onSkipDose(dose.id) }
                    )
                }
            }

            if (uiState.completedDoses.isNotEmpty()) {
                item {
                    SwissSectionHeader(title = "${stringResource(R.string.today_completed_section)} (${uiState.completedDoses.size})")
                }
                items(uiState.completedDoses, key = { "completed_${it.id}" }) { dose ->
                    CompletedDoseCard(
                        dose = dose,
                        use24HourFormat = uiState.use24HourFormat
                    )
                }
            }

            if (uiState.stats.totalScheduled == 0 && uiState.completedDoses.isEmpty() && !uiState.isLoading) {
                item {
                    EmptyTodayCard(onAddMedicineClick = onAddMedicineClick)
                }
            }
        }

        FloatingActionButton(
            onClick = onAddMedicineClick,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.today_add_medicine))
        }
    }
}

private enum class DoseCardBucket {
    OVERDUE, DUE_NOW, SNOOZED, UPCOMING
}

@Composable
private fun SwissTodayHeader(
    selectedDate: LocalDate,
    isToday: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onReturnToToday: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IasoBrandMark(
                    size = 34.dp,
                    tileStyle = true,
                    modifier = Modifier.padding(end = 12.dp)
                )
                Column {
                    Text(
                        text = if (isToday) stringResource(R.string.nav_today) else Formatters.formatFullDate(selectedDate),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (isToday) {
                        Text(
                            text = Formatters.formatFullDate(selectedDate),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousDay) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.today_previous_day_cd)
                    )
                }
                IconButton(onClick = onNextDay) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.today_next_day_cd)
                    )
                }
            }
        }

        if (!isToday) {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onReturnToToday,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = stringResource(R.string.today_return_to_today),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun DailyProgressStrip(stats: AdherenceStats) {
    SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stats.takenCount} of ${stats.totalScheduled} doses taken",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${stats.completionPercentage}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { stats.completionFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(100.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
private fun NextDoseHeroCard(
    dose: DoseInstance,
    isOverdue: Boolean,
    isDueNow: Boolean,
    isSnoozed: Boolean,
    snoozeMinutes: Int,
    use24HourFormat: Boolean,
    onTake: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit
) {
    val ext = IasoThemeTokens.extended
    val isActionableNow = isOverdue || isDueNow || isSnoozed

    val badgeColors = when {
        isOverdue -> ext.overdueBg to ext.overdueFg
        isSnoozed -> ext.snoozedBg to ext.snoozedFg
        isDueNow -> ext.dueBg to ext.dueFg
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    val badgeText = when {
        isOverdue -> "Overdue"
        isSnoozed -> "Snoozed"
        isDueNow -> "Due now"
        else -> "Scheduled"
    }

    val timeLabel = if (isSnoozed && dose.snoozeUntil != null) {
        "Snoozed until ${Formatters.formatTime(dose.snoozeUntil, use24HourFormat)}"
    } else {
        Formatters.formatTime(dose.scheduledDateTime, use24HourFormat)
    }

    SwissSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isOverdue) ext.overdueFg else if (isDueNow) MaterialTheme.colorScheme.primary else ext.hairlineBorder
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                StatusBadge(
                    text = badgeText,
                    backgroundColor = badgeColors.first,
                    contentColor = badgeColors.second
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = dose.medicineName,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dose.doseText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onTake,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(100.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isActionableNow) stringResource(R.string.action_take) else stringResource(R.string.action_take_early),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isActionableNow) {
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp),
                        shape = RoundedCornerShape(100.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, ext.hairlineBorder)
                    ) {
                        Text(
                            text = "Snooze ${snoozeMinutes}m",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp),
                    shape = RoundedCornerShape(100.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    border = BorderStroke(1.dp, ext.hairlineBorder)
                ) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun DoseCard(
    dose: DoseInstance,
    bucket: DoseCardBucket,
    snoozeMinutes: Int,
    use24HourFormat: Boolean,
    onTake: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit
) {
    val ext = IasoThemeTokens.extended
    val isActionableNow = bucket != DoseCardBucket.UPCOMING

    val timeLabel = if (bucket == DoseCardBucket.SNOOZED && dose.snoozeUntil != null) {
        "Until ${Formatters.formatTime(dose.snoozeUntil, use24HourFormat)}"
    } else {
        Formatters.formatTime(dose.scheduledDateTime, use24HourFormat)
    }

    val (badgeText, badgeColors) = when (bucket) {
        DoseCardBucket.OVERDUE -> "Overdue" to (ext.overdueBg to ext.overdueFg)
        DoseCardBucket.DUE_NOW -> "Due now" to (ext.dueBg to ext.dueFg)
        DoseCardBucket.SNOOZED -> "Snoozed" to (ext.snoozedBg to ext.snoozedFg)
        DoseCardBucket.UPCOMING -> "Later" to (MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant)
    }

    SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (bucket == DoseCardBucket.OVERDUE) ext.overdueFg else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dose.medicineName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = dose.doseText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(
                    text = badgeText,
                    backgroundColor = badgeColors.first,
                    contentColor = badgeColors.second
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTake,
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    shape = RoundedCornerShape(100.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = if (isActionableNow) stringResource(R.string.action_take) else stringResource(R.string.action_take_early),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (isActionableNow) {
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        shape = RoundedCornerShape(100.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, ext.hairlineBorder)
                    ) {
                        Text(
                            text = "${snoozeMinutes}m",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletedDoseCard(
    dose: DoseInstance,
    use24HourFormat: Boolean
) {
    val ext = IasoThemeTokens.extended
    val (bg, fg, label) = when (dose.state) {
        DoseState.TAKEN -> Triple(ext.takenBg, ext.takenFg, "Taken")
        DoseState.SKIPPED -> Triple(ext.skippedBg, ext.skippedFg, "Skipped")
        DoseState.MISSED -> Triple(ext.overdueBg, ext.overdueFg, "Missed")
        else -> Triple(ext.skippedBg, ext.skippedFg, dose.state.name)
    }

    SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (dose.state == DoseState.TAKEN) Icons.Default.Check else Icons.Default.Close,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = dose.medicineName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${Formatters.formatTime(dose.scheduledDateTime, use24HourFormat)} · ${dose.doseText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            StatusBadge(text = label, backgroundColor = bg, contentColor = fg)
        }
    }
}

@Composable
private fun EmptyTodayCard(onAddMedicineClick: () -> Unit) {
    SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.NotificationsOff,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.today_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.today_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAddMedicineClick,
                shape = RoundedCornerShape(100.dp)
            ) {
                Text(stringResource(R.string.today_add_medicine))
            }
        }
    }
}
