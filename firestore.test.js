const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("/usr/local/lib/node_modules/@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "angelfernandoantonioflores4@gmail.com";
const CO_ADMIN_EMAIL = "ortegarturoo@gmail.com";
const CAP1_EMAIL = "capturista1@gmail.com";
const CAP2_EMAIL = "capturista2@gmail.com";
const CAP3_EMAIL = "capturista3@gmail.com";
const CAP4_EMAIL = "capturista4@gmail.com";
const CAP5_EMAIL = "capturista5@gmail.com";
const CAP6_EMAIL = "capturista6@gmail.com";
const OUTSIDER_EMAIL = "intruso@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function authedDb(uid, email, emailVerified = true) {
  return testEnv
    .authenticatedContext(uid, {
      email,
      email_verified: emailVerified,
    })
    .firestore();
}

async function seedCapturista(email, slotId) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("capturista_slots").doc(slotId).set({
      email,
      slotId,
      assignedAtMillis: 1700000000000,
    });
    await db.collection("authorized_users").doc(email).set({
      email,
      displayName: `Capturista ${slotId}`,
      role: "CAPTURISTA",
      slotId,
      uid: "",
      photoUrl: "",
      addedBy: ADMIN_EMAIL,
      addedAtMillis: 1700000000000,
      lastActiveMillis: 0,
    });
  });
}

