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

test("Unauthenticated user: cannot read or write bookmarks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("bm_1")
      .set({
        userId: ALICE_UID,
        title: "Wikipedia",
        url: "https://de.wikipedia.org",
        category: "Wissen",
        note: "",
        favorite: false,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Authenticated owner: Kotlin-mirrored bookmark create, partial update, favorite toggle, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const bmRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("bookmarks")
    .doc("bm_1");

  // Create without @DocumentId `id` field
  await assertSucceeds(
    bmRef.set({
      userId: ALICE_UID,
      title: "Tagesschau",
      url: "https://www.tagesschau.de",
      category: "Nachrichten",
      note: "Tägliche Nachrichten",
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin repository (.collection("users").document(uid).collection("bookmarks"))
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );

  // Partial favorite toggle (matches BookmarkRepository.toggleFavorite)
  await assertSucceeds(
    bmRef.update({
      favorite: false,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Partial edit update (matches BookmarkRepository.updateBookmark)
  await assertSucceeds(
    bmRef.update({
      title: "Tagesschau Aktuell",
      url: "https://www.tagesschau.de/inland",
      category: "Nachrichten",
      note: "Inland-News",
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete
  await assertSucceeds(bmRef.delete());
});

test("Authenticated owner: invalid payloads, @DocumentId id field, immutable changes, and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const bookmarksCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("bookmarks");

  // Reject extra @DocumentId `id` field
  await assertFails(
    bookmarksCol.doc("bm_with_id").set({
      id: "bm_with_id",
      userId: ALICE_UID,
      title: "Invalid ID",
      url: "https://example.com",
      category: "Allgemein",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid URL scheme
  await assertFails(
    bookmarksCol.doc("bm_bad_url").set({
      userId: ALICE_UID,
      title: "Bad URL",
      url: "javascript:alert(1)",
      category: "Allgemein",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category
  await assertFails(
    bookmarksCol.doc("bm_bad_cat").set({
      userId: ALICE_UID,
      title: "Bad Category",
      url: "https://example.com",
      category: "Unbekannt",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    bookmarksCol.doc("bm_future").set({
      userId: ALICE_UID,
      title: "Future Time",
      url: "https://example.com",
      category: "Allgemein",
      favorite: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Create valid doc, then verify immutable fields cannot be mutated
  await assertSucceeds(
    bookmarksCol.doc("bm_valid").set({
      userId: ALICE_UID,
      title: "Heise Online",
      url: "https://www.heise.de",
      category: "Technik",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    bookmarksCol.doc("bm_valid").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    bookmarksCol.doc("bm_valid").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    bookmarksCol.doc("bm_valid").update({
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Alice cannot read, create, update, or delete Bob's bookmarks", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("bookmarks")
      .doc("bob_bm")
      .set({
        userId: BOB_UID,
        title: "Bob's Site",
        url: "https://example.org",
        category: "Arbeit",
        favorite: true,
        createdAt: new Date(Date.now() - 10000),
        updatedAt: new Date(Date.now() - 10000),
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobBookmarks = aliceDb
    .collection("users")
    .doc(BOB_UID)
    .collection("bookmarks");

  await assertFails(bobBookmarks.get());
  await assertFails(bobBookmarks.doc("bob_bm").get());
  await assertFails(
    bobBookmarks.doc("bob_bm").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobBookmarks.doc("bob_bm").delete());
  await assertFails(
    bobBookmarks.doc("alice_in_bob").set({
      userId: ALICE_UID,
      title: "Injected",
      url: "https://example.com",
      category: "Allgemein",
      favorite: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Unauthenticated user: cannot read or write lottoTickets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("lottoTickets").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lottoTickets")
      .doc("tk_1")
      .set({
        userId: ALICE_UID,
        title: "Schein KW 50",
        gameType: "LOTTO_6AUS49",
        rows: [{ numbers: [4, 11, 19, 27, 35, 44], eurozahlen: [] }],
        losnummer: "4829107",
        superzahl: 7,
        drawSchedule: "MI_SA",
        weekLabel: "Aktuelle Woche",
        durationWeeks: 2,
        lastDrawNumbers: [],
        lastDrawEurozahlen: [],
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Authenticated owner: Kotlin-mirrored lottoTicket create, draw evaluation update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const ticketRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("lottoTickets")
    .doc("tk_1");

  await assertSucceeds(
    ticketRef.set({
      userId: ALICE_UID,
      title: "Mein Eurojackpot",
      gameType: "EUROJACKPOT",
      rows: [{ numbers: [5, 14, 23, 38, 50], eurozahlen: [3, 11] }],
      losnummer: "",
      drawSchedule: "DI_FR",
      weekLabel: "KW 50",
      durationWeeks: 4,
      lastDrawNumbers: [],
      lastDrawEurozahlen: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lottoTickets").get()
  );

  await assertSucceeds(
    ticketRef.update({
      lastDrawNumbers: [5, 14, 23, 38, 50],
      lastDrawEurozahlen: [3, 11],
      lastBestKlasse: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(ticketRef.delete());
});

test("LottoTicket security bounds and cross-user isolation fail as expected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const ticketsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("lottoTickets");

  await assertFails(
    ticketsCol.doc("tk_bad_game").set({
      userId: ALICE_UID,
      title: "Ungültig",
      gameType: "KENO",
      rows: [{ numbers: [1, 2, 3, 4, 5, 6], eurozahlen: [] }],
      losnummer: "",
      drawSchedule: "MI_SA",
      weekLabel: "KW 50",
      durationWeeks: 1,
      lastDrawNumbers: [],
      lastDrawEurozahlen: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    ticketsCol.doc("tk_with_id").set({
      id: "tk_with_id",
      userId: ALICE_UID,
      title: "ID-Feld",
      gameType: "LOTTO_6AUS49",
      rows: [{ numbers: [1, 2, 3, 4, 5, 6], eurozahlen: [] }],
      losnummer: "",
      drawSchedule: "MI_SA",
      weekLabel: "KW 50",
      durationWeeks: 1,
      lastDrawNumbers: [],
      lastDrawEurozahlen: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("lottoTickets")
      .doc("bob_tk")
      .set({
        userId: BOB_UID,
        title: "Bobs Schein",
        gameType: "LOTTO_6AUS49",
        rows: [{ numbers: [3, 11, 18, 25, 39, 46], eurozahlen: [] }],
        losnummer: "1234567",
        superzahl: 7,
        drawSchedule: "SA_ONLY",
        weekLabel: "KW 50",
        durationWeeks: 1,
        lastDrawNumbers: [],
        lastDrawEurozahlen: [],
        createdAt: created,
        updatedAt: created,
      });
  });

  const bobTickets = aliceDb
    .collection("users")
    .doc(BOB_UID)
    .collection("lottoTickets");
  await assertFails(bobTickets.get());
  await assertFails(bobTickets.doc("bob_tk").get());
  await assertFails(bobTickets.doc("bob_tk").delete());
});

