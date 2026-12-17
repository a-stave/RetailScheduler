package astave.retailscheduler.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import astave.retailscheduler.ui.components.MinimalCard
import astave.retailscheduler.ui.components.QuarterHourTimePickerDialog
import astave.retailscheduler.ui.theme.ElectricIndigo
import astave.retailscheduler.ui.viewmodel.MainViewModel
import astave.retailscheduler.ui.viewmodel.ScheduleUiState
import kotlinx.coroutines.launch
import java.time.LocalTime

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    uiState: ScheduleUiState,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    var businessOpen by remember(config) { mutableStateOf(config?.businessOpen() ?: LocalTime.of(8, 0)) }
    var businessClose by remember(config) { mutableStateOf(config?.businessClose() ?: LocalTime.of(20, 0)) }
    var minShiftText by remember(config) { mutableStateOf(config?.minShiftHours()?.toString() ?: "4.0") }
    var maxShiftText by remember(config) { mutableStateOf(config?.maxShiftHours()?.toString() ?: "8.0") }
    var minRestText by remember(config) { mutableStateOf(config?.minRestHours()?.toString() ?: "12.0") }
    var budgetHoursText by remember(config) { mutableStateOf(config?.weeklyBudgetHours()?.toString() ?: "160.0") }

    var showOpenPicker by remember { mutableStateOf(false) }
    var showClosePicker by remember { mutableStateOf(false) }

    var showJsonDialog by remember { mutableStateOf(false) }
    var jsonContent by remember { mutableStateOf("") }
    var isExportMode by remember { mutableStateOf(true) }

    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(scrollState)
        ) {
            Text(
                text = "Store Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Operational constraints, shift durations, labor budget & data interchange",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Business Hours Card
            MinimalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "BUSINESS OPERATING HOURS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showOpenPicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Opens: $businessOpen")
                    }

                    OutlinedButton(
                        onClick = { showClosePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Closes: $businessClose")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Shift Constraints Card
            MinimalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "SHIFT DURATION & REST CONSTRAINTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = minShiftText,
                        onValueChange = { minShiftText = it },
                        label = { Text("Min Shift (hrs)") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    )

                    OutlinedTextField(
                        value = maxShiftText,
                        onValueChange = { maxShiftText = it },
                        label = { Text("Max Shift (hrs)") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = minRestText,
                        onValueChange = { minRestText = it },
                        label = { Text("Min Rest (hrs)") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    )

                    OutlinedTextField(
                        value = budgetHoursText,
                        onValueChange = { budgetHoursText = it },
                        label = { Text("Weekly Budget (hrs)") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        val minS = minShiftText.toDoubleOrNull() ?: 4.0
                        val maxS = maxShiftText.toDoubleOrNull() ?: 8.0
                        val minR = minRestText.toDoubleOrNull() ?: 12.0
                        val budget = budgetHoursText.toDoubleOrNull() ?: 160.0

                        viewModel.updateStoreSettings(businessOpen, businessClose, minS, maxS, minR, budget)
                        Toast.makeText(context, "Settings saved.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save Settings")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Data Interchange & Demo Data
            MinimalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "BACKUP & DATA INTERCHANGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                jsonContent = viewModel.exportJson()
                                isExportMode = true
                                showJsonDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Export JSON")
                    }

                    OutlinedButton(
                        onClick = {
                            jsonContent = ""
                            isExportMode = false
                            showJsonDialog = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Import JSON")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        viewModel.resetDemoData()
                        Toast.makeText(context, "Reset to sample demo store data.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Load Sample Store Data (Demo)")
                }
            }
        }
    }

    if (showOpenPicker) {
        QuarterHourTimePickerDialog(
            initialTime = businessOpen,
            title = "Store Opening Time",
            onDismiss = { showOpenPicker = false },
            onTimeSelected = {
                businessOpen = it
                showOpenPicker = false
            }
        )
    }

    if (showClosePicker) {
        QuarterHourTimePickerDialog(
            initialTime = businessClose,
            title = "Store Closing Time",
            onDismiss = { showClosePicker = false },
            onTimeSelected = {
                businessClose = it
                showClosePicker = false
            }
        )
    }

    // JSON Export/Import Dialog
    if (showJsonDialog) {
        Dialog(onDismissRequest = { showJsonDialog = false }) {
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
                        text = if (isExportMode) "Export Schedule JSON" else "Import Schedule JSON",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = jsonContent,
                        onValueChange = { jsonContent = it },
                        readOnly = isExportMode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        shape = RoundedCornerShape(6.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showJsonDialog = false }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))

                        if (isExportMode) {
                            Button(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(jsonContent))
                                    Toast.makeText(context, "Copied JSON to clipboard", Toast.LENGTH_SHORT).show()
                                    showJsonDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Copy to Clipboard")
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (jsonContent.isNotBlank()) {
                                        viewModel.importJson(jsonContent)
                                        showJsonDialog = false
                                    }
                                },
                                enabled = jsonContent.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Import")
                            }
                        }
                    }
                }
            }
        }
    }
}
