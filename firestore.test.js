const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_scholar_123";
const BOB_UID = "bob_archivist_456";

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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      totalGames: 1,
      totalCorrect: 4,
      totalQuestions: 5,
      highScore: 600,
      bestStreak: 3,
      totalScore: 600,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("UserStats: owner create, partial update, immutable guards, and shadow-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalGames: 1,
      totalCorrect: 4,
      totalQuestions: 5,
      highScore: 720,
      bestStreak: 3,
      totalScore: 720,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice M.",
      totalGames: 2,
      totalCorrect: 9,
      totalQuestions: 10,
      highScore: 950,
      bestStreak: 5,
      totalScore: 1670,
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject listing /users collection
  await assertFails(aliceDb.collection("users").get());
});

test("QuizSession: owner create, list query, delete, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Mirror Kotlin TriviaProgressRepository.recordCompletedRound payload (NO 'id' key)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_1")
      .set({
        userId: ALICE_UID,
        topicTitle: "Science & Cosmos",
        mode: "CATEGORY",
        difficulty: "SCHOLAR",
        score: 820,
        correctCount: 4,
        totalQuestions: 5,
        maxStreak: 3,
        articleTitles: ["Voyager 1", "James Webb Space Telescope"],
        createdAt: now,
      })
  );

  // Owner list query matching Kotlin repository (orderBy createdAt desc)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .orderBy("createdAt", "desc")
      .limit(30)
      .get()
  );

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_2")
      .set({
        id: "sess_2",
        userId: ALICE_UID,
        topicTitle: "Random Expedition",
        mode: "RANDOM",
        difficulty: "EXPLORER",
        score: 500,
        correctCount: 5,
        totalQuestions: 5,
        maxStreak: 5,
        articleTitles: [],
        createdAt: now,
      })
  );

  // Reject invalid enum value
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_3")
      .set({
        userId: ALICE_UID,
        topicTitle: "Bad Mode",
        mode: "CHEAT",
        difficulty: "SCHOLAR",
        score: 500,
        correctCount: 5,
        totalQuestions: 5,
        maxStreak: 5,
        articleTitles: [],
        createdAt: now,
      })
  );

  // Reject updating immutable session record
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_1")
      .update({ score: 9999 })
  );

  // Cross-user isolation: Bob cannot read, list, or delete Alice's sessions
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_1")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_1")
      .delete()
  );

  // Owner can delete their own session
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_1")
      .delete()
  );
});

test("BookmarkedFact: owner create (with & without optional thumbnailUrl), list, delete, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Without optional thumbnailUrl
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("bm_1")
      .set({
        userId: ALICE_UID,
        articleTitle: "Octopus",
        question: "How many hearts does an octopus have?",
        answer: "Three",
        explanation: "Octopuses have two branchial hearts and one systemic heart.",
        wikiUrl: "https://en.wikipedia.org/wiki/Octopus",
        createdAt: now,
      })
  );

  // With optional thumbnailUrl
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("bm_2")
      .set({
        userId: ALICE_UID,
        articleTitle: "Voyager 1",
        question: "Which space probe was the first to enter interstellar space?",
        answer: "Voyager 1",
        explanation: "Voyager 1 crossed the heliopause in August 2012.",
        wikiUrl: "https://en.wikipedia.org/wiki/Voyager_1",
        thumbnailUrl: "https://upload.wikimedia.org/wikipedia/commons/thumb/voyager.jpg",
        createdAt: now,
      })
  );

  // Owner list query matching Kotlin repository
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .orderBy("createdAt", "desc")
      .limit(50)
      .get()
  );

  // Bob denied reading or writing Alice's bookmarks
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("bm_1")
      .delete()
  );

  // Owner can delete bookmark
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("bm_1")
      .delete()
  );
});

test("CustomQuestion: owner CRUD, curated & verified toggles, immutable guards, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Unauthenticated access denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customQuestions").get()
  );

  // Valid create matching Kotlin TriviaProgressRepository payload (no 'id' field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .set({
        userId: ALICE_UID,
        question: "Wie is de oppergod in de Griekse mythologie?",
        correctAnswer: "Zeus",
        alternativeAnswers: ["Poseidon", "Hades", "Apollo"],
        theme: "Mythologie",
        subTheme: "Griekse mythologie",
        curated: false,
        verified: false,
        difficulty: "EXPLORER",
        imageUrl: "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c8/Jupiter_Smyrna_Louvre_Ma13.jpg/320px-Jupiter_Smyrna_Louvre_Ma13.jpg",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Owner list query matching Kotlin repository (orderBy createdAt desc, no 200-item cap)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Valid partial update toggling curated flag
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .update({
        curated: true,
        updatedAt: updated,
      })
  );

  // Valid partial update toggling verified flag and updating difficulty/imageUrl
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .update({
        verified: true,
        difficulty: "ARCHIVIST",
        imageUrl: "https://example.org/zeus.jpg",
        updatedAt: updated,
      })
  );

  // Reject non-boolean verified flag
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .update({
        verified: "yes",
        updatedAt: updated,
      })
  );

  // Reject oversized difficulty string
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .update({
        difficulty: "x".repeat(45),
        updatedAt: updated,
      })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .update({
        createdAt: updated,
        updatedAt: updated,
      })
  );

  // Reject unexpected extra key
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_2")
      .set({
        id: "cq_2",
        userId: ALICE_UID,
        question: "Welke planeet staat het dichtst bij de zon?",
        correctAnswer: "Mercurius",
        alternativeAnswers: ["Venus", "Mars", "Aarde"],
        theme: "Ruimte & Astronomie",
        subTheme: "Zonnestelsel",
        curated: true,
        verified: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user isolation: Bob cannot read, update, or delete Alice's custom questions
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .update({ curated: false, updatedAt: updated })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .delete()
  );

  // Owner can delete their own custom question
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .delete()
  );
});

