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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validListingPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    sellerName: "أبو محمد الأحسائي",
    title: "تمر خلاص الأحساء فاخر",
    description: "إنتاج مزارع العيون طازج ونظيف مع توصيل داخل الأحساء.",
    price: 180,
    category: "نوادر الأحساء",
    district: "العيون",
    imageKey: "img_ahsa_dates",
    latitude: 25.605,
    longitude: 49.575,
    pinned: false,
    commissionPledged: true,
    status: "active",
    highestBid: 0,
    repliesCount: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write listings or profiles", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("listings").where("status", "in", ["active", "sold"]).get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("listings").doc("ad_1").set(validListingPayload(ALICE_UID)));
});

test("User profile isolation and wallet bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      walletPoints: 50,
      defaultDistrict: "الهفوف",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ walletPoints: 0 }));

  // Negative wallet points blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletPoints: -5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Listing creation enforces mandatory 5% commission pledge and blocks extra id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid Kotlin-aligned payload
  await assertSucceeds(
    aliceDb.collection("listings").doc("ad_valid").set(validListingPayload(ALICE_UID))
  );

  // Reject missing commission pledge
  await assertFails(
    aliceDb.collection("listings").doc("ad_no_pledge").set(
      validListingPayload(ALICE_UID, { commissionPledged: false })
    )
  );

  // Reject @DocumentId "id" key inside body
  await assertFails(
    aliceDb.collection("listings").doc("ad_with_id").set(
      validListingPayload(ALICE_UID, { id: "ad_with_id" })
    )
  );

  // Filtered query matches Kotlin observeListings()
  await assertSucceeds(
    aliceDb.collection("listings").where("status", "in", ["active", "sold"]).get()
  );

  // Unfiltered query must fail
  await assertFails(aliceDb.collection("listings").get());
});

test("Buyers can post replies/bids and update listing aggregates only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("listings").doc("ad_bid").set(validListingPayload(ALICE_UID))
  );

  await assertSucceeds(
    bobDb.collection("listings").doc("ad_bid").collection("replies").doc("rep_1").set({
      listingId: "ad_bid",
      listingOwnerId: ALICE_UID,
      userId: BOB_UID,
      authorName: "سالم",
      text: "أسوم بـ 160 ريال",
      bidAmount: 160,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("listings").doc("ad_bid").update({
      highestBid: 160,
      repliesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Buyer cannot tamper with listing price or title
  await assertFails(
    bobDb.collection("listings").doc("ad_bid").update({
      price: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Direct conversations restrict access to participants only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_789").firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").set({
      listingId: "ad_1",
      listingTitle: "سيارة",
      buyerId: BOB_UID,
      buyerName: "سالم",
      sellerId: ALICE_UID,
      sellerName: "أحمد",
      participantUids: [BOB_UID, ALICE_UID],
      lastMessage: "السلام عليكم",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(eveDb.collection("conversations").doc("conv_1").get());
});
