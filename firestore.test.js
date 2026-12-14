const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_001";
const BOB_UID = "bob_user_002";
const ADMIN_UID = "admin_user_001";
const ADMIN_EMAIL = "ismail.fahim100@gmail.com";
const SAMPLE_HASH = "a".repeat(64);
const SAMPLE_SALT = "1234567890abcdef1234567890abcdef";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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

// 1. UNAUTHENTICATED DENIALS
test("Unauthenticated users are blocked from all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_config").doc("support").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(unauthDb.collection("recovery_requests").get());
});

// 2. SUPPORT CONFIG & ADMIN EMAIL SPOOFING PROTECTION
test("Admin with verified email can write support config; spoofed unverified email and normal user cannot", async () => {
  const now = pastDate(5000);
  const supportPayload = {
    adminName: "Fahim Admin",
    adminPhone: "01711223344",
    recoveryMessage: "পিন ভুলে গেলে কল করুন।",
    updatedBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Spoofed unverified admin email MUST fail
  const spoofedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  await assertFails(
    spoofedAdminDb.collection("app_config").doc("support").set(supportPayload)
  );

  // Regular user MUST fail writing support config
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection("app_config")
      .doc("support")
      .set({ ...supportPayload, updatedBy: ALICE_UID })
  );

  // Verified admin succeeds
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(
    adminDb.collection("app_config").doc("support").set(supportPayload)
  );

  // Signed-in user can read /app_config/support (get only, not list)
  await assertSucceeds(aliceDb.collection("app_config").doc("support").get());
  await assertFails(aliceDb.collection("app_config").get());

  // Admin can update support config preserving createdAt
  await assertSucceeds(
    adminDb.collection("app_config").doc("support").update({
      adminPhone: "01811223344",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
});

// 3. USER PROFILE & PIN SECURITY
test("User can create and update own profile; cannot self-approve PIN reset or read another user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const created = pastDate(10000);
  const validProfile = {
    userId: ALICE_UID,
    fullName: "রহিম উদ্দিন",
    mobileNumber: "01712345678",
    accountType: "JOB",
    monthlyBudget: 30000,
    pinHash: SAMPLE_HASH,
    pinSalt: SAMPLE_SALT,
    pinResetApproved: false,
    createdAt: created,
    updatedAt: created,
  };

  // Ghost field rejected (Shadow Update test)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set({ ...validProfile, role: "admin" })
  );

  // Valid create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile)
  );

  // Bob cannot read or modify Alice's PII profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ fullName: "Hacked", updatedAt: pastDate(1000) })
  );

  // Alice can update budget and account type
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountType: "BUSINESS",
      monthlyBudget: 45000,
      updatedAt: pastDate(2000),
    })
  );

  // Alice cannot self-set pinResetApproved = true
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pinResetApproved: true,
      updatedAt: pastDate(1500),
    })
  );

  // Admin can approve PIN reset (clearing pinHash)
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      pinHash: "",
      pinResetApproved: true,
      updatedAt: pastDate(1000),
    })
  );

  // Alice can now set a new 6-digit PIN hash & clear pinResetApproved back to false
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pinHash: "b".repeat(64),
      pinSalt: "fedcba0987654321fedcba0987654321",
      pinResetApproved: false,
      updatedAt: pastDate(500),
    })
  );
});

// 4. TRANSACTIONS SUBCOLLECTION (6-MONTH LEDGER & SOFT DELETE)
test("Owner can CRUD own transactions, soft-delete and restore; Bob is strictly denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  const txPayload = {
    userId: ALICE_UID,
    type: "EXPENSE",
    bucket: "DAILY",
    category: "BAZAR",
    amount: 8000,
    note: "আজকের বাজার ও খুচরা খরচ",
    monthKey: "2026-12",
    entryDateMillis: Date.now() - 5000,
    deleted: false,
    createdAt: created,
    updatedAt: created,
  };

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_bad_id")
      .set({ ...txPayload, id: "tx_bad_id" })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_future")
      .set({ ...txPayload, createdAt: new Date(Date.now() + 60000) })
  );

  // Valid create succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .set(txPayload)
  );

  // Owner subcollection list query succeeds (no existing() crash even if empty)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Cross-user list and read fail
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .get()
  );

  // Owner updates amount and note
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .update({
        amount: 7500,
        note: "সংশোধিত বাজার খরচ",
        updatedAt: pastDate(3000),
      })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .update({
        createdAt: pastDate(500),
        updatedAt: pastDate(500),
      })
  );

  // Owner soft-deletes transaction to recovery bin and restores it
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .update({
        deleted: true,
        updatedAt: pastDate(2000),
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .update({
        deleted: false,
        updatedAt: pastDate(1000),
      })
  );
});

// 5. RECOVERY REQUESTS (QUERY ALIGNMENT & ADMIN RESOLUTION)
test("User can create and list own recovery requests; unfiltered list fails; Admin can list and resolve all", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const created = pastDate(8000);
  const reqPayload = {
    userId: ALICE_UID,
    userName: "রহিম উদ্দিন",
    mobileNumber: "01712345678",
    requestType: "PIN_RESET",
    message: "আমি আমার ৬ সংখ্যার পিন ভুলে গেছি, রিসেট করে দিন।",
    status: "PENDING",
    adminNote: "",
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb.collection("recovery_requests").doc("req_1").set(reqPayload)
  );

  // Filtered query matching Kotlin repository succeeds
  await assertSucceeds(
    aliceDb
      .collection("recovery_requests")
      .where("userId", "==", ALICE_UID)
      .get()
  );

  // Unfiltered list by normal user MUST fail
  await assertFails(aliceDb.collection("recovery_requests").get());

  // Bob cannot query or read Alice's request
  await assertFails(
    bobDb.collection("recovery_requests").doc("req_1").get()
  );

  // Alice cannot self-resolve her own request
  await assertFails(
    aliceDb.collection("recovery_requests").doc("req_1").update({
      status: "RESOLVED",
      adminNote: "Self approved",
      updatedAt: pastDate(1000),
    })
  );

  // Verified Admin can list all requests and resolve Alice's request
  await assertSucceeds(adminDb.collection("recovery_requests").get());
  await assertSucceeds(
    adminDb.collection("recovery_requests").doc("req_1").update({
      status: "RESOLVED",
      adminNote: "আপনার পিন রিসেট অনুমোদন করা হয়েছে।",
      updatedAt: pastDate(1000),
    })
  );
});
