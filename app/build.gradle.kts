‎README.md‎
+22
Lines changed: 22 additions & 0 deletions

Original file line number	Diff line number	Diff line change
@@ -0,0 +1,22 @@

<div align="center">  
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />  
</div>  
# Run and deploy your AI Studio app  
This contains everything you need to run your app locally.  
View your app in AI Studio: https://ai.studio/apps/d1a7eb11-b8bc-4379-8433-8febc348bfff  
## Run Locally  
**Prerequisites:**  [Android Studio](https://developer.android.com/studio)  
1. Open Android Studio  
2. Select **Open** and choose the directory containing this project  
3. Allow Android Studio to fix any incompatibilities as it imports the project.  
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)  
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`  
6. Run the app on an emulator or physical device  
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.  
‎build.gradle.kts‎  
+8  
Lines changed: 8 additions & 0 deletions  
Original file line number	Diff line number	Diff line change  
@@ -0,0 +1,8 @@  
// Top-level build file where you can add configuration options common to all sub-projects/modules.  
plugins {  
  alias(libs.plugins.android.application) apply false  
  alias(libs.plugins.kotlin.compose) apply false  
  alias(libs.plugins.google.devtools.ksp) apply false  
  alias(libs.plugins.secrets) apply false  
  alias(libs.plugins.google.services) apply false  
}  
‎firebase-blueprint.json‎  
+246  
Lines changed: 246 additions & 0 deletions  
Original file line number	Diff line number	Diff line change  
@@ -0,0 +1,246 @@  
{  
  "entities": {  
    "UserProfile": {  
      "title": "UserProfile",  
      "description": "Authenticated customer, driver, or admin profile for Nagar Pathau",  
      "type": "object",  
      "properties": {  
        "userId": { "type": "string" },  
        "fullName": { "type": "string" },  
        "email": { "type": "string" },  
        "phone": { "type": "string" },  
        "phoneVerified": { "type": "boolean" },  
        "role": { "type": "string", "enum": ["CUSTOMER", "DRIVER", "ADMIN"] },  
        "accountStatus": { "type": "string", "enum": ["ACTIVE", "SUSPENDED"] },  
        "preferredVehicle": { "type": "string", "enum": ["BIKE", "AUTO"] },  
        "photoUri": { "type": "string" },  
        "emergencyContactName": { "type": "string" },  
        "emergencyContactPhone": { "type": "string" },  
        "ratingAvg": { "type": "number" },  
        "totalRides": { "type": "integer" },  
        "createdAt": { "type": "string", "format": "date-time" },  
        "updatedAt": { "type": "string", "format": "date-time" }  
      },  
      "required": ["userId", "fullName", "email", "phone", "phoneVerified", "role", "accountStatus", "preferredVehicle", "ratingAvg", "totalRides", "createdAt", "updatedAt"]  
    },  
    "DriverProfile": {  
      "title": "DriverProfile",  
      "description": "Operational driver dispatch profile inside Barbardiya Municipality",  
      "type": "object",  
      "properties": {  
        "driverId": { "type": "string" },  
        "fullName": { "type": "string" },  
        "vehicleType": { "type": "string", "enum": ["BIKE", "AUTO"] },  
        "vehicleModel": { "type": "string" },  
        "vehicleNumber": { "type": "string" },  
        "approvalStatus": { "type": "string", "enum": ["PENDING", "APPROVED", "REJECTED", "SUSPENDED"] },  
        "online": { "type": "boolean" },  
        "insideBarbardiya": { "type": "boolean" },  
        "currentLat": { "type": "number" },  
        "currentLng": { "type": "number" },  
        "ratingAvg": { "type": "number" },  
        "ratingCount": { "type": "integer" },  
        "totalRides": { "type": "integer" },  
        "avatarKey": { "type": "string" },  
        "rejectionReason": { "type": "string" },  
        "createdAt": { "type": "string", "format": "date-time" },  
        "updatedAt": { "type": "string", "format": "date-time" }  
      },  
      "required": ["driverId", "fullName", "vehicleType", "vehicleModel", "vehicleNumber", "approvalStatus", "online", "insideBarbardiya", "currentLat", "currentLng", "ratingAvg", "ratingCount", "totalRides", "createdAt", "updatedAt"]  
    },  
    "DriverPrivateData": {  
      "title": "DriverPrivateData",  
      "description": "Protected driver KYC documents, phone, and financial ledger",  
      "type": "object",  
      "properties": {  
        "driverId": { "type": "string" },  
        "phone": { "type": "string" },  
        "licenseNumber": { "type": "string" },  
        "citizenshipNumber": { "type": "string" },  
        "licensePhotoUri": { "type": "string" },  
        "citizenshipPhotoUri": { "type": "string" },  
        "vehiclePhotoUri": { "type": "string" },  
        "todayEarningsNpr": { "type": "integer" },  
        "monthlyEarningsNpr": { "type": "integer" },  
        "totalEarningsNpr": { "type": "integer" },  
        "totalCommissionNpr": { "type": "integer" },  
        "paidOutNpr": { "type": "integer" },  
        "createdAt": { "type": "string", "format": "date-time" },  
        "updatedAt": { "type": "string", "format": "date-time" }  
      },  
      "required": ["driverId", "phone", "licenseNumber", "citizenshipNumber", "todayEarningsNpr", "monthlyEarningsNpr", "totalEarningsNpr", "totalCommissionNpr", "paidOutNpr", "createdAt", "updatedAt"]  
    },  
    "RideBooking": {  
      "title": "RideBooking",  
      "description": "Bike or Auto ride booking restricted to Barbardiya Municipality",  
      "type": "object",  
      "properties": {  
        "customerId": { "type": "string" },  
        "customerName": { "type": "string" },  
        "customerPhone": { "type": "string" },  
        "driverId": { "type": "string" },  
        "driverName": { "type": "string" },  
        "driverPhone": { "type": "string" },  
        "driverVehicleNumber": { "type": "string" },  
        "vehicleType": { "type": "string", "enum": ["BIKE", "AUTO"] },  
        "pickupLabel": { "type": "string" },  
        "dropoffLabel": { "type": "string" },  
        "pickupLat": { "type": "number" },  
        "pickupLng": { "type": "number" },  
        "dropoffLat": { "type": "number" },  
        "dropoffLng": { "type": "number" },  
        "pickupInsideBarbardiya": { "type": "boolean" },  
        "dropoffInsideBarbardiya": { "type": "boolean" },  
        "driverLat": { "type": "number" },  
        "driverLng": { "type": "number" },  
        "distanceKm": { "type": "number" },  
        "estimatedMinutes": { "type": "integer" },  
        "offeredFareNpr": { "type": "integer" },  
        "driverCounterFareNpr": { "type": "integer" },  
        "agreedFareNpr": { "type": "integer" },  
        "commissionRatePercent": { "type": "integer" },  
        "commissionAmountNpr": { "type": "integer" },  
        "driverNetNpr": { "type": "integer" },  
        "paymentMethod": { "type": "string", "enum": ["CASH", "ESEWA", "KHALTI"] },  
        "paymentStatus": { "type": "string", "enum": ["PENDING", "PAID"] },  
        "status": { "type": "string", "enum": ["REQUESTED", "COUNTER_OFFERED", "ACCEPTED", "IN_PROGRESS", "COMPLETED", "CANCELLED"] },  
        "openForDrivers": { "type": "boolean" },  
        "customerRating": { "type": "integer" },  
        "customerReview": { "type": "string" },  
        "cancellationReason": { "type": "string" },  
        "cancelledBy": { "type": "string", "enum": ["CUSTOMER", "DRIVER", "ADMIN"] },  
        "createdAt": { "type": "string", "format": "date-time" },  
        "updatedAt": { "type": "string", "format": "date-time" }  
      },  
      "required": ["customerId", "customerName", "customerPhone", "driverId", "driverName", "driverPhone", "driverVehicleNumber", "vehicleType", "pickupLabel", "dropoffLabel", "pickupLat", "pickupLng", "dropoffLat", "dropoffLng", "pickupInsideBarbardiya", "dropoffInsideBarbardiya", "driverLat", "driverLng", "distanceKm", "estimatedMinutes", "offeredFareNpr", "driverCounterFareNpr", "agreedFareNpr", "commissionRatePercent", "commissionAmountNpr", "driverNetNpr", "paymentMethod", "paymentStatus", "status", "openForDrivers", "createdAt", "updatedAt"]  
    },  
    "Complaint": {  
      "title": "Complaint",  
      "description": "Customer or driver support ticket and complaint",  
      "type": "object",  
      "properties": {  
        "reporterId": { "type": "string" },  
        "reporterName": { "type": "string" },  
        "reporterRole": { "type": "string", "enum": ["CUSTOMER", "DRIVER"] },  
        "rideId": { "type": "string" },  
        "targetDriverId": { "type": "string" },  
        "category": { "type": "string", "enum": ["RIDE_ISSUE", "FARE_DISPUTE", "SAFETY", "DRIVER_BEHAVIOR", "APP_SUPPORT"] },  
        "subject": { "type": "string" },  
        "description": { "type": "string" },  
        "status": { "type": "string", "enum": ["OPEN", "IN_REVIEW", "RESOLVED"] },  
        "adminNotes": { "type": "string" },  
        "createdAt": { "type": "string", "format": "date-time" },  
        "updatedAt": { "type": "string", "format": "date-time" }  
      },  
      "required": ["reporterId", "reporterName", "reporterRole", "category", "subject", "description", "status", "createdAt", "updatedAt"]  
    },  
    "DriverPayout": {  
      "title": "DriverPayout",  
      "description": "Company commission settlement and driver payout record",  
      "type": "object",  
      "properties": {  
        "driverId": { "type": "string" },  
        "driverName": { "type": "string" },  
        "amountNpr": { "type": "integer" },  
        "commissionDeductedNpr": { "type": "integer" },  
        "payoutType": { "type": "string", "enum": ["COMMISSION_SETTLEMENT", "DRIVER_PAYOUT"] },  
        "method": { "type": "string", "enum": ["CASH", "ESEWA", "KHALTI"] },  
        "referenceNote": { "type": "string" },  
        "recordedByAdminId": { "type": "string" },  
        "createdAt": { "type": "string", "format": "date-time" },  
        "updatedAt": { "type": "string", "format": "date-time" }  
      },  
      "required": ["driverId", "driverName", "amountNpr", "commissionDeductedNpr", "payoutType", "method", "referenceNote", "recordedByAdminId", "createdAt", "updatedAt"]  
    },  
    "AppNotification": {  
      "title": "AppNotification",  
      "description": "Ride status and company broadcast notification",  
      "type": "object",  
      "properties": {  
        "recipientId": { "type": "string" },  
        "title": { "type": "string" },  
        "message": { "type": "string" },  
        "type": { "type": "string", "enum": ["BOOKING", "ACCEPTED", "COMPLETED", "CANCELLED", "ADMIN_BROADCAST", "DRIVER_APPROVAL"] },  
        "rideId": { "type": "string" },  
        "read": { "type": "boolean" },  
        "createdAt": { "type": "string", "format": "date-time" },  
        "updatedAt": { "type": "string", "format": "date-time" }  
      },  
      "required": ["recipientId", "title", "message", "type", "read", "createdAt", "updatedAt"]  
    },  
    "AppConfig": {  
      "title": "AppConfig",  
      "description": "Company fare rates, commission percentage, service toggles, and Barbardiya bounds",  
      "type": "object",  
      "properties": {  
        "bikeBaseFareNpr": { "type": "integer" },  
        "bikePerKmNpr": { "type": "integer" },  
        "autoBaseFareNpr": { "type": "integer" },  
        "autoPerKmNpr": { "type": "integer" },  
        "companyCommissionPercent": { "type": "integer" },  
        "bikeServiceEnabled": { "type": "boolean" },  
        "autoServiceEnabled": { "type": "boolean" },  
        "serviceAreaName": { "type": "string" },  
        "minLat": { "type": "number" },  
        "maxLat": { "type": "number" },  
        "minLng": { "type": "number" },  
        "maxLng": { "type": "number" },  
        "emergencyPhone": { "type": "string" },  
        "supportPhone": { "type": "string" },  
        "updatedBy": { "type": "string" },  
        "updatedAt": { "type": "string", "format": "date-time" }  
      },  
      "required": ["bikeBaseFareNpr", "bikePerKmNpr", "autoBaseFareNpr", "autoPerKmNpr", "companyCommissionPercent", "bikeServiceEnabled", "autoServiceEnabled", "serviceAreaName", "minLat", "maxLat", "minLng", "maxLng", "emergencyPhone", "supportPhone", "updatedBy", "updatedAt"]  
    },  
    "AdminUser": {  
      "title": "AdminUser",  
      "description": "Authorized company administrator record",  
      "type": "object",  
      "properties": {  
        "adminId": { "type": "string" },  
        "email": { "type": "string" },  
        "fullName": { "type": "string" },  
        "createdAt": { "type": "string", "format": "date-time" }  
      },  
      "required": ["adminId", "email", "fullName", "createdAt"]  
    }  
  },  
  "firestore": {  
    "/users/{userId}": {  
      "schema": { "$ref": "UserProfile" },  
      "description": "User profiles keyed by Firebase Auth UID"  
    },  
    "/drivers/{driverId}": {  
      "schema": { "$ref": "DriverProfile" },  
      "description": "Driver operational status and Barbardiya GPS location"  
    },  
    "/driver_private/{driverId}": {  
      "schema": { "$ref": "DriverPrivateData" },  
      "description": "Driver KYC documents, phone, and earnings ledger"  
    },  
    "/rides/{rideId}": {  
      "schema": { "$ref": "RideBooking" },  
      "description": "Ride requests, fare negotiation, active tracking, and ride history"  
    },  
    "/complaints/{complaintId}": {  
      "schema": { "$ref": "Complaint" },  
      "description": "Customer and driver complaints and support tickets"  
    },  
    "/driver_payouts/{payoutId}": {  
      "schema": { "$ref": "DriverPayout" },  
      "description": "Company commission and driver payout ledger"  
    },  
    "/notifications/{notificationId}": {  
      "schema": { "$ref": "AppNotification" },  
      "description": "Ride alerts and company broadcast notifications"  
    },  
    "/app_config/{configId}": {  
      "schema": { "$ref": "AppConfig" },  
      "description": "Company fare rates, commission %, and Barbardiya service area config"  
    },  
    "/admins/{adminId}": {  
      "schema": { "$ref": "AdminUser" },  
      "description": "Authorized company administrators"  
    }  
  }  
}  
‎firebase.json‎  
+17  
Lines changed: 17 additions & 0 deletions  
Original file line number	Diff line number	Diff line change  
@@ -0,0 +1,17 @@  
{  
  "firestore": [  
    {  
      "database": "ai-studio-android-nagarpat-d1a7eb11-b8bc-4379-8433-8febc348bfff",  
      "rules": "firestore.rules"  
    }  
  ],  
  "emulators": {  
    "firestore": {  
      "host": "127.0.0.1",  
      "port": 8085  
    },  
    "ui": {  
      "enabled": false  
    }  
  }  
}  
0 commit comments  
Comments  
0  
 (0)  
All pull requests  
Search pull requests  
is:pr state:open  
