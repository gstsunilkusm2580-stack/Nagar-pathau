package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.geo.BarbardiyaGeo
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Complaint
import com.example.data.model.ComplaintCategory
import com.example.data.model.ComplaintStatus
import com.example.data.model.DriverApprovalStatus
import com.example.data.model.DriverPayout
import com.example.data.model.DriverPrivateData
import com.example.data.model.DriverProfile
import com.example.data.model.PaymentMethod
import com.example.data.model.RideBooking
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.example.data.repository.NagarPathauRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class NagarPathauViewModel(
    private val repository: NagarPathauRepository,
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val currentUserName: String,
    initialPortalRole: UserRole,
    initialPreferredVehicle: VehicleType
) : ViewModel() {

    private companion object {
        const val TAG = "NagarPathauVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Stream error [$tag]", root)
                emit(UiState.Error(root.message ?: "Unable to sync $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<List<T>>.toSafeListFlow(tag: String): StateFlow<List<T>> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "List stream error [$tag]", fsError ?: error)
            emit(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val _activePortal = MutableStateFlow(initialPortalRole)
    val activePortal: StateFlow<UserRole> = _activePortal.asStateFlow()

    private val _selectedVehicle = MutableStateFlow(initialPreferredVehicle)
    val selectedVehicle: StateFlow<VehicleType> = _selectedVehicle.asStateFlow()

    private val _isAdmin = MutableStateFlow(repository.isCurrentUserBootstrappedAdmin())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("profile")

    val driverProfileState: StateFlow<UiState<DriverProfile?>> =
        repository.observeDriverProfile(currentUserId).toUiStateFlow("driver")

    val driverPrivateState: StateFlow<UiState<DriverPrivateData?>> =
        repository.observeDriverPrivate(currentUserId).toUiStateFlow("driver_private")

    val onlineDrivers: StateFlow<List<DriverProfile>> =
        repository.observeOnlineBarbardiyaDrivers(currentUserId).toSafeListFlow("online_drivers")

    val customerRides: StateFlow<List<RideBooking>> =
        repository.observeCustomerRides(currentUserId).toSafeListFlow("customer_rides")

    val driverRides: StateFlow<List<RideBooking>> =
        repository.observeDriverRides(currentUserId).toSafeListFlow("driver_rides")

    val openRideRequests: StateFlow<List<RideBooking>> =
        repository.observeOpenBarbardiyaRideRequests(currentUserId).toSafeListFlow("open_rides")

    val userComplaints: StateFlow<List<Complaint>> =
        repository.observeUserComplaints(currentUserId).toSafeListFlow("user_complaints")

    val userNotifications: StateFlow<List<AppNotification>> =
        repository.observeUserNotifications(currentUserId).toSafeListFlow("notifications")

    val driverPayouts: StateFlow<List<DriverPayout>> =
        repository.observeDriverPayouts(currentUserId).toSafeListFlow("driver_payouts")

    val appConfig: StateFlow<AppConfig> =
        repository.observeAppConfig(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(AppConfig())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = AppConfig()
            )

    // Admin streams gated behind verified isAdmin flag
    val adminUsers: StateFlow<List<UserProfile>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllUsers(currentUserId) else flowOf(emptyList()) }
        .toSafeListFlow("admin_users")

    val adminDrivers: StateFlow<List<DriverProfile>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllDrivers(currentUserId) else flowOf(emptyList()) }
        .toSafeListFlow("admin_drivers")

    val adminDriverPrivateDocs: StateFlow<List<DriverPrivateData>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllDriverPrivateDocs(currentUserId) else flowOf(emptyList()) }
        .toSafeListFlow("admin_driver_docs")

    val adminRides: StateFlow<List<RideBooking>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllRides(currentUserId) else flowOf(emptyList()) }
        .toSafeListFlow("admin_rides")

    val adminComplaints: StateFlow<List<Complaint>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllComplaints(currentUserId) else flowOf(emptyList()) }
        .toSafeListFlow("admin_complaints")

    val adminPayouts: StateFlow<List<DriverPayout>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllPayouts(currentUserId) else flowOf(emptyList()) }
        .toSafeListFlow("admin_payouts")

    init {
        viewModelScope.launch {
            val adminVerified = repository.checkIsAdmin(currentUserId)
            _isAdmin.value = adminVerified
            repository.ensureUserProfile(
                fullName = currentUserName,
                email = currentUserEmail,
                role = if (initialPortalRole == UserRole.ADMIN && adminVerified) UserRole.ADMIN else initialPortalRole,
                preferredVehicle = initialPreferredVehicle
            )
        }
    }

    fun switchPortal(role: UserRole) {
        _activePortal.value = role
    }

    fun selectVehicle(vehicleType: VehicleType) {
        _selectedVehicle.value = vehicleType
        viewModelScope.launch {
            repository.updatePreferredVehicle(vehicleType)
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
        _errorBanner.value = null
    }

    private fun runMutation(successText: String? = null, block: suspend () -> Result<Any>) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorBanner.value = null
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                if (successText != null) _feedbackMessage.value = successText
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Operation failed"
            }
        }
    }

    fun verifyPhoneAndSaveProfile(
        fullName: String,
        phone: String,
        emergencyName: String?,
        emergencyPhone: String?,
        photoUri: String?
    ) = runMutation("Mobile verified & profile saved") {
        repository.verifyPhoneAndSaveProfile(fullName, phone, emergencyName, emergencyPhone, photoUri)
    }

    fun registerOrUpdateDriver(
        fullName: String,
        phone: String,
        vehicleType: VehicleType,
        vehicleModel: String,
        vehicleNumber: String,
        licenseNumber: String,
        citizenshipNumber: String,
        licensePhotoUri: String?,
        citizenshipPhotoUri: String?,
        vehiclePhotoUri: String?,
        lat: Double,
        lng: Double
    ) = runMutation("Driver documents submitted for Admin verification") {
        repository.registerOrUpdateDriver(
            fullName = fullName,
            phone = phone,
            vehicleType = vehicleType,
            vehicleModel = vehicleModel,
            vehicleNumber = vehicleNumber,
            licenseNumber = licenseNumber,
            citizenshipNumber = citizenshipNumber,
            licensePhotoUri = licensePhotoUri,
            citizenshipPhotoUri = citizenshipPhotoUri,
            vehiclePhotoUri = vehiclePhotoUri,
            currentLat = lat,
            currentLng = lng
        )
    }

    fun toggleDriverOnline(goOnline: Boolean, lat: Double, lng: Double) {
        if (goOnline && !BarbardiyaGeo.isInsideBarbardiya(lat, lng)) {
            _errorBanner.value = "Blocked: You are outside Barbardiya Municipality boundaries."
            return
        }
        runMutation(if (goOnline) "You are now Online inside Barbardiya" else "You are now Offline") {
            repository.setDriverOnlineStatus(goOnline, lat, lng)
        }
    }

    fun requestRide(
        customerName: String,
        customerPhone: String,
        vehicleType: VehicleType,
        pickupLabel: String,
        dropoffLabel: String,
        pickupLat: Double,
        pickupLng: Double,
        dropoffLat: Double,
        dropoffLng: Double,
        offeredFareNpr: Long,
        paymentMethod: PaymentMethod
    ) = runMutation("Ride request broadcast to Barbardiya drivers!") {
        repository.createRideRequest(
            customerName = customerName,
            customerPhone = customerPhone,
            vehicleType = vehicleType,
            pickupLabel = pickupLabel,
            dropoffLabel = dropoffLabel,
            pickupLat = pickupLat,
            pickupLng = pickupLng,
            dropoffLat = dropoffLat,
            dropoffLng = dropoffLng,
            offeredFareNpr = offeredFareNpr,
            paymentMethod = paymentMethod,
            config = appConfig.value
        )
    }

    fun driverAcceptRide(ride: RideBooking, driver: DriverProfile, driverPhone: String) =
        runMutation("Ride accepted! Head to pickup.") {
            repository.driverAcceptRide(ride, driver, driverPhone)
        }

    fun driverProposeCounterFare(
        ride: RideBooking,
        driver: DriverProfile,
        driverPhone: String,
        counterFareNpr: Long
    ) = runMutation("Counter fare NPR $counterFareNpr sent to customer") {
        repository.driverProposeCounterFare(ride, driver, driverPhone, counterFareNpr)
    }

    fun customerAcceptCounterOffer(ride: RideBooking) =
        runMutation("Fare confirmed! Driver is on the way.") {
            repository.customerAcceptCounterOffer(ride)
        }

    fun customerReopenWithNewOffer(ride: RideBooking, newOfferedFareNpr: Long) =
        runMutation("Updated offer NPR $newOfferedFareNpr sent") {
            repository.customerReopenWithNewOffer(ride, newOfferedFareNpr)
        }

    fun driverStartRide(ride: RideBooking) =
        runMutation("Ride started!") {
            repository.driverStartRide(ride)
        }

    fun driverCompleteRide(ride: RideBooking) =
        runMutation("Ride completed! Cash collected & earnings updated.") {
            repository.driverCompleteRide(ride)
        }

    fun cancelRide(ride: RideBooking, cancelledBy: String, reason: String) =
        runMutation("Ride cancelled") {
            repository.cancelRide(ride, cancelledBy, reason)
        }

    fun rateCompletedRide(ride: RideBooking, rating: Int, review: String) =
        runMutation("Thank you for rating your driver!") {
            repository.rateCompletedRide(ride, rating, review)
        }

    fun submitComplaint(
        reporterName: String,
        reporterRole: UserRole,
        category: ComplaintCategory,
        subject: String,
        description: String,
        rideId: String? = null
    ) = runMutation("Support ticket submitted to Nagar Pathau") {
        repository.submitComplaint(reporterName, reporterRole, category, subject, description, rideId)
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    // --- ADMIN ACTIONS ---

    fun adminApproveOrRejectDriver(driverId: String, status: DriverApprovalStatus, reason: String? = null) =
        runMutation("Driver status updated to ${status.name}") {
            repository.adminApproveOrRejectDriver(driverId, status, reason)
        }

    fun adminToggleUserStatus(userId: String, suspend: Boolean) =
        runMutation(if (suspend) "Account suspended" else "Account activated") {
            repository.adminToggleUserAccountStatus(userId, suspend)
        }

    fun adminSaveConfig(config: AppConfig) =
        runMutation("Company settings & fares saved") {
            repository.adminUpdateAppConfig(config)
        }

    fun adminResolveComplaint(complaintId: String, status: ComplaintStatus, notes: String) =
        runMutation("Complaint marked ${status.name}") {
            repository.adminResolveComplaint(complaintId, status, notes)
        }

    fun adminRecordDriverPayout(
        driverId: String,
        driverName: String,
        amountNpr: Long,
        commissionNpr: Long,
        method: PaymentMethod,
        note: String
    ) = runMutation("Payout & commission settlement recorded") {
        repository.adminRecordDriverPayout(driverId, driverName, amountNpr, commissionNpr, method, note)
    }

    fun adminBroadcastNotification(title: String, message: String) =
        runMutation("Notification broadcast to all Barbardiya users") {
            repository.adminSendBroadcastNotification(title, message)
        }
}
