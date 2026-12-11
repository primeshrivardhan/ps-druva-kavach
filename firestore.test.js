const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_device_1";
const BOB_UID = "bob_device_2";
const CHARLIE_UID = "charlie_comp_b";
const STAFF_UID = "staff_device_3";
const EVE_UID = "eve_attacker";

const COMP_A = "comp_a11111111111";
const COMP_B = "comp_b22222222222";
const COMP_A_DIR_KEY = "a".repeat(64);
const COMP_B_DIR_KEY = "b".repeat(64);
const STAFF_A_DIR_KEY = "c".repeat(64);
const HASH_A = "PBKDF2_HASH_COMPANY_A_0123456789ABCDEF";
const HASH_B = "PBKDF2_HASH_COMPANY_B_0123456789ABCDEF";
const HASH_STAFF = "PBKDF2_HASH_STAFF_A_0123456789ABCDEFGH";
const SALT_SAMPLE = "U2FsdGVkX19zYWx0MTIzNA==";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

async function setupCompanyA() {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("companies").doc(COMP_A).set({
      companyId: COMP_A,
      name: "Durva Agro Sangli",
      branchLocation: "Sangli, Maharashtra",
      loginId: "durva_sangli",
      ownerUid: ALICE_UID,
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("company_directory").doc(COMP_A_DIR_KEY).set({
      companyId: COMP_A,
      companyName: "Durva Agro Sangli",
      loginId: "durva_sangli",
      accountType: "COMPANY_ADMIN",
      staffId: "admin",
      displayName: "Sangli Admin",
      role: "SUPER_ADMIN",
      allowedModules: ["FARMER", "SCHEDULE", "PRODUCT", "DEALER", "CONSULTANT", "RECORDS", "BUSINESSES", "HUB", "ADMIN"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_A,
      active: true,
      createdByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("companies").doc(COMP_A).collection("members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      companyId: COMP_A,
      directoryKey: COMP_A_DIR_KEY,
      passwordHash: HASH_A,
      loginId: "durva_sangli",
      displayName: "Sangli Admin",
      accountType: "COMPANY_ADMIN",
      staffId: "admin",
      role: "SUPER_ADMIN",
      allowedModules: ["FARMER", "SCHEDULE", "PRODUCT", "DEALER", "CONSULTANT", "RECORDS", "BUSINESSES", "HUB", "ADMIN"],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  return { aliceDb, ts };
}

test("Unauthenticated access is denied across all company and legacy paths", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("company_directory").doc(COMP_A_DIR_KEY).get());
  await assertFails(unauthDb.collection("companies").doc(COMP_A).get());
  await assertFails(unauthDb.collection("companies").doc(COMP_A).collection("farmers").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("farmers").get());
});

test("Directory listing is forbidden to prevent scraping login hashes", async () => {
  await setupCompanyA();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  await assertFails(eveDb.collection("company_directory").get());
  await assertSucceeds(eveDb.collection("company_directory").doc(COMP_A_DIR_KEY).get());
});

test("Multi-device login: Device 2 with matching hash joins Company A and syncs farmers & schedules", async () => {
  const { aliceDb, ts } = await setupCompanyA();

  // Alice creates a farmer and schedule in Company A
  await assertSucceeds(
    aliceDb.collection("companies").doc(COMP_A).collection("farmers").doc("farmer_1").set({
      companyId: COMP_A,
      userId: ALICE_UID,
      verticalId: 1,
      fullName: "Ramesh Patil",
      mobileNumber: "9876543210",
      country: "India",
      state: "Maharashtra",
      district: "Sangli",
      taluka: "Miraj",
      village: "Kupwad",
      pinCode: "416436",
      latitude: 16.8524,
      longitude: 74.5815,
      dealerName: "Shree Krushi",
      dealerOwner: "Suresh",
      dealerPhone: "9988776655",
      cropsJson: "[]",
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("companies").doc(COMP_A).collection("schedules").doc("sched_1").set({
      companyId: COMP_A,
      userId: ALICE_UID,
      verticalId: 1,
      farmerId: "farmer_1",
      farmerName: "Ramesh Patil",
      cropName: "Grapes",
      season: "Oct Pruning",
      scheduleDateIso: "2026-10-12",
      dayNumber: 15,
      stepNumber: 1,
      method: "Spray",
      productsJson: "[]",
      advisoryTip: "Morning spray",
      isDone: false,
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Device 2 (Bob) joins Company A after verifying passwordHash from company_directory
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("companies").doc(COMP_A).collection("members").doc(BOB_UID).set({
      userId: BOB_UID,
      companyId: COMP_A,
      directoryKey: COMP_A_DIR_KEY,
      passwordHash: HASH_A,
      loginId: "durva_sangli",
      displayName: "Sangli Admin",
      accountType: "COMPANY_ADMIN",
      staffId: "admin",
      role: "SUPER_ADMIN",
      allowedModules: ["FARMER", "SCHEDULE", "PRODUCT", "DEALER", "CONSULTANT", "RECORDS", "BUSINESSES", "HUB", "ADMIN"],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob reads Company A farmers and updates farmer_1 (partial update preserving userId & createdAt)
  await assertSucceeds(bobDb.collection("companies").doc(COMP_A).collection("farmers").get());
  await assertSucceeds(bobDb.collection("companies").doc(COMP_A).collection("schedules").get());
  await assertSucceeds(
    bobDb.collection("companies").doc(COMP_A).collection("farmers").doc("farmer_1").update({
      village: "Budhgaon",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Zero-trust join guard blocks wrong passwordHash, role escalation, and rogue admin directory entries", async () => {
  await setupCompanyA();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  // Wrong password hash rejected
  await assertFails(
    eveDb.collection("companies").doc(COMP_A).collection("members").doc(EVE_UID).set({
      userId: EVE_UID,
      companyId: COMP_A,
      directoryKey: COMP_A_DIR_KEY,
      passwordHash: "WRONG_HASH_01234567890123456789012345",
      loginId: "durva_sangli",
      displayName: "Eve",
      accountType: "COMPANY_ADMIN",
      staffId: "admin",
      role: "SUPER_ADMIN",
      allowedModules: ["FARMER", "SCHEDULE", "PRODUCT", "DEALER", "CONSULTANT", "RECORDS", "BUSINESSES", "HUB", "ADMIN"],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Rogue COMPANY_ADMIN directory entry targeting Company A rejected
  await assertFails(
    eveDb.collection("company_directory").doc("d".repeat(64)).set({
      companyId: COMP_A,
      companyName: "Hijacked",
      loginId: "eve_admin",
      accountType: "COMPANY_ADMIN",
      staffId: "admin2",
      displayName: "Eve",
      role: "SUPER_ADMIN",
      allowedModules: ["FARMER"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_A,
      active: true,
      createdByUid: EVE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Strict company isolation: Company B cannot read or write Company A data", async () => {
  const { aliceDb, ts } = await setupCompanyA();
  await assertSucceeds(
    aliceDb.collection("companies").doc(COMP_A).collection("records").doc("rec_a1").set({
      companyId: COMP_A,
      userId: ALICE_UID,
      verticalId: 1,
      recordType: "Dealer",
      title: "Krushi Kendra",
      subtitle: "Dealer",
      locationName: "Sangli",
      latitude: 16.85,
      longitude: 74.58,
      amountInr: 0,
      quantity: 1,
      status: "OPEN",
      branchName: "Sangli",
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie sets up Company B
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertSucceeds(
    charlieDb.collection("companies").doc(COMP_B).set({
      companyId: COMP_B,
      name: "Durva Nashik",
      branchLocation: "Nashik",
      loginId: "durva_nashik",
      ownerUid: CHARLIE_UID,
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    charlieDb.collection("company_directory").doc(COMP_B_DIR_KEY).set({
      companyId: COMP_B,
      companyName: "Durva Nashik",
      loginId: "durva_nashik",
      accountType: "COMPANY_ADMIN",
      staffId: "admin",
      displayName: "Nashik Admin",
      role: "SUPER_ADMIN",
      allowedModules: ["FARMER", "SCHEDULE", "PRODUCT", "DEALER", "CONSULTANT", "RECORDS", "BUSINESSES", "HUB", "ADMIN"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_B,
      active: true,
      createdByUid: CHARLIE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    charlieDb.collection("companies").doc(COMP_B).collection("members").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      companyId: COMP_B,
      directoryKey: COMP_B_DIR_KEY,
      passwordHash: HASH_B,
      loginId: "durva_nashik",
      displayName: "Nashik Admin",
      accountType: "COMPANY_ADMIN",
      staffId: "admin",
      role: "SUPER_ADMIN",
      allowedModules: ["FARMER", "SCHEDULE", "PRODUCT", "DEALER", "CONSULTANT", "RECORDS", "BUSINESSES", "HUB", "ADMIN"],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie CANNOT read Company A's records, farmers, or members
  await assertFails(charlieDb.collection("companies").doc(COMP_A).get());
  await assertFails(charlieDb.collection("companies").doc(COMP_A).collection("records").get());
  await assertFails(charlieDb.collection("companies").doc(COMP_A).collection("farmers").get());
  await assertFails(charlieDb.collection("companies").doc(COMP_A).collection("businesses").get());
});

test("Staff RBAC permissions and instant server-side revocation", async () => {
  const { aliceDb, ts } = await setupCompanyA();

  // Admin creates a Staff account restricted to FARMER and SCHEDULE only
  await assertSucceeds(
    aliceDb.collection("company_directory").doc(STAFF_A_DIR_KEY).set({
      companyId: COMP_A,
      companyName: "Durva Agro Sangli",
      loginId: "rahul_field",
      accountType: "STAFF",
      staffId: "staff_rahul",
      displayName: "Rahul Field",
      role: "FIELD_OPERATOR",
      allowedModules: ["FARMER", "SCHEDULE"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_STAFF,
      active: true,
      createdByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("companies").doc(COMP_A).collection("staff_accounts").doc("staff_rahul").set({
      staffId: "staff_rahul",
      companyId: COMP_A,
      loginId: "rahul_field",
      directoryKey: STAFF_A_DIR_KEY,
      displayName: "Rahul Field",
      role: "FIELD_OPERATOR",
      allowedModules: ["FARMER", "SCHEDULE"],
      active: true,
      createdByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  // Staff joins with matching directory proof
  await assertSucceeds(
    staffDb.collection("companies").doc(COMP_A).collection("members").doc(STAFF_UID).set({
      userId: STAFF_UID,
      companyId: COMP_A,
      directoryKey: STAFF_A_DIR_KEY,
      passwordHash: HASH_STAFF,
      loginId: "rahul_field",
      displayName: "Rahul Field",
      accountType: "STAFF",
      staffId: "staff_rahul",
      role: "FIELD_OPERATOR",
      allowedModules: ["FARMER", "SCHEDULE"],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Staff CAN create Farmer
  await assertSucceeds(
    staffDb.collection("companies").doc(COMP_A).collection("farmers").doc("farmer_by_staff").set({
      companyId: COMP_A,
      userId: STAFF_UID,
      verticalId: 1,
      fullName: "Vijay Shinde",
      mobileNumber: "9123456789",
      country: "India",
      state: "Maharashtra",
      district: "Sangli",
      taluka: "Miraj",
      village: "Mhaishal",
      pinCode: "416409",
      latitude: 16.82,
      longitude: 74.61,
      dealerName: "",
      dealerOwner: "",
      dealerPhone: "",
      cropsJson: "[]",
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Staff CANNOT create Business or UI Override or Staff Account (no ADMIN/BUSINESSES permission)
  await assertFails(
    staffDb.collection("companies").doc(COMP_A).collection("businesses").doc("biz_unauthorized").set({
      companyId: COMP_A,
      userId: STAFF_UID,
      verticalId: 4,
      name: "Unauthorized Biz",
      sector: "GENERAL",
      branchLocation: "Miraj",
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    staffDb.collection("companies").doc(COMP_A).collection("ui_overrides").doc("v1_title").set({
      companyId: COMP_A,
      tenantId: "ps_durva_kavach",
      verticalId: 1,
      fieldKey: "title",
      customLabel: "Hacked",
      updatedByUid: STAFF_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Instant revocation: Alice disables staff in company_directory
  await assertSucceeds(
    aliceDb.collection("company_directory").doc(STAFF_A_DIR_KEY).update({
      active: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Staff immediately loses read & write access to Company A
  await assertFails(staffDb.collection("companies").doc(COMP_A).collection("farmers").get());
  await assertFails(
    staffDb.collection("companies").doc(COMP_A).collection("farmers").doc("farmer_by_staff").update({
      village: "Tampered",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Future timestamp and ghost field updates are rejected", async () => {
  const { aliceDb, ts } = await setupCompanyA();
  const future = new Date(Date.now() + 60000);

  await assertFails(
    aliceDb.collection("companies").doc(COMP_A).collection("businesses").doc("biz_bad").set({
      companyId: COMP_A,
      userId: ALICE_UID,
      verticalId: 4,
      name: "Future Biz",
      sector: "GENERAL",
      branchLocation: "Pune",
      deleted: false,
      createdAt: future,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("companies").doc(COMP_A).collection("businesses").doc("biz_ghost").set({
      companyId: COMP_A,
      userId: ALICE_UID,
      verticalId: 4,
      name: "Ghost Biz",
      sector: "GENERAL",
      branchLocation: "Pune",
      ghostField: true,
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Product OperationRecord allows rich bilingual notes up to 4000 chars and rejects >4000", async () => {
  const { aliceDb, ts } = await setupCompanyA();
  const richNotes = JSON.stringify({
    t: "P",
    nm: "कोराजन",
    co: "FMC India",
    ct: "Insecticide (कीटकनाशक)",
    moa: "IRAC Group 28 - Ryanodine Receptor Modulator",
    cmp: "Chlorantraniliprole 18.5% w/w SC",
    crp: "Grapes, Pomegranate, Tomato, Cotton, Sugarcane, Chilli, Rice, Soybean",
    pst: "Fruit Borer, Stem Borer, Lepidopteran Caterpillars, Early Shoot Borer, Pod Borer",
    spd: "0.3 - 0.4 ml/ltr (60 ml/acre)",
    drd: "N/A",
    dnd: "N/A",
    bsd: "N/A",
    tip: "Apply at early instar larval stage. Verify official label before spraying across crops."
  }).padEnd(1300, " ");

  await assertSucceeds(
    aliceDb.collection("companies").doc(COMP_A).collection("records").doc("prod_1").set({
      companyId: COMP_A,
      userId: ALICE_UID,
      verticalId: 1,
      recordType: "Product",
      title: "Coragen (कोराजन)",
      subtitle: "FMC India • Insecticide (कीटकनाशक)",
      locationName: "150 ml",
      latitude: 16.8524,
      longitude: 74.5815,
      amountInr: 1650,
      quantity: 1,
      status: "OPEN",
      branchName: "Sangli",
      notes: richNotes,
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("companies").doc(COMP_A).collection("records").doc("prod_too_big").set({
      companyId: COMP_A,
      userId: ALICE_UID,
      verticalId: 1,
      recordType: "Product",
      title: "Oversized Product",
      subtitle: "Test",
      locationName: "100 ml",
      latitude: 16.8524,
      longitude: 74.5815,
      amountInr: 100,
      quantity: 1,
      status: "OPEN",
      branchName: "Sangli",
      notes: "x".repeat(4001),
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Cloud user_sessions restores company membership after reinstall and blocks cross-user access", async () => {
  const { ts } = await setupCompanyA();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("user_sessions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      companyId: COMP_A,
      directoryKey: COMP_A_DIR_KEY,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("user_sessions").doc(ALICE_UID).get());
  await assertFails(eveDb.collection("user_sessions").doc(ALICE_UID).get());
  await assertFails(eveDb.collection("user_sessions").get());
  await assertSucceeds(aliceDb.collection("user_sessions").doc(ALICE_UID).delete());
});

test("Master Admin can monitor all companies while companies stay isolated from each other", async () => {
  const { aliceDb, ts } = await setupCompanyA();
  await assertSucceeds(
    aliceDb.collection("companies").doc(COMP_A).collection("farmers").doc("farmer_mon_1").set({
      companyId: COMP_A,
      userId: ALICE_UID,
      verticalId: 1,
      fullName: "Suresh Jadhav",
      mobileNumber: "9876543210",
      country: "India",
      state: "Maharashtra",
      district: "Sangli",
      taluka: "Miraj",
      village: "Kupwad",
      pinCode: "416436",
      latitude: 16.85,
      longitude: 74.58,
      dealerName: "",
      dealerOwner: "",
      dealerPhone: "",
      cropsJson: "[]",
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const masterAdminDb = testEnv.authenticatedContext("master_admin_uid", {
    email: "primeshrivardhan@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(masterAdminDb.collection("companies").get());
  await assertSucceeds(masterAdminDb.collection("companies").doc(COMP_A).collection("farmers").get());
  await assertSucceeds(masterAdminDb.collection("companies").doc(COMP_A).collection("records").get());
  await assertSucceeds(masterAdminDb.collection("companies").doc(COMP_A).collection("businesses").get());
});

test("Company-scoped login_aliases allows same mobile number across two companies and rejects plaintext portalPin", async () => {
  const { aliceDb, ts } = await setupCompanyA();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    charlieDb.collection("companies").doc(COMP_B).set({
      companyId: COMP_B,
      name: "Durva Nashik",
      branchLocation: "Nashik",
      loginId: "durva_nashik",
      ownerUid: CHARLIE_UID,
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    charlieDb.collection("company_directory").doc(COMP_B_DIR_KEY).set({
      companyId: COMP_B,
      companyName: "Durva Nashik",
      loginId: "durva_nashik",
      accountType: "COMPANY_ADMIN",
      staffId: "admin",
      displayName: "Nashik Admin",
      role: "SUPER_ADMIN",
      allowedModules: ["FARMER", "SCHEDULE", "PRODUCT", "DEALER", "CONSULTANT", "RECORDS", "BUSINESSES", "HUB", "ADMIN"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_B,
      active: true,
      createdByUid: CHARLIE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    charlieDb.collection("companies").doc(COMP_B).collection("members").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      companyId: COMP_B,
      directoryKey: COMP_B_DIR_KEY,
      passwordHash: HASH_B,
      loginId: "durva_nashik",
      displayName: "Nashik Admin",
      accountType: "COMPANY_ADMIN",
      staffId: "admin",
      role: "SUPER_ADMIN",
      allowedModules: ["FARMER", "SCHEDULE", "PRODUCT", "DEALER", "CONSULTANT", "RECORDS", "BUSINESSES", "HUB", "ADMIN"],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const MOBILE_ALIAS = "e".repeat(64);
  const FARMER_A_SCOPED_KEY = "f".repeat(64);
  const FARMER_B_SCOPED_KEY = "1".repeat(64);

  // Company A and Company B both register farmer mobile 9876543210 under their own scoped keys & aliases
  await assertSucceeds(
    aliceDb.collection("company_directory").doc(FARMER_A_SCOPED_KEY).set({
      companyId: COMP_A,
      companyName: "Durva Agro Sangli",
      loginId: "9876543210",
      accountType: "STAFF",
      staffId: "farmer_a1",
      displayName: "Farmer A",
      role: "CLIENT",
      allowedModules: ["SCHEDULE"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_A,
      active: true,
      createdByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("login_aliases").doc(MOBILE_ALIAS).collection("entries").doc(COMP_A).set({
      aliasKey: MOBILE_ALIAS,
      companyId: COMP_A,
      companyName: "Durva Agro Sangli",
      directoryKey: FARMER_A_SCOPED_KEY,
      staffId: "farmer_a1",
      active: true,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    charlieDb.collection("company_directory").doc(FARMER_B_SCOPED_KEY).set({
      companyId: COMP_B,
      companyName: "Durva Nashik",
      loginId: "9876543210",
      accountType: "STAFF",
      staffId: "farmer_b1",
      displayName: "Farmer B",
      role: "CLIENT",
      allowedModules: ["SCHEDULE"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_B,
      active: true,
      createdByUid: CHARLIE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    charlieDb.collection("login_aliases").doc(MOBILE_ALIAS).collection("entries").doc(COMP_B).set({
      aliasKey: MOBILE_ALIAS,
      companyId: COMP_B,
      companyName: "Durva Nashik",
      directoryKey: FARMER_B_SCOPED_KEY,
      staffId: "farmer_b1",
      active: true,
      updatedAt: ts,
    })
  );

  // Any signed-in device can resolve active alias entries for a known loginId aliasKey
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("login_aliases").doc(MOBILE_ALIAS).collection("entries").where("active", "==", true).get()
  );
  // Top-level alias collection cannot be listed
  await assertFails(bobDb.collection("login_aliases").get());

  // Plaintext portalPin must be rejected in /farmers
  await assertFails(
    aliceDb.collection("companies").doc(COMP_A).collection("farmers").doc("farmer_plain_bad").set({
      companyId: COMP_A,
      userId: ALICE_UID,
      verticalId: 1,
      fullName: "Bad Plaintext",
      mobileNumber: "9876543210",
      portalPin: "123456",
      country: "India",
      state: "Maharashtra",
      district: "Sangli",
      taluka: "Miraj",
      village: "Kupwad",
      pinCode: "416436",
      latitude: 16.85,
      longitude: 74.58,
      dealerName: "",
      dealerOwner: "",
      dealerPhone: "",
      cropsJson: "[]",
      deleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Deactivated mobile slot can be reclaimed by new farmer in same company; Staff with FARMER permission can provision CLIENT but cannot escalate", async () => {
  const { aliceDb, ts } = await setupCompanyA();

  // Admin creates Staff with FARMER permission
  await assertSucceeds(
    aliceDb.collection("company_directory").doc(STAFF_A_DIR_KEY).set({
      companyId: COMP_A,
      companyName: "Durva Agro Sangli",
      loginId: "field_op",
      accountType: "STAFF",
      staffId: "staff_field_op",
      displayName: "Field Operator",
      role: "FIELD_OPERATOR",
      allowedModules: ["FARMER", "SCHEDULE"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_STAFF,
      active: true,
      createdByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  await assertSucceeds(
    staffDb.collection("companies").doc(COMP_A).collection("members").doc(STAFF_UID).set({
      userId: STAFF_UID,
      companyId: COMP_A,
      directoryKey: STAFF_A_DIR_KEY,
      passwordHash: HASH_STAFF,
      loginId: "field_op",
      displayName: "Field Operator",
      accountType: "STAFF",
      staffId: "staff_field_op",
      role: "FIELD_OPERATOR",
      allowedModules: ["FARMER", "SCHEDULE"],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const FARMER_SLOT_KEY = "2".repeat(64);
  const FARMER_ALIAS = "3".repeat(64);

  // Staff CAN provision a CLIENT farmer entry restricted to ["SCHEDULE"]
  await assertSucceeds(
    staffDb.collection("company_directory").doc(FARMER_SLOT_KEY).set({
      companyId: COMP_A,
      companyName: "Durva Agro Sangli",
      loginId: "9988776655",
      accountType: "STAFF",
      staffId: "farmer_one",
      displayName: "Farmer One",
      role: "CLIENT",
      allowedModules: ["SCHEDULE"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_A,
      active: true,
      createdByUid: STAFF_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    staffDb.collection("login_aliases").doc(FARMER_ALIAS).collection("entries").doc(COMP_A).set({
      aliasKey: FARMER_ALIAS,
      companyId: COMP_A,
      companyName: "Durva Agro Sangli",
      directoryKey: FARMER_SLOT_KEY,
      staffId: "farmer_one",
      active: true,
      updatedAt: ts,
    })
  );

  // Staff CANNOT escalate a directory entry to FIELD_OPERATOR or ADMIN modules
  await assertFails(
    staffDb.collection("company_directory").doc("4".repeat(64)).set({
      companyId: COMP_A,
      companyName: "Durva Agro Sangli",
      loginId: "rogue_staff",
      accountType: "STAFF",
      staffId: "staff_rogue",
      displayName: "Rogue",
      role: "AGRI_MANAGER",
      allowedModules: ["FARMER", "ADMIN"],
      passwordSalt: SALT_SAMPLE,
      passwordHash: HASH_A,
      active: true,
      createdByUid: STAFF_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot reassign staffId while slot is still active
  await assertFails(
    aliceDb.collection("company_directory").doc(FARMER_SLOT_KEY).update({
      staffId: "farmer_two",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Deactivate old slot first, then reclaim for farmer_two
  await assertSucceeds(
    aliceDb.collection("company_directory").doc(FARMER_SLOT_KEY).update({
      active: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("company_directory").doc(FARMER_SLOT_KEY).update({
      staffId: "farmer_two",
      displayName: "Farmer Two",
      active: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
