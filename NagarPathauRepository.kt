package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.auth.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.firebase.OperationType
import com.example.data.firebase.awaitResult
import com.example.data.firebase.handleFirestoreError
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
import com.example.data.model.PaymentStatus
import com.example.data.model.RideBooking
import com.example.data.model.RideStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToLong

class NagarPathauRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun checkIsAdmin(uid: String): Boolean {
        if (isCurrentUserBootstrappedAdmin()) return true
        return try {
            val snap = db.collection("admins").document(uid).get().awaitResult()
            snap.exists()
        } catch (_: Exception) {
            false
        }
    }

    private fun <T> Flow<T>.handleStreamErrors(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- OBSERVERS ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(uid, OperationType.GET, "users/$uid")

    fun observeDriverProfile(uid: String): Flow<DriverProfile?> =
        db.collection("drivers").document(uid)
            .snapshots()
            .map { it.toObject(DriverProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(uid, OperationType.GET, "drivers/$uid")

    fun observeDriverPrivate(uid: String): Flow<DriverPrivateData?> =
        db.collection("driver_private").document(uid)
            .snapshots()
            .map { it.toObject(DriverPrivateData::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamErrors(uid, OperationType.GET, "driver_private/$uid")

    fun observeOnlineBarbardiyaDrivers(uid: String): Flow<List<DriverProfile>> =
        db.collection("drivers")
            .whereEqualTo("approvalStatus", DriverApprovalStatus.APPROVED.name)
            .whereEqualTo("online", true)
            .whereEqualTo("insideBarbardiya", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(DriverProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { BarbardiyaGeo.isInsideBarbardiya(it.currentLat, it.currentLng) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "drivers")

    fun observeCustomerRides(uid: String): Flow<List<RideBooking>> =
        db.collection("rides")
            .whereEqualTo("customerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(RideBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "rides?customerId=$uid")

    fun observeDriverRides(uid: String): Flow<List<RideBooking>> =
        db.collection("rides")
            .whereEqualTo("driverId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(RideBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "rides?driverId=$uid")

    fun observeOpenBarbardiyaRideRequests(uid: String): Flow<List<RideBooking>> =
        db.collection("rides")
            .whereEqualTo("openForDrivers", true)
            .whereEqualTo("pickupInsideBarbardiya", true)
            .whereEqualTo("dropoffInsideBarbardiya", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(RideBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter {
                        it.status == RideStatus.REQUESTED.name &&
                            BarbardiyaGeo.isInsideBarbardiya(it.pickupLat, it.pickupLng) &&
                            BarbardiyaGeo.isInsideBarbardiya(it.dropoffLat, it.dropoffLng)
                    }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "rides?openForDrivers=true")

    fun observeUserComplaints(uid: String): Flow<List<Complaint>> =
        db.collection("complaints")
            .whereEqualTo("reporterId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "complaints?reporterId=$uid")

    fun observeUserNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereIn("recipientId", listOf(uid, "ALL_USERS"))
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "notifications")

    fun observeDriverPayouts(uid: String): Flow<List<DriverPayout>> =
        db.collection("driver_payouts")
            .whereEqualTo("driverId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(DriverPayout::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "driver_payouts?driverId=$uid")

    fun observeAppConfig(uid: String): Flow<AppConfig> =
        db.collection("app_config").document("settings")
            .snapshots()
            .map { snap ->
                snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppConfig()
            }
            .handleStreamErrors(uid, OperationType.GET, "app_config/settings")

    // --- ADMIN OBSERVERS (Only collected when verified Admin) ---

    fun observeAllUsers(uid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "users")

    fun observeAllDrivers(uid: String): Flow<List<DriverProfile>> =
        db.collection("drivers")
            .snapshots()
            .map { snap ->
                snap.toObjects(DriverProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "drivers")

    fun observeAllDriverPrivateDocs(uid: String): Flow<List<DriverPrivateData>> =
        db.collection("driver_private")
            .snapshots()
            .map { snap ->
                snap.toObjects(DriverPrivateData::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleStreamErrors(uid, OperationType.LIST, "driver_private")

    fun observeAllRides(uid: String): Flow<List<RideBooking>> =
        db.collection("rides")
            .snapshots()
            .map { snap ->
                snap.toObjects(RideBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "rides")

    fun observeAllComplaints(uid: String): Flow<List<Complaint>> =
        db.collection("complaints")
            .snapshots()
            .map { snap ->
                snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "complaints")

    fun observeAllPayouts(uid: String): Flow<List<DriverPayout>> =
        db.collection("driver_payouts")
            .snapshots()
            .map { snap ->
                snap.toObjects(DriverPayout::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors(uid, OperationType.LIST, "driver_payouts")

    // --- USER PROFILE & OTP MUTATIONS ---

    suspend fun ensureUserProfile(
        fullName: String,
        email: String,
        role: UserRole,
        preferredVehicle: VehicleType
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unknown"}"
        return try {
            val currentUid = requireUserId()
            val docRef = db.collection("users").document(currentUid)
            val existing = docRef.get().awaitResult()
            if (!existing.exists()) {
                val safeRole = if (role == UserRole.ADMIN && !isCurrentUserBootstrappedAdmin()) {
                    UserRole.CUSTOMER
                } else {
                    role
                }
                val cleanName = fullName.trim().take(80).ifBlank { "Barbardiya User" }
                val payload = mapOf(
                    "userId" to currentUid,
                    "fullName" to cleanName,
                    "email" to email.trim().take(120),
                    "phone" to "",
                    "phoneVerified" to false,
                    "role" to safeRole.name,
                    "accountStatus" to "ACTIVE",
                    "preferredVehicle" to preferredVehicle.name,
                    "ratingAvg" to 5.0,
                    "totalRides" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).awaitResult()
            } else {
                docRef.update(
                    mapOf(
                        "preferredVehicle" to preferredVehicle.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitResult()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyPhoneAndSaveProfile(
        fullName: String,
        phone: String,
        emergencyName: String?,
        emergencyPhone: String?,
        photoUri: String?
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unknown"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(80)
            require(cleanName.isNotBlank()) { "Name is required" }
            val cleanPhone = phone.trim().take(20)
            require(cleanPhone.length >= 10) { "Enter a valid 10-digit Nepali mobile number" }

            val updates = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "phone" to cleanPhone,
                "phoneVerified" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!emergencyName.isNullOrBlank()) {
                updates["emergencyContactName"] = emergencyName.trim().take(80)
            }
            if (!emergencyPhone.isNullOrBlank()) {
                updates["emergencyContactPhone"] = emergencyPhone.trim().take(20)
            }
            if (!photoUri.isNullOrBlank()) {
                updates["photoUri"] = photoUri.trim().take(500)
            }
            db.collection("users").document(uid).update(updates).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredVehicle(vehicleType: VehicleType): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unknown"}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredVehicle" to vehicleType.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DRIVER REGISTRATION, KYC, ONLINE & LIVE GPS ---

    suspend fun registerOrUpdateDriver(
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
        currentLat: Double,
        currentLng: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "drivers/${uid ?: "unknown"}"
        return try {
            val driverUid = requireUserId()
            val cleanName = fullName.trim().take(80)
            val cleanPhone = phone.trim().take(20)
            val cleanModel = vehicleModel.trim().take(80)
            val cleanPlate = vehicleNumber.trim().uppercase().take(30)
            val cleanLicense = licenseNumber.trim().take(40)
            val cleanCitizenship = citizenshipNumber.trim().take(40)

            require(cleanName.isNotBlank()) { "Full name is required" }
            require(cleanPhone.length >= 10) { "Valid mobile number is required" }
            require(cleanModel.isNotBlank()) { "Vehicle model is required" }
            require(cleanPlate.isNotBlank()) { "Vehicle number plate is required" }
            require(cleanLicense.isNotBlank()) { "Driving license number is required" }
            require(cleanCitizenship.isNotBlank()) { "Citizenship/National ID number is required" }

            val inside = BarbardiyaGeo.isInsideBarbardiya(currentLat, currentLng)
            val driverDoc = db.collection("drivers").document(driverUid)
            val existingDriver = driverDoc.get().awaitResult()

            if (!existingDriver.exists()) {
                val driverPayload = mapOf(
                    "driverId" to driverUid,
                    "fullName" to cleanName,
                    "vehicleType" to vehicleType.name,
                    "vehicleModel" to cleanModel,
                    "vehicleNumber" to cleanPlate,
                    "approvalStatus" to DriverApprovalStatus.PENDING.name,
                    "online" to false,
                    "insideBarbardiya" to inside,
                    "currentLat" to currentLat,
                    "currentLng" to currentLng,
                    "ratingAvg" to 5.0,
                    "ratingCount" to 0L,
                    "totalRides" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                driverDoc.set(driverPayload).awaitResult()
            } else {
                driverDoc.update(
                    mapOf(
                        "fullName" to cleanName,
                        "vehicleType" to vehicleType.name,
                        "vehicleModel" to cleanModel,
                        "vehicleNumber" to cleanPlate,
                        "insideBarbardiya" to inside,
                        "currentLat" to currentLat,
                        "currentLng" to currentLng,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitResult()
            }

            val privateDoc = db.collection("driver_private").document(driverUid)
            val existingPrivate = privateDoc.get().awaitResult()
            if (!existingPrivate.exists()) {
                val privatePayload = mapOf(
                    "driverId" to driverUid,
                    "phone" to cleanPhone,
                    "licenseNumber" to cleanLicense,
                    "citizenshipNumber" to cleanCitizenship,
                    "licensePhotoUri" to licensePhotoUri?.take(500),
                    "citizenshipPhotoUri" to citizenshipPhotoUri?.take(500),
                    "vehiclePhotoUri" to vehiclePhotoUri?.take(500),
                    "todayEarningsNpr" to 0L,
                    "monthlyEarningsNpr" to 0L,
                    "totalEarningsNpr" to 0L,
                    "totalCommissionNpr" to 0L,
                    "paidOutNpr" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                privateDoc.set(privatePayload).awaitResult()
            } else {
                val privateUpdates = mutableMapOf<String, Any>(
                    "phone" to cleanPhone,
                    "licenseNumber" to cleanLicense,
                    "citizenshipNumber" to cleanCitizenship,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!licensePhotoUri.isNullOrBlank()) privateUpdates["licensePhotoUri"] = licensePhotoUri.take(500)
                if (!citizenshipPhotoUri.isNullOrBlank()) privateUpdates["citizenshipPhotoUri"] = citizenshipPhotoUri.take(500)
                if (!vehiclePhotoUri.isNullOrBlank()) privateUpdates["vehiclePhotoUri"] = vehiclePhotoUri.take(500)
                privateDoc.update(privateUpdates).awaitResult()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setDriverOnlineStatus(
        goOnline: Boolean,
        lat: Double,
        lng: Double
    ): Result<Unit> {
        val path = "drivers/${auth.currentUser?.uid ?: "unknown"}"
        return try {
            val uid = requireUserId()
            val inside = BarbardiyaGeo.isInsideBarbardiya(lat, lng)
            if (goOnline && !inside) {
                return Result.failure(
                    IllegalStateException("Outside Barbardiya Municipality! You can only go online inside Barbardiya boundaries.")
                )
            }
            db.collection("drivers").document(uid).update(
                mapOf(
                    "online" to goOnline,
                    "insideBarbardiya" to inside,
                    "currentLat" to lat,
                    "currentLng" to lng,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- RIDE BOOKING & FARE NEGOTIATION ---

    suspend fun createRideRequest(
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
        paymentMethod: PaymentMethod,
        config: AppConfig
    ): Result<String> {
        val path = "rides"
        return try {
            val uid = requireUserId()
            if (!BarbardiyaGeo.isInsideBarbardiya(pickupLat, pickupLng)) {
                return Result.failure(IllegalArgumentException("Pickup location must be inside Barbardiya Municipality."))
            }
            if (!BarbardiyaGeo.isInsideBarbardiya(dropoffLat, dropoffLng)) {
                return Result.failure(IllegalArgumentException("Drop-off location must be inside Barbardiya Municipality."))
            }
            if (vehicleType == VehicleType.BIKE && !config.bikeServiceEnabled) {
                return Result.failure(IllegalStateException("Bike rides are temporarily paused by company admin."))
            }
            if (vehicleType == VehicleType.AUTO && !config.autoServiceEnabled) {
                return Result.failure(IllegalStateException("Auto rides are temporarily paused by company admin."))
            }
            require(offeredFareNpr in 20L..50000L) { "Offered fare must be between NPR 20 and NPR 50,000" }

            val distanceKm = BarbardiyaGeo.haversineDistanceKm(pickupLat, pickupLng, dropoffLat, dropoffLng)
            val estMinutes = BarbardiyaGeo.estimateMinutes(distanceKm, vehicleType == VehicleType.BIKE).toLong()
            val docRef = db.collection("rides").document()

            val payload = mapOf(
                "customerId" to uid,
                "customerName" to customerName.trim().take(80).ifBlank { "Customer" },
                "customerPhone" to customerPhone.trim().take(20),
                "driverId" to "",
                "driverName" to "",
                "driverPhone" to "",
                "driverVehicleNumber" to "",
                "vehicleType" to vehicleType.name,
                "pickupLabel" to pickupLabel.trim().take(120),
                "dropoffLabel" to dropoffLabel.trim().take(120),
                "pickupLat" to pickupLat,
                "pickupLng" to pickupLng,
                "dropoffLat" to dropoffLat,
                "dropoffLng" to dropoffLng,
                "pickupInsideBarbardiya" to true,
                "dropoffInsideBarbardiya" to true,
                "driverLat" to pickupLat,
                "driverLng" to pickupLng,
                "distanceKm" to distanceKm,
                "estimatedMinutes" to estMinutes,
                "offeredFareNpr" to offeredFareNpr,
                "driverCounterFareNpr" to 0L,
                "agreedFareNpr" to 0L,
                "commissionRatePercent" to config.companyCommissionPercent,
                "commissionAmountNpr" to 0L,
                "driverNetNpr" to 0L,
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to PaymentStatus.PENDING.name,
                "status" to RideStatus.REQUESTED.name,
                "openForDrivers" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).awaitResult()

            createNotificationInternal(
                recipientId = uid,
                title = "Ride Requested (${vehicleType.displayName})",
                message = "Searching Barbardiya drivers from ${pickupLabel.take(36)} to ${dropoffLabel.take(36)} for NPR $offeredFareNpr.",
                type = "BOOKING",
                rideId = docRef.id
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun driverAcceptRide(
        ride: RideBooking,
        driver: DriverProfile,
        driverPhone: String
    ): Result<Unit> {
        val path = "rides/${ride.id}"
        return try {
            val uid = requireUserId()
            if (!BarbardiyaGeo.isInsideBarbardiya(driver.currentLat, driver.currentLng)) {
                return Result.failure(IllegalStateException("Driver must be inside Barbardiya Municipality to accept rides."))
            }
            val agreed = ride.offeredFareNpr
            val commission = ((agreed * ride.commissionRatePercent) / 100.0).roundToLong()
            val net = (agreed - commission).coerceAtLeast(0L)

            db.collection("rides").document(ride.id).update(
                mapOf(
                    "driverId" to uid,
                    "driverName" to driver.fullName,
                    "driverPhone" to driverPhone.take(20),
                    "driverVehicleNumber" to driver.vehicleNumber,
                    "driverLat" to driver.currentLat,
                    "driverLng" to driver.currentLng,
                    "driverCounterFareNpr" to 0L,
                    "agreedFareNpr" to agreed,
                    "commissionAmountNpr" to commission,
                    "driverNetNpr" to net,
                    "status" to RideStatus.ACCEPTED.name,
                    "openForDrivers" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()

            createNotificationInternal(
                recipientId = ride.customerId,
                title = "Driver Assigned!",
                message = "${driver.fullName} (${driver.vehicleNumber}) accepted your ride for NPR $agreed.",
                type = "ACCEPTED",
                rideId = ride.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun driverProposeCounterFare(
        ride: RideBooking,
        driver: DriverProfile,
        driverPhone: String,
        counterFareNpr: Long
    ): Result<Unit> {
        val path = "rides/${ride.id}"
        return try {
            val uid = requireUserId()
            require(counterFareNpr in 20L..50000L) { "Counter fare must be between NPR 20 and 50,000" }
            if (!BarbardiyaGeo.isInsideBarbardiya(driver.currentLat, driver.currentLng)) {
                return Result.failure(IllegalStateException("Driver must be inside Barbardiya Municipality."))
            }

            db.collection("rides").document(ride.id).update(
                mapOf(
                    "driverId" to uid,
                    "driverName" to driver.fullName,
                    "driverPhone" to driverPhone.take(20),
                    "driverVehicleNumber" to driver.vehicleNumber,
                    "driverLat" to driver.currentLat,
                    "driverLng" to driver.currentLng,
                    "driverCounterFareNpr" to counterFareNpr,
                    "status" to RideStatus.COUNTER_OFFERED.name,
                    "openForDrivers" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()

            createNotificationInternal(
                recipientId = ride.customerId,
                title = "New Fare Offer: NPR $counterFareNpr",
                message = "${driver.fullName} proposed NPR $counterFareNpr for your ride to ${ride.dropoffLabel.take(36)}.",
                type = "BOOKING",
                rideId = ride.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun customerAcceptCounterOffer(ride: RideBooking): Result<Unit> {
        val path = "rides/${ride.id}"
        return try {
            requireUserId()
            val agreed = ride.driverCounterFareNpr.takeIf { it >= 20L } ?: ride.offeredFareNpr
            val commission = ((agreed * ride.commissionRatePercent) / 100.0).roundToLong()
            val net = (agreed - commission).coerceAtLeast(0L)

            db.collection("rides").document(ride.id).update(
                mapOf(
                    "agreedFareNpr" to agreed,
                    "commissionAmountNpr" to commission,
                    "driverNetNpr" to net,
                    "status" to RideStatus.ACCEPTED.name,
                    "openForDrivers" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()

            if (ride.driverId.isNotBlank()) {
                createNotificationInternal(
                    recipientId = ride.driverId,
                    title = "Counter-Fare Accepted!",
                    message = "${ride.customerName} accepted NPR $agreed. Proceed to ${ride.pickupLabel.take(36)}.",
                    type = "ACCEPTED",
                    rideId = ride.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun customerReopenWithNewOffer(ride: RideBooking, newOfferedFareNpr: Long): Result<Unit> {
        val path = "rides/${ride.id}"
        return try {
            requireUserId()
            require(newOfferedFareNpr in 20L..50000L) { "Fare must be between NPR 20 and 50,000" }
            db.collection("rides").document(ride.id).update(
                mapOf(
                    "driverId" to "",
                    "driverName" to "",
                    "driverPhone" to "",
                    "driverVehicleNumber" to "",
                    "offeredFareNpr" to newOfferedFareNpr,
                    "driverCounterFareNpr" to 0L,
                    "agreedFareNpr" to 0L,
                    "commissionAmountNpr" to 0L,
                    "driverNetNpr" to 0L,
                    "status" to RideStatus.REQUESTED.name,
                    "openForDrivers" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun driverStartRide(ride: RideBooking): Result<Unit> {
        val path = "rides/${ride.id}"
        return try {
            requireUserId()
            db.collection("rides").document(ride.id).update(
                mapOf(
                    "status" to RideStatus.IN_PROGRESS.name,
                    "driverLat" to ride.pickupLat,
                    "driverLng" to ride.pickupLng,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
            createNotificationInternal(
                recipientId = ride.customerId,
                title = "Ride Started",
                message = "Your ${ride.vehicleType.lowercase()} ride to ${ride.dropoffLabel.take(36)} is now underway.",
                type = "ACCEPTED",
                rideId = ride.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun driverCompleteRide(ride: RideBooking): Result<Unit> {
        val path = "rides/${ride.id}"
        return try {
            val uid = requireUserId()
            db.collection("rides").document(ride.id).update(
                mapOf(
                    "status" to RideStatus.COMPLETED.name,
                    "paymentStatus" to PaymentStatus.PAID.name,
                    "driverLat" to ride.dropoffLat,
                    "driverLng" to ride.dropoffLng,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()

            // Increment driver earnings & ride counts safely
            db.collection("drivers").document(uid).update(
                mapOf(
                    "totalRides" to FieldValue.increment(1L),
                    "currentLat" to ride.dropoffLat,
                    "currentLng" to ride.dropoffLng,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()

            val fare = ride.agreedFareNpr.takeIf { it > 0L } ?: ride.offeredFareNpr
            val net = ride.driverNetNpr.takeIf { it > 0L } ?: fare
            db.collection("driver_private").document(uid).update(
                mapOf(
                    "todayEarningsNpr" to FieldValue.increment(net),
                    "monthlyEarningsNpr" to FieldValue.increment(net),
                    "totalEarningsNpr" to FieldValue.increment(net),
                    "totalCommissionNpr" to FieldValue.increment(ride.commissionAmountNpr),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()

            createNotificationInternal(
                recipientId = ride.customerId,
                title = "Ride Completed — NPR $fare (Cash)",
                message = "Thank you for riding with Nagar Pathau inside Barbardiya! Please rate your driver.",
                type = "COMPLETED",
                rideId = ride.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelRide(ride: RideBooking, cancelledBy: String, reason: String): Result<Unit> {
        val path = "rides/${ride.id}"
        return try {
            requireUserId()
            db.collection("rides").document(ride.id).update(
                mapOf(
                    "status" to RideStatus.CANCELLED.name,
                    "openForDrivers" to false,
                    "cancelledBy" to cancelledBy,
                    "cancellationReason" to reason.trim().take(200).ifBlank { "Cancelled by $cancelledBy" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()

            val notifyTarget = if (cancelledBy == "CUSTOMER" && ride.driverId.isNotBlank()) {
                ride.driverId
            } else {
                ride.customerId
            }
            createNotificationInternal(
                recipientId = notifyTarget,
                title = "Ride Cancelled",
                message = "Ride to ${ride.dropoffLabel.take(36)} was cancelled ($cancelledBy).",
                type = "CANCELLED",
                rideId = ride.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rateCompletedRide(ride: RideBooking, rating: Int, review: String): Result<Unit> {
        val path = "rides/${ride.id}"
        return try {
            requireUserId()
            require(rating in 1..5) { "Rating must be between 1 and 5 stars" }
            db.collection("rides").document(ride.id).update(
                mapOf(
                    "customerRating" to rating.toLong(),
                    "customerReview" to review.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()

            if (ride.driverId.isNotBlank()) {
                val driverRef = db.collection("drivers").document(ride.driverId)
                val driverSnap = driverRef.get().awaitResult()
                val currentAvg = driverSnap.getDouble("ratingAvg") ?: 5.0
                val count = driverSnap.getLong("ratingCount") ?: 0L
                val newCount = count + 1L
                val newAvg = (((currentAvg * count) + rating) / newCount.toDouble())
                driverRef.update(
                    mapOf(
                        "ratingAvg" to (Math.round(newAvg * 10.0) / 10.0),
                        "ratingCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitResult()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- COMPLAINTS & NOTIFICATIONS ---

    suspend fun submitComplaint(
        reporterName: String,
        reporterRole: UserRole,
        category: ComplaintCategory,
        subject: String,
        description: String,
        rideId: String? = null,
        targetDriverId: String? = null
    ): Result<Unit> {
        val path = "complaints"
        return try {
            val uid = requireUserId()
            require(subject.isNotBlank() && description.isNotBlank()) { "Subject and description are required" }
            val payload = mapOf(
                "reporterId" to uid,
                "reporterName" to reporterName.trim().take(80).ifBlank { "User" },
                "reporterRole" to if (reporterRole == UserRole.DRIVER) "DRIVER" else "CUSTOMER",
                "rideId" to rideId?.take(128),
                "targetDriverId" to targetDriverId?.take(128),
                "category" to category.name,
                "subject" to subject.trim().take(120),
                "description" to description.trim().take(600),
                "status" to ComplaintStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("complaints").document().set(payload).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun createNotificationInternal(
        recipientId: String,
        title: String,
        message: String,
        type: String,
        rideId: String?
    ) {
        try {
            val payload = mapOf(
                "recipientId" to recipientId.take(128),
                "title" to title.take(120),
                "message" to message.take(400),
                "type" to type,
                "rideId" to rideId?.take(128),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("notifications").document().set(payload).awaitResult()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    // --- COMPANY ADMIN OPERATIONS ---

    suspend fun adminApproveOrRejectDriver(
        driverId: String,
        status: DriverApprovalStatus,
        rejectionReason: String?
    ): Result<Unit> {
        val path = "drivers/$driverId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "approvalStatus" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (status != DriverApprovalStatus.APPROVED) {
                updates["online"] = false
            }
            if (!rejectionReason.isNullOrBlank()) {
                updates["rejectionReason"] = rejectionReason.trim().take(200)
            }
            db.collection("drivers").document(driverId).update(updates).awaitResult()
            createNotificationInternal(
                recipientId = driverId,
                title = "Driver Verification: ${status.name}",
                message = if (status == DriverApprovalStatus.APPROVED) {
                    "Congratulations! Your Nagar Pathau driver documents are verified. You can now go online inside Barbardiya."
                } else {
                    rejectionReason?.ifBlank { "Status updated to ${status.name}." } ?: "Status updated to ${status.name}."
                },
                type = "DRIVER_APPROVAL",
                rideId = null
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserAccountStatus(userId: String, suspend: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId).update(
                mapOf(
                    "accountStatus" to if (suspend) "SUSPENDED" else "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/settings"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "bikeBaseFareNpr" to config.bikeBaseFareNpr.coerceIn(10L, 1000L),
                "bikePerKmNpr" to config.bikePerKmNpr.coerceIn(5L, 500L),
                "autoBaseFareNpr" to config.autoBaseFareNpr.coerceIn(10L, 2000L),
                "autoPerKmNpr" to config.autoPerKmNpr.coerceIn(5L, 500L),
                "companyCommissionPercent" to config.companyCommissionPercent.coerceIn(0L, 50L),
                "bikeServiceEnabled" to config.bikeServiceEnabled,
                "autoServiceEnabled" to config.autoServiceEnabled,
                "serviceAreaName" to config.serviceAreaName.trim().take(100).ifBlank { "Barbardiya Municipality, Bardiya" },
                "minLat" to config.minLat,
                "maxLat" to config.maxLat,
                "minLng" to config.minLng,
                "maxLng" to config.maxLng,
                "emergencyPhone" to config.emergencyPhone.trim().take(20).ifBlank { "100" },
                "supportPhone" to config.supportPhone.trim().take(20).ifBlank { "+977-9800543210" },
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("settings").set(payload).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveComplaint(
        complaintId: String,
        newStatus: ComplaintStatus,
        adminNotes: String
    ): Result<Unit> {
        val path = "complaints/$complaintId"
        return try {
            requireUserId()
            db.collection("complaints").document(complaintId).update(
                mapOf(
                    "status" to newStatus.name,
                    "adminNotes" to adminNotes.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRecordDriverPayout(
        driverId: String,
        driverName: String,
        amountNpr: Long,
        commissionDeductedNpr: Long,
        method: PaymentMethod,
        note: String
    ): Result<Unit> {
        val path = "driver_payouts"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "driverId" to driverId,
                "driverName" to driverName.take(80),
                "amountNpr" to amountNpr.coerceAtLeast(0L),
                "commissionDeductedNpr" to commissionDeductedNpr.coerceAtLeast(0L),
                "payoutType" to "COMMISSION_SETTLEMENT",
                "method" to method.name,
                "referenceNote" to note.trim().take(200),
                "recordedByAdminId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("driver_payouts").document().set(payload).awaitResult()
            db.collection("driver_private").document(driverId).update(
                mapOf(
                    "paidOutNpr" to FieldValue.increment(amountNpr.coerceAtLeast(0L)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSendBroadcastNotification(title: String, message: String): Result<Unit> {
        val path = "notifications"
        return try {
            requireUserId()
            val payload = mapOf(
                "recipientId" to "ALL_USERS",
                "title" to title.trim().take(120),
                "message" to message.trim().take(400),
                "type" to "ADMIN_BROADCAST",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("notifications").document().set(payload).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
