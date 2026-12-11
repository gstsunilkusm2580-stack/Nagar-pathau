package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    CUSTOMER,
    DRIVER,
    ADMIN;

    companion object {
        fun fromString(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class VehicleType(val displayName: String, val nepaliLabel: String) {
    BIKE("Bike Ride", "बाइक राइड"),
    AUTO("Auto Ride", "अटो राइड");

    companion object {
        fun fromString(raw: String?): VehicleType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BIKE
    }
}

enum class DriverApprovalStatus {
    PENDING,
    APPROVED,
    REJECTED,
    SUSPENDED;

    companion object {
        fun fromString(raw: String?): DriverApprovalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class RideStatus(val label: String) {
    REQUESTED("Finding Driver"),
    COUNTER_OFFERED("Counter Offer"),
    ACCEPTED("Driver Assigned"),
    IN_PROGRESS("Ride Ongoing"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromString(raw: String?): RideStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: REQUESTED
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    ESEWA("eSewa (Upcoming)"),
    KHALTI("Khalti (Upcoming)");

    companion object {
        fun fromString(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class PaymentStatus {
    PENDING,
    PAID;

    companion object {
        fun fromString(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ComplaintCategory(val label: String) {
    RIDE_ISSUE("Ride Issue"),
    FARE_DISPUTE("Fare Dispute"),
    SAFETY("Safety Concern"),
    DRIVER_BEHAVIOR("Driver Conduct"),
    APP_SUPPORT("App Support");

    companion object {
        fun fromString(raw: String?): ComplaintCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RIDE_ISSUE
    }
}

enum class ComplaintStatus {
    OPEN,
    IN_REVIEW,
    RESOLVED;

    companion object {
        fun fromString(raw: String?): ComplaintStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val phoneVerified: Boolean = false,
    val role: String = UserRole.CUSTOMER.name,
    val accountStatus: String = "ACTIVE",
    val preferredVehicle: String = VehicleType.BIKE.name,
    val photoUri: String? = null,
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
    val ratingAvg: Double = 5.0,
    val totalRides: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DriverProfile(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val fullName: String = "",
    val vehicleType: String = VehicleType.BIKE.name,
    val vehicleModel: String = "",
    val vehicleNumber: String = "",
    val approvalStatus: String = DriverApprovalStatus.PENDING.name,
    val online: Boolean = false,
    val insideBarbardiya: Boolean = true,
    val currentLat: Double = 28.3667,
    val currentLng: Double = 81.4333,
    val ratingAvg: Double = 5.0,
    val ratingCount: Long = 0L,
    val totalRides: Long = 0L,
    val avatarKey: String? = null,
    val rejectionReason: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DriverPrivateData(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val phone: String = "",
    val licenseNumber: String = "",
    val citizenshipNumber: String = "",
    val licensePhotoUri: String? = null,
    val citizenshipPhotoUri: String? = null,
    val vehiclePhotoUri: String? = null,
    val todayEarningsNpr: Long = 0L,
    val monthlyEarningsNpr: Long = 0L,
    val totalEarningsNpr: Long = 0L,
    val totalCommissionNpr: Long = 0L,
    val paidOutNpr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RideBooking(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val driverVehicleNumber: String = "",
    val vehicleType: String = VehicleType.BIKE.name,
    val pickupLabel: String = "",
    val dropoffLabel: String = "",
    val pickupLat: Double = 28.3667,
    val pickupLng: Double = 81.4333,
    val dropoffLat: Double = 28.3520,
    val dropoffLng: Double = 81.4180,
    val pickupInsideBarbardiya: Boolean = true,
    val dropoffInsideBarbardiya: Boolean = true,
    val driverLat: Double = 28.3667,
    val driverLng: Double = 81.4333,
    val distanceKm: Double = 1.0,
    val estimatedMinutes: Long = 5L,
    val offeredFareNpr: Long = 50L,
    val driverCounterFareNpr: Long = 0L,
    val agreedFareNpr: Long = 0L,
    val commissionRatePercent: Long = 10L,
    val commissionAmountNpr: Long = 0L,
    val driverNetNpr: Long = 0L,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val status: String = RideStatus.REQUESTED.name,
    val openForDrivers: Boolean = true,
    val customerRating: Long? = null,
    val customerReview: String? = null,
    val cancellationReason: String? = null,
    val cancelledBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val reporterRole: String = UserRole.CUSTOMER.name,
    val rideId: String? = null,
    val targetDriverId: String? = null,
    val category: String = ComplaintCategory.RIDE_ISSUE.name,
    val subject: String = "",
    val description: String = "",
    val status: String = ComplaintStatus.OPEN.name,
    val adminNotes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DriverPayout(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val amountNpr: Long = 0L,
    val commissionDeductedNpr: Long = 0L,
    val payoutType: String = "COMMISSION_SETTLEMENT",
    val method: String = PaymentMethod.CASH.name,
    val referenceNote: String = "",
    val recordedByAdminId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "BOOKING",
    val rideId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "settings",
    val bikeBaseFareNpr: Long = 40L,
    val bikePerKmNpr: Long = 22L,
    val autoBaseFareNpr: Long = 60L,
    val autoPerKmNpr: Long = 32L,
    val companyCommissionPercent: Long = 10L,
    val bikeServiceEnabled: Boolean = true,
    val autoServiceEnabled: Boolean = true,
    val serviceAreaName: String = "Barbardiya Municipality, Bardiya, Nepal",
    val minLat: Double = 28.310,
    val maxLat: Double = 28.435,
    val minLng: Double = 81.340,
    val maxLng: Double = 81.530,
    val emergencyPhone: String = "100",
    val supportPhone: String = "+977-9800543210",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
