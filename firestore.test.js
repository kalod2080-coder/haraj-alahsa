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

test("Unauthenticated users can browse public listings but cannot read profiles or write", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(db.collection("listings").where("status", "in", ["active", "sold"]).get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("admin_notifications").get());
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

  // Signed-in participant can check non-existent conversation doc prior to idempotent set()
  await assertSucceeds(bobDb.collection("conversations").doc("conv_1").get());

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
      lastSenderId: BOB_UID,
      lastSenderName: "سالم",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(eveDb.collection("conversations").doc("conv_1").get());

  // Multimedia chat messages: image, voice note, and video
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_img").set({
      senderId: BOB_UID,
      senderName: "سالم",
      text: "📷 صورة",
      messageType: "image",
      mediaData: "AAAA",
      mediaMime: "image/jpeg",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_aud").set({
      senderId: ALICE_UID,
      senderName: "أحمد",
      text: "🎤 رسالة صوتية (8 ث)",
      messageType: "audio",
      mediaData: "BBBB",
      mediaMime: "audio/mp4",
      audioDurationSec: 8,
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_vid").set({
      senderId: BOB_UID,
      senderName: "سالم",
      text: "🎥 مقطع فيديو",
      messageType: "video",
      mediaData: "CCCC",
      mediaMime: "video/mp4",
      localMediaUri: "content://media/external/video/1",
      audioDurationSec: 12,
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
    })
  );

  // Conversation lastMessage + lastSender update
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").update({
      lastMessage: "🎤 رسالة صوتية (8 ث)",
      lastSenderId: ALICE_UID,
      lastSenderName: "أحمد",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject non-participant sending message or invalid messageType
  await assertFails(
    eveDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_eve").set({
      senderId: "eve_789",
      senderName: "Eve",
      text: "hello",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_bad_type").set({
      senderId: BOB_UID,
      senderName: "سالم",
      text: "bad",
      messageType: "executable",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
    })
  );
});

test("Unified users profile fields and admin_notifications real-time rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: "kalod2080@gmail.com" }).firestore();
  const ts = new Date(Date.now() - 2000);

  // Unified user create payload with uid, name, points, lastLoginAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      uid: ALICE_UID,
      displayName: "أحمد الأحسائي",
      name: "أحمد الأحسائي",
      email: "alice@example.com",
      phone: "0551234567",
      walletPoints: 50,
      points: 50,
      defaultDistrict: "الهفوف",
      createdAt: ts,
      updatedAt: ts,
      lastLoginAt: ts,
    })
  );

  // Owner updates lastLoginAt on login
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() - 1000),
      lastLoginAt: new Date(Date.now() - 1000),
    })
  );

  // Only admin can list all users
  await assertSucceeds(adminDb.collection("users").get());
  await assertFails(bobDb.collection("users").get());

  // Customer creates unread admin notification on signup/login
  await assertSucceeds(
    aliceDb.collection("admin_notifications").doc("notif_alice_1").set({
      userId: ALICE_UID,
      title: "عميل جديد انضم لحراج الأحساء 🎉",
      body: "الاسم: أحمد الأحسائي - الجوال: 0551234567 - البريد: alice@example.com",
      userName: "أحمد الأحسائي",
      userPhone: "0551234567",
      userEmail: "alice@example.com",
      timestamp: new Date(Date.now() - 1000),
      isRead: false,
    })
  );

  // Customer cannot spoof another userId or create pre-read notification
  await assertFails(
    bobDb.collection("admin_notifications").doc("notif_spoof").set({
      userId: ALICE_UID,
      title: "spoof",
      body: "spoof",
      userName: "Bob",
      userPhone: "",
      userEmail: "bob@example.com",
      timestamp: new Date(Date.now() - 1000),
      isRead: false,
    })
  );
  await assertFails(
    bobDb.collection("admin_notifications").doc("notif_read").set({
      userId: BOB_UID,
      title: "عميل جديد انضم لحراج الأحساء 🎉",
      body: "الاسم: سالم",
      userName: "سالم",
      userPhone: "",
      userEmail: "bob@example.com",
      timestamp: new Date(Date.now() - 1000),
      isRead: true,
    })
  );

  // Non-admin cannot read or update admin_notifications
  await assertFails(aliceDb.collection("admin_notifications").get());
  await assertFails(bobDb.collection("admin_notifications").doc("notif_alice_1").update({ isRead: true }));

  // Admin can list and mark notifications as read
  await assertSucceeds(adminDb.collection("admin_notifications").get());
  await assertSucceeds(adminDb.collection("admin_notifications").doc("notif_alice_1").update({ isRead: true }));

  // Epoch-ms lastLoginAt & timestamp via SetOptions.merge() with isVerified: false
  const nowMs = Date.now();
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(
      {
        uid: BOB_UID,
        userId: BOB_UID,
        name: "سالم الأحسائي",
        displayName: "سالم الأحسائي",
        phone: "0509876543",
        email: "bob@example.com",
        points: 50,
        walletPoints: 50,
        isVerified: false,
        lastLoginAt: nowMs,
      },
      { merge: true }
    )
  );
  // Owner cannot self-escalate isVerified to true
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(
      { isVerified: true, lastLoginAt: nowMs },
      { merge: true }
    )
  );
  // New user cannot create profile with isVerified: true
  const eveDb = testEnv.authenticatedContext("eve_verify", { email: "eve@example.com" }).firestore();
  await assertFails(
    eveDb.collection("users").doc("eve_verify").set({
      uid: "eve_verify",
      userId: "eve_verify",
      name: "حساب تجريبي",
      displayName: "حساب تجريبي",
      email: "eve@example.com",
      points: 50,
      walletPoints: 50,
      isVerified: true,
      lastLoginAt: nowMs,
    })
  );
  // Admin can update isVerified to true
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Already-verified owner can still merge login with isVerified: true unchanged
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(
      { isVerified: true, lastLoginAt: nowMs + 1000 },
      { merge: true }
    )
  );

  await assertSucceeds(
    bobDb.collection("admin_notifications").doc("notif_bob_ms").set({
      userId: BOB_UID,
      title: "دخول عميل في حراج الأحساء 🔔",
      body: "العميل: سالم الأحسائي - الجوال: 0509876543",
      userName: "سالم الأحسائي",
      userPhone: "0509876543",
      userEmail: "bob@example.com",
      timestamp: nowMs,
      isRead: false,
    })
  );
});

