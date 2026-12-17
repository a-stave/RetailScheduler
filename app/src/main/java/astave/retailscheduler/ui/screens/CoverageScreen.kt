package astave.retailscheduler.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import astave.retailscheduler.scheduler.model.CoverageRule
import astave.retailscheduler.scheduler.model.Day
import astave.retailscheduler.ui.components.MinimalCard
import astave.retailscheduler.ui.components.QuarterHourTimePickerDialog
import astave.retailscheduler.ui.theme.ElectricIndigo
import astave.retailscheduler.ui.theme.EnergeticCrimson
import astave.retailscheduler.ui.theme.VividEmerald
import astave.retailscheduler.ui.viewmodel.MainViewModel
import astave.retailscheduler.ui.viewmodel.ScheduleUiState
import java.time.LocalTime

@Composable
fun CoverageScreen(
    viewModel: MainViewModel,
    uiState: ScheduleUiState,
    modifier: Modifier = Modifier
) {
    val coverageRules = uiState.config?.coverage() ?: emptyList()
    var ruleToEditIndex by remember { mutableStateOf<Int?>(null) }
    var isCreatingRule by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { isCreatingRule = true },
                containerColor = ElectricIndigo,
                contentColor = Color.White,
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Rule")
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
                text = "Coverage Requirements",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Specify minimum and target staff requirements and objective priority weights",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(coverageRules) { index, rule ->
                    MinimalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { ruleToEditIndex = index }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = rule.name(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${rule.start()} - ${rule.end()}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = ElectricIndigo
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = "Weight: ${rule.objectiveWeight()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(onClick = { ruleToEditIndex = index }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Minimum vs Target indicators
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Min Staff: ${rule.minimum()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Target Staff: ${rule.target()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VividEmerald
                                )
                            }

                            // Active days count
                            Text(
                                text = "${rule.days().size} active days",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (isCreatingRule) {
        val newRule = CoverageRule(
            "New Requirement",
            Day.values().toList(),
            LocalTime.of(8, 0),
            LocalTime.of(16, 0),
            1,
            2,
            5
        )
        CoverageRuleEditorDialog(
            rule = newRule,
            isNew = true,
            onDismiss = { isCreatingRule = false },
            onSave = {
                viewModel.addOrUpdateCoverageRule(it)
                isCreatingRule = false
            },
            onDelete = {}
        )
    }

    ruleToEditIndex?.let { index ->
        val rule = coverageRules[index]
        CoverageRuleEditorDialog(
            rule = rule,
            isNew = false,
            onDismiss = { ruleToEditIndex = null },
            onSave = {
                viewModel.addOrUpdateCoverageRule(it, index)
                ruleToEditIndex = null
            },
            onDelete = {
                viewModel.deleteCoverageRule(index)
                ruleToEditIndex = null
            }
        )
    }
}

@Composable
fun CoverageRuleEditorDialog(
    rule: CoverageRule,
    isNew: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (CoverageRule) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(rule.name()) }
    var activeDays by remember { mutableStateOf(rule.days().toMutableSet()) }
    var startTime by remember { mutableStateOf(rule.start()) }
    var endTime by remember { mutableStateOf(rule.end()) }
    var minimum by remember { mutableIntStateOf(rule.minimum()) }
    var target by remember { mutableIntStateOf(rule.target()) }
    var weight by remember { mutableIntStateOf(rule.objectiveWeight()) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (isNew) "Add Coverage Rule" else "Edit Coverage Rule",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rule Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("ACTIVE DAYS", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Day.values().forEach { day ->
                        val isActive = activeDays.contains(day)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isActive) ElectricIndigo else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clickable {
                                    if (isActive) activeDays.remove(day) else activeDays.add(day)
                                    activeDays = HashSet(activeDays)
                                }
                                .padding(2.dp)
                        ) {
                            Text(
                                text = day.name.take(3),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Time Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showStartPicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Start: $startTime")
                    }

                    OutlinedButton(
                        onClick = { showEndPicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("End: $endTime")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Minimum & Target staff counts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("MINIMUM STAFF", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { if (minimum > 0) minimum-- },
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(4.dp)
                            ) { Text("-") }
                            Text(
                                text = "$minimum",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            OutlinedButton(
                                onClick = { minimum++ },
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(4.dp)
                            ) { Text("+") }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text("TARGET STAFF", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { if (target > minimum) target-- },
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(4.dp)
                            ) { Text("-") }
                            Text(
                                text = "$target",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            OutlinedButton(
                                onClick = { target++ },
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(4.dp)
                            ) { Text("+") }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Objective Weight
                Text("OBJECTIVE PRIORITY WEIGHT ($weight)", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = weight.toFloat(),
                    onValueChange = { weight = it.toInt() },
                    valueRange = 1f..10f,
                    steps = 8
                )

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
                                if (startTime.isBefore(endTime) && target >= minimum) {
                                    onSave(
                                        CoverageRule(
                                            name.trim(),
                                            activeDays.toList(),
                                            startTime,
                                            endTime,
                                            minimum,
                                            target,
                                            weight
                                        )
                                    )
                                }
                            },
                            enabled = name.isNotBlank() && startTime.isBefore(endTime) && target >= minimum,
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

    if (showStartPicker) {
        QuarterHourTimePickerDialog(
            initialTime = startTime,
            title = "Rule Start Time",
            onDismiss = { showStartPicker = false },
            onTimeSelected = {
                startTime = it
                showStartPicker = false
            }
        )
    }

    if (showEndPicker) {
        QuarterHourTimePickerDialog(
            initialTime = endTime,
            title = "Rule End Time",
            onDismiss = { showEndPicker = false },
            onTimeSelected = {
                endTime = it
                showEndPicker = false
            }
        )
    }
}
