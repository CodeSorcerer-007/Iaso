package com.iaso.app.feature.medicines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.iaso.app.R
import com.iaso.app.core.datastore.UserPreferences
import com.iaso.app.core.datastore.UserPreferencesRepository
import com.iaso.app.core.designsystem.IasoThemeTokens
import com.iaso.app.core.designsystem.SwissSectionHeader
import com.iaso.app.core.designsystem.SwissSurfaceCard
import com.iaso.app.core.model.Inventory
import com.iaso.app.core.model.Medicine
import com.iaso.app.core.model.MedicineCategory
import com.iaso.app.core.model.ScheduleType
import com.iaso.app.core.util.Formatters
import com.iaso.app.core.util.HapticHelper
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditMedicineScreen(
    viewModel: MedicineViewModel,
    preferencesRepository: UserPreferencesRepository,
    editMedicineId: String?,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs by preferencesRepository.userPreferencesFlow.collectAsState(initial = UserPreferences())
    val isEditing = editMedicineId != null

    var existingMedicine by remember { mutableStateOf<Medicine?>(null) }
    var existingRuleId by remember { mutableStateOf<String?>(null) }
    var existingInventory by remember { mutableStateOf<Inventory?>(null) }
    var isLoadingExisting by remember { mutableStateOf(isEditing) }

    var name by remember { mutableStateOf("") }
    var genericName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MedicineCategory.TABLET) }
    var strength by remember { mutableStateOf("") }
    var dosageForm by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("tablet") }
    var unitTouchedByUser by remember { mutableStateOf(false) }
    var instructions by remember { mutableStateOf("") }

    var scheduleType by remember { mutableStateOf(ScheduleType.FIXED_TIMES) }
    val times = remember { mutableStateListOf(LocalTime.of(8, 0)) }
    var selectedWeekdays by remember { mutableStateOf(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)) }
    var intervalHoursText by remember { mutableStateOf("8") }
    var intervalDaysText by remember { mutableStateOf("2") }
    val specificDates = remember { mutableStateListOf<LocalDate>() }
    var cycleOnText by remember { mutableStateOf("21") }
    var cycleOffText by remember { mutableStateOf("7") }
    var startDate by remember { mutableStateOf(LocalDate.now()) }
    var endDate by remember { mutableStateOf<LocalDate?>(null) }

    var stockText by remember { mutableStateOf("") }
    var lowThresholdText by remember { mutableStateOf("5") }
    var validationError by remember { mutableStateOf<String?>(null) }

    var categoryExpanded by remember { mutableStateOf(false) }
    var scheduleTypeExpanded by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var showSpecificDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(editMedicineId) {
        if (editMedicineId != null) {
            val payload = viewModel.loadMedicineForEdit(editMedicineId)
            if (payload != null) {
                val m = payload.medicine
                existingMedicine = m
                name = m.name
                genericName = m.genericName ?: ""
                category = m.category
                strength = m.strength ?: ""
                dosageForm = m.dosageFormAndRoute ?: ""
                amountText = Formatters.formatAmount(m.defaultDoseAmount)
                unit = m.doseUnit
                unitTouchedByUser = true
                instructions = m.instructions ?: ""

                val r = payload.rule
                if (r != null) {
                    existingRuleId = r.id
                    scheduleType = r.type
                    times.clear()
                    if (r.timesOfDay.isNotEmpty()) {
                        times.addAll(r.timesOfDay.sorted())
                    } else {
                        times.add(LocalTime.of(8, 0))
                    }
                    selectedWeekdays = r.daysOfWeek.ifEmpty { setOf(DayOfWeek.MONDAY) }
                    intervalHoursText = (r.intervalHours ?: 8).toString()
                    intervalDaysText = (r.intervalDays ?: 2).toString()
                    specificDates.clear()
                    specificDates.addAll(r.specificDates.sorted())
                    cycleOnText = (r.cycleDaysOn ?: 21).toString()
                    cycleOffText = (r.cycleDaysOff ?: 7).toString()
                    startDate = r.startDate
                    endDate = r.endDate
                }

                val inv = payload.inventory
                existingInventory = inv
                if (inv != null) {
                    stockText = Formatters.formatAmount(inv.currentStock)
                    lowThresholdText = Formatters.formatAmount(inv.lowStockThreshold)
                }
            }
            isLoadingExisting = false
        }
    }

    val parseAndValidate: () -> Boolean = {
        val parsedAmount = amountText.toDoubleOrNull()
        val parsedHours = intervalHoursText.toIntOrNull()
        val parsedDays = intervalDaysText.toIntOrNull()
        val parsedCycleOn = cycleOnText.toIntOrNull()
        val parsedCycleOff = cycleOffText.toIntOrNull()

        when {
            name.isBlank() -> {
                validationError = "Please enter the medicine name."
                false
            }
            parsedAmount == null || parsedAmount <= 0.0 -> {
                validationError = "Please enter a valid dose amount greater than 0."
                false
            }
            scheduleType == ScheduleType.SELECTED_WEEKDAYS && selectedWeekdays.isEmpty() -> {
                validationError = "Select at least one weekday."
                false
            }
            scheduleType == ScheduleType.SPECIFIC_DATES && specificDates.isEmpty() -> {
                validationError = "Add at least one calendar date."
                false
            }
            scheduleType == ScheduleType.EVERY_N_HOURS && (parsedHours == null || parsedHours !in 1..24) -> {
                validationError = "Interval hours must be between 1 and 24."
                false
            }
            scheduleType == ScheduleType.EVERY_N_DAYS && (parsedDays == null || parsedDays < 1) -> {
                validationError = "Repeat interval must be at least 1 day."
                false
            }
            scheduleType == ScheduleType.COURSE_CYCLE && (parsedCycleOn == null || parsedCycleOn < 1 || parsedCycleOff == null || parsedCycleOff < 0) -> {
                validationError = "Enter valid cycle days on and days off."
                false
            }
            scheduleType != ScheduleType.AS_NEEDED && times.isEmpty() -> {
                validationError = "Add at least one reminder time."
                false
            }
            else -> {
                validationError = null
                true
            }
        }
    }

    val submitSave = {
        if (parseAndValidate()) {
            val parsedAmount = amountText.toDouble()
            val parsedStock = stockText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            val parsedThreshold = lowThresholdText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 5.0
            val parsedHours = intervalHoursText.toIntOrNull()
            val parsedDays = intervalDaysText.toIntOrNull()
            val parsedCycleOn = cycleOnText.toIntOrNull()
            val parsedCycleOff = cycleOffText.toIntOrNull()

            if (prefs.hapticsEnabled) HapticHelper.vibrateDoseTaken(context)

            val existing = existingMedicine
            if (isEditing && existing != null) {
                viewModel.updateMedicine(
                    existingMedicine = existing,
                    existingRuleId = existingRuleId,
                    existingInventory = existingInventory,
                    name = name,
                    genericName = genericName,
                    category = category,
                    strength = strength,
                    dosageForm = dosageForm,
                    amount = parsedAmount,
                    unit = unit,
                    instructions = instructions,
                    scheduleType = scheduleType,
                    times = if (scheduleType == ScheduleType.AS_NEEDED) emptyList() else times.sorted(),
                    weekdays = selectedWeekdays,
                    intervalHours = parsedHours,
                    intervalDays = parsedDays,
                    specificDates = specificDates.sorted(),
                    cycleOn = parsedCycleOn,
                    cycleOff = parsedCycleOff,
                    startDate = startDate,
                    endDate = endDate,
                    currentStock = parsedStock,
                    lowStockThreshold = parsedThreshold,
                    onSuccess = onNavigateBack
                )
            } else {
                viewModel.createMedicine(
                    name = name,
                    genericName = genericName,
                    category = category,
                    strength = strength,
                    dosageForm = dosageForm,
                    amount = parsedAmount,
                    unit = unit,
                    instructions = instructions,
                    scheduleType = scheduleType,
                    times = if (scheduleType == ScheduleType.AS_NEEDED) emptyList() else times.sorted(),
                    weekdays = selectedWeekdays,
                    intervalHours = parsedHours,
                    intervalDays = parsedDays,
                    specificDates = specificDates.sorted(),
                    cycleOn = parsedCycleOn,
                    cycleOff = parsedCycleOff,
                    startDate = startDate,
                    endDate = endDate,
                    initialStock = parsedStock,
                    lowStockThreshold = parsedThreshold,
                    onSuccess = onNavigateBack
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(
                    text = if (isEditing) "Edit Medicine" else "Add Medicine",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() }
                )
            }

            Button(
                onClick = submitSave,
                enabled = !isLoadingExisting,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .padding(end = 8.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!validationError.isNullOrBlank()) {
                Surface(
                    color = IasoThemeTokens.extended.overdueBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IasoThemeTokens.extended.overdueFg,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SwissSectionHeader(title = "Medicine Details")

                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            validationError = null
                        },
                        label = { Text("Medicine name *") },
                        placeholder = { Text("e.g. Metformin") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = categoryExpanded,
                            onExpandedChange = { categoryExpanded = !categoryExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = categoryDisplayName(category),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Form") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { categoryExpanded = false }
                            ) {
                                MedicineCategory.entries.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(categoryDisplayName(cat)) },
                                        onClick = {
                                            category = cat
                                            if (!unitTouchedByUser) {
                                                unit = defaultUnitForCategory(cat)
                                            }
                                            categoryExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = strength,
                            onValueChange = { strength = it },
                            label = { Text("Strength") },
                            placeholder = { Text("500 mg (opt.)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = {
                                amountText = it
                                validationError = null
                            },
                            label = { Text("Dose amount *") },
                            placeholder = { Text("1") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = unit,
                            onValueChange = {
                                unit = it
                                unitTouchedByUser = true
                            },
                            label = { Text("Unit") },
                            placeholder = { Text("tablet") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Instructions (optional)") },
                        placeholder = { Text("e.g. Take with food") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SwissSectionHeader(title = "Reminder Schedule")

                    ExposedDropdownMenuBox(
                        expanded = scheduleTypeExpanded,
                        onExpandedChange = { scheduleTypeExpanded = !scheduleTypeExpanded }
                    ) {
                        OutlinedTextField(
                            value = scheduleTypeDisplayName(scheduleType),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Frequency") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = scheduleTypeExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = scheduleTypeExpanded,
                            onDismissRequest = { scheduleTypeExpanded = false }
                        ) {
                            ScheduleType.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(scheduleTypeDisplayName(st)) },
                                    onClick = {
                                        scheduleType = st
                                        validationError = null
                                        scheduleTypeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (scheduleType != ScheduleType.AS_NEEDED) {
                        Text(
                            text = if (scheduleType == ScheduleType.EVERY_N_HOURS) "First daily reminder time" else "Reminder times",
                            style = MaterialTheme.typography.titleSmall
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            times.sorted().forEach { time ->
                                InputChip(
                                    selected = true,
                                    onClick = { showTimePickerDialog = true },
                                    label = { Text(Formatters.formatTime(time, prefs.use24HourFormat)) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    trailingIcon = if (times.size > 1) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove time",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { times.remove(time) }
                                            )
                                        }
                                    } else null
                                )
                            }

                            if (scheduleType != ScheduleType.EVERY_N_HOURS) {
                                OutlinedButton(
                                    onClick = { showTimePickerDialog = true },
                                    shape = RoundedCornerShape(100.dp),
                                    border = BorderStroke(1.dp, IasoThemeTokens.extended.hairlineBorder)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pick Time")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { showTimePickerDialog = true },
                                    shape = RoundedCornerShape(100.dp),
                                    border = BorderStroke(1.dp, IasoThemeTokens.extended.hairlineBorder)
                                ) {
                                    Text("Change Start Time")
                                }
                            }
                        }

                        if (scheduleType != ScheduleType.EVERY_N_HOURS) {
                            val quickPresets = listOf(
                                LocalTime.of(8, 0) to "Morning",
                                LocalTime.of(13, 0) to "Afternoon",
                                LocalTime.of(20, 0) to "Evening",
                                LocalTime.of(22, 0) to "Bedtime"
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                quickPresets.forEach { (presetTime, label) ->
                                    val selected = times.contains(presetTime)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (selected && times.size > 1) {
                                                times.remove(presetTime)
                                            } else if (!selected) {
                                                times.add(presetTime)
                                            }
                                        },
                                        label = {
                                            Text("$label (${Formatters.formatTime(presetTime, prefs.use24HourFormat)})")
                                        }
                                    )
                                }
                            }
                        }
                    }

                    when (scheduleType) {
                        ScheduleType.SELECTED_WEEKDAYS -> {
                            Text("Select days", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DayOfWeek.entries.forEach { day ->
                                    val isSelected = selectedWeekdays.contains(day)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedWeekdays = if (isSelected) {
                                                selectedWeekdays - day
                                            } else {
                                                selectedWeekdays + day
                                            }
                                            validationError = null
                                        },
                                        label = { Text(day.name.take(3)) }
                                    )
                                }
                            }
                        }

                        ScheduleType.EVERY_N_HOURS -> {
                            OutlinedTextField(
                                value = intervalHoursText,
                                onValueChange = {
                                    intervalHoursText = it
                                    validationError = null
                                },
                                label = { Text("Repeat every (hours) *") },
                                placeholder = { Text("e.g. 8") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        ScheduleType.EVERY_N_DAYS -> {
                            OutlinedTextField(
                                value = intervalDaysText,
                                onValueChange = {
                                    intervalDaysText = it
                                    validationError = null
                                },
                                label = { Text("Repeat every (days) *") },
                                placeholder = { Text("e.g. 2") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        ScheduleType.COURSE_CYCLE -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = cycleOnText,
                                    onValueChange = {
                                        cycleOnText = it
                                        validationError = null
                                    },
                                    label = { Text("Days taking *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = cycleOffText,
                                    onValueChange = {
                                        cycleOffText = it
                                        validationError = null
                                    },
                                    label = { Text("Days off *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        ScheduleType.SPECIFIC_DATES -> {
                            Text("Selected calendar dates", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                specificDates.sorted().forEach { date ->
                                    InputChip(
                                        selected = true,
                                        onClick = {},
                                        label = { Text(Formatters.formatShortDate(date)) },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove date",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { specificDates.remove(date) }
                                            )
                                        }
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showSpecificDatePicker = true },
                                    shape = RoundedCornerShape(100.dp),
                                    border = BorderStroke(1.dp, IasoThemeTokens.extended.hairlineBorder)
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Date")
                                }
                            }
                        }

                        ScheduleType.FIXED_TIMES, ScheduleType.AS_NEEDED -> {
                            if (scheduleType == ScheduleType.AS_NEEDED) {
                                Text(
                                    text = "No automatic alarms will be set. Log doses anytime from Medicine Details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (scheduleType != ScheduleType.AS_NEEDED && scheduleType != ScheduleType.SPECIFIC_DATES) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = endDate?.let { "Ends ${Formatters.formatShortDate(it)}" } ?: "No end date (ongoing)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row {
                                if (endDate != null) {
                                    TextButton(onClick = { endDate = null }) {
                                        Text("Clear")
                                    }
                                }
                                TextButton(onClick = { showEndDatePicker = true }) {
                                    Text(if (endDate == null) "Set End Date" else "Change")
                                }
                            }
                        }
                    }
                }
            }

            SwissSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SwissSectionHeader(title = "Refill Supply (Optional)")

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = stockText,
                            onValueChange = { stockText = it },
                            label = { Text("Current count") },
                            placeholder = { Text("e.g. 30") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lowThresholdText,
                            onValueChange = { lowThresholdText = it },
                            label = { Text("Alert me below") },
                            placeholder = { Text("5") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = submitSave,
                enabled = !isLoadingExisting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(100.dp)
            ) {
                Text(
                    text = if (isEditing) "Save Changes" else "Save Medicine",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showTimePickerDialog) {
        val defaultInitial = times.lastOrNull() ?: LocalTime.of(9, 0)
        val timePickerState = rememberTimePickerState(
            initialHour = defaultInitial.hour,
            initialMinute = defaultInitial.minute,
            is24Hour = prefs.use24HourFormat
        )
        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = { Text("Select Reminder Time") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        if (scheduleType == ScheduleType.EVERY_N_HOURS) {
                            times.clear()
                            times.add(picked)
                        } else if (!times.contains(picked)) {
                            times.add(picked)
                        }
                        showTimePickerDialog = false
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showSpecificDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.now().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showSpecificDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            if (!specificDates.contains(pickedDate)) {
                                specificDates.add(pickedDate)
                                validationError = null
                            }
                        }
                        showSpecificDatePicker = false
                    }
                ) {
                    Text("Add Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSpecificDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showEndDatePicker) {
        val initial = (endDate ?: LocalDate.now().plusDays(14))
            .atStartOfDay()
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            endDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showEndDatePicker = false
                    }
                ) {
                    Text("Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun categoryDisplayName(category: MedicineCategory): String = category.displayName

private fun defaultUnitForCategory(category: MedicineCategory): String = when (category) {
    MedicineCategory.TABLET -> "tablet"
    MedicineCategory.CAPSULE -> "capsule"
    MedicineCategory.LIQUID -> "ml"
    MedicineCategory.INJECTION -> "dose"
    MedicineCategory.DROPS -> "drops"
    MedicineCategory.INHALER -> "puff"
    MedicineCategory.TOPICAL -> "application"
    MedicineCategory.PATCH -> "patch"
    MedicineCategory.POWDER -> "scoop"
    MedicineCategory.OTHER -> "dose"
}

private fun scheduleTypeDisplayName(type: ScheduleType): String = when (type) {
    ScheduleType.FIXED_TIMES -> "Every day (fixed times)"
    ScheduleType.SELECTED_WEEKDAYS -> "Specific days of the week"
    ScheduleType.EVERY_N_HOURS -> "Every N hours"
    ScheduleType.EVERY_N_DAYS -> "Every N days"
    ScheduleType.COURSE_CYCLE -> "On/off treatment cycle"
    ScheduleType.SPECIFIC_DATES -> "Specific calendar dates"
    ScheduleType.AS_NEEDED -> "As needed (no alarms)"
}
