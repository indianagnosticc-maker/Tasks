const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_host_123";
const BOB_UID = "bob_friend_456";
const EVE_UID = "eve_intruder_789";
const ROOM_CODE = "STAR42";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function makeRoomPayload(hostUid, created = pastDate(5000)) {
  return {
    hostUid,
    memberUids: [hostUid],
    taskIds: ["task_1", "task_2"],
    hostName: "You",
    guestName: "Friend",
    hostCompletedCount: 0,
    guestCompletedCount: 0,
    totalTaskGoal: 5,
    rewardStars: 50,
    rewardClaimed: false,
    collectedCoins: [],
    hostPosX: 0.285,
    hostPosY: 0.775,
    guestPosX: 0.36,
    guestPosY: 0.775,
    status: "waiting",
    createdAt: created,
    updatedAt: created,
  };
}

function makeTaskPayload(roomId, hostUid, memberUids, title, sortOrder = 0, created = pastDate(5000)) {
  return {
    roomId,
    hostUid,
    memberUids,
    title,
    starReward: 10,
    sortOrder,
    bonusLocked: false,
    completedByHost: false,
    completedByGuest: false,
    createdAt: created,
    updatedAt: created,
  };
}

function makeUserPayload(uid, activeRoomId = ROOM_CODE, created = pastDate(5000)) {
  return {
    userId: uid,
    displayName: "You",
    activeRoomId,
    totalStars: 0,
    questsCompleted: 0,
    soundEnabled: true,
    createdAt: created,
    updatedAt: created,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write users, rooms, or tasks", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("rooms").doc(ROOM_CODE).get());
  await assertFails(unauth.collection("rooms").doc(ROOM_CODE).set(makeRoomPayload(ALICE_UID)));
  await assertFails(unauth.collection("rooms").get());
  await assertFails(
    unauth.collection("rooms").doc(ROOM_CODE).collection("tasks").doc("task_1").get()
  );
});

test("User profile: owner create/update succeeds; cross-user & ghost fields rejected", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());

  // Partial update soundEnabled & totalStars
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      soundEnabled: false,
      totalStars: 25,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject ghost/shadow field (including @DocumentId 'id')
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID),
      id: BOB_UID,
    })
  );

  // Reject future timestamp
  await assertFails(
    bob.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, ROOM_CODE, new Date(Date.now() + 60000)))
  );

  // Reject cross-user read/write
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ totalStars: 9999, updatedAt: pastDate(500) }));
});

