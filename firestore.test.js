const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_guru_123";
const BOB_UID = "bob_guru_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSchoolPayload(uid, now) {
  return {
    userId: uid,
    schoolName: "SMA Negeri 1 Nusantara",
    npsn: "20100101",
    educationLevel: "SMA",
    accreditation: "A",
    literacyScore: 86.5,
    numeracyScore: 82.0,
    characterIndex: 84.0,
    learningQuality: 85.0,
    safetyClimate: 88.0,
    diversityClimate: 83.0,
    weightAccreditation: 0.25,
    weightRaporPendidikan: 0.25,
    weightKkmContext: 0.5,
    createdAt: now,
    updatedAt: now,
  };
}

function validSubjectPayload(uid, schoolId, now) {
  return {
    userId: uid,
    schoolId,
    subjectName: "Matematika Wajib",
    gradeLevel: "Kelas XII",
    semester: "Ganjil 2025/2026",
    intakeScore: 78.0,
    supportCapacity: 84.0,
    materialComplexity: 72.0,
    kkmCalculated: 76.53,
    createdAt: now,
    updatedAt: now,
  };
}

function validGradePayload(uid, schoolId, subjectId, now) {
  return {
    userId: uid,
    schoolId,
    schoolName: "SMA Negeri 1 Nusantara",
    subjectId,
    subjectName: "Matematika Wajib",
    studentName: "Ahmad Fauzan",
    nisn: "0084512390",
    className: "XII IPA 1",
    rawScore: 88.0,
    standardizedScore: 88.6,
    compositeIndex: 0.995,
    deltaScore: 0.6,
    predicate: "Sangat Baik (A)",
    accreditationSnapshot: "A",
    raporPendidikanIndexSnapshot: 84.7,
    kkmSnapshot: 76.5,
    intakeSnapshot: 78.0,
    supportSnapshot: 84.0,
    complexitySnapshot: 72.0,
    notes: "Nilai tervalidasi oleh faktor akreditasi A dan kompleksitas tinggi",
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("schools").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_1")
      .set(validSchoolPayload(ALICE_UID, past))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("grades").get()
  );
});

test("Owner can list empty subcollections without PERMISSION_DENIED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("schools").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("grades").get()
  );
});

test("Owner can create, partial-update, and delete SchoolProfile, SubjectConfig, and GradeRecord", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // 1. Create School
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_1")
      .set(validSchoolPayload(ALICE_UID, created))
  );

  // Partial update school
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_1")
      .update({
        accreditation: "B",
        literacyScore: 79.5,
        updatedAt: updated,
      })
  );

  // 2. Create Subject referencing existing school
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subjects")
      .doc("sub_1")
      .set(validSubjectPayload(ALICE_UID, "sch_1", created))
  );

  // Reject orphaned subject referencing nonexistent school
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subjects")
      .doc("sub_orphan")
      .set(validSubjectPayload(ALICE_UID, "sch_missing", created))
  );

  // 3. Create Grade referencing existing school & subject
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("grades")
      .doc("grd_1")
      .set(validGradePayload(ALICE_UID, "sch_1", "sub_1", created))
  );

  // Partial update grade
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("grades")
      .doc("grd_1")
      .update({
        rawScore: 90.0,
        standardizedScore: 90.5,
        updatedAt: updated,
      })
  );

  // Delete grade, subject, school
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("grades")
      .doc("grd_1")
      .delete()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subjects")
      .doc("sub_1")
      .delete()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_1")
      .delete()
  );
});

test("Security guards: cross-user isolation, ghost fields, immutable createdAt, invalid bounds, @DocumentId id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_1")
      .set(validSchoolPayload(ALICE_UID, created))
  );

  // Bob cannot read, list, update, or delete Alice's schools
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("schools").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_1")
      .update({ schoolName: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_1")
      .delete()
  );

  // Reject ghost field / @DocumentId `id` field
  const withId = validSchoolPayload(ALICE_UID, created);
  withId.id = "sch_2";
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_2")
      .set(withId)
  );

  // Reject future timestamp
  const future = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_future")
      .set(validSchoolPayload(ALICE_UID, future))
  );

  // Reject immutable createdAt modification on update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_1")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject invalid accreditation enum & out-of-bounds score
  const badEnum = validSchoolPayload(ALICE_UID, created);
  badEnum.accreditation = "SUPER";
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_bad_enum")
      .set(badEnum)
  );

  const badScore = validSchoolPayload(ALICE_UID, created);
  badScore.literacyScore = 105.0;
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("schools")
      .doc("sch_bad_score")
      .set(badScore)
  );
});
