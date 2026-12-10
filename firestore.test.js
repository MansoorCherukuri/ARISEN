const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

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

test("Unauthenticated users are denied read and write across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("t1")
      .set({
        userId: ALICE_UID,
        title: "Unauthorized Task",
        subject: "Physics",
        category: "ACADEMIC",
        priority: "HIGH",
        difficulty: "MEDIUM",
        completed: false,
        xpReward: 25,
        reminderEnabled: false,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("StudentProfile: owner can create and partially update; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ananya Sharma",
      email: "ananya@example.com",
      educationalLevel: "Higher Secondary",
      boardOrUniversity: "CBSE",
      classOrCourse: "Class 12 MPC",
      preferredLanguage: "English",
      xpPoints: 120,
      streakDays: 3,
      onboardingDone: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xpPoints: 170,
      careerInterests: "AI Engineering & Research",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("MentorConfig: owner create/update succeeds; invalid speed or extra id fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mentorConfig")
      .doc("active")
      .set({
        userId: ALICE_UID,
        mentorName: "Kael",
        avatarId: "anime_tactician",
        category: "Anime-Inspired",
        visualMode: "Holographic",
        outfitTheme: "Midnight Indigo",
        personality: "Analytical Teacher",
        voiceStyle: "Calm & Clear",
        voiceSpeed: 1.0,
        voicePitch: 1.0,
        teachingDepth: "Intermediate",
        explanationLength: "Balanced",
        examOriented: true,
        stepByStep: true,
        customGreeting: "Ready to master today's syllabus?",
        languageCode: "en-IN",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mentorConfig")
      .doc("active")
      .update({
        mentorName: "Nova",
        voiceSpeed: 1.25,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject out-of-range voiceSpeed
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mentorConfig")
      .doc("active")
      .update({
        voiceSpeed: 5.0,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject @DocumentId `id` key on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mentorConfig")
      .doc("extra")
      .set({
        id: "extra",
        userId: ALICE_UID,
        mentorName: "Bad",
        avatarId: "anime_tactician",
        category: "Anime-Inspired",
        visualMode: "2D",
        outfitTheme: "Indigo",
        personality: "Friendly",
        voiceStyle: "Warm",
        voiceSpeed: 1.0,
        voicePitch: 1.0,
        teachingDepth: "Beginner",
        explanationLength: "Short",
        examOriented: false,
        stepByStep: true,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("StudyTask, SavedArtifact & TopicProgress: CRUD, list queries, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .set({
        userId: ALICE_UID,
        title: "Solve Rotational Motion PYQs",
        subject: "Physics",
        category: "EXAM_PREP",
        priority: "HIGH",
        difficulty: "HARD",
        completed: false,
        xpReward: 40,
        reminderEnabled: true,
        dueLabel: "Today 6:00 PM",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .update({
        completed: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savedArtifacts")
      .doc("art_1")
      .set({
        userId: ALICE_UID,
        artifactType: "EXAM_ANSWER",
        title: "Gauss Law Derivation",
        subject: "Physics",
        summary: "5-mark CBSE Board structured answer",
        content: "Statement, formula, Gaussian surface diagram, and derivation.",
        marksTag: "5 Marks",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("syllabusProgress")
      .doc("cbse_phy_ch1")
      .set({
        userId: ALICE_UID,
        board: "CBSE",
        subject: "Physics",
        chapter: "Electric Charges and Fields",
        completed: true,
        masteryScore: 85,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savedArtifacts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("syllabusProgress").get()
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_future")
      .set({
        userId: ALICE_UID,
        title: "Future timestamp",
        subject: "Math",
        category: "ACADEMIC",
        priority: "LOW",
        difficulty: "EASY",
        completed: false,
        xpReward: 10,
        reminderEnabled: false,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("EmploymentNotices & EmploymentPrefs: CRUD, status validation, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employmentNotices")
      .doc("notice_1")
      .set({
        userId: ALICE_UID,
        companyOrDept: "Staff Selection Commission (SSC)",
        postName: "Junior Engineer (Civil/Mech)",
        sector: "Central Government",
        qualifications: "Diploma, UG",
        ageLimit: "Up to 30 Years",
        salary: "Level 6 Pay Matrix",
        vacancies: "Refer official notification",
        location: "Pan-India",
        workMode: "Full-Time",
        applicationFee: "INR 100 (Exemptions apply)",
        startDate: "2026-04-01",
        lastDate: "2026-05-01",
        deadlineEpochMs: 1777680000000,
        selectionProcess: "Paper I CBT, Paper II CBT",
        officialLink: "https://ssc.gov.in",
        sourceName: "User-Pasted Notice",
        publishedDate: "2026-04-01",
        verificationStatus: "UNVERIFIED_USER_INPUT",
        stage: "SAVED",
        bookmarked: true,
        notes: "Check official SSC portal before applying",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employmentNotices").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employmentNotices")
      .doc("notice_1")
      .update({
        stage: "APPLIED",
        bookmarked: false,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employmentPrefs")
      .doc("active")
      .set({
        userId: ALICE_UID,
        educationTier: "UG",
        experienceLevel: "Fresher",
        skills: "Kotlin, Python, SQL, Communication",
        preferredSectors: "Central Government, MNC, Startup",
        preferredLocations: "Hyderabad, Bengaluru, Remote",
        workModes: "Full-Time, Remote / WFH",
        careerGoal: "Android & AI Software Engineer",
        preferredLanguage: "Telugu",
        inclusionFocus: "Fresh Graduate",
        dailyAlertsEnabled: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employmentPrefs")
      .doc("active")
      .update({
        preferredLanguage: "Hindi",
        dailyAlertsEnabled: false,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject invalid verificationStatus enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employmentNotices")
      .doc("notice_bad_status")
      .set({
        userId: ALICE_UID,
        companyOrDept: "Unknown",
        postName: "Engineer",
        sector: "Private Sector",
        qualifications: "UG",
        location: "Remote",
        workMode: "Full-Time",
        sourceName: "Portal",
        verificationStatus: "FAKE_ENUM",
        stage: "SAVED",
        bookmarked: false,
        deadlineEpochMs: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject cross-user reads and deletes
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("employmentNotices").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("employmentPrefs").doc("active").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("employmentNotices")
      .doc("notice_1")
      .delete()
  );
});

