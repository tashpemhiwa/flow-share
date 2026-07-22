package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HelpCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Loyalty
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.material3.Surface
import com.example.data.SupportRequest
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.WarningOrange
import com.example.viewmodel.PeriodCareViewModel

@Composable
fun RequestsScreen(
    viewModel: PeriodCareViewModel,
    modifier: Modifier = Modifier
) {
    val requests by viewModel.supportRequests.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedRequestToOffer by remember { mutableStateOf<SupportRequest?>(null) }
    var selectedFilterTab by remember { mutableStateOf(0) } // 0: Active, 1: Supportive Offers

    val activeRequests = requests.filter { it.status == "PENDING" }
    val offeredRequests = requests.filter { it.status == "OFFERED" || it.status == "COMPLETED" }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Screen Header Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Mutual Support Network",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Request supplies safely or support a sister nearby anonymously.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Tabs to separate active feed from offers
            TabRow(
                selectedTabIndex = selectedFilterTab,
                containerColor = Color.Transparent,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Tab(
                    selected = selectedFilterTab == 0,
                    onClick = { selectedFilterTab = 0 },
                    modifier = Modifier.testTag("tab_active_requests")
                ) {
                    Text(
                        text = "Active Requests (${activeRequests.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                Tab(
                    selected = selectedFilterTab == 1,
                    onClick = { selectedFilterTab = 1 },
                    modifier = Modifier.testTag("tab_fulfilled_requests")
                ) {
                    Text(
                        text = "Offers & Hand-offs (${offeredRequests.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Feed List
            val currentList = if (selectedFilterTab == 0) activeRequests else offeredRequests

            if (currentList.isEmpty()) {
                EmptyRequestsView(tabIndex = selectedFilterTab, onRequestClick = { showCreateDialog = true })
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 88.dp // Space for FAB
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(currentList) { request ->
                        SupportRequestCard(
                            request = request,
                            onOfferClick = { selectedRequestToOffer = request },
                            onMarkReceivedClick = { viewModel.completeRequest(request.id) },
                            onCancelClick = { viewModel.deleteRequest(request.id) }
                        )
                    }
                }
            }
        }

        // Floating Action Button to Request Supplies
        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 16.dp)
                .testTag("request_supplies_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Request Menstrual Products")
        }

        // Add Request Dialog
        if (showCreateDialog) {
            CreateRequestDialog(
                onDismiss = { showCreateDialog = false },
                onConfirm = { product, qty, urgency, desc ->
                    viewModel.createSupportRequest(product, qty, urgency, desc)
                    showCreateDialog = false
                }
            )
        }

        // Offer Support Dialog
        selectedRequestToOffer?.let { request ->
            OfferSupportDialog(
                request = request,
                onDismiss = { selectedRequestToOffer = null },
                onConfirm = { dropInstructions ->
                    viewModel.offerSupport(request.id, dropInstructions)
                    selectedRequestToOffer = null
                }
            )
        }
    }
}

