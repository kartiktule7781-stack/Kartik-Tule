const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hsc_12";
const BOB_UID = "bob_hsc_12";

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

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("t1")
      .set({ userId: ALICE_UID, title: "Fail" })
  );
});

test("Owner can create, read, and partially update student profile while preserving createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        studentName: "Aarav Deshmukh",
        studentClass: "Class 12 HSC",
        board: "Maharashtra State Board",
        stream: "Science (PCMB)",
        subjects: ["PHYSICS", "CHEMISTRY", "MATHEMATICS", "BIOLOGY"],
        preferredLanguage: "English",
        dailyTargetMinutes: 240,
        studyStartHour: 6,
        studyEndHour: 22,
        examDateIso: "2027-02-20",
        remindersEnabled: true,
        quietHoursEnabled: false,
        onboardingDone: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({
        preferredLanguage: "Marathi",
        dailyTargetMinutes: 300,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Cannot list all users
  await assertFails(aliceDb.collection("users").get());

  // Cannot mutate createdAt or userId
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Cannot forge future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .set({
        userId: ALICE_UID,
        studentName: "Cross User",
        studentClass: "Class 12 HSC",
        board: "Maharashtra State Board",
        stream: "Science (PCMB)",
        subjects: ["PHYSICS"],
        preferredLanguage: "English",
        dailyTargetMinutes: 240,
        studyStartHour: 6,
        studyEndHour: 22,
        examDateIso: "2027-02-20",
        remindersEnabled: true,
        quietHoursEnabled: false,
        onboardingDone: true,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Cross-user access to tasks, notes, and chapters is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const bobDb = ctx.firestore();
    const ts = new Date(Date.now() - 5000);
    await bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task_1")
      .set({
        userId: BOB_UID,
        title: "Rotational Dynamics",
        subject: "PHYSICS",
        chapter: "Rotational Dynamics",
        topic: "Banking of Roads",
        scheduledAtMillis: Date.now() + 3600000,
        durationMinutes: 45,
        priority: "HIGH",
        taskType: "STUDY",
        completed: false,
        reminderAttemptCount: 0,
        createdAt: ts,
        updatedAt: ts,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task_1")
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task_1")
      .update({ completed: true, updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Owner CRUD works for tasks, notes, testAttempts, studyLogs, and chapters with validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Task create + partial update + invalid reminderAttemptCount > 3 rejected
  const taskRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("tasks")
    .doc("task_phy_1");

  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      title: "Solve Rotational Numericals",
      subject: "PHYSICS",
      chapter: "Rotational Dynamics",
      topic: "Centripetal Force",
      scheduledAtMillis: Date.now() + 3600000,
      durationMinutes: 60,
      priority: "HIGH",
      taskType: "STUDY",
      completed: false,
      reminderAttemptCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    taskRef.update({
      completed: true,
      reminderAttemptCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    taskRef.update({
      reminderAttemptCount: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Study Note create + update + extra id field rejected
  const noteRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("notes")
    .doc("note_chem_1");

  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      subject: "CHEMISTRY",
      chapter: "Electrochemistry",
      title: "Nernst Equation Short Notes",
      noteType: "SHORT",
      content: "E_cell = E0_cell - (0.0591/n) log Q",
      aiGenerated: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    noteRef.update({
      content: "Updated Nernst summary",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notes")
      .doc("note_bad_id")
      .set({
        id: "note_bad_id",
        userId: ALICE_UID,
        subject: "CHEMISTRY",
        chapter: "Electrochemistry",
        title: "Invalid extra id field",
        noteType: "USER",
        content: "Body",
        aiGenerated: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Test Attempt create + immutable update denied
  const attemptRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("testAttempts")
    .doc("attempt_1");

  await assertSucceeds(
    attemptRef.set({
      userId: ALICE_UID,
      mode: "CHAPTER_TEST",
      subject: "Biology",
      chapter: "Molecular Basis of Inheritance",
      difficulty: "Medium",
      score: 9,
      totalQuestions: 10,
      durationSeconds: 420,
      weakTopicsSummary: "Focus on: Lac Operon",
      aiGenerated: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(attemptRef.update({ score: 10 }));

  // Study Log + Chapter progress + client collection list queries
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studyLogs")
      .doc("log_1")
      .set({
        userId: ALICE_UID,
        subject: "MATHEMATICS",
        chapter: "Matrices",
        minutesStudied: 45,
        musicTrack: "Rain + Deep Focus",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chapters")
      .doc("math_2")
      .set({
        userId: ALICE_UID,
        subject: "MATHEMATICS",
        chapterNumber: 2,
        title: "Matrices",
        partLabel: "Maths Part 1",
        completionPercent: 75,
        revisionCount: 2,
        customAdded: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // List queries matching FirestoreSyncService.pullUserCollections
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("testAttempts").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyLogs").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapters").get()
  );
});
