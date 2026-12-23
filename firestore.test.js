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

function recentDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

// --- 1. Unauthenticated Denials ---
test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = recentDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("videos").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("comments").where("visibility", "==", "public").get());
  await assertFails(
    unauthDb.collection("videos").doc("vid_1").set({
      ownerId: ALICE_UID,
      creatorName: "Alice",
      creatorHandle: "alice_pk",
      caption: "Hello PakTok",
      soundTitle: "Original sound",
      mediaType: "bundled_reel",
      mediaRef: "hunza",
      visibility: "public",
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

// --- 2. User Profile Isolation & Validation ---
test("User profile: owner can create, read, and update; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = recentDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Khan",
      handle: "alice.pk",
      bio: "Travel reels",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: recentDate(1000),
    })
  );

  // Owner partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice K.",
      handle: "alice_k",
      bio: "Hunza & Lahore",
      updatedAt: recentDate(1000),
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: recentDate(500),
      updatedAt: recentDate(500),
    })
  );
});

// --- 3. User Likes & Follows Subcollections ---
test("Likes & follows subcollections are strictly owner-isolated and queryable when empty", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = recentDate();

  // Empty collection list succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("likes").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("follows").get());

  // Create like and follow matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likes").doc("reel_hunza").set({
      userId: ALICE_UID,
      videoId: "reel_hunza",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("follows").doc("hunza_lens").set({
      userId: ALICE_UID,
      creatorKey: "hunza_lens",
      creatorName: "Zainab Tariq",
      createdAt: now,
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("likes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("follows").doc("hunza_lens").delete());

  // Delete succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("likes").doc("reel_hunza").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("follows").doc("hunza_lens").delete());
});

// --- 4. Videos CRUD, Queries, Action-Based Counter Updates & Shadow-Update Rejection ---
test("Videos: public feed queries, owner edit, like/comment/share counters, and negative security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = recentDate(15000);

  // Valid create matching PakTokRepository.createVideoPost (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_pub").set({
      ownerId: ALICE_UID,
      creatorName: "Alice Khan",
      creatorHandle: "alice_pk",
      caption: "Sunset in Hunza #Pakistan",
      soundTitle: "Original sound · Alice",
      locationTag: "Hunza, GB",
      mediaType: "bundled_reel",
      mediaRef: "hunza",
      visibility: "public",
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Private video created by Alice
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_priv").set({
      ownerId: ALICE_UID,
      creatorName: "Alice Khan",
      creatorHandle: "alice_pk",
      caption: "Private draft",
      soundTitle: "Draft audio",
      mediaType: "bundled_reel",
      mediaRef: "karachi",
      visibility: "private",
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject create with extra `@DocumentId` field `id`
  await assertFails(
    aliceDb.collection("videos").doc("vid_bad_id").set({
      id: "vid_bad_id",
      ownerId: ALICE_UID,
      creatorName: "Alice",
      creatorHandle: "alice_pk",
      caption: "Bad payload",
      soundTitle: "Sound",
      mediaType: "bundled_reel",
      mediaRef: "hunza",
      visibility: "public",
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject create with future timestamp
  await assertFails(
    aliceDb.collection("videos").doc("vid_future").set({
      ownerId: ALICE_UID,
      creatorName: "Alice",
      creatorHandle: "alice_pk",
      caption: "Future timestamp",
      soundTitle: "Sound",
      mediaType: "bundled_reel",
      mediaRef: "hunza",
      visibility: "public",
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Public query matching Kotlin repository succeeds for Bob
  await assertSucceeds(bobDb.collection("videos").where("visibility", "==", "public").get());
  // Owner query matching Kotlin repository succeeds for Alice
  await assertSucceeds(aliceDb.collection("videos").where("ownerId", "==", ALICE_UID).get());
  // Unfiltered query on top-level collection fails
  await assertFails(bobDb.collection("videos").get());
  // Bob cannot read Alice's private video
  await assertFails(bobDb.collection("videos").doc("vid_priv").get());

  // Bob can like (+1), comment (+1), and share (+1) on Alice's public video
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_pub").update({
      likeCount: 1,
      updatedAt: recentDate(2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_pub").update({
      commentCount: 1,
      updatedAt: recentDate(1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_pub").update({
      shareCount: 1,
      updatedAt: recentDate(1000),
    })
  );

  // Bob cannot jump likeCount by +5 or edit caption or delete Alice's video
  await assertFails(
    bobDb.collection("videos").doc("vid_pub").update({
      likeCount: 6,
      updatedAt: recentDate(500),
    })
  );
  await assertFails(
    bobDb.collection("videos").doc("vid_pub").update({
      caption: "Defaced!",
      updatedAt: recentDate(500),
    })
  );
  await assertFails(bobDb.collection("videos").doc("vid_pub").delete());

  // Alice can edit her caption and delete her own video
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_pub").update({
      caption: "Updated Hunza sunset #Travel",
      updatedAt: recentDate(500),
    })
  );
  await assertSucceeds(aliceDb.collection("videos").doc("vid_priv").delete());
});

// --- 5. Comments CRUD & Query Alignment ---
test("Comments: public queries, valid posting, owner-only delete, and negative bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = recentDate(10000);

  await assertSucceeds(
    aliceDb.collection("comments").doc("c_1").set({
      videoId: "reel_hunza",
      ownerId: ALICE_UID,
      authorName: "Alice Khan",
      authorHandle: "alice_pk",
      text: "Incredible view of Rakaposhi!",
      visibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Matches PakTokRepository queries
  await assertSucceeds(
    bobDb.collection("comments")
      .where("videoId", "==", "reel_hunza")
      .where("visibility", "==", "public")
      .get()
  );
  await assertSucceeds(bobDb.collection("comments").where("visibility", "==", "public").get());
  // Unfiltered query denied
  await assertFails(bobDb.collection("comments").get());

  // Bob cannot delete Alice's comment or forge ownerId
  await assertFails(bobDb.collection("comments").doc("c_1").delete());
  await assertFails(
    bobDb.collection("comments").doc("c_spoof").set({
      videoId: "reel_hunza",
      ownerId: ALICE_UID,
      authorName: "Bob",
      authorHandle: "bob_pk",
      text: "Spoofed!",
      visibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice can delete her own comment
  await assertSucceeds(aliceDb.collection("comments").doc("c_1").delete());
});
