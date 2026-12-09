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

function buildProfilePayload(uid, created, updated) {
  return {
    userId: uid,
    childName: "Maya",
    ageGroup: "AGE_9_11",
    avatarEmoji: "🌿",
    dashboardTitle: "LifeBuddy",
    greetingText: "Good Morning",
    themeId: "FOREST_MINT",
    themeMode: "SYSTEM",
    fontScaleLevel: "NORMAL",
    layoutDensity: "COMFORTABLE",
    cardOrder: ["WELLNESS_RING", "HYDRATION", "ALARM", "SLEEP", "ROUTINES", "WEEKLY"],
    hiddenCards: [],
    visibleStats: ["WATER", "ROUTINES", "SLEEP", "MOVEMENT"],
    guardianPinHash: "1234",
    allowChildThemeChange: true,
    requireWaterPhoto: false,
    autoDeleteApprovedPhotos: true,
    weeklyGoalDays: 5,
    soundEffectsEnabled: true,
    positiveMessage: "Every sip and stretch helps you shine! ✨",
    familyRewardText: "Park picnic on Saturday 🧺",
    createdAt: created,
    updatedAt: updated,
  };
}

test("Unauthenticated user cannot read or write any LifeBuddy user documents", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, now, now))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("schedules").get());
});

test("Authenticated owner can create and partially update profile, schedules, routines, logs, and achievements", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, created, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeId: "OCEAN_BLUE",
      weeklyGoalDays: 6,
      updatedAt: updated,
    })
  );

  // Schedule create + partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("schedules").doc("hyd_1").set({
      userId: ALICE_UID,
      type: "HYDRATION",
      label: "Morning Water",
      message: "Time for a refreshing water break! 💧",
      hour: 10,
      minute: 0,
      weekdays: [1, 2, 3, 4, 5, 6, 7],
      enabled: true,
      snoozeMinutes: 10,
      soundType: "GENTLE_CHIME",
      vibrate: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("schedules").doc("hyd_1").update({
      hour: 10,
      minute: 30,
      updatedAt: updated,
    })
  );

  // Routine create + completion update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("task_1").set({
      userId: ALICE_UID,
      category: "MORNING",
      title: "Brush teeth",
      emoji: "🪥",
      reminderHour: 7,
      reminderMinute: 0,
      sortOrder: 0,
      enabled: true,
      completedDateKey: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("task_1").update({
      completedDateKey: "2026-11-29",
      updatedAt: updated,
    })
  );

  // Habit log create + list query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habitLogs").doc("2026-11-29").set({
      userId: ALICE_UID,
      dateKey: "2026-11-29",
      waterCompletedCount: 2,
      waterMissedCount: 0,
      morningRoutineDone: true,
      bedtimeRoutineDone: false,
      movementCount: 1,
      sleepChecklistIds: ["pajamas"],
      plannedBedtimeMinutes: 23 * 60,
      plannedWakeMinutes: 6 * 60,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habitLogs").get()
  );

  // Achievement create + unlock update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("badge_1").set({
      userId: ALICE_UID,
      title: "Hydration Hero",
      description: "Completed 5 water check-ins",
      emoji: "💧",
      targetCount: 5,
      metricType: "WATER",
      rewardNote: "Choose Friday movie",
      unlocked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("badge_1").update({
      unlocked: true,
      updatedAt: updated,
    })
  );
});