test("Admin can ban and unban users; banned users cannot self-unban or publish listings", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: "kalod2080@gmail.com" }).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      userId: BOB_UID,
      name: "سالم",
      displayName: "سالم",
      email: "bob@example.com",
      walletPoints: 50,
      points: 50,
      isVerified: false,
      isBanned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin bans Bob
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      isBanned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot unban himself
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      isBanned: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Banned Bob cannot create a new listing
  await assertFails(
    bobDb.collection("listings").doc("ad_bob_banned").set(validListingPayload(BOB_UID))
  );

  // Admin unbans Bob
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      isBanned: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unbanned Bob can create a listing again
  await assertSucceeds(
    bobDb.collection("listings").doc("ad_bob_unbanned").set(validListingPayload(BOB_UID))
  );

  // Bob can update his live online presence fields
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      isOnline: true,
      lastActiveAt: Date.now(),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      isOnline: false,
      lastActiveAt: Date.now(),
    })
  );
});

test("Account owner can permanently delete own users profile, wallet logs, seller profile, and listings; others cannot", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      userId: ALICE_UID,
      name: "أحمد",
      displayName: "أحمد",
      email: "alice@example.com",
      walletPoints: 50,
      points: 50,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_logs").doc("log_1").set({
      userId: ALICE_UID,
      title: "مكافأة التسجيل",
      delta: 50,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("seller_profiles").doc(ALICE_UID).set({
      sellerKey: ALICE_UID,
      displayName: "أحمد",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc("ad_alice_del").set(validListingPayload(ALICE_UID))
  );

  // Bob cannot delete Alice's account, wallet log, seller profile, or listing
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wallet_logs").doc("log_1").delete());
  await assertFails(bobDb.collection("seller_profiles").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("listings").doc("ad_alice_del").delete());

  // Alice can query and delete all her own data cleanly
  await assertSucceeds(aliceDb.collection("listings").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("listings").doc("ad_alice_del").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("wallet_logs").doc("log_1").delete());
  await assertSucceeds(aliceDb.collection("seller_profiles").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Signed-in user can publish to /ads with Base64 imageData & reply, and 3rd admin can update commission_rate", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const thirdAdminDb = testEnv.authenticatedContext("admin_3", { email: "qwert.199432@gmail.com" }).firestore();
  const ts = new Date(Date.now() - 2000);

  // Alice publishes new listing into /ads collection with imageData and emulator GPS coords
  await assertSucceeds(
    aliceDb.collection("ads").doc("ad_new_1").set({
      ...validListingPayload(ALICE_UID),
      latitude: 37.421998,
      longitude: -122.084,
      imageData: "ZmFrZV9iYXNlNjRfaW1hZ2U=",
      imageUrl: "",
    })
  );

  // Public/Bob can read active ad in /ads and post a reply/bid
  await assertSucceeds(bobDb.collection("ads").doc("ad_new_1").get());
  await assertSucceeds(
    bobDb.collection("ads").doc("ad_new_1").collection("replies").doc("rep_1").set({
      listingId: "ad_new_1",
      listingOwnerId: ALICE_UID,
      userId: BOB_UID,
      authorName: "سالم",
      text: "أسوم بـ 86000",
      bidAmount: 86000,
      createdAt: ts,
    })
  );

  // Non-admin cannot change commission_rate
  await assertFails(
    aliceDb.collection("app_settings").doc("general").set({
      commission_rate: 1.5,
    })
  );

  // 3rd authorized admin qwert.199432@gmail.com CAN set commission_rate and read/moderate
  await assertSucceeds(
    thirdAdminDb.collection("app_settings").doc("general").set({
      commission_rate: 2.5,
      updatedBy: "qwert.199432@gmail.com",
    })
  );
  await assertSucceeds(bobDb.collection("app_settings").doc("general").get());

  // Out-of-bounds commission rate is rejected
  await assertFails(
    thirdAdminDb.collection("app_settings").doc("general").set({
      commission_rate: 80,
    })
  );
});


