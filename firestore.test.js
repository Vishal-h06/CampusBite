const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "student_alice_101";
const BOB_UID = "student_bob_202";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, createdAt = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Aarav Sharma",
    email: "aarav@amceducation.in",
    phoneNumber: "+91 98765 43210",
    profilePhotoUri: "",
    themeMode: "SYSTEM",
    campusName: "AMC Engineering College - Main Canteen",
    rollNumber: "1AM22CS045",
    hostel: "CSE Block",
    favouriteDishIds: ["tandoori_paneer_pizza"],
    createdAt,
    updatedAt: createdAt,
  };
}

function validOrderPayload(uid, createdAt = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    orderCode: "ORD-AMC-4081",
    tokenNumber: "#AMC-408",
    campusName: "AMC Engineering College - Main Canteen",
    counterName: "Counter 2",
    status: "RECEIVED",
    pickupSlot: "ASAP (12 mins)",
    estimatedMinutes: 12,
    paymentMethod: "UPI",
    paymentStatus: "PENDING",
    paymentReference: "PAY-AMC-4081",
    upiId: "amccanteen@okaxis",
    couponCode: "CAMPUS50",
    cookingInstructions: "Extra green chutney, less spicy",
    itemSubtotal: 247,
    couponDiscount: 50,
    totalPaid: 197,
    items: [
      {
        dishId: "tandoori_paneer_pizza",
        name: "Tandoori Paneer Pizza",
        quantity: 1,
        unitPrice: 129,
        veg: true,
      },
      {
        dishId: "classic_thick_cold_coffee",
        name: "Classic Thick Cold Coffee",
        quantity: 2,
        unitPrice: 59,
        veg: true,
      },
    ],
    createdAt,
    updatedAt: createdAt,
  };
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

test("Unauthenticated users cannot read or write profiles or orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .set(validOrderPayload(ALICE_UID))
  );
});

test("Student profile create, photo/theme/details partial updates, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Partial update: photo upload path
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      profilePhotoUri: "/data/user/0/com.aistudio.campusbite.qrxmzk/files/photos/student_1.jpg",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: theme mode toggle
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "DARK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid theme mode fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "NEON_INVALID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: full student details
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Aarav S.",
      email: "aarav.s@amceducation.in",
      phoneNumber: "+91 99001 11223",
      campusName: "AMC Engineering College - Food Court",
      rollNumber: "1AM22CS045",
      hostel: "AMC Hostel Block A",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      campusName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Order lifecycle: create, payment verification, monotonic stage transitions, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_408");

  await assertSucceeds(orderRef.set(validOrderPayload(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );

  // Payment verification update succeeds
  await assertSucceeds(
    orderRef.update({
      paymentStatus: "PAID",
      paymentReference: "UTR432198765432",
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // State shortcutting fails
  await assertFails(
    orderRef.update({
      status: "READY",
      estimatedMinutes: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Monotonic progression succeeds
  await assertSucceeds(
    orderRef.update({
      status: "ACCEPTED",
      estimatedMinutes: 9,
      updatedAt: new Date(Date.now() - 4000),
    })
  );
  await assertSucceeds(
    orderRef.update({
      status: "PREPARING",
      estimatedMinutes: 6,
      updatedAt: new Date(Date.now() - 3000),
    })
  );
  await assertSucceeds(
    orderRef.update({
      status: "READY",
      estimatedMinutes: 0,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    orderRef.update({
      status: "COMPLETED",
      estimatedMinutes: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock
  await assertFails(
    orderRef.update({
      status: "CANCELLED",
      estimatedMinutes: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(orderRef.delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").get());
});

test("Order validation rejects tampered prices, future timestamps, @DocumentId id key, and identity spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ordersCol = aliceDb.collection("users").doc(ALICE_UID).collection("orders");

  const badTotal = validOrderPayload(ALICE_UID);
  badTotal.totalPaid = 1;
  await assertFails(ordersCol.doc("order_bad_total").set(badTotal));

  const extraId = { ...validOrderPayload(ALICE_UID), id: "order_extra_id" };
  await assertFails(ordersCol.doc("order_extra_id").set(extraId));

  const futureTime = validOrderPayload(ALICE_UID, new Date(Date.now() + 60000));
  await assertFails(ordersCol.doc("order_future").set(futureTime));

  const spoofed = validOrderPayload(BOB_UID);
  await assertFails(ordersCol.doc("order_spoof").set(spoofed));
});
