package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocation
import androidx.compose.material.icons.filled.Cabin
import androidx.compose.material.icons.filled.HelpCenter
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CareSpot
import com.example.viewmodel.PeriodCareViewModel
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.ErrorRed

@Composable
fun DashboardScreen(
    viewModel: PeriodCareViewModel,
    modifier: Modifier = Modifier
) {
    val spots by viewModel.careSpots.collectAsState()
    val requests by viewModel.supportRequests.collectAsState()

    var showAddSpotDialog by remember { mutableStateOf(false) }
    var selectedSpotToUpdateStock by remember { mutableStateOf<CareSpot?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 88.dp // Padding for navigation and FAB
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Welcome Header
            item {
                DashboardHeader()
            }

            // Stat Cards
            item {
                CommunityStatsRow(spots = spots, requestsCount = requests.filter { it.status == "PENDING" }.size)
            }

            // Animated Stylized Map View
            item {
                Text(
                    text = "Nearby Safety Map",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                CareMapView(spots = spots, pendingRequestsCount = requests.filter { it.status == "PENDING" }.size)
            }

            // Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Anonymous Supply Spots",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = { showAddSpotDialog = true },
                        modifier = Modifier.testTag("add_spot_text_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Spot", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Spot")
                    }
                }
            }

            if (spots.isEmpty()) {
                item {
                    EmptySpotsCard()
                }
            } else {
                items(spots) { spot ->
                    CareSpotCard(
                        spot = spot,
                        onUpdateStockClick = { selectedSpotToUpdateStock = spot }
                    )
                }
            }
        }

        // Floating Action Button to Add Spot
        FloatingActionButton(
            onClick = { showAddSpotDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 16.dp)
                .testTag("add_spot_fab")
        ) {
            Icon(Icons.Default.AddLocation, contentDescription = "Register New Care Spot")
        }

        // Add Care Spot Dialog
        if (showAddSpotDialog) {
            AddCareSpotDialog(
                onDismiss = { showAddSpotDialog = false },
                onConfirm = { title, desc, loc, type ->
                    viewModel.addCareSpot(title, desc, loc, type)
                    showAddSpotDialog = false
                }
            )
        }

        // Update Stock Dialog
        selectedSpotToUpdateStock?.let { spot ->
            UpdateStockDialog(
                spot = spot,
                onDismiss = { selectedSpotToUpdateStock = null },
                onConfirm = { newStatus ->
                    viewModel.updateSpotStock(spot.id, newStatus)
                    selectedSpotToUpdateStock = null
                }
            )
        }
    }
}

@Composable
fun DashboardHeader() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Welcome to CycleCare",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Supporting women anonymously with safety, dignity, and local care.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun CommunityStatsRow(spots: List<CareSpot>, requestsCount: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Spots count
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${spots.size}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Supply Spots",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active Requests Count
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$requestsCount",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (requestsCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "Sister Requests",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Total Impact Items
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "480",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = "Packs Shared",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CareMapView(spots: List<CareSpot>, pendingRequestsCount: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val radarPulse by infiniteTransition.animateFloat(
        initialValue = 10f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_anim"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val surface = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, outlineVariant)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2, size.height / 2)

                // 1. Draw stylized grid background
                drawRect(
                    color = surface
                )

                // Draw circles for range indicator
                drawCircle(
                    color = primaryColor.copy(alpha = 0.08f),
                    radius = 50f,
                    center = center
                )
                drawCircle(
                    color = primaryColor.copy(alpha = 0.04f),
                    radius = 120f,
                    center = center
                )
                drawCircle(
                    color = primaryColor.copy(alpha = 0.02f),
                    radius = 220f,
                    center = center
                )

                // Draw coordinate grid lines
                drawLine(
                    color = outlineVariant.copy(alpha = 0.3f),
                    start = Offset(0f, size.height / 2),
                    end = Offset(size.width, size.height / 2),
                    strokeWidth = 2f
                )
                drawLine(
                    color = outlineVariant.copy(alpha = 0.3f),
                    start = Offset(size.width / 2, 0f),
                    end = Offset(size.width / 2, size.height),
                    strokeWidth = 2f
                )

                // Animated radar scanner pulse
                drawCircle(
                    color = primaryColor.copy(alpha = (1f - (radarPulse / 120f)) * 0.15f),
                    radius = radarPulse,
                    center = center,
                    style = Stroke(width = 3f)
                )

                // 2. Draw user center pin (Your Position)
                drawCircle(
                    color = primaryColor,
                    radius = 10f,
                    center = center
                )
                drawCircle(
                    color = Color.White,
                    radius = 4f,
                    center = center
                )

                // 3. Draw spots pins (mock locations relative to center)
                spots.forEachIndexed { index, spot ->
                    val angle = (index * 75) * (Math.PI / 180.0)
                    val radius = 80f + (index * 30f)
                    val spotX = center.x + (radius * Math.cos(angle)).toFloat()
                    val spotY = center.y + (radius * Math.sin(angle)).toFloat()

                    // Pulse outer circle for spot
                    drawCircle(
                        color = tertiaryColor.copy(alpha = 0.2f),
                        radius = 14f,
                        center = Offset(spotX, spotY)
                    )
                    // Pin inner core
                    drawCircle(
                        color = tertiaryColor,
                        radius = 7f,
                        center = Offset(spotX, spotY)
                    )
                }

                // 4. Draw active requests (Red/amber stars or rings)
                for (i in 0 until pendingRequestsCount) {
                    val angle = (135 + i * 110) * (Math.PI / 180.0)
                    val radius = 110f
                    val reqX = center.x + (radius * Math.cos(angle)).toFloat()
                    val reqY = center.y + (radius * Math.sin(angle)).toFloat()

                    drawCircle(
                        color = primaryColor.copy(alpha = 0.25f),
                        radius = 16f,
                        center = Offset(reqX, reqY)
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 6f,
                        center = Offset(reqX, reqY)
                    )
                }
            }

            // Legend Overlay
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).background(Color.White, CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("You", color = Color.White, fontSize = 10.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).background(tertiaryColor, CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Care Cabinet", color = Color.White, fontSize = 10.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).background(primaryColor, CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pending Request", color = Color.White, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun CareSpotCard(
    spot: CareSpot,
    onUpdateStockClick: () -> Unit
) {
    val stockColor = when (spot.stockStatus) {
        "HIGH" -> MaterialTheme.colorScheme.tertiary
        "MEDIUM" -> WarningOrange
        "LOW" -> ErrorRed
        else -> MaterialTheme.colorScheme.outline
    }

    val typeIcon = when (spot.spotType) {
        "RESTROOM" -> Icons.Default.LocationOn
        "COMMUNITY_BOX" -> Icons.Default.Cabin
        "STUDENT_CENTER" -> Icons.Default.School
        else -> Icons.Default.Storefront
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = typeIcon,
                            contentDescription = spot.spotType,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = spot.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = spot.locationDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Stock badge
                Surface(
                    color = stockColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = spot.stockStatus + " STOCK",
                        color = stockColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = spot.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onUpdateStockClick,
                    modifier = Modifier.testTag("update_stock_button_${spot.id}")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Update status", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Update stock status anonymously")
                }
            }
        }
    }
}

