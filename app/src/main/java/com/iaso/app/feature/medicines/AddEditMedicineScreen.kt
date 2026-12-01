package com.iaso.app.feature.medicines

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.iaso.app.core.model.MedicineCategory
import com.iaso.app.core.model.ScheduleRule
import com.iaso.app.core.model.ScheduleType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditMedicineScreen(
    viewModel: MedicineViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var genericName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MedicineCategory.TABLET) }
    var strength by remember { mutableStateOf("500 mg") }
    var dosageForm by remember { mutableStateOf("Oral tablet") }
    var doseAmount by remember { mutableDoubleStateOf(1.0) }
    var doseUnit by remember { mutableStateOf("tablet") }
    var instructions by remember { mutableStateOf("Take with water after food") }

    // Schedule State
    var scheduleType by remember { mutableStateOf(ScheduleType.FIXED_TIMES) }
    var timesOfDay by remember { mutableStateOf(listOf(LocalTime.of(8, 0), LocalTime.of(20, 0))) }
    var selectedWeekdays by remember { mutableStateOf(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)) }
    var intervalHours by remember { mutableIntStateOf(8) }
    var intervalDays by remember { mutableIntStateOf(2) }
    var cycleOn by remember { mutableIntStateOf(21) }
    var cycleOff by remember { mutableIntStateOf(7) }
    val startDate by remember { mutableStateOf(LocalDate.now()) }

    // Inventory State
    var initialStockText by remember { mutableStateOf("30") }
    var lowStockThresholdText by remember { mutableStateOf("5") }

    var validationError by remember { mutableStateOf<String?>(null) }

    // Human-readable plain language preview
    val previewRule = remember(scheduleType, timesOfDay, selectedWeekdays, intervalHours, intervalDays, cycleOn, cycleOff) {
        ScheduleRule(
            id = "preview",
            medicineId = "preview",
            type = scheduleType,
            timesOfDay = timesOfDay,
            daysOfWeek = selectedWeekdays,
            intervalHours = intervalHours,
            intervalDays = intervalDays,
            cycleDaysOn = cycleOn,
            cycleDaysOff = cycleOff,
            startDate = startDate,
            dosageAmount = doseAmount,
            doseUnit = doseUnit
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Medicine & Routine", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Medicine Details
            Text("1. Medicine Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; validationError = null },
                label = { Text("Medicine Name (Required) *") },
                placeholder = { Text("e.g., Amoxicillin, Metformin, Vitamin D") },
                isError = validationError != null && name.isBlank(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = genericName,
                onValueChange = { genericName = it },
                label = { Text("Generic or Brand Name (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Category Selector
            Text("Form / Category", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MedicineCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.displayName) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = strength,
                    onValueChange = { strength = it },
                    label = { Text("Strength (e.g. 500 mg)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = doseUnit,
                    onValueChange = { doseUnit = it },
                    label = { Text("Unit (e.g. tablet)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("User Instructions (Verbatim user note)") },
                placeholder = { Text("e.g. Take with food, drink full glass of water") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Section 2: Schedule Rule
            Text("2. Dose Schedule", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScheduleType.entries.forEach { type ->
                    FilterChip(
                        selected = scheduleType == type,
                        onClick = { scheduleType = type },
                        label = { Text(type.label) }
                    )
                }
            }

            // Schedule Parameters based on type
            when (scheduleType) {
                ScheduleType.FIXED_TIMES, ScheduleType.SELECTED_WEEKDAYS -> {
                    Text("Reminder Times", style = MaterialTheme.typography.labelMedium)
                    timesOfDay.forEachIndexed { index, time ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Dose ${index + 1}: ${time.format(DateTimeFormatter.ofPattern("h:mm a"))}")
                            if (timesOfDay.size > 1) {
                                IconButton(onClick = { timesOfDay = timesOfDay.filterIndexed { i, _ -> i != index } }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove")
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val nextHour = (timesOfDay.lastOrNull()?.hour ?: 8) + 4
                            timesOfDay = timesOfDay + LocalTime.of(nextHour % 24, 0)
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Another Time")
                    }

                    if (scheduleType == ScheduleType.SELECTED_WEEKDAYS) {
                        Text("Selected Weekdays", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DayOfWeek.entries.forEach { day ->
                                val selected = selectedWeekdays.contains(day)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedWeekdays = if (selected) selectedWeekdays - day else selectedWeekdays + day
                                    },
                                    label = { Text(day.name.take(3)) }
                                )
                            }
                        }
                    }
                }
                ScheduleType.EVERY_N_HOURS -> {
                    OutlinedTextField(
                        value = intervalHours.toString(),
                        onValueChange = { intervalHours = it.toIntOrNull() ?: 8 },
                        label = { Text("Interval in Hours (e.g. 6, 8, 12)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ScheduleType.EVERY_N_DAYS -> {
                    OutlinedTextField(
                        value = intervalDays.toString(),
                        onValueChange = { intervalDays = it.toIntOrNull() ?: 2 },
                        label = { Text("Every N Days (e.g. 2, 3)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ScheduleType.COURSE_CYCLE -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cycleOn.toString(),
                            onValueChange = { cycleOn = it.toIntOrNull() ?: 21 },
                            label = { Text("Days Taking (e.g. 21)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cycleOff.toString(),
                            onValueChange = { cycleOff = it.toIntOrNull() ?: 7 },
                            label = { Text("Days Off (e.g. 7)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                ScheduleType.AS_NEEDED -> {
                    Text(
                        "As-needed medicines do not fire scheduled clock alarms. You can log them whenever taken from the dashboard.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {}
            }

            // Plain-Language Preview (Requirement: Show plain-language preview before saving)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Schedule Confirmation Preview:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = previewRule.toPlainLanguageDescription(),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Section 3: Inventory
            Text("3. Refills & Inventory (Optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = initialStockText,
                    onValueChange = { initialStockText = it },
                    label = { Text("Current Quantity in Stock") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lowStockThresholdText,
                    onValueChange = { lowStockThresholdText = it },
                    label = { Text("Low Stock Alert Threshold") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            if (validationError != null) {
                Text(validationError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    if (name.isBlank()) {
                        validationError = "Please enter a medicine name."
                        return@Button
                    }
                    val stock = initialStockText.toDoubleOrNull() ?: 0.0
                    val threshold = lowStockThresholdText.toDoubleOrNull() ?: 5.0

                    viewModel.createMedicine(
                        name = name,
                        genericName = genericName,
                        category = category,
                        strength = strength,
                        dosageForm = dosageForm,
                        amount = doseAmount,
                        unit = doseUnit,
                        instructions = instructions,
                        scheduleType = scheduleType,
                        times = timesOfDay,
                        weekdays = selectedWeekdays,
                        intervalHours = intervalHours,
                        intervalDays = intervalDays,
                        cycleOn = cycleOn,
                        cycleOff = cycleOff,
                        startDate = startDate,
                        endDate = null,
                        initialStock = stock,
                        lowStockThreshold = threshold,
                        onSuccess = onNavigateBack
                    )
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Medicine & Schedule", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
