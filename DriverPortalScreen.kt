package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.data.geo.BarbardiyaGeo
import com.example.data.geo.DeviceLocationHelper
import com.example.data.geo.GeoPoint
import com.example.data.model.DriverApprovalStatus
import com.example.data.model.DriverPrivateData
import com.example.data.model.DriverProfile
import com.example.data.model.RideBooking
import com.example.data.model.RideStatus
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.example.ui.components.BarbardiyaMapCanvas
import com.example.ui.viewmodel.NagarPathauViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverPortalScreen(
    viewModel: NagarPathauViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val userState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val userProfile = (userState as? UiState.Success)?.data
    val driverState by viewModel.driverProfileState.collectAsStateWithLifecycle()
    val driverProfile = (driverState as? UiState.Success)?.data
    val privateState by viewModel.driverPrivateState.collectAsStateWithLifecycle()
    val driverPrivate = (privateState as? UiState.Success)?.data

    val openRequests by viewModel.openRideRequests.collectAsStateWithLifecycle()
    val driverRides by viewModel.driverRides.collectAsStateWithLifecycle()
    val payouts by viewModel.driverPayouts.collectAsStateWithLifecycle()
    val complaints by viewModel.userComplaints.collectAsStateWithLifecycle()
    val notifications by viewModel.userNotifications.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var showNotifications by remember { mutableStateOf(false) }
    var counterTargetRide by remember { mutableStateOf<RideBooking?>(null) }
    var counterAmountText by remember { mutableStateOf("") }

    var driverLoc by remember(driverProfile?.currentLat, driverProfile?.currentLng) {
        mutableStateOf(
            GeoPoint(
                driverProfile?.currentLat ?: BarbardiyaGeo.MUNICIPALITY_CENTER.lat,
                driverProfile?.currentLng ?: BarbardiyaGeo.MUNICIPALITY_CENTER.lng
            )
        )
    }

    val locationHelper = remember(context) { DeviceLocationHelper(context) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            scope.launch {
                locationHelper.fetchCurrentGps().onSuccess { reading ->
                    driverLoc = GeoPoint(reading.lat, reading.lng)
                    if (!reading.insideBarbardiya && driverProfile?.online == true) {
                        viewModel.toggleDriverOnline(false, reading.lat, reading.lng)
                    }
                }
            }
        }
    }

    LaunchedEffect(feedback, errorBanner) {
        val msg = errorBanner ?: feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val activeRide = driverRides.firstOrNull {
        it.status in listOf(RideStatus.COUNTER_OFFERED.name, RideStatus.ACCEPTED.name, RideStatus.IN_PROGRESS.name)
    }
    val unreadCount = notifications.count { !it.read }
    val isApproved = driverProfile?.approvalStatus == DriverApprovalStatus.APPROVED.name
    val insideBarbardiya = BarbardiyaGeo.isInsideBarbardiya(driverLoc.lat, driverLoc.lng)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "NAGAR PATHAU PARTNER",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Barbardiya • ${driverProfile?.vehicleType ?: "Register"} Driver",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showNotifications = true }) {
                        BadgedBox(badge = { if (unreadCount > 0) Badge { Text("$unreadCount") } }) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                        }
                    }
                    IconButton(onClick = { viewModel.switchPortal(UserRole.CUSTOMER) }) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch to Customer portal")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Filled.LocalTaxi, null) },
                    label = { Text("Dispatch") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Filled.AccountBalanceWallet, null) },
                    label = { Text("Earnings") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Filled.Badge, null) },
                    label = { Text("KYC") }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Filled.SupportAgent, null) },
                    label = { Text("Support") }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            when (currentTab) {
                0 -> {
                    item {
                        if (driverProfile == null) {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "Complete Driver Registration & KYC",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Submit your Bike or Auto number plate, driving license, and citizenship details for Admin approval before accepting rides.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Button(onClick = { currentTab = 2 }) {
                                        Text("Open KYC Registration")
                                    }
                                }
                            }
                        } else {
                            // Online/Offline + Approval + Barbardiya Status Card
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = if (driverProfile.online) "Status: ONLINE" else "Status: OFFLINE",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (driverProfile.online) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Approval: ${driverProfile.approvalStatus} • ${if (insideBarbardiya) "Inside Barbardiya" else "Outside Boundary"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isApproved && insideBarbardiya) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                        Switch(
                                            checked = driverProfile.online,
                                            enabled = isApproved && !isBusy,
                                            onCheckedChange = { wantOnline ->
                                                viewModel.toggleDriverOnline(wantOnline, driverLoc.lat, driverLoc.lng)
                                            },
                                            modifier = Modifier.testTag("driver_online_switch")
                                        )
                                    }
                                    if (!isApproved) {
                                        Text(
                                            text = driverProfile.rejectionReason ?: "Waiting for Company Admin document verification.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        BarbardiyaMapCanvas(
                            pickup = activeRide?.let { GeoPoint(it.pickupLat, it.pickupLng) },
                            dropoff = activeRide?.let { GeoPoint(it.dropoffLat, it.dropoffLng) },
                            onlineDrivers = emptyList(),
                            activeDriverLoc = driverLoc,
                            activeDriverVehicle = VehicleType.fromString(driverProfile?.vehicleType),
                            onMapTap = { tapped ->
                                driverLoc = tapped
                                if (driverProfile != null && driverProfile.online && !BarbardiyaGeo.isInsideBarbardiya(tapped.lat, tapped.lng)) {
                                    viewModel.toggleDriverOnline(false, tapped.lat, tapped.lng)
                                }
                            },
                            onDetectGpsClick = {
                                permLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        )
                    }

                    if (activeRide != null) {
                        item {
                            DriverActiveRideCard(
                                ride = activeRide,
                                isBusy = isBusy,
                                onStart = { viewModel.driverStartRide(activeRide) },
                                onComplete = { viewModel.driverCompleteRide(activeRide) },
                                onCancel = { viewModel.cancelRide(activeRide, "DRIVER", "Driver unable to complete") },
                                onCallCustomer = { dialPhoneNumber(context, activeRide.customerPhone) }
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Open Ride Requests in Barbardiya (${openRequests.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!isApproved || driverProfile?.online != true || !insideBarbardiya) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Go Online (requires Admin Approval and GPS inside Barbardiya Municipality) to accept incoming Bike/Auto ride requests.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else if (openRequests.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No open ride requests in Barbardiya right now. Stay online to receive new bookings automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        val matching = openRequests.filter { it.vehicleType == driverProfile.vehicleType }
                        val listToShow = if (matching.isNotEmpty()) matching else openRequests
                        items(listToShow, key = { it.id }) { req ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${req.vehicleType} • ${req.customerName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "NPR ${req.offeredFareNpr}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text("${req.pickupLabel} → ${req.dropoffLabel}", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${req.distanceKm} km • Est. ${req.estimatedMinutes} mins • ${req.paymentMethod}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                viewModel.driverAcceptRide(
                                                    req,
                                                    driverProfile,
                                                    driverPrivate?.phone ?: userProfile?.phone ?: ""
                                                )
                                            },
                                            enabled = !isBusy && activeRide == null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("driver_accept_ride_button")
                                        ) {
                                            Text("Accept NPR ${req.offeredFareNpr}")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                counterTargetRide = req
                                                counterAmountText = (req.offeredFareNpr + 20L).toString()
                                            },
                                            enabled = !isBusy && activeRide == null,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Propose Fare")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Driver Earnings & Commission", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    EarningsStat("Today", "NPR ${driverPrivate?.todayEarningsNpr ?: 0}")
                                    EarningsStat("Monthly", "NPR ${driverPrivate?.monthlyEarningsNpr ?: 0}")
                                    EarningsStat("Total Net", "NPR ${driverPrivate?.totalEarningsNpr ?: 0}")
                                }
                                Text(
                                    "Total Commission Recorded: NPR ${driverPrivate?.totalCommissionNpr ?: 0} • Settled/Paid Out: NPR ${driverPrivate?.paidOutNpr ?: 0}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item {
                        Text("Driver Ride History (${driverRides.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(driverRides, key = { it.id }) { ride ->
                        RideHistoryRowCard(ride)
                    }
                    if (payouts.isNotEmpty()) {
                        item {
                            Text("Commission Settlements (${payouts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                                        Text("${p.payoutType} (${p.method})", fontWeight = FontWeight.Bold)
                                        Text(p.referenceNote, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Text("NPR ${p.amountNpr}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        DriverKycRegistrationForm(
                            userName = userProfile?.fullName ?: "",
                            userPhone = userProfile?.phone ?: "",
                            driverProfile = driverProfile,
                            driverPrivate = driverPrivate,
                            driverLoc = driverLoc,
                            isBusy = isBusy,
                            onSubmit = { name, phone, vType, vModel, vPlate, license, citizen, lUri, cUri, vUri ->
                                viewModel.registerOrUpdateDriver(
                                    fullName = name,
                                    phone = phone,
                                    vehicleType = vType,
                                    vehicleModel = vModel,
                                    vehicleNumber = vPlate,
                                    licenseNumber = license,
                                    citizenshipNumber = citizen,
                                    licensePhotoUri = lUri,
                                    citizenshipPhotoUri = cUri,
                                    vehiclePhotoUri = vUri,
                                    lat = driverLoc.lat,
                                    lng = driverLoc.lng
                                )
                            }
                        )
                    }
                }

                3 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Icon(Icons.Filled.Star, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "Driver Rating: ${driverProfile?.ratingAvg ?: 5.0} / 5.0",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "${driverProfile?.ratingCount ?: 0} customer reviews • ${driverProfile?.totalRides ?: 0} completed rides",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SupportAndEmergencyCard(
                            userProfile = userProfile,
                            appConfig = appConfig,
                            userComplaints = complaints,
                            role = UserRole.DRIVER,
                            onSubmitComplaint = { cat, sub, desc ->
                                viewModel.submitComplaint(
                                    reporterName = driverProfile?.fullName ?: userProfile?.fullName ?: "Driver",
                                    reporterRole = UserRole.DRIVER,
                                    category = cat,
                                    subject = sub,
                                    description = desc,
                                    rideId = activeRide?.id
                                )
                            }
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.switchPortal(UserRole.CUSTOMER) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Switch to Customer Portal") }
                            if (isAdmin) {
                                OutlinedButton(
                                    onClick = { viewModel.switchPortal(UserRole.ADMIN) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Open Company Admin Dashboard") }
                            }
                            Button(
                                onClick = onSignOut,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }
        }
    }

    if (counterTargetRide != null) {
        AlertDialog(
            onDismissRequest = { counterTargetRide = null },
            title = { Text("Propose Counter-Fare (NPR)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Customer offered NPR ${counterTargetRide?.offeredFareNpr} for ${counterTargetRide?.distanceKm} km.")
                    OutlinedTextField(
                        value = counterAmountText,
                        onValueChange = { counterAmountText = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("Your Fare Offer (NPR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val ride = counterTargetRide
                    val amount = counterAmountText.toLongOrNull() ?: 0L
                    if (ride != null && driverProfile != null && amount >= 20L) {
                        viewModel.driverProposeCounterFare(
                            ride,
                            driverProfile,
                            driverPrivate?.phone ?: userProfile?.phone ?: "",
                            amount
                        )
                    }
                    counterTargetRide = null
                }) { Text("Send Offer") }
            },
            dismissButton = {
                TextButton(onClick = { counterTargetRide = null }) { Text("Cancel") }
            }
        )
    }

    if (showNotifications) {
        NotificationsDialog(
            notifications = notifications,
            onMarkRead = { viewModel.markNotificationRead(it) },
            onDismiss = { showNotifications = false }
        )
    }
}

@Composable
private fun DriverActiveRideCard(
    ride: RideBooking,
    isBusy: Boolean,
    onStart: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    onCallCustomer: () -> Unit
) {
    val fare = ride.agreedFareNpr.takeIf { it > 0L } ?: ride.driverCounterFareNpr.takeIf { it > 0L } ?: ride.offeredFareNpr
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Current Ride • ${RideStatus.fromString(ride.status).label}", fontWeight = FontWeight.Bold)
                Text("NPR $fare (Cash)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Text("Customer: ${ride.customerName}", style = MaterialTheme.typography.titleSmall)
            Text("Pickup: ${ride.pickupLabel}", style = MaterialTheme.typography.bodyMedium)
            Text("Drop-off: ${ride.dropoffLabel}", style = MaterialTheme.typography.bodyMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ride.customerPhone.isNotBlank()) {
                    OutlinedButton(onClick = onCallCustomer, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Call, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Call Customer")
                    }
                }
                if (ride.status == RideStatus.ACCEPTED.name) {
                    Button(
                        onClick = onStart,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_ride_button")
                    ) { Text("Start Ride") }
                } else if (ride.status == RideStatus.IN_PROGRESS.name) {
                    Button(
                        onClick = onComplete,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("complete_ride_button")
                    ) { Text("Complete & Collect Cash") }
                }
            }
            if (ride.status == RideStatus.ACCEPTED.name || ride.status == RideStatus.COUNTER_OFFERED.name) {
                TextButton(onClick = onCancel, enabled = !isBusy) {
                    Text("Cancel Assigned Ride", color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
    }
}

@Composable
private fun DriverKycRegistrationForm(
    userName: String,
    userPhone: String,
    driverProfile: DriverProfile?,
    driverPrivate: DriverPrivateData?,
    driverLoc: GeoPoint,
    isBusy: Boolean,
    onSubmit: (
        name: String,
        phone: String,
        vType: VehicleType,
        vModel: String,
        vPlate: String,
        license: String,
        citizen: String,
        lUri: String?,
        cUri: String?,
        vUri: String?
    ) -> Unit
) {
    var fullName by remember(driverProfile?.fullName, userName) {
        mutableStateOf(driverProfile?.fullName ?: userName)
    }
    var phone by remember(driverPrivate?.phone, userPhone) {
        mutableStateOf(driverPrivate?.phone ?: userPhone.ifBlank { "98" })
    }
    var vehicleType by remember(driverProfile?.vehicleType) {
        mutableStateOf(VehicleType.fromString(driverProfile?.vehicleType))
    }
    var vehicleModel by remember(driverProfile?.vehicleModel) {
        mutableStateOf(driverProfile?.vehicleModel ?: "")
    }
    var vehiclePlate by remember(driverProfile?.vehicleNumber) {
        mutableStateOf(driverProfile?.vehicleNumber ?: "")
    }
    var licenseNumber by remember(driverPrivate?.licenseNumber) {
        mutableStateOf(driverPrivate?.licenseNumber ?: "")
    }
    var citizenshipNumber by remember(driverPrivate?.citizenshipNumber) {
        mutableStateOf(driverPrivate?.citizenshipNumber ?: "")
    }
    var licensePhoto by remember(driverPrivate?.licensePhotoUri) { mutableStateOf(driverPrivate?.licensePhotoUri) }
    var citizenPhoto by remember(driverPrivate?.citizenshipPhotoUri) { mutableStateOf(driverPrivate?.citizenshipPhotoUri) }
    var vehiclePhoto by remember(driverPrivate?.vehiclePhotoUri) { mutableStateOf(driverPrivate?.vehiclePhotoUri) }

    val licensePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) licensePhoto = uri.toString()
    }
    val citizenPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) citizenPhoto = uri.toString()
    }
    val vehiclePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vehiclePhoto = uri.toString()
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = if (!vehiclePhoto.isNullOrBlank()) {
                        rememberAsyncImagePainter(vehiclePhoto)
                    } else {
                        painterResource(id = R.drawable.img_driver_avatar)
                    },
                    contentDescription = "Driver Profile Photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Driver KYC & Vehicle Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Status: ${driverProfile?.approvalStatus ?: "NEW APPLICANT"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = vehicleType == VehicleType.BIKE,
                    onClick = { vehicleType = VehicleType.BIKE },
                    leadingIcon = { Icon(Icons.Filled.DirectionsBike, null, Modifier.size(16.dp)) },
                    label = { Text("Bike Partner") }
                )
                FilterChip(
                    selected = vehicleType == VehicleType.AUTO,
                    onClick = { vehicleType = VehicleType.AUTO },
                    leadingIcon = { Icon(Icons.Filled.LocalTaxi, null, Modifier.size(16.dp)) },
                    label = { Text("Auto Partner") }
                )
            }

            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Driver Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(14) },
                label = { Text("Verified Mobile Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(value = vehicleModel, onValueChange = { vehicleModel = it }, label = { Text("Vehicle Model (e.g. Bajaj Pulsar / RE Auto)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = vehiclePlate, onValueChange = { vehiclePlate = it }, label = { Text("Vehicle Number Plate (e.g. LU 1 HA 4421)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = licenseNumber, onValueChange = { licenseNumber = it }, label = { Text("Driving License Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = citizenshipNumber, onValueChange = { citizenshipNumber = it }, label = { Text("Citizenship / National ID Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { licensePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (licensePhoto != null) Icons.Filled.CheckCircle else Icons.Filled.PhotoCamera, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("License", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { citizenPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (citizenPhoto != null) Icons.Filled.CheckCircle else Icons.Filled.PhotoCamera, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ID Doc", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { vehiclePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (vehiclePhoto != null) Icons.Filled.CheckCircle else Icons.Filled.PhotoCamera, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Vehicle", style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "GPS: ${String.format("%.4f", driverLoc.lat)}, ${String.format("%.4f", driverLoc.lng)} (${if (BarbardiyaGeo.isInsideBarbardiya(driverLoc.lat, driverLoc.lng)) "Barbardiya Verified" else "Outside"})",
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Button(
                onClick = {
                    onSubmit(
                        fullName, phone, vehicleType, vehicleModel, vehiclePlate,
                        licenseNumber, citizenshipNumber, licensePhoto, citizenPhoto, vehiclePhoto
                    )
                },
                enabled = !isBusy && fullName.isNotBlank() && phone.length >= 10 && vehicleModel.isNotBlank() && vehiclePlate.isNotBlank() && licenseNumber.isNotBlank() && citizenshipNumber.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("submit_driver_kyc_button")
            ) {
                Text("Submit Documents for Admin Approval")
            }
        }
    }
}

@Composable
private fun EarningsStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
