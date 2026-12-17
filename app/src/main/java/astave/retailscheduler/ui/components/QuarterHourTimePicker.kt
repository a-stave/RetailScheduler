package astave.retailscheduler.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import astave.retailscheduler.ui.theme.ElectricIndigo
import java.time.LocalTime
import java.util.Locale

/**
 * 15-minute interval time picker dialog enforcing the quantization specification:
 * $1 \text{ hour} = 4 \text{ slots}$ (00, 15, 30, 45 minutes).
 */
@Composable
fun QuarterHourTimePickerDialog(
    initialTime: LocalTime,
    title: String = "Select Time",
    onDismiss: () -> Unit,
    onTimeSelected: (LocalTime) -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(initialTime.hour) }
    val quantizedMinute = (initialTime.minute / 15) * 15
    var selectedMinute by remember { mutableIntStateOf(quantizedMinute) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Time Display
                Text(
                    text = String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ElectricIndigo
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Hours adjustment
                Text(
                    text = "HOUR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { selectedHour = if (selectedHour == 0) 23 else selectedHour - 1 },
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("-1 hr")
                    }

                    Text(
                        text = String.format(Locale.US, "%02d", selectedHour),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    OutlinedButton(
                        onClick = { selectedHour = (selectedHour + 1) % 24 },
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("+1 hr")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 15-Minute Discrete Slot Selector (00, 15, 30, 45)
                Text(
                    text = "MINUTE (15-MIN INTERVALS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 15, 30, 45).forEach { minute ->
                        val isSelected = selectedMinute == minute
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) ElectricIndigo else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) ElectricIndigo else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .clickable { selectedMinute = minute }
                                .padding(2.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, ":%02d", minute),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onTimeSelected(LocalTime.of(selectedHour, selectedMinute))
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Set Time")
                    }
                }
            }
        }
    }
}
