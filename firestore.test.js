const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated user cannot read or write users or scans", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Alice",
      email: "alice@example.com",
      provider: "password",
      createdAt: now,
      lastLoginAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("scans").get()
  );
});

test("Authenticated owner can create, read, update, and delete own users/{uid} profile while preserving createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const later = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Alice Rivera",
      email: "alice@example.com",
      provider: "password",
      username: "alicerivera",
      bio: "Explorer",
      memberSince: "2026",
      planLabel: "MultiScan Member",
      createdAt: created,
      lastLoginAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update on login and profile edit preserves createdAt and uid
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice M. Rivera",
      lastLoginAt: later,
      updatedAt: later,
    })
  );

  // Reject mutating createdAt or uid
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: later,
      updatedAt: later,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      uid: BOB_UID,
      updatedAt: later,
    })
  );

  // Reject shadow/ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: later,
    })
  );

  // Reject future timestamps
  await assertFails(
    aliceDb.collection("users").doc("alice_future").set({
      uid: "alice_future",
      fullName: "Future",
      email: "f@example.com",
      provider: "password",
      createdAt: new Date(Date.now() + 60000),
      lastLoginAt: later,
      updatedAt: later,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Cross-user isolation on users/{uid} and users/{uid}/scans/{scanId}", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      fullName: "Bob",
      email: "bob@example.com",
      provider: "google.com",
      createdAt: now,
      lastLoginAt: now,
      updatedAt: now,
    })
  );

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("scans").get()
  );
});

test("Authenticated owner can create, list, update, and delete scans under users/{uid}/scans/{scanId}", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const later = new Date(Date.now() - 1000);
  const scanRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("scans")
    .doc("scan_101");

  await assertSucceeds(
    scanRef.set({
      userId: ALICE_UID,
      title: "Monstera Plant",
      dayLabel: "Today",
      timeLabel: "09:30 AM",
      categorySummary: "Plant",
      objectCount: 1,
      averageConfidence: 94,
      savedToHistory: true,
      hasBookmarkedObject: false,
      imageRef: "file:///data/user/0/app/files/scan_images/scan_101.jpg",
      objects: [
        {
          objectId: "obj_1",
          name: "Monstera Deliciosa",
          subtitle: "Swiss cheese plant",
          category: "PLANT",
          confidencePercent: 94,
          aboutText: "Tropical indoor climbing plant.",
          tipText: "Bright indirect light.",
          bookmarked: false,
          factSectionTitle: "Key Facts",
          servingNote: "",
          facts: [{ label: "Light", value: "Indirect" }],
        },
      ],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scans").get()
  );

  await assertSucceeds(
    scanRef.update({
      hasBookmarkedObject: true,
      updatedAt: later,
    })
  );

  // Reject mutating immutable userId or createdAt or adding extra @DocumentId 'id'
  await assertFails(
    scanRef.update({
      userId: BOB_UID,
      updatedAt: later,
    })
  );
  await assertFails(
    scanRef.update({
      createdAt: later,
      updatedAt: later,
    })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("scans")
      .doc("scan_102")
      .set({
        id: "scan_102",
        userId: ALICE_UID,
        title: "Invalid ID Field",
        dayLabel: "Today",
        timeLabel: "09:35 AM",
        categorySummary: "Food",
        objectCount: 0,
        averageConfidence: 0,
        savedToHistory: true,
        hasBookmarkedObject: false,
        objects: [],
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(scanRef.delete());
});
