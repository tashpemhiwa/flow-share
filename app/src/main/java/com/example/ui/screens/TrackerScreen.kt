package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TrackerLog
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.WarningOrange
import com.example.viewmodel.PeriodCareViewModel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrackerScreen(
    viewModel: PeriodCareViewModel,
    modifier: Modifier = Modifier
) {
    val logs by viewModel.trackerLogs.collectAsState()
    val predictedDate by viewModel.predictedNextPeriodDate.collectAsState()
    val daysUntilNextPeriod by viewModel.daysUntilNextPeriod.collectAsState()
    val cyclePhase by viewModel.cyclePhase.collectAsState()

    var showLogDialog by remember { mutableStateOf(false) }

    // Private pantry items inventory state (saved locally in Compose state)
    var padPantryCount by remember { mutableStateOf(12) }
    var tamponPantryCount by remember { mutableStateOf(8) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Title
            item {
                Column {
                    Text(
                        text = "Dignity Period Tracker",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Foresee your cycle safely and monitor your personal supplies. Keep data 100% private and offline on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Forecast Circle Status Card
            item {
                CycleForecastCard(
                    cyclePhase = cyclePhase,
                    daysUntilNextPeriod = daysUntilNextPeriod,
                    predictedDate = predictedDate,
                    onLogClick = { showLogDialog = true }
                )
            }

            // Private Pantry Tracker Section
            item {
                Text(
                    text = "My Personal Pantry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                PantryTrackerCard(
                    padsCount = padPantryCount,
                    tamponsCount = tamponPantryCount,
                    onPadsChange = { padPantryCount = it },
                    onTamponsChange = { tamponPantryCount = it },
                    onRequestSuppliesClick = { viewModel.setTab(1) } // Navigate to Support Requests Feed
                )
            }

            // Historic timeline of logged cycles
            item {
                Text(
                    text = "Log History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (logs.isEmpty()) {
                item {
                    EmptyHistoryCard()
                }
            } else {
                items(logs) { log ->
                    CycleLogItem(
                        log = log,
                        onDeleteClick = { viewModel.deleteTrackerLog(log.id) }
                    )
                }
            }
        }

        // Floating Action Button to Log Cycle
        FloatingActionButton(
            onClick = { showLogDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 16.dp)
                .testTag("log_cycle_fab")
        ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = "Add Cycle Entry")
        }

        // Add Log Dialog
        if (showLogDialog) {
            AddLogDialog(
                onDismiss = { showLogDialog = false },
                onConfirm = { startDate, duration, flow, symptoms, notes ->
                    val startLong = startDate.time
                    val endLong = startDate.time + (duration * 24 * 60 * 60 * 1000L)
                    viewModel.addTrackerLog(startLong, endLong, flow, symptoms, notes)
                    showLogDialog = false
                }
            )
        }
    }
}

@Composable
fun CycleForecastCard(
    cyclePhase: String,
    daysUntilNextPeriod: Int,
    predictedDate: String,
    onLogClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
        ),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Current Status",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = cyclePhase,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Forecast circular display
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(150.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$daysUntilNextPeriod",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 42.sp
                    )
                    Text(
                        text = "Days Left",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Next forecasted cycle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = predictedDate,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Button(
                    onClick = onLogClick,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("log_period_quick_button")
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "Calendar", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Log")
                }
            }
        }
    }
}

