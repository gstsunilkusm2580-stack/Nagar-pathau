const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_ram_101";
const DRIVER_UID = "driver_hari_202";
const OTHER_UID = "other_user_303";
const ADMIN_UID = "admin_sunil_999";
const ADMIN_EMAIL = "gstsunilkusm2580@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(unauthDb.collection("drivers").where("online", "==", true).get());
  await assertFails(unauthDb.collection("rides").where("openForDrivers", "==", true).get());
  await assertFails(unauthDb.collection("app_config").doc("settings").get());
  await assertFails(
    unauthDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      fullName: "Ram Tharu",
      email: "ram@example.com",
      phone: "9841000001",
      phoneVerified: true,
      role: "CUSTOMER",
      accountStatus: "ACTIVE",
      preferredVehicle: "BIKE",
      ratingAvg: 5.0,
      totalRides: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile: owner create/update succeeds; privilege escalation and cross-user reads fail", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      fullName: "Ram Tharu",
      email: "ram@example.com",
      phone: "9848001122",
      phoneVerified: true,
      role: "CUSTOMER",
      accountStatus: "ACTIVE",
      preferredVehicle: "BIKE",
      ratingAvg: 5.0,
      totalRides: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user PII read rejected
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).get());

  // Cannot escalate own role to ADMIN
  await assertFails(
    custDb.collection("users").doc(CUSTOMER_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(1000),
    })
  );

  // Cannot self-assign ADMIN on create
  await assertFails(
    otherDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      fullName: "Fake Admin",
      email: "fake@example.com",
      phone: "9800000000",
      phoneVerified: true,
      role: "ADMIN",
      accountStatus: "ACTIVE",
      preferredVehicle: "BIKE",
      ratingAvg: 5.0,
      totalRides: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).update({
      emergencyContactName: "Sita Tharu",
      emergencyContactPhone: "9848009988",
      updatedAt: pastDate(1000),
    })
  );
});

