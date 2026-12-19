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

function validProfilePayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    creatorName: "JunkBoizFan",
    subscribers: 0,
    cash: 0,
    lifetimeViews: 0,
    pendingViews: 0,
    totalUploads: 0,
    uploadStreak: 0,
    highestSingleVideoViews: 0,
    studioTier: 0,
    cameraLevel: 1,
    micLevel: 0,
    pcLevel: 1,
    lightingLevel: 0,
    aiEditors: 0,
    autoRecordUnlocked: false,
    autoEditUnlocked: false,
    autoRecordOn: false,
    autoEditOn: false,
    rebirthCount: 0,
    collabCount: 0,
    likesReceived: 0,
    claimedQuests: [],
    dailyKey: "2026-12-19",
    dailyGamingUploads: 0,
    dailyCashEarned: 0,
    dailyStudiosLiked: 0,
    dailyClaimed: [],
    selectedCategory: "GAMING",
    viralBoostUntilMs: 0,
    trendingEventUntilMs: 0,
    diamondCrownUnlocked: false,
    avatarColorIndex: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("profiles").limit(50).get());
  await assertFails(
    unauthDb.collection("profiles").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("announcements").limit(20).get());
  await assertFails(unauthDb.collection("collabs").where("guestUserId", "==", ALICE_UID).get());
});

test("Owner can create valid profile, update progress, and query Top 50 leaderboards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const payload = validProfilePayload(ALICE_UID);

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(payload));

  // Owner partial update preserving immutable createdAt, userId, likesReceived
  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      subscribers: 1500,
      cash: 4500,
      totalUploads: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Matches GameRepository Top 50 queries
  await assertSucceeds(
    aliceDb.collection("profiles").orderBy("subscribers", "desc").limit(50).get()
  );
  await assertSucceeds(
    aliceDb.collection("profiles").orderBy("cash", "desc").limit(50).get()
  );

  // Reject unbounded list query (no limit <= 50)
  await assertFails(aliceDb.collection("profiles").get());
});

test("Rejects @DocumentId id key, ghost field, future timestamp, and self-liked inflation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).set({
      id: ALICE_UID,
      ...validProfilePayload(ALICE_UID),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).set(
      validProfilePayload(ALICE_UID, { updatedAt: new Date(Date.now() + 60000) })
    )
  );

  // Shadow ghost field rejected
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID),
      isAdmin: true,
    })
  );

  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  // Owner cannot inflate likesReceived directly
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      likesReceived: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user studio edits fail, atomic +1 like batch succeeds once", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("profiles").doc(BOB_UID).set(validProfilePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Direct cross-user tamper rejected
  await assertFails(
    aliceDb.collection("profiles").doc(BOB_UID).update({
      cash: 999999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Incrementing likesReceived WITHOUT creating StudioLike doc rejected
  await assertFails(
    aliceDb.collection("profiles").doc(BOB_UID).update({
      likesReceived: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Atomic writeBatch mirroring GameRepository.likeStudioAtomically succeeds
  const batch = aliceDb.batch();
  batch.set(
    aliceDb.collection("profiles").doc(BOB_UID).collection("likes").doc(ALICE_UID),
    {
      likerUserId: ALICE_UID,
      targetUserId: BOB_UID,
      createdAt: new Date(Date.now() - 1000),
    }
  );
  batch.update(aliceDb.collection("profiles").doc(BOB_UID), {
    likesReceived: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Duplicate like rejected
  await assertFails(
    aliceDb.collection("profiles").doc(BOB_UID).collection("likes").doc(ALICE_UID).set({
      likerUserId: ALICE_UID,
      targetUserId: BOB_UID,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Collab events and global announcements enforce ownership & schema", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("profiles").doc(BOB_UID).set(validProfilePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("collabs").doc("collab_1").set({
      guestUserId: ALICE_UID,
      guestName: "Alice",
      hostUserId: BOB_UID,
      hostName: "Bob",
      viewsBonus: 500,
      createdAt: past,
    })
  );

  // Query matching GameRepository.observeMyCollabs
  await assertSucceeds(
    aliceDb.collection("collabs").where("guestUserId", "==", ALICE_UID).limit(20).get()
  );

  // Unfiltered collab list denied
  await assertFails(aliceDb.collection("collabs").get());

  // Announcement creation & Top 20 query succeed
  await assertSucceeds(
    aliceDb.collection("announcements").doc("ann_1").set({
      userId: ALICE_UID,
      creatorName: "Alice",
      kind: "TRENDING_1",
      subscribers: 120000000,
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("announcements").orderBy("createdAt", "desc").limit(20).get()
  );
});
