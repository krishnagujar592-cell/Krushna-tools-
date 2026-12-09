const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_cust_101";
const BOB_UID = "bob_cust_202";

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

// --- 1. UNAUTHENTICATED ACCESS MUST BE DENIED ---

test("Unauthenticated user: cannot read or write customer profiles or PDFs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("pdfs").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("pdf_1")
      .set({
        userId: ALICE_UID,
        fileName: "unauthorized.pdf",
        mimeType: "application/pdf",
        toolName: "Merge PDFs",
        sizeBytes: 1024,
        pageCount: 2,
        summary: "Blocked",
        cloudBackedUp: false,
        createdAt: now,
        updatedAt: now,
      })
  );
});

// --- 2. CUSTOMER PROFILE OWNERSHIP & SCHEMA VALIDATION ---

test("Authenticated customer: valid profile create and partial update succeed; ghost/immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Mirror Kotlin CustomerProfile create payload (no @DocumentId id key, optional keys present)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Krushna Gujar",
      email: "krushna@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Read own profile succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Listing all users must always fail (PII isolation)
  await assertFails(aliceDb.collection("users").get());

  // Partial update of mutable fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Krushna Studio",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mutating immutable createdAt must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Shadow update with ghost field must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

// --- 3. PER-CUSTOMER PDF VAULT CREATE, LIST, UPDATE, DELETE ---

test("Authenticated customer: saving, listing, updating, and deleting own PDFs succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Mirror Kotlin CustomerPdfRepository.savePdfDocument create payload (with base64 backup)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("pdf_invoice_01")
      .set({
        userId: ALICE_UID,
        fileName: "Invoice_March.pdf",
        mimeType: "application/pdf",
        toolName: "Invoice Generator",
        sizeBytes: 24500,
        pageCount: 2,
        summary: "Generated print-ready invoice",
        contentBase64: "JVBERi0xLjQK",
        cloudBackedUp: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Mirror create payload WITHOUT optional contentBase64 (large PDF metadata record)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("pdf_large_02")
      .set({
        userId: ALICE_UID,
        fileName: "Brochure_HD.pdf",
        mimeType: "application/pdf",
        toolName: "Merge PDFs",
        sizeBytes: 1850000,
        pageCount: 14,
        summary: "Merged 14 pages",
        cloudBackedUp: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Mirror Kotlin observeCustomerPdfs query: collection("users").document(uid).collection("pdfs").orderBy("createdAt", DESC)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Partial rename/summary update succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("pdf_invoice_01")
      .update({
        fileName: "Invoice_March_Final.pdf",
        summary: "Verified invoice",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Delete own PDF succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("pdf_large_02")
      .delete()
  );
});

// --- 4. CROSS-CUSTOMER ISOLATION (STRICT MULTI-TENANCY) ---

test("Cross-customer isolation: Customer B cannot read, list, write, or delete Customer A's PDFs or profile", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Customer",
      email: "alice@example.com",
      createdAt: created,
      updatedAt: created,
    });
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("alice_secret_pdf")
      .set({
        userId: ALICE_UID,
        fileName: "Private_Contract.pdf",
        mimeType: "application/pdf",
        toolName: "AI Scan Report",
        sizeBytes: 12000,
        pageCount: 3,
        summary: "Confidential",
        cloudBackedUp: true,
        contentBase64: "JVBERi0xLjQK",
        createdAt: created,
        updatedAt: created,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Bob cannot get Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Bob cannot get or list Alice's PDFs
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("alice_secret_pdf")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("pdfs").get()
  );
  // Bob cannot inject or modify or delete inside Alice's vault
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("alice_secret_pdf")
      .update({
        fileName: "Hijacked.pdf",
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("alice_secret_pdf")
      .delete()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("bob_inject")
      .set({
        userId: BOB_UID,
        fileName: "Injected.pdf",
        mimeType: "application/pdf",
        toolName: "Merge",
        sizeBytes: 100,
        pageCount: 1,
        summary: "Spoof",
        cloudBackedUp: false,
        createdAt: created,
        updatedAt: created,
      })
  );
});

// --- 5. SCHEMA BOUNDS, FUTURE TIMESTAMPS & @DocumentId GUARD ---

test("Schema validation rejects @DocumentId 'id' field, future timestamps, spoofing, and invalid types", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const future = new Date(Date.now() + 60000);

  // Reject extra 'id' field (must not collide with @DocumentId)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("pdf_bad_id")
      .set({
        id: "pdf_bad_id",
        userId: ALICE_UID,
        fileName: "Bad.pdf",
        mimeType: "application/pdf",
        toolName: "Merge",
        sizeBytes: 100,
        pageCount: 1,
        summary: "Extra id key",
        cloudBackedUp: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject spoofed userId mismatch
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("pdf_spoof")
      .set({
        userId: BOB_UID,
        fileName: "Spoof.pdf",
        mimeType: "application/pdf",
        toolName: "Merge",
        sizeBytes: 100,
        pageCount: 1,
        summary: "Spoof",
        cloudBackedUp: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("pdf_future")
      .set({
        userId: ALICE_UID,
        fileName: "Future.pdf",
        mimeType: "application/pdf",
        toolName: "Merge",
        sizeBytes: 100,
        pageCount: 1,
        summary: "Tampered clock",
        cloudBackedUp: false,
        createdAt: future,
        updatedAt: future,
      })
  );

  // Reject empty fileName or negative sizeBytes
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pdfs")
      .doc("pdf_empty")
      .set({
        userId: ALICE_UID,
        fileName: "",
        mimeType: "application/pdf",
        toolName: "Merge",
        sizeBytes: -5,
        pageCount: 1,
        summary: "Invalid",
        cloudBackedUp: false,
        createdAt: now,
        updatedAt: now,
      })
  );
});
