package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.geo.BarbardiyaGeo
import com.example.data.geo.DeviceLocationHelper
import com.example.data.geo.GeoPoint
import com.example.data.model.AppConfig
import com.example.data.model.PaymentMethod
import com.example.data.model.RideBooking
import com.example.data.model.RideStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.example.ui.components.BarbardiyaMapCanvas
import com.example.ui.viewmodel.NagarPathauViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPortalScreen(
    viewModel: NagarPathauViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val userProfile = (profileState as? UiState.Success)?.data
    val selectedVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val onlineDrivers by viewModel.onlineDrivers.collectAsStateWithLifecycle()
    val customerRides by viewModel.customerRides.collectAsStateWithLifecycle()
    val complaints by viewModel.userComplaints.collectAsStateWithLifecycle()
    val notifications by viewModel.userNotifications.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var showNotifications by remember { mutableStateOf(false) }
    var showPolicy by remember { mutableStateOf(false) }
    var boundaryWarning by remember { mutableStateOf<String?>(null) }

    // Map & Booking State (defaults inside Barbardiya Municipality)
    var pickupPoint by remember { mutableStateOf(GeoPoint(28.3667, 81.4333)) }
    var pickupLabel by remember { mutableStateOf("Barbardiya Municipality Office (Jayanagar, Ward 6)") }
    var dropoffPoint by remember { mutableStateOf(GeoPoint(28.3520, 81.4180)) }
    var dropoffLabel by remember { mutableStateOf("Magaragadi Bazaar (Ward 3)") }
    var selectingPickupOnMap by remember { mutableStateOf(true) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }

    val distanceKm = remember(pickupPoint, dropoffPoint) {
        BarbardiyaGeo.haversineDistanceKm(
            pickupPoint.lat, pickupPoint.lng, dropoffPoint.lat, dropoffPoint.lng
        )
    }
    val estimatedMinutes = remember(distanceKm, selectedVehicle) {
        BarbardiyaGeo.estimateMinutes(distanceKm, selectedVehicle == VehicleType.BIKE)
    }
    val suggestedFare = remember(distanceKm, selectedVehicle, appConfig) {
        val base = if (selectedVehicle == VehicleType.BIKE) appConfig.bikeBaseFareNpr else appConfig.autoBaseFareNpr
        val perKm = if (selectedVehicle == VehicleType.BIKE) appConfig.bikePerKmNpr else appConfig.autoPerKmNpr
        (base + (distanceKm * perKm)).roundToLong().coerceAtLeast(30L)
    }
    var offeredFare by remember(suggestedFare) { mutableStateOf(suggestedFare) }

    val locationHelper = remember(context) { DeviceLocationHelper(context) }
    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                locationHelper.fetchCurrentGps().onSuccess { reading ->
                    if (reading.insideBarbardiya) {
                        pickupPoint = GeoPoint(reading.lat, reading.lng)
                        pickupLabel = reading.nearestLabel
                        boundaryWarning = null
                    } else {
                        boundaryWarning = "GPS detected outside Barbardiya Municipality (${reading.nearestLabel}). Rides can only start inside Barbardiya."
                    }
                }.onFailure { err ->
                    boundaryWarning = err.localizedMessage
                }
            }
        } else {
            boundaryWarning = "Location permission denied. Tap any Barbardiya landmark or tap inside the green map boundary."
        }
    }

    LaunchedEffect(feedback, errorBanner) {
        val msg = errorBanner ?: feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val activeRide = customerRides.firstOrNull {
        it.status in listOf(
            RideStatus.REQUESTED.name,
            RideStatus.COUNTER_OFFERED.name,
            RideStatus.ACCEPTED.name,
            RideStatus.IN_PROGRESS.name
        )
    }
    val unratedCompletedRide = customerRides.firstOrNull {
        it.status == RideStatus.COMPLETED.name && it.customerRating == null
    }

    val unreadCount = notifications.count { !it.read }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "NAGAR PATHAU",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Barbardiya • Customer",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showNotifications = true }) {
                        BadgedBox(badge = { if (unreadCount > 0) Badge { Text("$unreadCount") } }) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                        }
                    }
                    IconButton(onClick = { viewModel.switchPortal(UserRole.DRIVER) }) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch to Driver portal")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("Book") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Filled.History, contentDescription = null) },
                    label = { Text("History") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Filled.SupportAgent, contentDescription = null) },
                    label = { Text("Support") }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    label = { Text("Profile") }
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
                        if (userProfile?.accountStatus == "SUSPENDED") {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Your account is currently suspended by Company Admin. Contact Nagar Pathau support.",
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    if (activeRide != null) {
                        item {
                            ActiveCustomerRideCard(
                                ride = activeRide,
                                onlineDrivers = onlineDrivers,
                                isBusy = isBusy,
                                onAcceptCounter = { viewModel.customerAcceptCounterOffer(activeRide) },
                                onReopenOffer = { newFare -> viewModel.customerReopenWithNewOffer(activeRide, newFare) },
                                onCancel = { viewModel.cancelRide(activeRide, "CUSTOMER", "Cancelled by customer") },
                                onCallDriver = { dialPhoneNumber(context, activeRide.driverPhone) }
                            )
                        }
                    }

                    if (unratedCompletedRide != null) {
                        item {
                            RateRideCard(
                                ride = unratedCompletedRide,
                                isBusy = isBusy,
                                onSubmitRating = { stars, review ->
                                    viewModel.rateCompletedRide(unratedCompletedRide, stars, review)
                                }
                            )
                        }
                    }

                    item {
                        BarbardiyaMapCanvas(
                            pickup = pickupPoint,
                            dropoff = dropoffPoint,
                            onlineDrivers = onlineDrivers.filter { it.vehicleType == selectedVehicle.name },
                            activeDriverLoc = if (activeRide != null && activeRide.driverId.isNotBlank()) {
                                GeoPoint(activeRide.driverLat, activeRide.driverLng)
                            } else null,
                            activeDriverVehicle = activeRide?.let { VehicleType.fromString(it.vehicleType) } ?: selectedVehicle,
                            selectingPickup = selectingPickupOnMap,
                            onMapTap = { tapped ->
                                if (!BarbardiyaGeo.isInsideBarbardiya(tapped.lat, tapped.lng)) {
                                    boundaryWarning = "Outside Barbardiya Municipality! Pickup and drop-off must remain inside Barbardiya boundaries."
                                } else {
                                    boundaryWarning = null
                                    val label = BarbardiyaGeo.nearestLandmarkLabel(tapped.lat, tapped.lng)
                                    if (selectingPickupOnMap) {
                                        pickupPoint = tapped
                                        pickupLabel = label
                                    } else {
                                        dropoffPoint = tapped
                                        dropoffLabel = label
                                    }
                                }
                            },
                            onDetectGpsClick = {
                                locationPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        )
                    }

                    if (boundaryWarning != null) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = boundaryWarning ?: "",
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    // Pickup / Dropoff Toggle + Quick Barbardiya Landmark Chips
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = selectingPickupOnMap,
                                        onClick = { selectingPickupOnMap = true },
                                        leadingIcon = { Icon(Icons.Filled.LocationOn, null, Modifier.size(16.dp)) },
                                        label = { Text("Set Pickup") }
                                    )
                                    FilterChip(
                                        selected = !selectingPickupOnMap,
                                        onClick = { selectingPickupOnMap = false },
                                        leadingIcon = { Icon(Icons.Filled.LocationOn, null, Modifier.size(16.dp)) },
                                        label = { Text("Set Drop-off") }
                                    )
                                }
                                Text(
                                    text = "Pickup: $pickupLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Drop-off: $dropoffLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = "Barbardiya Wards & Landmarks:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    BarbardiyaGeo.LANDMARKS.forEach { lm ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            onClick = {
                                                boundaryWarning = null
                                                val pt = GeoPoint(lm.lat, lm.lng)
                                                val lbl = "${lm.name} (Ward ${lm.ward})"
                                                if (selectingPickupOnMap) {
                                                    pickupPoint = pt
                                                    pickupLabel = lbl
                                                } else {
                                                    dropoffPoint = pt
                                                    dropoffLabel = lbl
                                                }
                                            }
                                        ) {
                                            Text(
                                                text = "${lm.name.substringBefore(" (")} • W${lm.ward}",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Vehicle Selector & Fare Negotiation
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VehicleBookingChip(
                                        title = "Bike Ride",
                                        enabled = appConfig.bikeServiceEnabled,
                                        selected = selectedVehicle == VehicleType.BIKE,
                                        imageRes = R.drawable.img_bike_ride,
                                        onClick = { viewModel.selectVehicle(VehicleType.BIKE) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    VehicleBookingChip(
                                        title = "Auto Ride",
                                        enabled = appConfig.autoServiceEnabled,
                                        selected = selectedVehicle == VehicleType.AUTO,
                                        imageRes = R.drawable.img_auto_ride,
                                        onClick = { viewModel.selectVehicle(VehicleType.AUTO) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MetricPill("Distance", "$distanceKm km")
                                    MetricPill("Est. Time", "$estimatedMinutes mins")
                                    MetricPill("Suggested", "NPR $suggestedFare")
                                    MetricPill(
                                        "Drivers",
                                        "${onlineDrivers.count { it.vehicleType == selectedVehicle.name }} online"
                                    )
                                }

                                // Fare Negotiation Controls
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = "Your Offered Fare (Negotiable)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "NPR $offeredFare",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { offeredFare = (offeredFare - 10L).coerceAtLeast(30L) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "Decrease fare", Modifier.size(18.dp))
                                        }
                                        OutlinedButton(
                                            onClick = { offeredFare = (offeredFare + 10L).coerceAtMost(10000L) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "Increase fare", Modifier.size(18.dp))
                                        }
                                    }
                                }

                                // Payment selector
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = paymentMethod == PaymentMethod.CASH,
                                        onClick = { paymentMethod = PaymentMethod.CASH },
                                        label = { Text("Cash Payment") }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            boundaryWarning = "eSewa & Khalti digital wallets are coming soon! Cash payment is active now."
                                        },
                                        label = { Text("eSewa / Khalti (Soon)") }
                                    )
                                }

                                Button(
                                    onClick = {
                                        viewModel.requestRide(
                                            customerName = userProfile?.fullName ?: "Customer",
                                            customerPhone = userProfile?.phone ?: "",
                                            vehicleType = selectedVehicle,
                                            pickupLabel = pickupLabel,
                                            dropoffLabel = dropoffLabel,
                                            pickupLat = pickupPoint.lat,
                                            pickupLng = pickupPoint.lng,
                                            dropoffLat = dropoffPoint.lat,
                                            dropoffLng = dropoffPoint.lng,
                                            offeredFareNpr = offeredFare,
                                            paymentMethod = paymentMethod
                                        )
                                    },
                                    enabled = !isBusy && activeRide == null && userProfile?.accountStatus != "SUSPENDED",
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("book_ride_button")
                                ) {
                                    Text(
                                        text = if (activeRide != null) "Ride Currently Active" else "Book ${selectedVehicle.displayName} • NPR $offeredFare",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Nearby Online Barbardiya Drivers List
                    item {
                        Text(
                            text = "Verified Drivers Online in Barbardiya (${onlineDrivers.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (onlineDrivers.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No approved drivers are online inside Barbardiya right now. You can still submit your ride request for drivers coming online.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(onlineDrivers, key = { it.driverId }) { drv ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (drv.vehicleType == VehicleType.BIKE.name) Icons.Filled.DirectionsBike else Icons.Filled.ElectricRickshaw,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(drv.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${drv.vehicleModel} • ${drv.vehicleNumber}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Star, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                        Text("${drv.ratingAvg}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Text(
                            text = "Ride & Cash Payment History (${customerRides.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (customerRides.isEmpty()) {
                        item {
                            Text(
                                text = "No rides booked yet. Your Barbardiya ride and payment receipts will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(customerRides, key = { it.id }) { ride ->
                            RideHistoryRowCard(ride = ride)
                        }
                    }
                }

                2 -> {
                    item {
                        SupportAndEmergencyCard(
                            userProfile = userProfile,
                            appConfig = appConfig,
                            userComplaints = complaints,
                            role = UserRole.CUSTOMER,
                            onSubmitComplaint = { cat, sub, desc ->
                                viewModel.submitComplaint(
                                    reporterName = userProfile?.fullName ?: "Customer",
                                    reporterRole = UserRole.CUSTOMER,
                                    category = cat,
                                    subject = sub,
                                    description = desc,
                                    rideId = activeRide?.id
                                )
                            }
                        )
                    }
                }

                3 -> {
                    item {
                        CustomerProfileAndOtpCard(
                            userProfile = userProfile,
                            isBusy = isBusy,
                            onSaveVerifiedProfile = { name, phone, eName, ePhone, photo ->
                                viewModel.verifyPhoneAndSaveProfile(name, phone, eName, ePhone, photo)
                            }
                        )
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.switchPortal(UserRole.DRIVER) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Switch to Driver Partner Portal")
                                }
                                if (isAdmin) {
                                    OutlinedButton(
                                        onClick = { viewModel.switchPortal(UserRole.ADMIN) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Open Company Admin Dashboard")
                                    }
                                }
                                TextButton(onClick = { showPolicy = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Privacy Policy & Terms of Service")
                                }
                                Button(
                                    onClick = onSignOut,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sign Out")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsDialog(
            notifications = notifications,
            onMarkRead = { viewModel.markNotificationRead(it) },
            onDismiss = { showNotifications = false }
        )
    }
    if (showPolicy) {
        PrivacyPolicyDialog(onDismiss = { showPolicy = false })
    }
}

@Composable
private fun ActiveCustomerRideCard(
    ride: RideBooking,
    onlineDrivers: List<com.example.data.model.DriverProfile>,
    isBusy: Boolean,
    onAcceptCounter: () -> Unit,
    onReopenOffer: (Long) -> Unit,
    onCancel: () -> Unit,
    onCallDriver: () -> Unit
) {
    var counterInput by remember(ride.offeredFareNpr) { mutableStateOf((ride.offeredFareNpr + 20L).toString()) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Active Ride • ${RideStatus.fromString(ride.status).label}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${ride.distanceKm} km • ${ride.estimatedMinutes}m",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text("${ride.pickupLabel} → ${ride.dropoffLabel}", style = MaterialTheme.typography.bodyMedium)

            if (ride.driverId.isNotBlank()) {
                val drv = onlineDrivers.firstOrNull { it.driverId == ride.driverId }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ride.driverName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Plate: ${ride.driverVehicleNumber}${drv?.let { " • ★ ${it.ratingAvg}" } ?: ""}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (ride.driverPhone.isNotBlank()) {
                            Button(onClick = onCallDriver, shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Filled.Call, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call")
                            }
                        }
                    }
                }
            }

            if (ride.status == RideStatus.COUNTER_OFFERED.name) {
                Text(
                    text = "Driver proposed NPR ${ride.driverCounterFareNpr} (Your offer was NPR ${ride.offeredFareNpr})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAcceptCounter,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Accept NPR ${ride.driverCounterFareNpr}")
                    }
                    OutlinedButton(
                        onClick = {
                            val newFare = counterInput.toLongOrNull() ?: (ride.offeredFareNpr + 15L)
                            onReopenOffer(newFare)
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Re-offer")
                    }
                }
            } else {
                val displayFare = ride.agreedFareNpr.takeIf { it > 0L } ?: ride.offeredFareNpr
                Text(
                    text = "Fare: NPR $displayFare (${ride.paymentMethod})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (ride.status in listOf(RideStatus.REQUESTED.name, RideStatus.COUNTER_OFFERED.name, RideStatus.ACCEPTED.name)) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Cancel, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cancel Ride")
                }
            }
        }
    }
}

@Composable
private fun RateRideCard(
    ride: RideBooking,
    isBusy: Boolean,
    onSubmitRating: (Int, String) -> Unit
) {
    var stars by remember { mutableIntStateOf(5) }
    var review by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Rate Your Ride with ${ride.driverName.ifBlank { "Driver" }}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { s ->
                    IconButton(onClick = { stars = s }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "$s stars",
                            tint = if (s <= stars) MaterialTheme.colorScheme.secondary else Color.Gray
                        )
                    }
                }
            }
            OutlinedTextField(
                value = review,
                onValueChange = { review = it },
                label = { Text("Optional review") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSubmitRating(stars, review) },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Submit $stars-Star Rating")
            }
        }
    }
}

@Composable
private fun VehicleBookingChip(
    title: String,
    enabled: Boolean,
    selected: Boolean,
    imageRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    if (enabled) "Available" else "Paused",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun RideHistoryRowCard(ride: RideBooking) {
    val fare = ride.agreedFareNpr.takeIf { it > 0L } ?: ride.offeredFareNpr
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${ride.vehicleType} • ${RideStatus.fromString(ride.status).label}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "NPR $fare (${ride.paymentStatus})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text("${ride.pickupLabel} → ${ride.dropoffLabel}", style = MaterialTheme.typography.bodyMedium)
            if (ride.driverName.isNotBlank()) {
                Text(
                    "Driver: ${ride.driverName} (${ride.driverVehicleNumber})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (ride.customerRating != null) {
                Text(
                    "Rated ★ ${ride.customerRating}/5 ${ride.customerReview ?: ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