test("Atomic room + default tasks creation & solo Pass-and-Play updates succeed", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(8000);
  const batch = alice.batch();
  const roomRef = alice.collection("rooms").doc(ROOM_CODE);

  batch.set(roomRef, makeRoomPayload(ALICE_UID, created));
  batch.set(
    roomRef.collection("tasks").doc("task_1"),
    makeTaskPayload(ROOM_CODE, ALICE_UID, [ALICE_UID], "Study for 30 mins", 0, created)
  );
  batch.set(
    roomRef.collection("tasks").doc("task_2"),
    makeTaskPayload(ROOM_CODE, ALICE_UID, [ALICE_UID], "Drink water", 1, created)
  );
  await assertSucceeds(batch.commit());

  // Scoped Kotlin list query succeeds; unfiltered query fails
  await assertSucceeds(
    roomRef.collection("tasks").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(roomRef.collection("tasks").get());

  // Solo host toggles P1 and P2 in Pass & Play
  await assertSucceeds(
    roomRef.collection("tasks").doc("task_1").update({
      completedByHost: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    roomRef.collection("tasks").doc("task_1").update({
      completedByGuest: true,
      updatedAt: pastDate(900),
    })
  );
  await assertSucceeds(
    roomRef.update({
      hostCompletedCount: 1,
      guestCompletedCount: 1,
      collectedCoins: ["coin_0"],
      hostPosX: 0.45,
      hostPosY: 0.695,
      updatedAt: pastDate(800),
    })
  );

  // Reject invalid room code format
  await assertFails(alice.collection("rooms").doc("bad-id!").set(makeRoomPayload(ALICE_UID)));

  // Reject value poisoning (out-of-bounds coord)
  await assertFails(
    roomRef.update({
      hostPosX: 1.5,
      updatedAt: pastDate(500),
    })
  );

  // Reject shadow field
  await assertFails(
    roomRef.update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Atomic guest join batch syncs memberUids, isolates roles, and blocks 3rd user", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();

  const created = pastDate(10000);
  const setupBatch = alice.batch();
  const aliceRoomRef = alice.collection("rooms").doc(ROOM_CODE);
  setupBatch.set(aliceRoomRef, makeRoomPayload(ALICE_UID, created));
  setupBatch.set(
    aliceRoomRef.collection("tasks").doc("task_1"),
    makeTaskPayload(ROOM_CODE, ALICE_UID, [ALICE_UID], "Study for 30 mins", 0, created)
  );
  setupBatch.set(
    aliceRoomRef.collection("tasks").doc("task_2"),
    makeTaskPayload(ROOM_CODE, ALICE_UID, [ALICE_UID], "Drink water", 1, created)
  );
  await assertSucceeds(setupBatch.commit());

  // Bob cannot read Alice's task directly or run an unfiltered list query before joining
  await assertFails(bob.collection("rooms").doc(ROOM_CODE).collection("tasks").doc("task_1").get());
  await assertFails(bob.collection("rooms").doc(ROOM_CODE).collection("tasks").get());
  const emptySnap = await assertSucceeds(
    bob.collection("rooms").doc(ROOM_CODE).collection("tasks").where("memberUids", "array-contains", BOB_UID).get()
  );
  if (!emptySnap.empty) {
    throw new Error("Expected 0 tasks returned to non-member Bob");
  }

  // Bob inspects open waiting room via exact 6-char code
  await assertSucceeds(bob.collection("rooms").doc(ROOM_CODE).get());

  // Bob executes atomic join batch (mirroring QuestRepository.joinRoomByCode)
  const bobRoomRef = bob.collection("rooms").doc(ROOM_CODE);
  const joinBatch = bob.batch();
  const now = pastDate(2000);
  joinBatch.update(bobRoomRef, {
    guestUid: BOB_UID,
    guestName: "Bob",
    memberUids: [ALICE_UID, BOB_UID],
    status: "active",
    updatedAt: now,
  });
  joinBatch.update(bobRoomRef.collection("tasks").doc("task_1"), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: now,
  });
  joinBatch.update(bobRoomRef.collection("tasks").doc("task_2"), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: now,
  });
  await assertSucceeds(joinBatch.commit());

  // Bob can now query tasks & toggle ONLY completedByGuest
  await assertSucceeds(
    bobRoomRef.collection("tasks").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobRoomRef.collection("tasks").doc("task_1").update({
      completedByGuest: true,
      updatedAt: pastDate(1000),
    })
  );
  // Bob CANNOT toggle host's completion or edit title
  await assertFails(
    bobRoomRef.collection("tasks").doc("task_1").update({
      completedByHost: true,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    bobRoomRef.collection("tasks").doc("task_1").update({
      title: "Hijacked",
      updatedAt: pastDate(900),
    })
  );
  // Bob CANNOT mutate hostPosX
  await assertFails(
    bobRoomRef.update({
      hostPosX: 0.9,
      updatedAt: pastDate(900),
    })
  );

  // Eve (3rd party) cannot read active full room or join or read tasks
  await assertFails(eve.collection("rooms").doc(ROOM_CODE).get());
  await assertFails(
    eve.collection("rooms").doc(ROOM_CODE).collection("tasks").doc("task_1").get()
  );
  await assertFails(
    eve.collection("rooms").doc(ROOM_CODE).update({
      guestUid: EVE_UID,
      memberUids: [ALICE_UID, EVE_UID],
      status: "active",
      updatedAt: pastDate(500),
    })
  );
});

test("Terminal state locking prevents double-claim but allows host reset for new day", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const roomRef = alice.collection("rooms").doc(ROOM_CODE);
  await assertSucceeds(roomRef.set(makeRoomPayload(ALICE_UID, pastDate(5000))));

  // Claim +50 reward & move to terminal 'completed'
  await assertSucceeds(
    roomRef.update({
      rewardClaimed: true,
      status: "completed",
      updatedAt: pastDate(2000),
    })
  );

  // Regular updates blocked while completed
  await assertFails(
    roomRef.update({
      hostCompletedCount: 3,
      updatedAt: pastDate(1000),
    })
  );

  // Host reset action allowed from completed state
  await assertSucceeds(
    roomRef.update({
      hostCompletedCount: 0,
      guestCompletedCount: 0,
      collectedCoins: [],
      hostPosX: 0.285,
      hostPosY: 0.775,
      guestPosX: 0.36,
      guestPosY: 0.775,
      rewardClaimed: false,
      status: "waiting",
      updatedAt: pastDate(500),
    })
  );
});
