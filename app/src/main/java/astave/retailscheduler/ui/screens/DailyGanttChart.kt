package astave.retailscheduler.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import astave.retailscheduler.scheduler.model.Day
import astave.retailscheduler.scheduler.model.Employee
import astave.retailscheduler.scheduler.model.ScheduleConfig
import astave.retailscheduler.scheduler.model.ScheduleResult
import astave.retailscheduler.scheduler.model.Shift
import astave.retailscheduler.ui.components.QuarterHourTimePickerDialog
import astave.retailscheduler.ui.theme.*
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Daily Timeline / Gantt Chart component adhering strictly to Section 5.1 & 6 of SPECIFICATION.md:
 * - Quarter-hourly breakdown for individual selected days.
 * - Three fixed header rows:
 *     1. Hour markers.
 *     2. Integer target coverage for each 15-min slot.
 *     3. Integer actual coverage for each 15-min slot (color-coded).
 * - Employee shift lanes rendered against the time axis.
 * - Tap to add, edit, or delete manual shifts.
 */
@Composable
fun DailyGanttChart(
    selectedDay: Day,
    config: ScheduleConfig,
    result: ScheduleResult?,
    onShiftClick: (Shift) -> Unit,
    onAddShiftClick: (employeeId: String, day: Day, startSlot: LocalTime) -> Unit,
    modifier: Modifier = Modifier
) {
    val openTime = config.businessOpen()
    val closeTime = config.businessClose()

    // Calculate all 15-minute intervals between open and close
    val totalMinutes = ChronoUnit.MINUTES.between(openTime, closeTime).toInt().coerceAtLeast(15)
    val slotCount = totalMinutes / 15

    val timeSlots = remember(openTime, closeTime) {
        List(slotCount) { index ->
            openTime.plusMinutes((index * 15).toLong())
        }
    }

    val dayShifts = remember(result, selectedDay) {
        result?.shifts()?.filter { it.day() == selectedDay } ?: emptyList()
    }

    // Map slot to target coverage
    val slotTargets = remember(config, selectedDay, timeSlots) {
        timeSlots.map { slotTime ->
            val matchingRules = config.coverage().filter { rule ->
                rule.days().contains(selectedDay) &&
                        !slotTime.isBefore(rule.start()) &&
                        slotTime.isBefore(rule.end())
            }
            if (matchingRules.isEmpty()) 0 else matchingRules.maxOf { it.target() }
        }
    }

    // Map slot to actual coverage
    val slotActuals = remember(dayShifts, timeSlots) {
        timeSlots.map { slotTime ->
            dayShifts.count { shift ->
                !slotTime.isBefore(shift.start()) && slotTime.isBefore(shift.end())
            }
        }
    }

    val slotWidth = 42.dp
    val labelColumnWidth = 110.dp
    val horizontalScrollState = rememberScrollState()
    val verticalScrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
    ) {
        // Scrollable Grid Area
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Fixed Left Labels
            Column(
                modifier = Modifier.width(labelColumnWidth)
            ) {
                // Header row 1: Hour label
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "TIME",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Divider(color = MaterialTheme.colorScheme.outline)

                // Header row 2: Target coverage label
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "TARGET",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Divider(color = MaterialTheme.colorScheme.outline)

                // Header row 3: Actual coverage label
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "ACTUAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Divider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp)

                // Employee rows on the left
                Column(modifier = Modifier.verticalScroll(verticalScrollState)) {
                    config.employees().forEach { employee ->
                        Box(
                            modifier = Modifier
                                .height(56.dp)
                                .fillMaxWidth()
                                .border(
                                    width = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column {
                                Text(
                                    text = employee.name(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Max: ${employee.maxHoursPerWeek().toInt()}h",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Divider(
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
            )

            // Horizontal Scrollable Grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(horizontalScrollState)
            ) {
                // Header Row 1: Time Labels
                Row(modifier = Modifier.height(30.dp)) {
                    timeSlots.forEachIndexed { index, time ->
                        val isHourStart = time.minute == 0
                        Box(
                            modifier = Modifier
                                .width(slotWidth)
                                .fillMaxHeight()
                                .background(
                                    if (isHourStart) MaterialTheme.colorScheme.surfaceVariant
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    0.5.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isHourStart) String.format(Locale.US, "%02d:00", time.hour) else ":${time.minute}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isHourStart) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
                Divider(color = MaterialTheme.colorScheme.outline)

                // Header Row 2: Integer Target Coverage
                Row(modifier = Modifier.height(28.dp)) {
                    timeSlots.forEachIndexed { index, _ ->
                        val target = slotTargets.getOrElse(index) { 0 }
                        Box(
                            modifier = Modifier
                                .width(slotWidth)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$target",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Divider(color = MaterialTheme.colorScheme.outline)

                // Header Row 3: Integer Actual Coverage (Color-Coded)
                Row(modifier = Modifier.height(28.dp)) {
                    timeSlots.forEachIndexed { index, _ ->
                        val actual = slotActuals.getOrElse(index) { 0 }
                        val target = slotTargets.getOrElse(index) { 0 }

                        val (cellBg, textColor) = when {
                            actual < target -> EnergeticCrimson.copy(alpha = 0.25f) to EnergeticCrimson
                            actual == target -> VividEmerald.copy(alpha = 0.25f) to VividEmerald
                            else -> CyanAccent.copy(alpha = 0.25f) to CyanAccent
                        }

                        Box(
                            modifier = Modifier
                                .width(slotWidth)
                                .fillMaxHeight()
                                .background(cellBg)
                                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$actual",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = textColor
                            )
                        }
                    }
                }
                Divider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp)

                // Employee Lanes
                Column(modifier = Modifier.verticalScroll(verticalScrollState)) {
                    config.employees().forEach { employee ->
                        val empShift = dayShifts.firstOrNull { it.employeeId() == employee.id() }
                        val availability = employee.availability().firstOrNull { it.day() == selectedDay }

                        Box(
                            modifier = Modifier
                                .height(56.dp)
                                .fillMaxWidth()
                        ) {
                            // Slot background grid + availability highlight
                            Row(modifier = Modifier.fillMaxHeight()) {
                                timeSlots.forEachIndexed { index, time ->
                                    val isAvailable = availability != null &&
                                            !time.isBefore(availability.start()) &&
                                            time.isBefore(availability.end())

                                    val bg = if (isAvailable) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                    } else {
                                        Color.Transparent
                                    }

                                    Box(
                                        modifier = Modifier
                                            .width(slotWidth)
                                            .fillMaxHeight()
                                            .background(bg)
                                            .border(
                                                0.5.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                            )
                                            .clickable {
                                                if (empShift == null) {
                                                    onAddShiftClick(employee.id(), selectedDay, time)
                                                }
                                            }
                                    )
                                }
                            }

                            // Render Shift Bar if scheduled
                            if (empShift != null) {
                                val startMin = ChronoUnit.MINUTES.between(openTime, empShift.start()).toInt()
                                val durationMin = ChronoUnit.MINUTES.between(empShift.start(), empShift.end()).toInt()

                                val startSlotIndex = (startMin / 15.0).coerceAtLeast(0.0)
                                val durationSlots = (durationMin / 15.0).coerceAtLeast(1.0)

                                val leftOffset = slotWidth * startSlotIndex.toFloat()
                                val shiftWidth = slotWidth * durationSlots.toFloat()

                                Box(
                                    modifier = Modifier
                                        .offset(x = leftOffset)
                                        .width(shiftWidth)
                                        .padding(vertical = 8.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ElectricIndigo)
                                        .border(1.dp, ElectricIndigoHover, RoundedCornerShape(6.dp))
                                        .clickable { onShiftClick(empShift) }
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = "${empShift.start()} - ${empShift.end()} (${String.format(Locale.US, "%.1fh", empShift.hours())})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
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
