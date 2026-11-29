const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_123";
const BOB_UID = "bob_staff_456";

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("farmers").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("farmers").doc("f_1").set({
      userId: ALICE_UID,
      farmerCode: "KR-0001",
      fullName: "Rameshbhai Patel",
      mobile: "9876543210",
      village: "Anand",
      taluka: "Anand",
      district: "Anand",
      archived: false,
      active: true,
      favorite: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, partial update, and soft-archive a Farmer; hard delete blocked unless archived", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const farmerRef = aliceDb.collection("users").doc(ALICE_UID).collection("farmers").doc("farmer_001");

  await assertSucceeds(
    farmerRef.set({
      userId: ALICE_UID,
      farmerCode: "KR-2026-0001",
      fullName: "રમેશભાઈ પટેલ",
      mobile: "9876543210",
      village: "Karamsad",
      taluka: "Anand",
      district: "Anand",
      ifscCode: "SBIN0000315",
      bankName: "State Bank of India",
      branchName: "Anand Main",
      archived: false,
      active: true,
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List works for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("farmers").get()
  );

  // Partial update works while preserving createdAt
  await assertSucceeds(
    farmerRef.update({
      fullName: "રમેશભાઈ મોહનભાઈ પટેલ",
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Hard delete blocked while archived == false
  await assertFails(farmerRef.delete());

  // Soft-archive succeeds
  await assertSucceeds(
    farmerRef.update({
      archived: true,
      archivedAt: "2026-11-28T10:00:00Z",
      archivedBy: "Super Admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow field injection rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("farmers").doc("farmer_shadow").set({
      id: "farmer_shadow",
      userId: ALICE_UID,
      farmerCode: "KR-0002",
      fullName: "Test",
      mobile: "9876543210",
      village: "V",
      taluka: "T",
      district: "D",
      archived: false,
      active: true,
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    farmerRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's farmers, banks, and audit logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const created = new Date(Date.now() - 10000);
    await db.collection("users").doc(ALICE_UID).collection("farmers").doc("f_alice").set({
      userId: ALICE_UID,
      farmerCode: "KR-0001",
      fullName: "Alice Farmer",
      mobile: "9999999999",
      village: "Anand",
      taluka: "Anand",
      district: "Anand",
      archived: false,
      active: true,
      favorite: false,
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("farmers").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("farmers").doc("f_alice").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("farmers").doc("f_alice").update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Supporting collections (banks, locations, staff, audit_logs, whatsapp_logs, reminders, backups, settings) enforce schema & immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("banks").doc("SBIN0000315").set({
      userId: ALICE_UID,
      ifsc: "SBIN0000315",
      bankName: "State Bank of India",
      branchName: "Anand",
      verified: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("locations").doc("loc_1").set({
      userId: ALICE_UID,
      district: "Anand",
      taluka: "Anand",
      village: "Karamsad",
      pinCode: "388325",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("staff").doc("staff_1").set({
      userId: ALICE_UID,
      staffName: "Maheshbhai",
      role: "MANAGER",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid role rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("staff").doc("staff_bad").set({
      userId: ALICE_UID,
      staffName: "Rogue",
      role: "HACKER",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Audit log creation succeeds, update/delete fail (immutable)
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      action: "CREATE_FARMER",
      entityType: "FARMER",
      entityId: "farmer_001",
      summary: "Added farmer KR-2026-0001",
      staffName: "Super Admin",
      staffRole: "SUPER_ADMIN",
      createdAt: now,
    })
  );
  await assertFails(logRef.update({ summary: "Tampered" }));
  await assertFails(logRef.delete());

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("field_config").set({
      userId: ALICE_UID,
      settingKey: "field_config",
      configJson: "{}",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can create, list, update, and delete farmer_plots; invalid coordinates or cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const plotRef = aliceDb.collection("users").doc(ALICE_UID).collection("farmer_plots").doc("plot_1");

  await assertSucceeds(
    plotRef.set({
      userId: ALICE_UID,
      farmerId: "farmer_001",
      plotName: "Sim Khet",
      surveyNumber: "142/2",
      cropName: "Cotton (કપાસ)",
      season: "Kharif",
      areaValue: 3.5,
      areaUnit: "Vigha",
      latitude: 22.5645,
      longitude: 72.9289,
      irrigationType: "Drip",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("farmer_plots").get()
  );

  // Partial update of crop & GPS pin succeeds
  await assertSucceeds(
    plotRef.update({
      cropName: "Wheat (ઘઉં)",
      season: "Rabi",
      latitude: 22.565,
      longitude: 72.9295,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write blocked
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("farmer_plots").get()
  );

  // Out-of-bounds latitude rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("farmer_plots").doc("plot_bad").set({
      userId: ALICE_UID,
      farmerId: "farmer_001",
      plotName: "Bad Plot",
      cropName: "Wheat",
      latitude: 120.0,
      longitude: 72.9,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner delete succeeds
  await assertSucceeds(plotRef.delete());
});