@Composable
fun PantryTrackerCard(
    padsCount: Int,
    tamponsCount: Int,
    onPadsChange: (Int) -> Unit,
    onTamponsChange: (Int) -> Unit,
    onRequestSuppliesClick: () -> Unit
) {
    val lowStockThreshold = 5
    val isPadsLow = padsCount <= lowStockThreshold
    val isTamponsLow = tamponsCount <= lowStockThreshold
    val isAnyLow = isPadsLow || isTamponsLow

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Keep track of your cycle supply count at home. We'll warn you privately if you run low.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Pads Counter Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sanitary Pads",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isPadsLow) "Low stock alert" else "In stock",
                        color = if (isPadsLow) ErrorRed else Color.Gray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (padsCount > 0) onPadsChange(padsCount - 1) },
                        modifier = Modifier.testTag("pantry_pads_dec")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrement Pads")
                    }
                    Text(
                        text = "$padsCount",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(
                        onClick = { onPadsChange(padsCount + 1) },
                        modifier = Modifier.testTag("pantry_pads_inc")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increment Pads")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tampons Counter Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Tampons",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isTamponsLow) "Low stock alert" else "In stock",
                        color = if (isTamponsLow) ErrorRed else Color.Gray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (tamponsCount > 0) onTamponsChange(tamponsCount - 1) },
                        modifier = Modifier.testTag("pantry_tampons_dec")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrement Tampons")
                    }
                    Text(
                        text = "$tamponsCount",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(
                        onClick = { onTamponsChange(tamponsCount + 1) },
                        modifier = Modifier.testTag("pantry_tampons_inc")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increment Tampons")
                    }
                }
            }

            // Low Stock Alert banner + Link to get support!
            AnimatedVisibility(visible = isAnyLow) {
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = 0.3f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Low stock warning",
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Running Low on Period Products",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Period poverty is real, but you don't have to face it alone. Request care products safely and anonymously from sisters nearby, or locate a stocked community cabinet on the map.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = onRequestSuppliesClick,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("pantry_request_help_link")
                            ) {
                                Text("Request Help Anonymously", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CycleLogItem(
    log: TrackerLog,
    onDeleteClick: () -> Unit
) {
    val sdf = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
    val startDateStr = sdf.format(Date(log.startDateLong))
    val endDateStr = log.endDateLong?.let { sdf.format(Date(it)) } ?: "Active Cycle"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "$startDateStr - $endDateStr",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${log.flowIntensity} FLOW",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_log_button_${log.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete log",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (log.symptomsJson.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Symptoms: ${log.symptomsJson}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (log.notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Notes: ${log.notes}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EmptyHistoryCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No cycle history logged yet. Use the '+' button to log your cycle start date.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AddLogDialog(
    onDismiss: () -> Unit,
    onConfirm: (Date, Int, String, List<String>, String) -> Unit
) {
    var durationString by remember { mutableStateOf("5") }
    var selectedFlow by remember { mutableStateOf("MEDIUM") }
    var notes by remember { mutableStateOf("") }

    val flows = listOf("LIGHT", "MEDIUM", "HEAVY", "SPOTTING")
    val symptoms = listOf("Cramps", "Headache", "Fatigue", "Mood Shifts", "Bloating", "Back Pain")
    val selectedSymptoms = remember { mutableStateOf(setOf<String>()) }

    var durationError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Period Start Date", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Specify cycle length details to forecast future period periods safely.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Standard date selection (using today's date for simplicity)
                Text(
                    text = "Period Start Date: Today (${SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date())})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = durationString,
                    onValueChange = {
                        durationString = it
                        durationError = false
                    },
                    label = { Text("Duration (Days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_duration_input"),
                    isError = durationError,
                    supportingText = { if (durationError) Text("Please specify valid days") }
                )

                Text(
                    text = "Flow Intensity",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    flows.forEach { flow ->
                        val isSelected = selectedFlow == flow
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedFlow = flow }
                                .testTag("log_flow_radio_$flow")
                        ) {
                            Text(
                                text = flow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Symptoms",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )

                // Symptoms grid
                Column {
                    symptoms.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { symptom ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            val current = selectedSymptoms.value.toMutableSet()
                                            if (current.contains(symptom)) {
                                                current.remove(symptom)
                                            } else {
                                                current.add(symptom)
                                            }
                                            selectedSymptoms.value = current
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = selectedSymptoms.value.contains(symptom),
                                        onCheckedChange = { checked ->
                                            val current = selectedSymptoms.value.toMutableSet()
                                            if (checked == true) {
                                                current.add(symptom)
                                            } else {
                                                current.remove(symptom)
                                            }
                                            selectedSymptoms.value = current
                                        }
                                    )
                                    Text(text = symptom, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Private notes") },
                    placeholder = { Text("e.g., Felt mild cramps in the afternoon.") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val duration = durationString.toIntOrNull()
                    if (duration == null || duration <= 0) {
                        durationError = true
                    } else {
                        onConfirm(Date(), duration, selectedFlow, selectedSymptoms.value.toList(), notes)
                    }
                },
                modifier = Modifier.testTag("log_dialog_confirm")
            ) {
                Text("Log Period")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("log_dialog_cancel")) {
                Text("Cancel")
            }
        }
    )
}
