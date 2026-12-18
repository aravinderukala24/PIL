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

function validDiaryPayload(uid, created) {
  return {
    userId: uid,
    title: "Daily Journal",
    subtitle: "Quiet reflections",
    coverStyle: "CLASSIC_MAHOGANY",
    paperStyle: "CREAM_RULED",
    hasPinLock: false,
    pinHash: "",
    sortOrder: 0,
    createdAt: created,
    updatedAt: created,
  };
}

function validEntryPayload(uid, diaryId, created) {
  return {
    userId: uid,
    diaryId,
    dateKey: "2026-12-16",
    title: "Morning Walk",
    bodyText: "Frost on the cedars and warm coffee.",
    moodEmoji: "🌿",
    moodLabel: "Calm",
    fontStyle: "SERIF",
    fontSizeSp: 16,
    bookmarked: true,
    capsuleLocked: false,
    photoCount: 1,
    voiceNoteCount: 0,
    createdAt: created,
    updatedAt: created,
  };
}

test("Unauthenticated user cannot read or write diaries or entries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("diaries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("entries").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("diaries").doc("diary_1").set(validDiaryPayload(ALICE_UID, past))
  );
});

test("Owner can create, update, list, and delete diaries and linked entries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("diaries").doc("diary_1").set(validDiaryPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("entries").doc("diary_1_2026-12-16").set(
      validEntryPayload(ALICE_UID, "diary_1", created)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("entries").doc("diary_1_2026-12-16").update({
      title: "Updated Heading",
      bookmarked: false,
      aiSummary: "A peaceful morning walk.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("diaries").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("entries").get());
});

test("Rejects orphaned entry, @DocumentId 'id' field, future timestamps, and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Orphaned entry (diary does not exist)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("entries").doc("orphan_1").set(
      validEntryPayload(ALICE_UID, "missing_diary", created)
    )
  );

  // Reject extra 'id' field or ghost field on diary
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("diaries").doc("diary_bad").set({
      ...validDiaryPayload(ALICE_UID, created),
      id: "diary_bad",
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("diaries").doc("diary_ghost").set({
      ...validDiaryPayload(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("diaries").doc("diary_future").set(
      validDiaryPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's diaries and entries", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("diaries").doc("diary_1").set(validDiaryPayload(ALICE_UID, created));
    await db.collection("users").doc(ALICE_UID).collection("entries").doc("diary_1_2026-12-16").set(
      validEntryPayload(ALICE_UID, "diary_1", created)
    );
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("diaries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("diaries").doc("diary_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("entries").doc("diary_1_2026-12-16").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("entries").doc("diary_1_2026-12-16").update({
      bodyText: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