@Composable
fun EmptySpotsCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = "No supply spots",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No care supply spots registered nearby.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Be the first to add a restroom cabinet, community box, or friendly drawer to support others!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCareSpotDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var locationDescription by remember { mutableStateOf("") }
    
    val spotTypes = listOf("RESTROOM", "COMMUNITY_BOX", "STUDENT_CENTER", "PARTNER_STORE")
    var selectedType by remember { mutableStateOf("RESTROOM") }
    var expandedMenu by remember { mutableStateOf(false) }

    var titleError by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Anonymous Care Spot", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Help sisters nearby find free care products. Registered coordinates are approximated to preserve location anonymity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = false
                    },
                    label = { Text("Cabinet / Basket Title") },
                    placeholder = { Text("e.g. Science Building Level 1 Restroom") },
                    isError = titleError,
                    modifier = Modifier.fillMaxWidth().testTag("add_spot_title_input"),
                    supportingText = { if (titleError) Text("Title is required") }
                )

                OutlinedTextField(
                    value = locationDescription,
                    onValueChange = {
                        locationDescription = it
                        locationError = false
                    },
                    label = { Text("Discreet Location Guide") },
                    placeholder = { Text("e.g. Under the bathroom sink in the small brown wicker basket.") },
                    isError = locationError,
                    modifier = Modifier.fillMaxWidth().testTag("add_spot_location_input"),
                    supportingText = { if (locationError) Text("Location guide is required") }
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Available Supplies") },
                    placeholder = { Text("e.g. Standard organic pads and liners. Stocked monthly.") },
                    modifier = Modifier.fillMaxWidth().testTag("add_spot_desc_input")
                )

                ExposedDropdownMenuBox(
                    expanded = expandedMenu,
                    onExpandedChange = { expandedMenu = !expandedMenu }
                ) {
                    OutlinedTextField(
                        value = selectedType.replace("_", " "),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Spot Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedMenu) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("add_spot_type_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = expandedMenu,
                        onDismissRequest = { expandedMenu = false }
                    ) {
                        spotTypes.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.replace("_", " ")) },
                                onClick = {
                                    selectedType = type
                                    expandedMenu = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        titleError = true
                    }
                    if (locationDescription.isBlank()) {
                        locationError = true
                    }
                    if (title.isNotBlank() && locationDescription.isNotBlank()) {
                        onConfirm(title, description, locationDescription, selectedType)
                    }
                },
                modifier = Modifier.testTag("add_spot_dialog_confirm")
            ) {
                Text("Register")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("add_spot_dialog_cancel")) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun UpdateStockDialog(
    spot: CareSpot,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val statuses = listOf("HIGH", "MEDIUM", "LOW", "EMPTY")
    var selectedStatus by remember { mutableStateOf(spot.stockStatus) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Stock Level Anonymously") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Help sisters nearby know if this cabinet is stocked. Update accurately based on what you saw.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                statuses.forEach { status ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedStatus = status }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (selectedStatus == status),
                            onClick = { selectedStatus = status }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "$status STOCK")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedStatus) },
                modifier = Modifier.testTag("update_stock_dialog_confirm")
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("update_stock_dialog_cancel")) {
                Text("Cancel")
            }
        }
    )
}
