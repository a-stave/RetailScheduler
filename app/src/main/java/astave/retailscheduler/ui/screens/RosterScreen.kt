package astave.retailscheduler.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import astave.retailscheduler.scheduler.model.Availability
import astave.retailscheduler.scheduler.model.Day
import astave.retailscheduler.scheduler.model.Employee
import astave.retailscheduler.ui.components.MinimalCard
import astave.retailscheduler.ui.components.QuarterHourTimePickerDialog
import astave.retailscheduler.ui.theme.ElectricIndigo
import astave.retailscheduler.ui.theme.EnergeticCrimson
import astave.retailscheduler.ui.viewmodel.MainViewModel
import astave.retailscheduler.ui.viewmodel.ScheduleUiState
import java.time.LocalTime
import java.util.Locale

@Composable
fun RosterScreen(
    viewModel: MainViewModel,
    uiState: ScheduleUiState,
    modifier: Modifier = Modifier
) {
    val employees = uiState.config?.employees() ?: emptyList()
    var employeeToEdit by remember { mutableStateOf<Employee?>(null) }
    var isCreatingEmployee by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { isCreatingEmployee = true },
                containerColor = ElectricIndigo,
                contentColor = Color.White,
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Employee")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Text(
                text = "Staff Roster",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Manage employee weekly capacities & working availability",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(employees) { emp ->
                    MinimalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { employeeToEdit = emp }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = emp.name(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "ID: ${emp.id()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "Max: %.0f hrs/wk", emp.maxHoursPerWeek()),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = { employeeToEdit = emp }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(8.dp))

                        // Availability Summary
                        Text(
                            text = "AVAILABLE DAYS (${emp.availability().size} DAYS):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Day.values().forEach { day ->
                                val avail = emp.availability().firstOrNull { it.day() == day }
                                val hasAvail = avail != null
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (hasAvail) ElectricIndigo.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        0.5.dp,
                                        if (hasAvail) ElectricIndigo else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Text(
                                        text = day.name.take(3),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = if (hasAvail) ElectricIndigo else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isCreatingEmployee) {
        val allDaysAvail = Day.values().map { Availability(it, LocalTime.of(8, 0), LocalTime.of(18, 0)) }
        val newEmp = Employee("emp_${System.currentTimeMillis() % 1000}", "New Staff", allDaysAvail, 32.0)
        EmployeeEditorDialog(
            employee = newEmp,
            isNew = true,
            onDismiss = { isCreatingEmployee = false },
            onSave = {
                viewModel.addOrUpdateEmployee(it)
                isCreatingEmployee = false
            },
            onDelete = {}
        )
    }

    employeeToEdit?.let { emp ->
        EmployeeEditorDialog(
            employee = emp,
            isNew = false,
            onDismiss = { employeeToEdit = null },
            onSave = {
                viewModel.addOrUpdateEmployee(it)
                employeeToEdit = null
            },
            onDelete = {
                viewModel.deleteEmployee(emp)
                employeeToEdit = null
            }
        )
    }
}

@Composable
fun EmployeeEditorDialog(
    employee: Employee,
    isNew: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (Employee) -> Unit,
    onDelete: () -> Unit
) {
    var empName by remember { mutableStateOf(employee.name()) }
    var empId by remember { mutableStateOf(employee.id()) }
    var maxHoursText by remember { mutableStateOf(employee.maxHoursPerWeek().toString()) }

    var selectedDay by remember { mutableStateOf(Day.MONDAY) }
    var availabilities by remember { mutableStateOf(employee.availability().toMutableList()) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val currentDayAvail = availabilities.firstOrNull { it.day() == selectedDay }
    val isDayAvailable = currentDayAvail != null

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = if (isNew) "Add Team Member" else "Edit Employee",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = empName,
                    onValueChange = { empName = it },
                    label = { Text("Employee Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = empId,
                        onValueChange = { empId = it },
                        label = { Text("ID Tag") },
                        modifier = Modifier.weight(1f),
                        enabled = isNew,
                        shape = RoundedCornerShape(6.dp)
                    )

                    OutlinedTextField(
                        value = maxHoursText,
                        onValueChange = { maxHoursText = it },
                        label = { Text("Weekly Max Hrs") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("DAILY AVAILABILITY (15-MIN QUANTIZATION)", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(6.dp))

                // Day selector row
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Day.values().forEach { day ->
                        val hasAvail = availabilities.any { it.day() == day }
                        val isSelected = selectedDay == day
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isSelected) ElectricIndigo else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (hasAvail && !isSelected) BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.5f)) else null,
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

                Spacer(modifier = Modifier.height(12.dp))

                // Availability toggle for selected day
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Available on $selectedDay", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isDayAvailable,
                        onCheckedChange = { checked ->
                            if (checked) {
                                availabilities.removeAll { it.day() == selectedDay }
                                availabilities.add(Availability(selectedDay, LocalTime.of(8, 0), LocalTime.of(18, 0)))
                            } else {
                                availabilities.removeAll { it.day() == selectedDay }
                            }
                            availabilities = ArrayList(availabilities)
                        }
                    )
                }

                if (isDayAvailable && currentDayAvail != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showStartPicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Start: ${currentDayAvail.start()}")
                        }

                        OutlinedButton(
                            onClick = { showEndPicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("End: ${currentDayAvail.end()}")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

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
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val maxHrs = maxHoursText.toDoubleOrNull() ?: 32.0
                                onSave(Employee(empId.trim(), empName.trim(), availabilities, maxHrs))
                            },
                            enabled = empName.isNotBlank() && empId.isNotBlank(),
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

    if (showStartPicker && currentDayAvail != null) {
        QuarterHourTimePickerDialog(
            initialTime = currentDayAvail.start(),
            title = "$selectedDay Availability Start",
            onDismiss = { showStartPicker = false },
            onTimeSelected = { newStart ->
                availabilities.removeAll { it.day() == selectedDay }
                availabilities.add(Availability(selectedDay, newStart, currentDayAvail.end()))
                availabilities = ArrayList(availabilities)
                showStartPicker = false
            }
        )
    }

    if (showEndPicker && currentDayAvail != null) {
        QuarterHourTimePickerDialog(
            initialTime = currentDayAvail.end(),
            title = "$selectedDay Availability End",
            onDismiss = { showEndPicker = false },
            onTimeSelected = { newEnd ->
                availabilities.removeAll { it.day() == selectedDay }
                availabilities.add(Availability(selectedDay, currentDayAvail.start(), newEnd))
                availabilities = ArrayList(availabilities)
                showEndPicker = false
            }
        )
    }
}
