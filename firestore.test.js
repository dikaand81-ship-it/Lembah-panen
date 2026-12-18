const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_farmer_01";
const BOB_UID = "bob_farmer_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validFarmSavePayload(uid, createdDate, updatedDate) {
  return {
    userId: uid,
    farmerName: "Raka",
    gender: "BOY",
    hairStyle: 1,
    hairColorIndex: 2,
    skinToneIndex: 1,
    outfitColorIndex: 0,
    hatStyle: 1,
    day: 5,
    season: "SEMI",
    minuteOfDay: 420,
    weather: "CERAH",
    gold: 1200,
    energy: 130,
    maxEnergy: 130,
    waterLevel: 100,
    playerX: 780.5,
    playerY: 640.0,
    inventory: { seed_turnip: 6, wood: 12, copper_ore: 4 },
    plots: [
      { col: 0, row: 0, tilled: true, moisture: 0.8, cropId: "turnip", stage: 1, growth: 0.3, health: 1.0 }
    ],
    animals: [
      { animalId: "cow_1", type: "COW", name: "Moli", x: 1520.0, y: 980.0, hunger: 0.8, affection: 1, fedToday: false, pettedToday: false, hasProduct: false, ageDays: 1 }
    ],
    npcHearts: { bima: 8, tari: 42 },
    totalEarned: 1500,
    cropsHarvested: 12,
    dishesCooked: 2,
    characterCreated: true,
    houseLevel: 2,
    barnLevel: 2,
    ownedFurniture: ["rug_flower", "fireplace_stone"],
    toolLevels: { HOE: 2, WATERING_CAN: 2, AXE: 1, PICKAXE: 2 },
    completedQuestIds: ["q_bima_turnip_d5"],
    festivalWins: 1,
    lastFestivalDayAttended: 5,
    spouseNpcId: "tari",
    createdAt: createdDate,
    updatedAt: updatedDate,
  };
}

function validVillageBoardPayload(uid, createdDate, updatedDate) {
  return {
    userId: uid,
    farmerName: "Raka",
    gender: "BOY",
    day: 5,
    season: "SEMI",
    gold: 1250,
    animalsCount: 3,
    cropsHarvested: 14,
    publicListing: true,
    houseLevel: 2,
    barnLevel: 2,
    furnitureCount: 2,
    plantedCount: 18,
    spouseName: "Tari",
    topCrops: ["turnip", "carrot", "strawberry"],
    createdAt: createdDate,
    updatedAt: updatedDate,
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

test("Unauthenticated user cannot read or write farmSaves, villageBoard, or farmVisits", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("farmSaves").doc("main").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("farmSaves").doc("main").set(validFarmSavePayload(ALICE_UID, now, now))
  );
  await assertFails(unauthDb.collection("villageBoard").where("publicListing", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("farmVisits").get());
});

test("Authenticated owner can create, read, and update expanded farmSave; rejects invalid fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const saveRef = aliceDb.collection("users").doc(ALICE_UID).collection("farmSaves").doc("main");

  await assertSucceeds(saveRef.set(validFarmSavePayload(ALICE_UID, created, created)));
  await assertSucceeds(saveRef.get());

  await assertSucceeds(
    saveRef.update({
      gold: 1840,
      houseLevel: 3,
      toolLevels: { HOE: 3, WATERING_CAN: 2, AXE: 2, PICKAXE: 2 },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-bounds houseLevel
  await assertFails(
    saveRef.update({
      houseLevel: 9,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    saveRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user farmSave isolation enforced", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("farmSaves").doc("main").set(
      validFarmSavePayload(BOB_UID, created, created)
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("farmSaves").doc("main").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("farmSaves").doc("main").update({ gold: 0, updatedAt: new Date(Date.now() - 500) })
  );
});

test("VillageBoard enforces owner writes and filtered public query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("villageBoard").doc(ALICE_UID).set(validVillageBoardPayload(ALICE_UID, created, created))
  );

  await assertSucceeds(
    aliceDb.collection("villageBoard").doc(ALICE_UID).update({
      gold: 2100,
      houseLevel: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(bobDb.collection("villageBoard").where("publicListing", "==", true).get());
  await assertFails(bobDb.collection("villageBoard").get());
  await assertFails(
    bobDb.collection("villageBoard").doc(ALICE_UID).update({ gold: 0, updatedAt: new Date(Date.now() - 500) })
  );
});

test("Online Co-op farmVisits allows friend watering/gifts and enforces host-only reading & claiming", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Bob visits Alice's farm and waters her crops / sends a gift
  const visitRefBob = bobDb.collection("users").doc(ALICE_UID).collection("farmVisits").doc("visit_01");
  await assertSucceeds(
    visitRefBob.set({
      visitorUid: BOB_UID,
      visitorName: "Budi",
      actionType: "GIFT",
      giftItemId: "strawberry",
      giftQty: 1,
      claimed: false,
      createdAt: now,
    })
  );

  // Bob cannot read Alice's private visits mailbox
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("farmVisits").get());

  // Bob cannot spoof Alice's UID or self-visit his own farm
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("farmVisits").doc("self_visit").set({
      visitorUid: BOB_UID,
      visitorName: "Budi",
      actionType: "WATER_HELP",
      giftItemId: "",
      giftQty: 0,
      claimed: false,
      createdAt: now,
    })
  );

  // Alice can read her incoming visits and mark claimed = true
  const visitRefAlice = aliceDb.collection("users").doc(ALICE_UID).collection("farmVisits").doc("visit_01");
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("farmVisits").get());
  await assertSucceeds(visitRefAlice.update({ claimed: true }));

  // Alice cannot alter visitorName while claiming
  await assertFails(visitRefAlice.update({ visitorName: "Fake" }));
});