@Composable
fun SupportRequestCard(
    request: SupportRequest,
    onOfferClick: () -> Unit,
    onMarkReceivedClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val urgencyColor = when (request.urgency) {
        "URGENT" -> ErrorRed
        "NEEDED_TODAY" -> WarningOrange
        else -> MaterialTheme.colorScheme.tertiary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Anonymous Requester",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = request.requesterAlias,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = urgencyColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = request.urgency.replace("_", " "),
                        color = urgencyColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Sub-info (Distance)
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Approximate Location Distance",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "${request.approxDistanceMiles} miles away",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Product Requested
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Loyalty,
                    contentDescription = "Products requested",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Needs: ${request.quantity}x ${request.productType}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Private details / instructions
            Text(
                text = "Instructions: " + request.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Dynamic Hand-off section based on Status
            if (request.status == "OFFERED") {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            SafeGreen.copy(alpha = 0.1f),
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = SafeGreen.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Offer made",
                                tint = SafeGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "A sister has left products!",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = SafeGreen
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = request.dropOffInstructions ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else if (request.status == "COMPLETED") {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Done,
                        contentDescription = "Completed",
                        tint = SafeGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Completed. Dignity protected!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (request.status == "PENDING") {
                    TextButton(
                        onClick = onCancelClick,
                        colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed),
                        modifier = Modifier.testTag("delete_request_button_${request.id}")
                    ) {
                        Icon(Icons.Default.Block, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Remove")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onOfferClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("offer_help_button_${request.id}")
                    ) {
                        Icon(Icons.Outlined.FavoriteBorder, contentDescription = "Give", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Offer Support")
                    }
                } else if (request.status == "OFFERED") {
                    // Requester is picking it up
                    Button(
                        onClick = onMarkReceivedClick,
                        colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                        modifier = Modifier.testTag("mark_received_button_${request.id}")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Received", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Confirm Received")
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyRequestsView(
    tabIndex: Int,
    onRequestClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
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
                imageVector = Icons.Outlined.HelpCenter,
                contentDescription = "No requests",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (tabIndex == 0) {
                Text(
                    text = "The local community is stocked!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "There are currently no active period product requests nearby. If you are in need, don't hesitate to ask safely.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                Button(
                    onClick = onRequestClick,
                    modifier = Modifier.testTag("empty_request_action_button")
                ) {
                    Text("Request Anonymously")
                }
            } else {
                Text(
                    text = "No history logged yet.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Active offers or items that have already been picked up anonymously will be logged here to track community care.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRequestDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String, String) -> Unit
) {
    var selectedProduct by remember { mutableStateOf("Pads (Regular)") }
    var quantityString by remember { mutableStateOf("10") }
    var selectedUrgency by remember { mutableStateOf("NEEDED_TODAY") }
    var description by remember { mutableStateOf("") }

    val products = listOf("Pads (Regular)", "Pads (Super)", "Tampons (Regular)", "Tampons (Super)", "Liners", "Menstrual Cup", "General Care Pack")
    val urgencies = listOf("URGENT", "NEEDED_TODAY", "PREVENTATIVE")

    var productExpanded by remember { mutableStateOf(false) }
    var urgencyExpanded by remember { mutableStateOf(false) }

    var descError by remember { mutableStateOf(false) }
    var qtyError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Menstrual Products Safely", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Your identity is protected. We will automatically assign you a supportive floral alias (e.g. Glowing Lily) to prevent social stigma and preserve complete dignity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ExposedDropdownMenuBox(
                    expanded = productExpanded,
                    onExpandedChange = { productExpanded = !productExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedProduct,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Product Needed") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("request_product_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = productExpanded,
                        onDismissRequest = { productExpanded = false }
                    ) {
                        products.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item) },
                                onClick = {
                                    selectedProduct = item
                                    productExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quantityString,
                        onValueChange = {
                            quantityString = it
                            qtyError = false
                        },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("request_qty_input"),
                        isError = qtyError,
                        supportingText = { if (qtyError) Text("Invalid") }
                    )

                    ExposedDropdownMenuBox(
                        expanded = urgencyExpanded,
                        onExpandedChange = { urgencyExpanded = !urgencyExpanded },
                        modifier = Modifier.weight(2.0f)
                    ) {
                        OutlinedTextField(
                            value = selectedUrgency.replace("_", " "),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Urgency Level") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = urgencyExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                                .testTag("request_urgency_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = urgencyExpanded,
                            onDismissRequest = { urgencyExpanded = false }
                        ) {
                            urgencies.forEach { urgency ->
                                DropdownMenuItem(
                                    text = { Text(urgency.replace("_", " ")) },
                                    onClick = {
                                        selectedUrgency = urgency
                                        urgencyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it
                        descError = false
                    },
                    label = { Text("Safe Location drop Instructions") },
                    placeholder = { Text("e.g. Strand near campus bathroom lobby lockers or can meet discreetly behind Central Park library.") },
                    isError = descError,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("request_desc_input"),
                    supportingText = { if (descError) Text("Instructions are required to help coordinate drops") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qtyVal = quantityString.toIntOrNull()
                    if (qtyVal == null || qtyVal <= 0) {
                        qtyError = true
                    }
                    if (description.isBlank()) {
                        descError = true
                    }
                    if (qtyVal != null && qtyVal > 0 && description.isNotBlank()) {
                        onConfirm(selectedProduct, qtyVal, selectedUrgency, description)
                    }
                },
                modifier = Modifier.testTag("create_request_dialog_confirm")
            ) {
                Text("Submit Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("create_request_dialog_cancel")) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun OfferSupportDialog(
    request: SupportRequest,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var dropInstructions by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Anonymous Support Offer", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "You are helping: ${request.requesterAlias} with ${request.quantity}x ${request.productType}.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Describe exactly where you will drop off the packages. DO NOT include any personal details about yourself to remain anonymous and safe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = dropInstructions,
                    onValueChange = {
                        dropInstructions = it
                        error = false
                    },
                    label = { Text("Where did you leave the items?") },
                    placeholder = { Text("e.g. Labeled a paper bag 'Care Cycle' and left it in locker 308 inside the student gym locker room (unlocked).") },
                    isError = error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offer_drop_instructions_input"),
                    supportingText = { if (error) Text("This details is required so the requester can find the supplies!") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (dropInstructions.isBlank()) {
                        error = true
                    } else {
                        onConfirm(dropInstructions)
                    }
                },
                modifier = Modifier.testTag("offer_support_dialog_confirm")
            ) {
                Text("Confirm Offer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("offer_support_dialog_cancel")) {
                Text("Cancel")
            }
        }
    )
}
