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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write any ERP collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory_items").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("custody_entries").doc("c1").set({
      userId: ALICE_UID,
      warehouseId: "WH12",
      accountId: "SHAHBANDAR",
      entryType: "SETTLEMENT",
      category: "OPERATING",
      itemTitle: "Test",
      amountEgp: 100,
      transferFeeEgp: 0,
      outbound: true,
      receiptRef: "R-1",
      exclusiveNote: "WH12 Shahbandar only",
      entryDate: "2026-12-14",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid UserProfile and InventoryItem create/update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Shahbandar Ops",
      email: "ops@example.com",
      preferredLanguage: "ar",
      activeRole: "ADMIN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("sku_1").set({
      userId: ALICE_UID,
      sku: "SHB-1001",
      nameAr: "ماكينة تغليف حراري",
      nameEn: "Thermal Sealer",
      familyGroup: "PACKAGING_TOOLS",
      warehouseId: "WH12",
      accountId: "SHAHBANDAR",
      systemQty: 50,
      physicalQty: 50,
      minThreshold: 10,
      costEgp: 850,
      amazonPriceEgp: 1299,
      noonPriceEgp: 1249,
      jumiaPriceEgp: 1275,
      channelSyncStatus: "SYNCED",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory_items").doc("sku_1").update({
      systemQty: 48,
      physicalQty: 48,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Strict warehouse-account isolation enforced in Firestore rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Reject WH12 paired with WH37 account MRKT4D
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custody_entries").doc("bad_1").set({
      userId: ALICE_UID,
      warehouseId: "WH12",
      accountId: "MRKT4D",
      entryType: "SETTLEMENT",
      category: "FUEL",
      itemTitle: "Invalid cross-account entry",
      amountEgp: 160,
      transferFeeEgp: 0,
      outbound: true,
      receiptRef: "INV-99",
      exclusiveNote: "Cross account test",
      entryDate: "2026-12-14",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost 'id' field in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custody_entries").doc("bad_2").set({
      id: "bad_2",
      userId: ALICE_UID,
      warehouseId: "WH37",
      accountId: "ULTIMATE_SUPPLY",
      entryType: "SETTLEMENT",
      category: "FUEL",
      itemTitle: "XFOUNDER Fuel",
      amountEgp: 160,
      transferFeeEgp: 0,
      outbound: true,
      receiptRef: "FUEL-37",
      exclusiveNote: "WH37 Ultimate Supply only",
      entryDate: "2026-12-14",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid WH37 custody entry succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custody_entries").doc("good_1").set({
      userId: ALICE_UID,
      warehouseId: "WH37",
      accountId: "ULTIMATE_SUPPLY",
      entryType: "SETTLEMENT",
      category: "FUEL",
      itemTitle: "XFOUNDER Fuel Default",
      amountEgp: 160,
      transferFeeEgp: 0,
      outbound: true,
      receiptRef: "FUEL-37",
      exclusiveNote: "WH37 Ultimate Supply custody only",
      entryDate: "2026-12-14",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("HR employee salary source must strictly be SALARY_ACCOUNT, never custody", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("hr_employees").doc("emp_bad").set({
      userId: ALICE_UID,
      nameAr: "أحمد علي",
      nameEn: "Ahmed Ali",
      roleLevel: 1,
      jobTitleAr: "عامل مخزن",
      jobTitleEn: "Warehouse Worker",
      warehouseId: "WH12",
      baseSalaryEgp: 7000,
      attendanceAllowanceEgp: 500,
      transportAllowanceEgp: 400,
      absencesCount: 0,
      lateCount: 0,
      kpiScore: 88,
      salarySource: "CUSTODY",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("hr_employees").doc("emp_good").set({
      userId: ALICE_UID,
      nameAr: "أحمد علي",
      nameEn: "Ahmed Ali",
      roleLevel: 1,
      jobTitleAr: "عامل مخزن",
      jobTitleEn: "Warehouse Worker",
      warehouseId: "WH12",
      baseSalaryEgp: 7000,
      attendanceAllowanceEgp: 500,
      transportAllowanceEgp: 400,
      absencesCount: 0,
      lateCount: 0,
      kpiScore: 88,
      salarySource: "SALARY_ACCOUNT",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Cross-user access is completely blocked", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const ts = new Date(Date.now() - 5000);
    await context.firestore().collection("users").doc(BOB_UID).collection("suppliers").doc("sup_1").set({
      userId: BOB_UID,
      nameAr: "شركة النيل",
      nameEn: "Nile Trading",
      warehouseId: "WH12",
      accountId: "SHAHBANDAR",
      totalRequiredEgp: 16000,
      totalPaidEgp: 10000,
      paymentTerms: "CREDIT_30",
      phone: "01000000000",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("suppliers").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("suppliers").doc("sup_1").get()
  );
});