test("Security boundaries block cross-user reads/writes, ghost fields, immutable createdAt edits, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, created, created))
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("schedules").doc("hack").set({
      userId: ALICE_UID,
      type: "HYDRATION",
      label: "Hack",
      message: "",
      hour: 9,
      minute: 0,
      weekdays: [1],
      enabled: true,
      snoozeMinutes: 5,
      soundType: "GENTLE_CHIME",
      vibrate: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Ghost field & @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("schedules").doc("bad_1").set({
      id: "bad_1",
      userId: ALICE_UID,
      type: "HYDRATION",
      label: "With ID",
      message: "",
      hour: 10,
      minute: 0,
      weekdays: [1],
      enabled: true,
      snoozeMinutes: 10,
      soundType: "GENTLE_CHIME",
      vibrate: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      childName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cozy room catalog is read-only for signed-in users and user cozyRoom layouts are owner-scoped", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Unauthenticated cannot read catalog or write cozyRoom
  await assertFails(unauthDb.collection("roomCatalog").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cozyRoom").doc("main").get()
  );

  // Signed-in users can read/list catalog, but cannot write to it
  await assertSucceeds(aliceDb.collection("roomCatalog").get());
  await assertFails(
    aliceDb.collection("roomCatalog").doc("hack_chair").set({
      title: "Hacked Chair",
      emoji: "🪑",
      category: "SEATING",
      starCost: 0,
      tagline: "Free",
    })
  );

  // Owner can create & update cozyRoom layout
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cozyRoom").doc("main").set({
      userId: ALICE_UID,
      ownedItemIds: ["starter_cozy_rug", "starter_beanbag"],
      placedItems: [
        {
          instanceId: "placed_starter_rug",
          itemId: "starter_cozy_rug",
          xFraction: 0.5,
          yFraction: 0.8,
          zOrder: 0,
          flipped: false,
        },
      ],
      wallpaperId: "CREAM_PASTEL",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cozyRoom").doc("main").update({
      ownedItemIds: ["starter_cozy_rug", "starter_beanbag", "cloud_starry_canopy"],
      placedItems: [
        {
          instanceId: "placed_canopy_1",
          itemId: "cloud_starry_canopy",
          xFraction: 0.25,
          yFraction: 0.65,
          zOrder: 1,
          flipped: true,
        },
      ],
      viewMode: "VIEW_3D",
      updatedAt: updated,
    })
  );

  // Invalid viewMode rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cozyRoom").doc("main").update({
      viewMode: "VIEW_99D",
      updatedAt: updated,
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cozyRoom").doc("main").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cozyRoom").doc("main").update({
      wallpaperId: "HACKED",
      updatedAt: updated,
    })
  );

  // Out-of-bounds coordinates rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cozyRoom").doc("main").update({
      placedItems: [
        {
          instanceId: "placed_oob",
          itemId: "starter_beanbag",
          xFraction: 1.5,
          yFraction: 0.5,
          zOrder: 1,
          flipped: false,
        },
      ],
      updatedAt: updated,
    })
  );
});

test("Guardian passcode vault allows owner rotating updates and denies cross-user or malformed writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const validHash = "a".repeat(64);
  const nextHash = "b".repeat(64);

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("guardianVault").doc("passcodeState").get()
  );

  // Owner create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("guardianVault").doc("passcodeState").set({
      userId: ALICE_UID,
      recipientEmail: "munezeroboncoeur4@gmail.com",
      activeCode: "482913",
      activeCodeHash: validHash,
      rotationSequence: 1,
      lastRotationReason: "SLEEP_LOCK_START",
      lockScope: "SLEEP_LOCK",
      emailDelivered: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner post-unlock rotation update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("guardianVault").doc("passcodeState").update({
      activeCode: "917304",
      activeCodeHash: nextHash,
      rotationSequence: 2,
      lastRotationReason: "POST_UNLOCK_ROTATION",
      lockScope: "NONE",
      emailDelivered: true,
      updatedAt: updated,
    })
  );

  // Cross-user read & write rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("guardianVault").doc("passcodeState").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("guardianVault").doc("passcodeState").update({
      activeCode: "000000",
      updatedAt: updated,
    })
  );

  // Malformed code or static 4-digit PIN rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("guardianVault").doc("passcodeState").update({
      activeCode: "1234",
      updatedAt: updated,
    })
  );

  // Invalid rotation reason or extra ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("guardianVault").doc("passcodeState").update({
      lastRotationReason: "STATIC_FOREVER",
      updatedAt: updated,
    })
  );
});


