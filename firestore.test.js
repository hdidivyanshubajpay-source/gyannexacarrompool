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
const BOB_UID = "bob_guest_456";
const CHARLIE_UID = "charlie_outsider_789";
const ROOM_CODE = "GN48K2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validRoomPayload(hostId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    hostId,
    hostName: "Alice",
    hostLevel: 12,
    guestId: "",
    guestName: "",
    guestLevel: 0,
    status: "WAITING",
    isPrivate: true,
    ruleStyle: "CARROM",
    arenaId: "arena_400",
    entryFee: 0,
    winReward: 500,
    currentTurn: 0,
    shotSeq: 0,
    lastShooter: -1,
    lastStrikerX: 0.5,
    lastDirX: 0.0,
    lastDirY: 0.0,
    lastPower: 0.0,
    p1Score: 0,
    p2Score: 0,
    p1WhiteCount: 0,
    p1BlackCount: 0,
    p2WhiteCount: 0,
    p2BlackCount: 0,
    p1HasQueen: false,
    p2HasQueen: false,
    pendingQueenPlayer: -1,
    winner: -2,
    discs: [{ id: 1, t: "WHITE", x: 0.5, y: 0.5, p: false, r: 0.0285, m: 1.0 }],
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write presence, leaderboard, or rooms", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("presence").where("status", "in", ["LOBBY", "MATCHMAKING", "PLAYING"]).get());
  await assertFails(unauth.collection("leaderboard").where("coins", ">=", 0).get());
  await assertFails(unauth.collection("rooms").doc(ROOM_CODE).set(validRoomPayload(ALICE_UID)));
});

test("Presence: owner writes succeed, cross-user writes fail, filtered list succeeds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("presence").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      level: 5,
      status: "LOBBY",
      updatedAt: now,
    })
  );

  // Cross-user spoof must fail
  await assertFails(
    bob.collection("presence").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Spoof",
      level: 99,
      status: "LOBBY",
      updatedAt: now,
    })
  );

  // Future timestamp must fail
  await assertFails(
    bob.collection("presence").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Bob",
      level: 5,
      status: "LOBBY",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Matches Kotlin query
  await assertSucceeds(
    bob.collection("presence").where("status", "in", ["LOBBY", "MATCHMAKING", "PLAYING"]).get()
  );
  // Unfiltered query rejected
  await assertFails(bob.collection("presence").get());
});

test("Leaderboard: owner sync succeeds, cross-user tampering fails, aligned query succeeds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      level: 10,
      coins: 5000,
      wins: 3,
      updatedAt: now,
    })
  );

  await assertFails(
    bob.collection("leaderboard").doc(ALICE_UID).update({ coins: 999999 })
  );

  await assertSucceeds(
    bob.collection("leaderboard").where("coins", ">=", 0).orderBy("coins", "desc").limit(50).get()
  );
});

test("Rooms: create, join, live shot sync, terminal lock, and chat isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Host creates room
  await assertSucceeds(
    alice.collection("rooms").doc(ROOM_CODE).set(validRoomPayload(ALICE_UID))
  );

  // Shadow field injection fails
  await assertFails(
    alice.collection("rooms").doc("BAD123").set(validRoomPayload(ALICE_UID, { adminOverride: true }))
  );

  // Matchmaking query aligned with allow list
  await assertSucceeds(
    bob.collection("rooms").where("status", "==", "WAITING").get()
  );

  // Bob joins room -> starts PLAYING for BOTH
  await assertSucceeds(
    bob.collection("rooms").doc(ROOM_CODE).update({
      guestId: BOB_UID,
      guestName: "Bob",
      guestLevel: 8,
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Outsider Charlie cannot read or update active room
  await assertFails(charlie.collection("rooms").doc(ROOM_CODE).get());
  await assertFails(
    charlie.collection("rooms").doc(ROOM_CODE).update({
      p1Score: 999,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Real-time chat works for Alice & Bob, blocked for Charlie
  const msgNow = new Date(Date.now() - 400);
  await assertSucceeds(
    alice.collection("rooms").doc(ROOM_CODE).collection("messages").doc("msg1").set({
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Good luck!",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: msgNow,
    })
  );
  await assertFails(
    charlie.collection("rooms").doc(ROOM_CODE).collection("messages").doc("msg2").set({
      senderId: CHARLIE_UID,
      senderName: "Hacker",
      text: "Hi",
      memberUids: [CHARLIE_UID, BOB_UID],
      createdAt: msgNow,
    })
  );
  await assertSucceeds(
    bob.collection("rooms").doc(ROOM_CODE).collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Host publishes shot & finishes match -> terminal lock prevents later edits
  await assertSucceeds(
    alice.collection("rooms").doc(ROOM_CODE).update({
      shotSeq: 1,
      lastShooter: 0,
      lastStrikerX: 0.5,
      lastDirX: 0.1,
      lastDirY: -0.9,
      lastPower: 0.7,
      currentTurn: 1,
      p1Score: 160,
      p2Score: 40,
      p1WhiteCount: 8,
      p1BlackCount: 0,
      p2WhiteCount: 0,
      p2BlackCount: 4,
      p1HasQueen: true,
      p2HasQueen: false,
      pendingQueenPlayer: -1,
      winner: 0,
      status: "FINISHED",
      discs: [],
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    bob.collection("rooms").doc(ROOM_CODE).update({
      winner: 1,
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
