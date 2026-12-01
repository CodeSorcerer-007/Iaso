package com.iaso.app.feature.today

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iaso.app.core.designsystem.StatusBadge
import com.iaso.app.core.model.DoseInstance
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onNavigateToAddMedicine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddMedicine,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Medicine")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // Date Selector Bar
            DateNavigatorHeader(
                selectedDate = uiState.selectedDate,
                onPreviousDay = { viewModel.onDateSelected(uiState.selectedDate.minusDays(1)) },
                onNextDay = { viewModel.onDateSelected(uiState.selectedDate.plusDays(1)) },
                onToday = { viewModel.onDateSelected(LocalDate.now()) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Progress Summary (Calm, non-shaming)
            AdherenceSummaryCard(uiState.stats)

            Spacer(modifier = Modifier.height(16.dp))

            // Dose Timeline
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.overdueDoses.isNotEmpty()) {
                    item {
                        TimelineSectionHeader(title = "Overdue", count = uiState.overdueDoses.size, color = Color(0xFFD97706))
                    }
                    items(uiState.overdueDoses, key = { it.id }) { dose ->
                        DoseItemCard(
                            dose = dose,
                            onTaken = { viewModel.recordTaken(dose.id) },
                            onSnooze = { viewModel.recordSnooze(dose.id) },
                            onSkip = { viewModel.recordSkip(dose.id) }
                        )
                    }
                }

                if (uiState.dueNowDoses.isNotEmpty()) {
                    item {
                        TimelineSectionHeader(title = "Due Now", count = uiState.dueNowDoses.size, color = MaterialTheme.colorScheme.primary)
                    }
                    items(uiState.dueNowDoses, key = { it.id }) { dose ->
                        DoseItemCard(
                            dose = dose,
                            isProminent = true,
                            onTaken = { viewModel.recordTaken(dose.id) },
                            onSnooze = { viewModel.recordSnooze(dose.id) },
                            onSkip = { viewModel.recordSkip(dose.id) }
                        )
                    }
                }

                if (uiState.upcomingDoses.isNotEmpty()) {
                    item {
                        TimelineSectionHeader(title = "Upcoming Today", count = uiState.upcomingDoses.size, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(uiState.upcomingDoses, key = { it.id }) { dose ->
                        DoseItemCard(
                            dose = dose,
                            onTaken = { viewModel.recordTaken(dose.id) },
                            onSnooze = { viewModel.recordSnooze(dose.id) },
                            onSkip = { viewModel.recordSkip(dose.id) }
                        )
                    }
                }

                if (uiState.completedDoses.isNotEmpty()) {
                    item {
                        TimelineSectionHeader(title = "Completed", count = uiState.completedDoses.size, color = Color(0xFF1E824C))
                    }
                    items(uiState.completedDoses, key = { it.id }) { dose ->
                        DoseItemCard(
                            dose = dose,
                            isCompleted = true,
                            onTaken = {},
                            onSnooze = {},
                            onSkip = {}
                        )
                    }
                }

                if (uiState.overdueDoses.isEmpty() && uiState.dueNowDoses.isEmpty() &&
                    uiState.upcomingDoses.isEmpty() && uiState.completedDoses.isEmpty()
                ) {
                    item {
                        EmptyDayCard(onAddMedicine = onNavigateToAddMedicine)
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
fun DateNavigatorHeader(
    selectedDate: LocalDate,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit
) {
    val isToday = selectedDate == LocalDate.now()
    val formattedDate = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPreviousDay) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Day")
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isToday) "Today" else formattedDate,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (isToday) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                OutlinedButton(
                    onClick = onToday,
                    modifier = Modifier.height(28.dp).padding(top = 2.dp)
                ) {
                    Text("Return to Today", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        IconButton(onClick = onNextDay) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Day")
        }
    }
}

@Composable
fun AdherenceSummaryCard(stats: AdherenceStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Progress",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${stats.takenCount} of ${stats.totalScheduled} taken",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { stats.completionPercentage / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
fun TimelineSectionHeader(title: String, count: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier.width(4.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun DoseItemCard(
    dose: DoseInstance,
    isProminent: Boolean = false,
    isCompleted: Boolean = false,
    onTaken: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit
) {
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
    val formattedTime = dose.scheduledDateTime.format(timeFormatter)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isProminent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isProminent) 3.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dose.medicineName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${dose.doseText} • $formattedTime",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(state = dose.state)
            }

            if (!isCompleted) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTaken,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("Taken")
                    }
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("Snooze")
                    }
                    OutlinedButton(
                        onClick = onSkip,
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("Skip")
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyDayCard(onAddMedicine: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.height(48.dp).width(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No doses scheduled for this day",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Add medicines and routines to receive timely reminders.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onAddMedicine) {
                Text("Add Medicine")
            }
        }
    }
}
