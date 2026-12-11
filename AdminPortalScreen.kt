package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppConfig
import com.example.data.model.ComplaintStatus
import com.example.data.model.DriverApprovalStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.RideStatus
import com.example.data.model.UserRole
import com.example.ui.viewmodel.NagarPathauViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
    viewModel: NagarPathauViewModel,
    currentUserEmail: String,
    onSignOut: () -> Unit
) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val users by viewModel.adminUsers.collectAsStateWithLifecycle()
    val drivers by viewModel.adminDrivers.collectAsStateWithLifecycle()
    val driverDocs by viewModel.adminDriverPrivateDocs.collectAsStateWithLifecycle()
    val rides by viewModel.adminRides.collectAsStateWithLifecycle()
    val complaints by viewModel.adminComplaints.collectAsStateWithLifecycle()
    val payouts by viewModel.adminPayouts.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(feedback, errorBanner) {
        val msg = errorBanner ?: feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    if (!isAdmin) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Company Admin Access") },
                    actions = {
                        IconButton(onClick = onSignOut) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign Out")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Restricted",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Company Admin Authorization Required",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Signed in as $currentUserEmail. Only authorized Nagar Pathau administrators can access company financial and approval controls.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))
                Button(onClick = { viewModel.switchPortal(UserRole.CUSTOMER) }) {
                    Text("Continue to Customer Portal")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { viewModel.switchPortal(UserRole.DRIVER) }) {
                    Text("Continue to Driver Portal")
                }
            }
        }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "NAGAR PATHAU ADMIN",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Barbardiya Operations Control", style = MaterialTheme.typography.labelSmall)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.switchPortal(UserRole.CUSTOMER) }) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch to Customer Portal")
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign Out")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Filled.Dashboard, null) },
                    label = { Text("Overview") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Filled.Group, null) },
                    label = { Text("Drivers") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Filled.Analytics, null) },
                    label = { Text("Finance") }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Filled.Settings, null) },
                    label = { Text("Settings") }
                )
            }
        }
    ) { innerPadding ->
        val completedRides = rides.filter { it.status == RideStatus.COMPLETED.name }
        val activeRides = rides.filter {
            it.status in listOf(
                RideStatus.REQUESTED.name,
                RideStatus.COUNTER_OFFERED.name,
                RideStatus.ACCEPTED.name,
                RideStatus.IN_PROGRESS.name
            )
        }
        val nowMs = System.currentTimeMillis()
        val dailyRev = completedRides.filter {
            val ms = it.createdAt?.toDate()?.time ?: nowMs
            nowMs - ms <= 86_400_000L
        }.sumOf { it.agreedFareNpr.takeIf { f -> f > 0L } ?: it.offeredFareNpr }
        val weeklyRev = completedRides.filter {
            val ms = it.createdAt?.toDate()?.time ?: nowMs
            nowMs - ms <= 7L * 86_400_000L
        }.sumOf { it.agreedFareNpr.takeIf { f -> f > 0L } ?: it.offeredFareNpr }
        val monthlyRev = completedRides.filter {
            val ms = it.createdAt?.toDate()?.time ?: nowMs
            nowMs - ms <= 30L * 86_400_000L
        }.sumOf { it.agreedFareNpr.takeIf { f -> f > 0L } ?: it.offeredFareNpr }
        val totalCommission = completedRides.sumOf { it.commissionAmountNpr }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            when (currentTab) {
                0 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Municipality Operations Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    AdminStat("Active Rides", "${activeRides.size}")
                                    AdminStat("Pending KYC", "${drivers.count { it.approvalStatus == DriverApprovalStatus.PENDING.name }}")
                                    AdminStat("Open Tickets", "${complaints.count { it.status != ComplaintStatus.RESOLVED.name }}")
                                    AdminStat("Users", "${users.size}")
                                }
                                Text(
                                    "Commission Earned: NPR $totalCommission • Gross Monthly Volume: NPR $monthlyRev",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Broadcast Notification Composer
                    item {
                        var bTitle by remember { mutableStateOf("") }
                        var bMsg by remember { mutableStateOf("") }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Campaign, null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Broadcast Notification", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                OutlinedTextField(value = bTitle, onValueChange = { bTitle = it }, label = { Text("Announcement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = bMsg, onValueChange = { bMsg = it }, label = { Text("Message to all Barbardiya users") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (bTitle.isNotBlank() && bMsg.isNotBlank()) {
                                            viewModel.adminBroadcastNotification(bTitle, bMsg)
                                            bTitle = ""
                                            bMsg = ""
                                        }
                                    },
                                    enabled = !isBusy && bTitle.isNotBlank() && bMsg.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Send Broadcast") }
                            }
                        }
                    }

                    item {
                        Text("Monitor Active Rides (${activeRides.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (activeRides.isEmpty()) {
                        item {
                            Text("No rides currently active.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(activeRides, key = { it.id }) { ride ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${ride.vehicleType} • ${ride.status} • NPR ${ride.agreedFareNpr.takeIf { it > 0L } ?: ride.offeredFareNpr}", fontWeight = FontWeight.Bold)
                                    Text("${ride.customerName}: ${ride.pickupLabel} → ${ride.dropoffLabel}", style = MaterialTheme.typography.bodyMedium)
                                    if (ride.driverName.isNotBlank()) {
                                        Text("Driver: ${ride.driverName} (${ride.driverVehicleNumber})", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.cancelRide(ride, "ADMIN", "Cancelled by Company Admin") },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.tertiary)
                                    ) { Text("Admin Cancel Ride") }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Text("Driver Verification & Fleet (${drivers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(drivers, key = { it.driverId }) { drv ->
                        val priv = driverDocs.firstOrNull { it.driverId == drv.driverId }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${drv.fullName} (${drv.vehicleType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        drv.approvalStatus,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (drv.approvalStatus == DriverApprovalStatus.APPROVED.name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Text("${drv.vehicleModel} • Plate: ${drv.vehicleNumber}", style = MaterialTheme.typography.bodyMedium)
                                if (priv != null) {
                                    Text(
                                        "License: ${priv.licenseNumber} • Citizenship: ${priv.citizenshipNumber} • Phone: ${priv.phone}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.adminApproveOrRejectDriver(drv.driverId, DriverApprovalStatus.APPROVED) },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("approve_driver_${drv.driverId}")
                                    ) { Text("Approve") }
                                    OutlinedButton(
                                        onClick = { viewModel.adminApproveOrRejectDriver(drv.driverId, DriverApprovalStatus.REJECTED, "Document verification incomplete") },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }

                    item {
                        Text("Customer & User Accounts (${users.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(users, key = { it.userId }) { usr ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${usr.fullName} (${usr.role})", fontWeight = FontWeight.Bold)
                                    Text("${usr.email} • ${usr.phone.ifBlank { "No phone" }}", style = MaterialTheme.typography.labelMedium)
                                    Text("Status: ${usr.accountStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                val suspended = usr.accountStatus == "SUSPENDED"
                                OutlinedButton(
                                    onClick = { viewModel.adminToggleUserStatus(usr.userId, !suspended) },
                                    enabled = !isBusy
                                ) {
                                    Text(if (suspended) "Activate" else "Suspend")
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Financial Reports (NPR)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    AdminStat("Daily", "NPR $dailyRev")
                                    AdminStat("Weekly", "NPR $weeklyRev")
                                    AdminStat("Monthly", "NPR $monthlyRev")
                                }
                                Text(
                                    "Total Commission Earned (${appConfig.companyCommissionPercent}%): NPR $totalCommission • Completed Rides: ${completedRides.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Record Driver Payout / Commission Settlement
                    if (drivers.isNotEmpty()) {
                        item {
                            var selectedDriverIdx by remember { mutableIntStateOf(0) }
                            var amountStr by remember { mutableStateOf("500") }
                            var commStr by remember { mutableStateOf("50") }
                            var method by remember { mutableStateOf(PaymentMethod.CASH) }
                            var note by remember { mutableStateOf("Weekly Barbardiya cash settlement") }

                            val target = drivers[selectedDriverIdx.coerceIn(0, drivers.lastIndex)]
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Record Driver Settlement / Payout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        drivers.take(4).forEachIndexed { idx, d ->
                                            FilterChip(
                                                selected = selectedDriverIdx == idx,
                                                onClick = { selectedDriverIdx = idx },
                                                label = { Text(d.fullName.substringBefore(" ")) }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = amountStr,
                                            onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                                            label = { Text("Amount (NPR)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = commStr,
                                            onValueChange = { commStr = it.filter { c -> c.isDigit() } },
                                            label = { Text("Commission (NPR)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PaymentMethod.entries.forEach { m ->
                                            FilterChip(
                                                selected = method == m,
                                                onClick = { method = m },
                                                label = { Text(m.name) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Reference Note") }, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            viewModel.adminRecordDriverPayout(
                                                driverId = target.driverId,
                                                driverName = target.fullName,
                                                amountNpr = amountStr.toLongOrNull() ?: 0L,
                                                commissionNpr = commStr.toLongOrNull() ?: 0L,
                                                method = method,
                                                note = note
                                            )
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Record Settlement for ${target.fullName}") }
                                }
                            }
                        }
                    }

                    item {
                        Text("All Rides Ledger (${rides.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(rides.take(25), key = { it.id }) { ride ->
                        RideHistoryRowCard(ride)
                    }
                    if (payouts.isNotEmpty()) {
                        item {
                            Text("Payout History (${payouts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(payouts, key = { it.id }) { p ->
                            Card(shape = RoundedCornerShape(12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("${p.driverName} • ${p.method}", fontWeight = FontWeight.Bold)
                                        Text(p.referenceNote, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text("NPR ${p.amountNpr} (Comm: ${p.commissionDeductedNpr})", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        AdminAppConfigEditor(
                            config = appConfig,
                            isBusy = isBusy,
                            onSave = { viewModel.adminSaveConfig(it) }
                        )
                    }
                    item {
                        Text("Customer & Driver Complaints (${complaints.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(complaints, key = { it.id }) { c ->
                        var notes by remember(c.id, c.adminNotes) { mutableStateOf(c.adminNotes ?: "") }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${c.subject} (${c.category})", fontWeight = FontWeight.Bold)
                                    Text(c.status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("${c.reporterName} (${c.reporterRole}): ${c.description}", style = MaterialTheme.typography.bodyMedium)
                                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Admin Resolution Notes") }, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.adminResolveComplaint(c.id, ComplaintStatus.IN_REVIEW, notes) },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("In Review") }
                                    Button(
                                        onClick = { viewModel.adminResolveComplaint(c.id, ComplaintStatus.RESOLVED, notes) },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Resolve") }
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
private fun AdminAppConfigEditor(
    config: AppConfig,
    isBusy: Boolean,
    onSave: (AppConfig) -> Unit
) {
    var bikeBase by remember(config.bikeBaseFareNpr) { mutableStateOf(config.bikeBaseFareNpr.toString()) }
    var bikeKm by remember(config.bikePerKmNpr) { mutableStateOf(config.bikePerKmNpr.toString()) }
    var autoBase by remember(config.autoBaseFareNpr) { mutableStateOf(config.autoBaseFareNpr.toString()) }
    var autoKm by remember(config.autoPerKmNpr) { mutableStateOf(config.autoPerKmNpr.toString()) }
    var commission by remember(config.companyCommissionPercent) { mutableStateOf(config.companyCommissionPercent.toString()) }
    var bikeEnabled by remember(config.bikeServiceEnabled) { mutableStateOf(config.bikeServiceEnabled) }
    var autoEnabled by remember(config.autoServiceEnabled) { mutableStateOf(config.autoServiceEnabled) }
    var areaName by remember(config.serviceAreaName) { mutableStateOf(config.serviceAreaName) }
    var emergency by remember(config.emergencyPhone) { mutableStateOf(config.emergencyPhone) }
    var support by remember(config.supportPhone) { mutableStateOf(config.supportPhone) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Services, Rates, Commission & Geo-Fence Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Bike Ride Service Active")
                Switch(checked = bikeEnabled, onCheckedChange = { bikeEnabled = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Auto Ride Service Active")
                Switch(checked = autoEnabled, onCheckedChange = { autoEnabled = it })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = bikeBase, onValueChange = { bikeBase = it.filter(Char::isDigit) }, label = { Text("Bike Base") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(value = bikeKm, onValueChange = { bikeKm = it.filter(Char::isDigit) }, label = { Text("Bike / km") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = autoBase, onValueChange = { autoBase = it.filter(Char::isDigit) }, label = { Text("Auto Base") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(value = autoKm, onValueChange = { autoKm = it.filter(Char::isDigit) }, label = { Text("Auto / km") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = commission, onValueChange = { commission = it.filter(Char::isDigit) }, label = { Text("Company Commission (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = areaName, onValueChange = { areaName = it }, label = { Text("Service Area Notice") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = emergency, onValueChange = { emergency = it }, label = { Text("Emergency Phone") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = support, onValueChange = { support = it }, label = { Text("Support Phone") }, modifier = Modifier.weight(1f))
            }

            Button(
                onClick = {
                    onSave(
                        config.copy(
                            bikeBaseFareNpr = bikeBase.toLongOrNull() ?: config.bikeBaseFareNpr,
                            bikePerKmNpr = bikeKm.toLongOrNull() ?: config.bikePerKmNpr,
                            autoBaseFareNpr = autoBase.toLongOrNull() ?: config.autoBaseFareNpr,
                            autoPerKmNpr = autoKm.toLongOrNull() ?: config.autoPerKmNpr,
                            companyCommissionPercent = commission.toLongOrNull() ?: config.companyCommissionPercent,
                            bikeServiceEnabled = bikeEnabled,
                            autoServiceEnabled = autoEnabled,
                            serviceAreaName = areaName,
                            emergencyPhone = emergency,
                            supportPhone = support
                        )
                    )
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_admin_config_button")
            ) {
                Text("Save Company Settings")
            }
        }
    }
}

@Composable
private fun AdminStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
