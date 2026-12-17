package astave.retailscheduler.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import astave.retailscheduler.scheduler.model.Day
import astave.retailscheduler.scheduler.model.Employee
import astave.retailscheduler.scheduler.model.Shift
import astave.retailscheduler.ui.components.MinimalCard
import astave.retailscheduler.ui.components.QuarterHourTimePickerDialog
import astave.retailscheduler.ui.components.StatusBadge
import astave.retailscheduler.ui.theme.ElectricIndigo
import astave.retailscheduler.ui.theme.EnergeticCrimson
import astave.retailscheduler.ui.theme.VividEmerald
import astave.retailscheduler.ui.viewmodel.MainViewModel
import astave.retailscheduler.ui.viewmodel.ScheduleUiState
import astave.retailscheduler.ui.viewmodel.ScheduleViewMode
import java.time.LocalTime
import java.util.Locale

@Composable
fun ScheduleDashboardScreen(
    viewModel: MainViewModel,
    uiState: ScheduleUiState,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val result = uiState.result

    var shiftToEdit by remember { mutableStateOf<Shift?>(null) }
    var newShiftEmployeeId by remember { mutableStateOf<String?>(null) }
    var newShiftDay by remember { mutableStateOf<Day?>(null) }
    var newShiftStart by remember { mutableStateOf<LocalTime?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Top Control Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Store Schedule",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Weekly Optimization & Shift Management",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { viewModel.generateSchedule() },
                    enabled = !uiState.isSolving && config != null,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    if (uiState.isSolving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Optimizing...")
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Solve")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate Schedule")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Metric Summary Cards
            if (config != null) {
                val totalScheduledHours = result?.totalHours() ?: 0.0
                val budget = config.weeklyBudgetHours()
                val isFeasible = result?.feasible() == true

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MinimalCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TOTAL HOURS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f / %.1fh", totalScheduledHours, budget),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (totalScheduledHours > budget) EnergeticCrimson else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    MinimalCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SOLVER STATUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (result != null) {
                            StatusBadge(
                                text = if (isFeasible) "FEASIBLE (OPTIMAL)" else "INFEASIBLE",
                                isPositive = isFeasible
                            )
                        } else {
                            Text(
                                text = "DRAFT",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    MinimalCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "STAFF ROSTER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${config.employees().size} Active",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // View Mode Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Segmented buttons
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                        .padding(2.dp)
                ) {
                    val ganttSelected = uiState.viewMode == ScheduleViewMode.GANTT
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (ganttSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        border = if (ganttSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                        modifier = Modifier
                            .clickable { viewModel.setViewMode(ScheduleViewMode.GANTT) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Daily Gantt Chart",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (ganttSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (ganttSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val listSelected = uiState.viewMode == ScheduleViewMode.EMPLOYEE_ACCORDION
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (listSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        border = if (listSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                        modifier = Modifier
                            .clickable { viewModel.setViewMode(ScheduleViewMode.EMPLOYEE_ACCORDION) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Employee Accordion",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (listSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (listSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Day selector chips if in Gantt mode
                if (uiState.viewMode == ScheduleViewMode.GANTT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Day.values().forEach { day ->
                            val isSelected = uiState.selectedDay == day
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isSelected) ElectricIndigo else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clickable { viewModel.setSelectedDay(day) }
                                    .padding(2.dp)
                            ) {
                                Text(
                                    text = day.name.take(3),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main View Area
            if (config != null) {
                if (uiState.viewMode == ScheduleViewMode.GANTT) {
                    DailyGanttChart(
                        selectedDay = uiState.selectedDay,
                        config = config,
                        result = result,
                        onShiftClick = { shift -> shiftToEdit = shift },
                        onAddShiftClick = { empId, day, slotTime ->
                            newShiftEmployeeId = empId
                            newShiftDay = day
                            newShiftStart = slotTime
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    EmployeeAccordionView(
                        config = config,
                        result = result,
                        onShiftClick = { shift -> shiftToEdit = shift },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // Infeasible Diagnostic Dialog (Section 5.2)
    if (uiState.showInfeasibleDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissInfeasibleDialog() },
            title = {
                Text(
                    text = "Schedule Infeasible",
                    style = MaterialTheme.typography.titleLarge,
                    color = EnergeticCrimson
                )
            },
            text = {
                Column {
                    Text(
                        text = "The solver could not find a solution that satisfies all constraints simultaneously:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.infeasibleReason,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissInfeasibleDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo)
                ) {
                    Text("Understood")
                }
            },
            shape = RoundedCornerShape(8.dp)
        )
    }

    // Edit Existing Shift Dialog
    shiftToEdit?.let { shift ->
        ManualShiftEditDialog(
            shift = shift,
            employees = config?.employees() ?: emptyList(),
            onDismiss = { shiftToEdit = null },
            onSave = { updatedShift ->
                viewModel.addOrUpdateManualShift(updatedShift, shift)
                shiftToEdit = null
            },
            onDelete = {
                viewModel.deleteManualShift(shift)
                shiftToEdit = null
            }
        )
    }

    // Add New Manual Shift Dialog
    if (newShiftEmployeeId != null && newShiftDay != null && newShiftStart != null) {
        val defaultEnd = newShiftStart!!.plusHours(4).coerceAtMost(config?.businessClose() ?: LocalTime.of(20, 0))
        val initialShift = Shift(newShiftEmployeeId!!, newShiftDay!!, newShiftStart!!, defaultEnd)

        ManualShiftEditDialog(
            shift = initialShift,
            employees = config?.employees() ?: emptyList(),
            isNew = true,
            onDismiss = {
                newShiftEmployeeId = null
                newShiftDay = null
                newShiftStart = null
            },
            onSave = { createdShift ->
                viewModel.addOrUpdateManualShift(createdShift)
                newShiftEmployeeId = null
                newShiftDay = null
                newShiftStart = null
            },
            onDelete = {}
        )
    }
}

@Composable
fun EmployeeAccordionView(
    config: ScheduleConfig,
    result: ScheduleResult?,
    onShiftClick: (Shift) -> Unit,
    modifier: Modifier = Modifier
) {
    val shifts = result?.shifts() ?: emptyList()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(config.employees()) { employee ->
            var expanded by remember { mutableStateOf(false) }
            val empShifts = shifts.filter { it.employeeId() == employee.id() }
            val totalEmpHours = empShifts.sumOf { it.hours() }

            MinimalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = employee.name(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${empShifts.size} shifts scheduled",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (totalEmpHours > employee.maxHoursPerWeek()) EnergeticCrimson.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f / %.0fh", totalEmpHours, employee.maxHoursPerWeek()),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = if (totalEmpHours > employee.maxHoursPerWeek()) EnergeticCrimson else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Divider(color = MaterialTheme.colorScheme.outline)
                        Spacer(modifier = Modifier.height(8.dp))

                        if (empShifts.isEmpty()) {
                            Text(
                                text = "No shifts scheduled this week.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            empShifts.sortedBy { it.day().ordinal }.forEach { shift ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable { onShiftClick(shift) },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${shift.day()}  ${shift.start()} - ${shift.end()}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = String.format(Locale.US, "%.1fh", shift.hours()),
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                            color = ElectricIndigo
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Shift",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
}

@Composable
fun ManualShiftEditDialog(
    shift: Shift,
    employees: List<Employee>,
    isNew: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (Shift) -> Unit,
    onDelete: () -> Unit
) {
    var selectedEmployeeId by remember { mutableStateOf(shift.employeeId()) }
    var selectedDay by remember { mutableStateOf(shift.day()) }
    var startTime by remember { mutableStateOf(shift.start()) }
    var endTime by remember { mutableStateOf(shift.end()) }

    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = if (isNew) "Add Manual Shift" else "Edit Shift",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Employee selector
                Text("EMPLOYEE", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))
                employees.forEach { emp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedEmployeeId = emp.id() }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedEmployeeId == emp.id(),
                            onClick = { selectedEmployeeId = emp.id() }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(emp.name(), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Day Selector
                Text("DAY", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Day.values().forEach { day ->
                        val isSelected = selectedDay == day
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isSelected) ElectricIndigo else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clickable { selectedDay = day }
                                .padding(2.dp)
                        ) {
                            Text(
                                text = day.name.take(3),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Time Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showStartTimePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Start: $startTime")
                    }

                    OutlinedButton(
                        onClick = { showEndTimePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("End: $endTime")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isNew) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = EnergeticCrimson)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (startTime.isBefore(endTime)) {
                                    onSave(Shift(selectedEmployeeId, selectedDay, startTime, endTime))
                                }
                            },
                            enabled = startTime.isBefore(endTime),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }

    if (showStartTimePicker) {
        QuarterHourTimePickerDialog(
            initialTime = startTime,
            title = "Shift Start Time",
            onDismiss = { showStartTimePicker = false },
            onTimeSelected = {
                startTime = it
                showStartTimePicker = false
            }
        )
    }

    if (showEndTimePicker) {
        QuarterHourTimePickerDialog(
            initialTime = endTime,
            title = "Shift End Time",
            onDismiss = { showEndTimePicker = false },
            onTimeSelected = {
                endTime = it
                showEndTimePicker = false
            }
        )
    }
}
