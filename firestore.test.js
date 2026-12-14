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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rogue",
      region: "IN",
      coins: 100,
      totalXp: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("scores").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("redemptions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("unlocked_items").get());
});

test("UserProfile: owner can create and partially update; cross-user and invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create (matches Kotlin toCreateMap without null keys)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aayush",
      email: "aayush@example.com",
      region: "IN",
      coins: 100,
      totalXp: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update (region switch to Nepal + coins/xp update)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      region: "NP",
      coins: 600,
      totalXp: 250,
      selectedFrameId: "frame_crimson_crown",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject user list scraping
  await assertFails(aliceDb.collection("users").get());

  // Reject invalid region, negative coins, future timestamp, ghost field, and createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      region: "US",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: -50,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("GameScore: owner create, partial update, list query succeed; cross-user and extra ID field fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scores").doc("fire_striker").set({
      userId: ALICE_UID,
      gameId: "fire_striker",
      gameTitle: "Fire Striker 4K",
      bestScore: 420,
      gamesPlayed: 1,
      coinsEarned: 42,
      createdAt: created,
      lastPlayedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scores").doc("fire_striker").update({
      gameTitle: "Fire Striker 4K",
      bestScore: 890,
      gamesPlayed: 2,
      coinsEarned: 131,
      lastPlayedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("scores").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("scores").get());

  // Reject `@DocumentId` "id" field pollution
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scores").doc("crimson_drift").set({
      id: "crimson_drift",
      userId: ALICE_UID,
      gameId: "crimson_drift",
      gameTitle: "Crimson Drift",
      bestScore: 100,
      gamesPlayed: 1,
      coinsEarned: 10,
      createdAt: created,
      lastPlayedAt: created,
    })
  );
});

test("Redemptions & UnlockedItems: immutable once created; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const redemptionRef = aliceDb.collection("users").doc(ALICE_UID).collection("redemptions").doc("IN-FIRE-500");
  await assertSucceeds(
    redemptionRef.set({
      userId: ALICE_UID,
      code: "IN-FIRE-500",
      region: "IN",
      rewardTitle: "India Fire Starter Pack",
      serviceTag: "In-App Coins",
      coinsAwarded: 500,
      redeemedAt: now,
    })
  );
  await assertFails(redemptionRef.update({ coinsAwarded: 9999 }));
  await assertFails(redemptionRef.delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("redemptions").get());

  const itemRef = aliceDb.collection("users").doc(ALICE_UID).collection("unlocked_items").doc("vip_fire_pass");
  await assertSucceeds(
    itemRef.set({
      userId: ALICE_UID,
      itemId: "vip_fire_pass",
      title: "Fire Esports VIP Pass",
      category: "VIP",
      costCoins: 400,
      unlockedAt: now,
    })
  );
  await assertFails(itemRef.update({ costCoins: 0 }));
  await assertFails(itemRef.delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("unlocked_items").get());
});