function sampleResident(id = 101) {
  return {
    id,
    fullName: "Sofía Garza Ortiz",
    houseNumber: "Edificio A Depto 104",
    building: "Edificio A",
    apartment: "104",
    accessCode: "CLV-A104",
    blockOrSection: "Etapa 1",
    phone: "55-1234-5678",
    email: "sofia@example.com",
    vehiclePlates: "ABC-123",
    notes: "",
    isMoroso: false,
    isActive: true,
    registeredDateMillis: 1700000000000,
    createdBy: ADMIN_EMAIL,
    lastModifiedBy: ADMIN_EMAIL,
    lastModifiedDateMillis: 1700000000000,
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

test("Unauthenticated user cannot read or write residents or authorized_users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("residents").get());
  await assertFails(unauthDb.collection("authorized_users").get());
  await assertFails(unauthDb.collection("residents").doc("res_101").set(sampleResident(101)));
});

test("Unauthorized Google email cannot read residents, visits, or register itself", async () => {
  const outsiderDb = authedDb("outsider_uid", OUTSIDER_EMAIL, true);
  await assertFails(outsiderDb.collection("residents").get());
  await assertFails(outsiderDb.collection("visits").get());
  await assertFails(outsiderDb.collection("residents").doc("res_101").set(sampleResident(101)));
  await assertFails(
    outsiderDb.collection("authorized_users").doc(OUTSIDER_EMAIL).set({
      email: OUTSIDER_EMAIL,
      displayName: "Intruso",
      role: "ADMINISTRADOR",
      slotId: "0",
      addedBy: OUTSIDER_EMAIL,
      addedAtMillis: 1700000000000,
    })
  );
});

test("Unverified email token is rejected even for Admin email", async () => {
  const unverifiedAdmin = authedDb("admin_uid", ADMIN_EMAIL, false);
  await assertFails(unverifiedAdmin.collection("residents").get());
});

test("Bootstrapped Admin can create own Admin doc and add up to 5 Capturistas, 6th fails", async () => {
  const adminDb = authedDb("admin_uid", ADMIN_EMAIL, true);

  // Admin self-init
  await assertSucceeds(
    adminDb.collection("authorized_users").doc(ADMIN_EMAIL).set({
      email: ADMIN_EMAIL,
      displayName: "Admin Gavilan",
      role: "ADMINISTRADOR",
      slotId: "0",
      uid: "admin_uid",
      photoUrl: "",
      addedBy: ADMIN_EMAIL,
      addedAtMillis: 1700000000000,
      lastActiveMillis: 1700000000000,
    })
  );

  // Add 5 Capturistas in slots 1..5 atomically
  const caps = [
    [CAP1_EMAIL, "1"],
    [CAP2_EMAIL, "2"],
    [CAP3_EMAIL, "3"],
    [CAP4_EMAIL, "4"],
    [CAP5_EMAIL, "5"],
  ];

  for (const [email, slotId] of caps) {
    const batch = adminDb.batch();
    batch.set(adminDb.collection("capturista_slots").doc(slotId), {
      email,
      slotId,
      assignedAtMillis: 1700000000000,
    });
    batch.set(adminDb.collection("authorized_users").doc(email), {
      email,
      displayName: `Capturista ${slotId}`,
      role: "CAPTURISTA",
      slotId,
      uid: "",
      photoUrl: "",
      addedBy: ADMIN_EMAIL,
      addedAtMillis: 1700000000000,
      lastActiveMillis: 0,
    });
    await assertSucceeds(batch.commit());
  }

  // Attempting a 6th Capturista with invalid slot "6" fails
  const batchInvalidSlot = adminDb.batch();
  batchInvalidSlot.set(adminDb.collection("capturista_slots").doc("6"), {
    email: CAP6_EMAIL,
    slotId: "6",
    assignedAtMillis: 1700000000000,
  });
  batchInvalidSlot.set(adminDb.collection("authorized_users").doc(CAP6_EMAIL), {
    email: CAP6_EMAIL,
    displayName: "Capturista 6",
    role: "CAPTURISTA",
    slotId: "6",
    uid: "",
    photoUrl: "",
    addedBy: ADMIN_EMAIL,
    addedAtMillis: 1700000000000,
    lastActiveMillis: 0,
  });
  await assertFails(batchInvalidSlot.commit());

  // Attempting to overwrite occupied slot "1" fails
  await assertFails(
    adminDb.collection("capturista_slots").doc("1").set({
      email: CAP6_EMAIL,
      slotId: "1",
      assignedAtMillis: 1700000000000,
    })
  );
});

test("Authorized Capturista can read/write residents and visits, cannot escalate role or delete residents", async () => {
  await seedCapturista(CAP1_EMAIL, "1");
  const capDb = authedDb("cap1_uid", CAP1_EMAIL, true);

  // Can update own session metadata
  await assertSucceeds(
    capDb.collection("authorized_users").doc(CAP1_EMAIL).update({
      uid: "cap1_uid",
      displayName: "Capturista Uno",
      lastActiveMillis: 1700000001000,
    })
  );

  // Cannot escalate own role to ADMINISTRADOR
  await assertFails(
    capDb.collection("authorized_users").doc(CAP1_EMAIL).update({
      role: "ADMINISTRADOR",
    })
  );

  // Cannot add another Capturista
  await assertFails(
    capDb.collection("capturista_slots").doc("2").set({
      email: CAP2_EMAIL,
      slotId: "2",
      assignedAtMillis: 1700000000000,
    })
  );

  // Can create & read residents
  await assertSucceeds(capDb.collection("residents").doc("res_101").set(sampleResident(101)));
  await assertSucceeds(capDb.collection("residents").get());

  // Cannot delete resident (Admin only)
  await assertFails(capDb.collection("residents").doc("res_101").delete());

  // Can create audit log, cannot update/delete audit log
  await assertSucceeds(
    capDb.collection("audit_logs").doc("log_1").set({
      id: 1,
      timestampMillis: 1700000000000,
      userName: "Capturista Uno",
      userRole: "Capturista",
      actionType: "CREAR",
      entityType: "Residente",
      entityId: 101,
      title: "Alta",
      details: "Test",
    })
  );
  await assertFails(capDb.collection("audit_logs").doc("log_1").delete());

  // Capturista cannot create admin_slots
  await assertFails(
    capDb.collection("admin_slots").doc("admin_1").set({
      email: "extra_admin@gmail.com",
      slotId: "admin_1",
      assignedAtMillis: 1700000000000,
    })
  );
});

test("Primary Admin can add up to 3 additional Admins with identical permissions, 4th additional Admin fails", async () => {
  const adminDb = authedDb("admin_uid", ADMIN_EMAIL, true);
  const EXTRA_ADMIN_1 = "co.admin1@gmail.com";
  const EXTRA_ADMIN_2 = "co.admin2@gmail.com";
  const EXTRA_ADMIN_3 = "co.admin3@gmail.com";
  const EXTRA_ADMIN_4 = "co.admin4@gmail.com";

  // Self-init primary admin
  await assertSucceeds(
    adminDb.collection("authorized_users").doc(ADMIN_EMAIL).set({
      email: ADMIN_EMAIL,
      displayName: "Admin Principal",
      role: "ADMINISTRADOR",
      slotId: "0",
      uid: "admin_uid",
      photoUrl: "",
      addedBy: ADMIN_EMAIL,
      addedAtMillis: 1700000000000,
      lastActiveMillis: 1700000000000,
    })
  );

  // Add 3 additional admins atomically
  for (const [email, slotId] of [
    [EXTRA_ADMIN_1, "admin_1"],
    [EXTRA_ADMIN_2, "admin_2"],
    [EXTRA_ADMIN_3, "admin_3"],
  ]) {
    const batch = adminDb.batch();
    batch.set(adminDb.collection("admin_slots").doc(slotId), {
      email,
      slotId,
      assignedAtMillis: 1700000000000,
    });
    batch.set(adminDb.collection("authorized_users").doc(email), {
      email,
      displayName: `Admin ${slotId}`,
      role: "ADMINISTRADOR",
      slotId,
      uid: "",
      photoUrl: "",
      addedBy: ADMIN_EMAIL,
      addedAtMillis: 1700000000000,
      lastActiveMillis: 0,
    });
    await assertSucceeds(batch.commit());
  }

  // Attempting a 4th additional Admin in invalid slot "admin_4" fails
  const batchFourth = adminDb.batch();
  batchFourth.set(adminDb.collection("admin_slots").doc("admin_4"), {
    email: EXTRA_ADMIN_4,
    slotId: "admin_4",
    assignedAtMillis: 1700000000000,
  });
  batchFourth.set(adminDb.collection("authorized_users").doc(EXTRA_ADMIN_4), {
    email: EXTRA_ADMIN_4,
    displayName: "Admin 4",
    role: "ADMINISTRADOR",
    slotId: "admin_4",
    uid: "",
    photoUrl: "",
    addedBy: ADMIN_EMAIL,
    addedAtMillis: 1700000000000,
    lastActiveMillis: 0,
  });
  await assertFails(batchFourth.commit());

  // Additional Admin #1 has identical permissions: manage residents, delete residents, add capturistas, read all users
  const extraAdmin1Db = authedDb("extra1_uid", EXTRA_ADMIN_1, true);
  await assertSucceeds(extraAdmin1Db.collection("authorized_users").get());
  await assertSucceeds(extraAdmin1Db.collection("residents").doc("res_201").set(sampleResident(201)));
  await assertSucceeds(extraAdmin1Db.collection("residents").doc("res_201").delete());

  const capBatch = extraAdmin1Db.batch();
  capBatch.set(extraAdmin1Db.collection("capturista_slots").doc("1"), {
    email: CAP1_EMAIL,
    slotId: "1",
    assignedAtMillis: 1700000000000,
  });
  capBatch.set(extraAdmin1Db.collection("authorized_users").doc(CAP1_EMAIL), {
    email: CAP1_EMAIL,
    displayName: "Capturista 1",
    role: "CAPTURISTA",
    slotId: "1",
    uid: "",
    photoUrl: "",
    addedBy: EXTRA_ADMIN_1,
    addedAtMillis: 1700000000000,
    lastActiveMillis: 0,
  });
  await assertSucceeds(capBatch.commit());

  // Additional Admin cannot delete primary Admin or self
  await assertFails(extraAdmin1Db.collection("authorized_users").doc(ADMIN_EMAIL).delete());
  await assertFails(extraAdmin1Db.collection("authorized_users").doc(EXTRA_ADMIN_1).delete());

  // Primary Admin can revoke Additional Admin #2
  const revokeBatch = adminDb.batch();
  revokeBatch.delete(adminDb.collection("authorized_users").doc(EXTRA_ADMIN_2));
  revokeBatch.delete(adminDb.collection("admin_slots").doc("admin_2"));
  await assertSucceeds(revokeBatch.commit());
});

test("Only Admin can publish HTTPS app_config/android_update; Capturista can read only", async () => {
  const adminDb = authedDb("admin_uid", ADMIN_EMAIL, true);
  await seedCapturista(CAP1_EMAIL, "1");
  const capDb = authedDb("cap1_uid", CAP1_EMAIL, true);

  // Admin publishes valid HTTPS update notice
  await assertSucceeds(
    adminDb.collection("app_config").doc("android_update").set({
      latestVersionCode: 2,
      latestVersionName: "1.1",
      downloadUrl: "https://drive.google.com/uc?export=download&id=test123",
      releaseNotes: "Soporte para 3 administradores",
      isMandatory: false,
      updatedBy: ADMIN_EMAIL,
      updatedAtMillis: 1700000000000,
    })
  );

  // Non-HTTPS URL is rejected even from Admin
  await assertFails(
    adminDb.collection("app_config").doc("android_update").set({
      latestVersionCode: 3,
      latestVersionName: "1.2",
      downloadUrl: "http://insecure.example.com/app.apk",
      releaseNotes: "",
      isMandatory: false,
      updatedBy: ADMIN_EMAIL,
      updatedAtMillis: 1700000000000,
    })
  );

  // Capturista can read update notice, cannot modify or delete it
  await assertSucceeds(capDb.collection("app_config").doc("android_update").get());
  await assertFails(
    capDb.collection("app_config").doc("android_update").set({
      latestVersionCode: 99,
      latestVersionName: "9.9",
      downloadUrl: "https://evil.example.com/app.apk",
      releaseNotes: "",
      isMandatory: true,
      updatedBy: CAP1_EMAIL,
      updatedAtMillis: 1700000000000,
    })
  );
  await assertFails(adminDb.collection("app_config").doc("android_update").delete());
});

test("Preauthorized Co-Admin (ortegarturoo@gmail.com) can self-init and has full Admin permissions without using additional slots", async () => {
  const coAdminDb = authedDb("coadmin_uid", CO_ADMIN_EMAIL, true);

  // Self-init built-in admin doc (slotId "0")
  await assertSucceeds(
    coAdminDb.collection("authorized_users").doc(CO_ADMIN_EMAIL).set({
      email: CO_ADMIN_EMAIL,
      displayName: "Arturo Ortega",
      role: "ADMINISTRADOR",
      slotId: "0",
      uid: "coadmin_uid",
      photoUrl: "",
      addedBy: ADMIN_EMAIL,
      addedAtMillis: 1700000000000,
      lastActiveMillis: 1700000000000,
    })
  );

  // Full Admin permissions: manage residents, delete residents, read authorized_users, add capturista
  await assertSucceeds(coAdminDb.collection("authorized_users").get());
  await assertSucceeds(coAdminDb.collection("residents").doc("res_301").set(sampleResident(301)));
  await assertSucceeds(coAdminDb.collection("residents").doc("res_301").delete());

  const capBatch = coAdminDb.batch();
  capBatch.set(coAdminDb.collection("capturista_slots").doc("1"), {
    email: CAP1_EMAIL,
    slotId: "1",
    assignedAtMillis: 1700000000000,
  });
  capBatch.set(coAdminDb.collection("authorized_users").doc(CAP1_EMAIL), {
    email: CAP1_EMAIL,
    displayName: "Capturista 1",
    role: "CAPTURISTA",
    slotId: "1",
    uid: "",
    photoUrl: "",
    addedBy: CO_ADMIN_EMAIL,
    addedAtMillis: 1700000000000,
    lastActiveMillis: 0,
  });
  await assertSucceeds(capBatch.commit());

  // Built-in co-admin cannot be assigned to an additional slot or deleted by another admin
  const adminDb = authedDb("admin_uid", ADMIN_EMAIL, true);
  await assertFails(
    adminDb.collection("admin_slots").doc("admin_1").set({
      email: CO_ADMIN_EMAIL,
      slotId: "admin_1",
      assignedAtMillis: 1700000000000,
    })
  );
  await assertFails(adminDb.collection("authorized_users").doc(CO_ADMIN_EMAIL).delete());
});



