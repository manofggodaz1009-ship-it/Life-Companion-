const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const VALID_SHA256 = "a".repeat(64);
const VALID_SALT = "MDEyMzQ1Njc4OWFiY2RlZg==";
const VALID_IV = "MTIzNDU2Nzg5MDEy";
const VALID_CIPHER = "ZW5jcnlwdGVkX3BheWxvYWRfZGF0YQ==";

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

test("Unauthenticated user: denied all reads and writes including ebooks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("encrypted_records").get());
  await assertFails(unauthDb.collection("ebooks").where("visibility", "==", "PUBLIC").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("encrypted_records").doc("rec_1").set({
      userId: ALICE_UID,
      recordType: "NOTE",
      ivBase64: VALID_IV,
      ciphertextBase64: VALID_CIPHER,
      checksumSha256: VALID_SHA256,
      clientUpdatedAtMillis: Date.now(),
      deletedFlag: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid UserSyncAccount create & partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Antony Daniel",
      syncEnabled: true,
      keySaltBase64: VALID_SALT,
      keyVerifierCipherBase64: VALID_CIPHER,
      keyVerifierIvBase64: VALID_IV,
      lastSyncSummary: "0 records",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastSyncSummary: "5 encrypted records",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Authenticated owner: valid EncryptedSyncRecord create, list, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("encrypted_records").doc("NOTE_1").set({
      userId: ALICE_UID,
      recordType: "NOTE",
      ivBase64: VALID_IV,
      ciphertextBase64: VALID_CIPHER,
      checksumSha256: VALID_SHA256,
      clientUpdatedAtMillis: 1730000000000,
      deletedFlag: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection aligned with Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("encrypted_records").get()
  );

  // Partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("encrypted_records").doc("NOTE_1").update({
      ivBase64: VALID_IV,
      ciphertextBase64: VALID_CIPHER + "QQ==",
      checksumSha256: "b".repeat(64),
      clientUpdatedAtMillis: 1730000001000,
      deletedFlag: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' leakage inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("encrypted_records").doc("NOTE_2").set({
      id: "NOTE_2",
      userId: ALICE_UID,
      recordType: "NOTE",
      ivBase64: VALID_IV,
      ciphertextBase64: VALID_CIPHER,
      checksumSha256: VALID_SHA256,
      clientUpdatedAtMillis: 1730000000000,
      deletedFlag: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("encrypted_records").doc("NOTE_1").delete()
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's account or encrypted records", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    const ts = new Date(Date.now() - 10000);
    await adminDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      syncEnabled: true,
      keySaltBase64: VALID_SALT,
      keyVerifierCipherBase64: VALID_CIPHER,
      keyVerifierIvBase64: VALID_IV,
      createdAt: ts,
      updatedAt: ts,
    });
    await adminDb.collection("users").doc(BOB_UID).collection("encrypted_records").doc("bob_rec").set({
      userId: BOB_UID,
      recordType: "FINANCE",
      ivBase64: VALID_IV,
      ciphertextBase64: VALID_CIPHER,
      checksumSha256: VALID_SHA256,
      clientUpdatedAtMillis: 1730000000000,
      deletedFlag: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("encrypted_records").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("encrypted_records").doc("bob_rec").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("encrypted_records").doc("bob_rec").delete()
  );
});

test("E-Books: Public vs Private visibility enforcement and owner-only toggle/delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Alice creates a PRIVATE ebook
  await assertSucceeds(
    aliceDb.collection("ebooks").doc("book_priv_1").set({
      ownerUid: ALICE_UID,
      ownerName: "Antony Daniel",
      title: "Private Sermon Notes",
      author: "Antony Daniel",
      category: "Ministry",
      description: "Draft manuscript",
      visibility: "PRIVATE",
      mimeType: "text/plain",
      fileSizeBytes: 120,
      contentBase64: "SGVsbG8gV29ybGQ=",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice creates a PUBLIC ebook
  await assertSucceeds(
    aliceDb.collection("ebooks").doc("book_pub_1").set({
      ownerUid: ALICE_UID,
      ownerName: "Antony Daniel",
      title: "Faithful Life Devotional",
      author: "Antony Daniel",
      category: "Christian",
      description: "Open devotional",
      visibility: "PUBLIC",
      mimeType: "text/plain",
      fileSizeBytes: 120,
      contentBase64: "SGVsbG8gV29ybGQ=",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob CANNOT read Alice's PRIVATE ebook, and CANNOT do unfiltered list
  await assertFails(bobDb.collection("ebooks").doc("book_priv_1").get());
  await assertFails(bobDb.collection("ebooks").get());

  // Bob CAN read and query PUBLIC ebooks
  await assertSucceeds(bobDb.collection("ebooks").doc("book_pub_1").get());
  await assertSucceeds(bobDb.collection("ebooks").where("visibility", "==", "PUBLIC").get());

  // Bob CANNOT toggle Alice's book visibility or delete it
  await assertFails(
    bobDb.collection("ebooks").doc("book_pub_1").update({
      visibility: "PRIVATE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("ebooks").doc("book_pub_1").delete());

  // Alice CAN toggle her PRIVATE ebook to PUBLIC, and now Bob can read it
  await assertSucceeds(
    aliceDb.collection("ebooks").doc("book_priv_1").update({
      visibility: "PUBLIC",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(bobDb.collection("ebooks").doc("book_priv_1").get());

  // Invalid visibility enum must fail
  await assertFails(
    aliceDb.collection("ebooks").doc("book_priv_1").update({
      visibility: "EVERYONE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can delete her own book
  await assertSucceeds(aliceDb.collection("ebooks").doc("book_priv_1").delete());
});
