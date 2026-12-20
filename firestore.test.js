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

test("Unauthenticated users cannot read or write playlists or favorites", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(db.collection(`users/${ALICE_UID}/playlists`).get());
  await assertFails(
    db.collection(`users/${ALICE_UID}/playlists`).doc("pl_1").set({
      userId: ALICE_UID,
      name: "Night Vibes",
      description: "Late night",
      mood: "Chill",
      language: "English",
      trackIds: ["t1"],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(db.collection(`users/${ALICE_UID}/favorites`).get());
});

test("Owner can create, update, list, and delete playlists", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/playlists`).doc("pl_01").set({
      userId: ALICE_UID,
      name: "Midnight Glass",
      description: "Rainy electronic & lo-fi",
      mood: "Midnight",
      language: "Multi-language",
      trackIds: ["itunes_123", "local_456"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // List matches Kotlin repository query
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/playlists`).get());

  // Partial update preserves createdAt and userId
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/playlists`).doc("pl_01").update({
      name: "Midnight Glass Vol 2",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/playlists`).doc("pl_02").set({
      id: "pl_02",
      userId: ALICE_UID,
      name: "Bad",
      description: "",
      mood: "Chill",
      language: "English",
      trackIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/playlists`).doc("pl_03").set({
      userId: ALICE_UID,
      name: "Future",
      description: "",
      mood: "Chill",
      language: "English",
      trackIds: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/playlists`).doc("pl_01").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/playlists`).doc("pl_01").delete()
  );
});

test("Cross-user access to playlists and favorites is denied", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection(`users/${BOB_UID}/playlists`).doc("bob_pl").set({
      userId: BOB_UID,
      name: "Bob Mix",
      description: "Private",
      mood: "Focus",
      language: "Hindi",
      trackIds: [],
      createdAt: past,
      updatedAt: past,
    });
    await ctx.firestore().collection(`users/${BOB_UID}/favorites`).doc("fav_1").set({
      userId: BOB_UID,
      title: "Song",
      artist: "Artist",
      album: "Album",
      language: "Hindi",
      artworkUrl: "",
      previewUrl: "",
      sourceType: "ITUNES_PREVIEW",
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/playlists`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/playlists`).doc("bob_pl").get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/favorites`).doc("fav_1").get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/playlists`).doc("bob_pl").update({
      name: "Hijack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage favorites and invalid sourceType is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/favorites`).doc("itunes_999").set({
      userId: ALICE_UID,
      title: "Blinding Lights",
      artist: "The Weeknd",
      album: "After Hours",
      language: "English",
      artworkUrl: "https://example.com/art.jpg",
      previewUrl: "https://example.com/preview.m4a",
      sourceType: "ITUNES_PREVIEW",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/favorites`).doc("audius_42").set({
      userId: ALICE_UID,
      title: "Midnight Echoes",
      artist: "Independent Artist",
      album: "",
      language: "English",
      artworkUrl: "https://example.com/art2.jpg",
      previewUrl: "https://api.audius.co/v1/tracks/42/stream?app_name=SevenMuse",
      sourceType: "AUDIUS_FULL",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/favorites`).get());

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/favorites`).doc("bad_source").set({
      userId: ALICE_UID,
      title: "Invalid",
      artist: "Artist",
      album: "",
      language: "English",
      artworkUrl: "",
      previewUrl: "",
      sourceType: "PIRATED_MP3",
      createdAt: past,
      updatedAt: past,
    })
  );
});