test("Driver verification & Barbardiya boundary enforcement", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = adminContext().firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    driverDb.collection("drivers").doc(DRIVER_UID).set({
      driverId: DRIVER_UID,
      fullName: "Hari Chaudhary",
      vehicleType: "AUTO",
      vehicleModel: "Bajaj RE Compact",
      vehicleNumber: "LU 1 HA 4421",
      approvalStatus: "PENDING",
      online: false,
      insideBarbardiya: true,
      currentLat: 28.3667,
      currentLng: 81.4333,
      ratingAvg: 5.0,
      ratingCount: 0,
      totalRides: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    driverDb.collection("driver_private").doc(DRIVER_UID).set({
      driverId: DRIVER_UID,
      phone: "9858012345",
      licenseNumber: "06-02-00441122",
      citizenshipNumber: "65-01-74-01122",
      todayEarningsNpr: 0,
      monthlyEarningsNpr: 0,
      totalEarningsNpr: 0,
      totalCommissionNpr: 0,
      paidOutNpr: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer cannot read private KYC data
  await assertFails(custDb.collection("driver_private").doc(DRIVER_UID).get());

  // Driver cannot self-approve
  await assertFails(
    driverDb.collection("drivers").doc(DRIVER_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Admin approves driver
  await assertSucceeds(
    adminDb.collection("drivers").doc(DRIVER_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Driver CANNOT go online outside Barbardiya (Nepalgunj coordinates)
  await assertFails(
    driverDb.collection("drivers").doc(DRIVER_UID).update({
      online: true,
      insideBarbardiya: true,
      currentLat: 28.05,
      currentLng: 81.6167,
      updatedAt: pastDate(500),
    })
  );

  // Driver CAN go online inside Barbardiya (Jayanagar coordinates)
  await assertSucceeds(
    driverDb.collection("drivers").doc(DRIVER_UID).update({
      online: true,
      insideBarbardiya: true,
      currentLat: 28.3667,
      currentLng: 81.4333,
      updatedAt: pastDate(500),
    })
  );

  // Customer aligned query for approved online Barbardiya drivers succeeds
  await assertSucceeds(
    custDb
      .collection("drivers")
      .where("approvalStatus", "==", "APPROVED")
      .where("online", "==", true)
      .where("insideBarbardiya", "==", true)
      .get()
  );

  // Unfiltered driver list by customer fails
  await assertFails(custDb.collection("drivers").get());
});

test("Ride booking: Barbardiya-only boundary, negotiation, completion, and terminal lock", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const ts = pastDate(8000);

  // Seed approved online Barbardiya driver
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("drivers").doc(DRIVER_UID).set({
      driverId: DRIVER_UID,
      fullName: "Hari Chaudhary",
      vehicleType: "BIKE",
      vehicleModel: "Bajaj Pulsar 150",
      vehicleNumber: "LU 22 PA 1109",
      approvalStatus: "APPROVED",
      online: true,
      insideBarbardiya: true,
      currentLat: 28.3667,
      currentLng: 81.4333,
      ratingAvg: 4.9,
      ratingCount: 10,
      totalRides: 10,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const baseRide = {
    customerId: CUSTOMER_UID,
    customerName: "Ram Tharu",
    customerPhone: "9848001122",
    driverId: "",
    driverName: "",
    driverPhone: "",
    driverVehicleNumber: "",
    vehicleType: "BIKE",
    pickupLabel: "Jayanagar Chowk (Ward 6)",
    dropoffLabel: "Magaragadi Bazaar (Ward 3)",
    pickupLat: 28.3667,
    pickupLng: 81.4333,
    dropoffLat: 28.352,
    dropoffLng: 81.418,
    pickupInsideBarbardiya: true,
    dropoffInsideBarbardiya: true,
    driverLat: 28.3667,
    driverLng: 81.4333,
    distanceKm: 2.4,
    estimatedMinutes: 7,
    offeredFareNpr: 100,
    driverCounterFareNpr: 0,
    agreedFareNpr: 0,
    commissionRatePercent: 10,
    commissionAmountNpr: 0,
    driverNetNpr: 0,
    paymentMethod: "CASH",
    paymentStatus: "PENDING",
    status: "REQUESTED",
    openForDrivers: true,
    createdAt: ts,
    updatedAt: ts,
  };

  // Outside Barbardiya dropoff (Kathmandu) must be rejected
  await assertFails(
    custDb
      .collection("rides")
      .doc("ride_outside")
      .set({
        ...baseRide,
        dropoffLat: 27.7172,
        dropoffLng: 85.324,
      })
  );

  // Inside Barbardiya ride creation succeeds
  await assertSucceeds(custDb.collection("rides").doc("ride_1").set(baseRide));

  // Driver queries open Barbardiya rides
  await assertSucceeds(
    driverDb
      .collection("rides")
      .where("openForDrivers", "==", true)
      .where("pickupInsideBarbardiya", "==", true)
      .where("dropoffInsideBarbardiya", "==", true)
      .get()
  );

  // Unfiltered ride list fails
  await assertFails(driverDb.collection("rides").get());

  // Driver proposes counter fare
  await assertSucceeds(
    driverDb.collection("rides").doc("ride_1").update({
      driverId: DRIVER_UID,
      driverName: "Hari Chaudhary",
      driverPhone: "9858012345",
      driverVehicleNumber: "LU 22 PA 1109",
      driverLat: 28.3667,
      driverLng: 81.4333,
      driverCounterFareNpr: 120,
      status: "COUNTER_OFFERED",
      openForDrivers: false,
      updatedAt: pastDate(4000),
    })
  );

  // Customer accepts counter fare
  await assertSucceeds(
    custDb.collection("rides").doc("ride_1").update({
      agreedFareNpr: 120,
      commissionAmountNpr: 12,
      driverNetNpr: 108,
      status: "ACCEPTED",
      updatedAt: pastDate(3000),
    })
  );

  // Driver starts & completes ride
  await assertSucceeds(
    driverDb.collection("rides").doc("ride_1").update({
      status: "IN_PROGRESS",
      driverLat: 28.36,
      driverLng: 81.425,
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    driverDb.collection("rides").doc("ride_1").update({
      status: "COMPLETED",
      paymentStatus: "PAID",
      driverLat: 28.352,
      driverLng: 81.418,
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: driver cannot change completed ride fare or status
  await assertFails(
    driverDb.collection("rides").doc("ride_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(500),
    })
  );

  // Customer CAN rate completed ride
  await assertSucceeds(
    custDb.collection("rides").doc("ride_1").update({
      customerRating: 5,
      customerReview: "Safe and punctual ride inside Barbardiya!",
      updatedAt: pastDate(400),
    })
  );
});

test("Admin security: spoofed unverified admin rejected; verified admin manages config and payouts", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const adminDb = adminContext().firestore();
  const ts = pastDate(2000);

  const configPayload = {
    bikeBaseFareNpr: 40,
    bikePerKmNpr: 22,
    autoBaseFareNpr: 60,
    autoPerKmNpr: 30,
    companyCommissionPercent: 10,
    bikeServiceEnabled: true,
    autoServiceEnabled: true,
    serviceAreaName: "Barbardiya Municipality, Bardiya",
    minLat: 28.31,
    maxLat: 28.435,
    minLng: 81.34,
    maxLng: 81.53,
    emergencyPhone: "100",
    supportPhone: "+977-9800000000",
    updatedBy: ADMIN_UID,
    updatedAt: ts,
  };

  await assertFails(spoofedDb.collection("app_config").doc("settings").set(configPayload));
  await assertSucceeds(adminDb.collection("app_config").doc("settings").set(configPayload));
});
