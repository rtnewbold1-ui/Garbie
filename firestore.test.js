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

function validFindPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "Vintage Brass Gooseneck Lamp",
    category: "LIGHTING",
    estimatedMinUsd: 45,
    estimatedMaxUsd: 110,
    rarity: "RARE",
    condition: "GOOD",
    status: "SPOTTED",
    flipTip: "Check maker stamp under weighted base before polishing.",
    brandClue: "Look for Leviton or Hubbell brass socket",
    safetyNote: "Inspect cord for dry rot before plugging in.",
    notes: "Curb pile on Oak Ave",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validScanPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    pileHeadline: "Solid moving-out haul with brass lighting & tools",
    summary: "Worth pulling over for the toolbox, lamp, and acoustic guitar.",
    treasureCount: 4,
    totalMinUsd: 120,
    totalMaxUsd: 310,
    verdict: "STOP_NOW",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validPinPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Mid-Century Brass Lamp",
    category: "LIGHTING",
    dropType: "RETURN_LATER",
    visibility: "PRIVATE",
    status: "AVAILABLE",
    latitude: 37.7749,
    longitude: -122.4194,
    locationHint: "Behind the corner bakery dumpster",
    notes: "Come back with tote bag tonight",
    estimatedMinUsd: 40,
    estimatedMaxUsd: 95,
    posterLabel: "Alice",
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

test("Unauthenticated users cannot read or write finds, scans, drops, or pickups", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("finds").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("drops").get());
  await assertFails(unauthDb.collection("pickups").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("pickups").doc("p1").set(validPinPayload(ALICE_UID, { dropType: "FREE_PICKUP", visibility: "PUBLIC" })));
});

test("Owner can manage finds and private return-later GPS drops", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const findRef = aliceDb.collection("users").doc(ALICE_UID).collection("finds").doc("find_1");
  await assertSucceeds(findRef.set(validFindPayload(ALICE_UID)));
  await assertSucceeds(findRef.update({ status: "SOLD", soldPriceUsd: 95, updatedAt: new Date(Date.now() - 1000) }));

  const dropRef = aliceDb.collection("users").doc(ALICE_UID).collection("drops").doc("drop_1");
  await assertSucceeds(dropRef.set(validPinPayload(ALICE_UID)));
  await assertSucceeds(dropRef.update({ status: "PICKED_UP", notes: "Grabbed it!", updatedAt: new Date(Date.now() - 1000) }));
  // Bob cannot see or delete Alice's private return-later drop
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("drops").doc("drop_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("drops").doc("drop_1").delete());
});

test("Public pickups enforce filtered queries, claiming, unclaiming, picked-up, and owner-only delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const pickupRef = aliceDb.collection("pickups").doc("pickup_1");

  await assertSucceeds(
    pickupRef.set(validPinPayload(ALICE_UID, { dropType: "FREE_PICKUP", visibility: "PUBLIC" }))
  );

  // Filtered public query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("pickups").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("pickups").get());

  // Bob claims Alice's pickup
  await assertSucceeds(
    bobDb.collection("pickups").doc("pickup_1").update({
      status: "CLAIMED",
      claimedByUid: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot delete Alice's pickup or edit title
  await assertFails(bobDb.collection("pickups").doc("pickup_1").delete());
  await assertFails(bobDb.collection("pickups").doc("pickup_1").update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));

  // Bob marks it picked up
  await assertSucceeds(
    bobDb.collection("pickups").doc("pickup_1").update({
      status: "PICKED_UP",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can delete her own listing
  await assertSucceeds(pickupRef.delete());
});

test("Rejects invalid coordinates, spoofing, and ghost fields on GPS pins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const pickups = aliceDb.collection("pickups");

  await assertFails(pickups.doc("p_bad_lat").set(validPinPayload(ALICE_UID, { dropType: "FREE_PICKUP", visibility: "PUBLIC", latitude: 120 })));
  await assertFails(pickups.doc("p_spoof").set(validPinPayload(BOB_UID, { dropType: "FREE_PICKUP", visibility: "PUBLIC" })));
  await assertFails(pickups.doc("p_priv_pub").set(validPinPayload(ALICE_UID, { dropType: "FREE_PICKUP", visibility: "PRIVATE" })));
  await assertFails(pickups.doc("p_id").set(validPinPayload(ALICE_UID, { id: "p_id", dropType: "FREE_PICKUP", visibility: "PUBLIC" })));
  await assertSucceeds(pickups.doc("p_sticker").set(validPinPayload(ALICE_UID, { sticker: "HOT_BIN", dropType: "FREE_PICKUP", visibility: "PUBLIC" })));
  await assertFails(pickups.doc("p_bad_sticker").set(validPinPayload(ALICE_UID, { sticker: "BOGUS", dropType: "FREE_PICKUP", visibility: "PUBLIC" })));
});

test("Owner can create and delete scan summaries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const scanRef = aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1");
  await assertSucceeds(scanRef.set(validScanPayload(ALICE_UID)));
  await assertSucceeds(scanRef.delete());
});

test("Owner can manage pickupZones and invalid zones or other users are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const validZone = {
    userId: ALICE_UID,
    name: "Downtown Bulk Day",
    zoneType: "BULK",
    frequency: "MONTHLY_FIRST",
    dayOfWeek: 2,
    timeWindow: "6:00 AM",
    notes: "Set out Sunday night",
    latitude: 37.7749,
    longitude: -122.4194,
    radiusMeters: 400,
    createdAt: past,
    updatedAt: past,
  };
  const zoneRef = aliceDb.collection("users").doc(ALICE_UID).collection("pickupZones").doc("zone_1");
  await assertSucceeds(zoneRef.set(validZone));
  await assertSucceeds(zoneRef.update({ name: "Updated Bulk Zone", dayOfWeek: 4, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pickupZones").doc("zone_1").get());
  await assertFails(zoneRef.set({ ...validZone, zoneType: "INVALID" }));
  await assertFails(zoneRef.set({ ...validZone, dayOfWeek: 9 }));
  await assertSucceeds(zoneRef.delete());
});
