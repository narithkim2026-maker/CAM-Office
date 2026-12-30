const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_office_1";
const BOB_UID = "bob_office_2";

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

function baseDoc(uid, docType = "WRITER") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Q4 Executive Brief",
    docType,
    folder: "My Documents",
    starred: false,
    trashed: false,
    tags: ["work", "q4"],
    previewText: "Prepared for leadership review.",
    wordCount: 42,
    pageCount: 1,
    zoomPercent: 100,
    themeId: "CLASSIC",
    sheetNames: docType === "SPREADSHEET" ? ["Sheet1"] : [],
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any document", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("documents").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").set(baseDoc(ALICE_UID))
  );
});

test("Owner can CRUD documents, blocks, cells, slides, annotations, comments, and preferences", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1");
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(docRef.set(baseDoc(ALICE_UID, "WRITER")));
  await assertSucceeds(docRef.update({ title: "Q4 Final Brief", starred: true, updatedAt: new Date(Date.now() - 500) }));

  // Writer block
  const blockRef = docRef.collection("blocks").doc("blk_1");
  await assertSucceeds(blockRef.set({
    order: 0,
    blockType: "H1",
    text: "Executive Summary",
    bold: true,
    italic: false,
    underline: false,
    strikethrough: false,
    fontSize: 22,
    fontFamily: "SANS",
    align: "LEFT",
    textColorHex: "#0F172A",
    highlightHex: "",
    checked: false,
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(blockRef.update({ text: "Updated Summary", updatedAt: new Date(Date.now() - 500) }));

  // Spreadsheet cell
  const cellRef = docRef.collection("cells").doc("S1_R0_C0");
  await assertSucceeds(cellRef.set({
    sheetName: "Sheet1",
    row: 0,
    col: 0,
    rawValue: "=SUM(A2:A5)",
    bold: true,
    italic: false,
    align: "RIGHT",
    bgColorHex: "#EFF6FF",
    textColorHex: "#0F172A",
    numberFormat: "CURRENCY",
    createdAt: past,
    updatedAt: past,
  }));

  // Slide
  const slideRef = docRef.collection("slides").doc("sld_1");
  await assertSucceeds(slideRef.set({
    order: 0,
    layout: "TITLE_COVER",
    title: "2027 Product Roadmap",
    subtitle: "CAM-Office Strategy Review",
    bullets: ["Q1 Growth", "Q2 Expansion"],
    speakerNotes: "Pause after intro slide.",
    accentHex: "#2563EB",
    bgStyle: "ARTWORK",
    transition: "FADE",
    createdAt: past,
    updatedAt: past,
  }));

  // PDF annotation
  const annRef = docRef.collection("annotations").doc("ann_1");
  await assertSucceeds(annRef.set({
    pageNumber: 1,
    annType: "STAMP",
    text: "APPROVED",
    colorHex: "#059669",
    posX: 0.65,
    posY: 0.2,
    widthFrac: 0.28,
    createdAt: past,
    updatedAt: past,
  }));

  // Review comment
  const commentRef = docRef.collection("comments").doc("cmt_1");
  await assertSucceeds(commentRef.set({
    authorName: "Alice",
    text: "Please verify Q4 margin figure.",
    anchorLabel: "Section 1",
    resolved: false,
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(commentRef.update({ resolved: true, updatedAt: new Date(Date.now() - 500) }));

  // Preferences
  const prefRef = aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences");
  await assertSucceeds(prefRef.set({
    userId: ALICE_UID,
    darkMode: false,
    autoSave: true,
    showRuler: true,
    showStatusBar: true,
    ribbonCompact: false,
    defaultZoom: 100,
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(prefRef.update({ darkMode: true, updatedAt: new Date(Date.now() - 500) }));

  // Subcollection list queries match Kotlin repo queries
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("documents").get());
  await assertSucceeds(docRef.collection("blocks").orderBy("order").get());
  await assertSucceeds(docRef.collection("cells").get());
  await assertSucceeds(docRef.collection("slides").orderBy("order").get());
  await assertSucceeds(docRef.collection("annotations").get());
  await assertSucceeds(docRef.collection("comments").get());
});

test("Cross-user isolation blocks Bob from reading or writing Alice's docs", async () => {
  const past = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).collection("documents").doc("doc_secret").set(baseDoc(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const target = bobDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_secret");
  await assertFails(target.get());
  await assertFails(target.update({ title: "Hijacked", updatedAt: past }));
  await assertFails(target.delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("documents").get());
});

test("Negative schema guards: extra id field, immutable createdAt/docType, invalid enums, future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docs = aliceDb.collection("users").doc(ALICE_UID).collection("documents");

  // Extra @DocumentId "id" key rejected
  await assertFails(docs.doc("doc_bad_id").set({ ...baseDoc(ALICE_UID), id: "doc_bad_id" }));
  // Invalid docType rejected
  await assertFails(docs.doc("doc_bad_type").set({ ...baseDoc(ALICE_UID), docType: "VIDEO" }));
  // Future timestamp rejected
  await assertFails(docs.doc("doc_future").set({ ...baseDoc(ALICE_UID), createdAt: new Date(Date.now() + 120000) }));

  // Shadow field rejected on create and update
  await assertSucceeds(docs.doc("doc_ok").set(baseDoc(ALICE_UID)));
  await assertFails(docs.doc("doc_ok").update({ isAdmin: true, updatedAt: new Date(Date.now() - 500) }));
  // Immutable docType and createdAt cannot change
  await assertFails(docs.doc("doc_ok").update({ docType: "PDF", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(docs.doc("doc_ok").update({ createdAt: new Date(Date.now() - 500), updatedAt: new Date(Date.now() - 500) }));
  // Invalid zoom range rejected
  await assertFails(docs.doc("doc_ok").update({ zoomPercent: 500, updatedAt: new Date(Date.now() - 500) }));
});
