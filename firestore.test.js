const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

// --- SECURITY BOUNDS TESTS ---

test("Unauthenticated user: cannot read Alice's farms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("farms").get());
});

test("Authenticated Bob: cannot read Alice's farms", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("farms").get());
});

test("Authenticated Bob: cannot create farm in Alice's path", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("farms").add({
      ownerId: BOB_UID,
      farmName: "Bob Farm",
      totalArea: 5.0,
      areaUnit: "ACRES",
      managementType: "OWNER_MANAGED"
    })
  );
});

test("Alice: can create a valid farm under her own path", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("farms").add({
      ownerId: ALICE_UID,
      farmName: "Green Valley Farm",
      totalArea: 10.5,
      areaUnit: "ACRES",
      managementType: "OWNER_MANAGED"
    })
  );
});

test("Alice: cannot create a farm with zero or negative area", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("farms").add({
      ownerId: ALICE_UID,
      farmName: "Invalid Farm",
      totalArea: 0,
      areaUnit: "ACRES",
      managementType: "OWNER_MANAGED"
    })
  );
});

test("Alice: can create a valid plot under her farm", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const farmRef = aliceDb.collection("users").doc(ALICE_UID).collection("farms").doc("farm_1");
  await assertSucceeds(
    farmRef.collection("plots").add({
      ownerId: ALICE_UID,
      farmId: "farm_1",
      name: "Plot 1 (North)",
      area: 5.0,
      unit: "ACRES"
    })
  );
});

test("Alice: can create a valid crop session", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").add({
      ownerId: ALICE_UID,
      farmId: "farm_1",
      sessionName: "Kharif 2026",
      season: "KHARIF",
      sowingDateMillis: Date.now(),
      cropMode: "SINGLE",
      status: "ACTIVE"
    })
  );
});

test("Alice: can create valid session crop records for intercropping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessionCrops").add({
      ownerId: ALICE_UID,
      sessionId: "session_1",
      farmId: "farm_1",
      cropId: "soybean",
      cropName: "Soybean",
      allocatedArea: 6.0,
      status: "PLANNED"
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessionCrops").add({
      ownerId: ALICE_UID,
      sessionId: "session_1",
      farmId: "farm_1",
      cropId: "tur_pigeonpea",
      cropName: "Tur (Pigeonpea)",
      allocatedArea: 1.0,
      status: "PLANNED"
    })
  );
});

test("Alice: can create a valid partner, Bob cannot read Alice's partners", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("partners").add({
      ownerId: ALICE_UID,
      name: "Ramesh Pawar",
      phoneNumber: "9876543210",
      village: "Baramati"
    })
  );

  // Alice can read her own partners, Bob cannot
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("partners").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("partners").get());
});

test("Alice: can create a valid assignment and agreement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("assignments").add({
      ownerId: ALICE_UID,
      farmId: "farm_1",
      partnerId: "partner_1",
      scope: "ENTIRE_FARM",
      status: "ACTIVE"
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("agreements").add({
      ownerId: ALICE_UID,
      farmId: "farm_1",
      assignmentId: "assignment_1",
      status: "ACTIVE",
      ownerProfitPercentage: 50,
      partnerProfitPercentage: 50
    })
  );
});

test("Bob: cannot write agreement into Alice's path", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("agreements").add({
      ownerId: BOB_UID,
      farmId: "farm_1",
      assignmentId: "assignment_1",
      status: "ACTIVE",
      ownerProfitPercentage: 50,
      partnerProfitPercentage: 50
    })
  );
});

test("Alice: can create a valid expense; Bob cannot read Alice's expenses", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").add({
      ownerUid: ALICE_UID,
      farmId: "farm_1",
      amountPaise: 500000, // ₹5,000.00
      currency: "INR",
      status: "ACTIVE"
    })
  );

  // Alice can read her expenses, Bob cannot
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("expenses").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("expenses").get());
});

test("Alice: cannot create an expense with zero or negative amount", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").add({
      ownerUid: ALICE_UID,
      farmId: "farm_1",
      amountPaise: 0,
      currency: "INR",
      status: "ACTIVE"
    })
  );
});


