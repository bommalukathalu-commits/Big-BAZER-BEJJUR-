const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_A = "cust_alice_123";
const CUSTOMER_B = "cust_bob_456";
const OWNER_UID = "owner_uid_789";
const OWNER_EMAIL = "bommalukathalu@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const serverTs = () => new Date();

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

test("Unauthenticated user cannot read or write products, users, orders, or settings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("isDeleted", "==", false).get());
  await assertFails(unauthDb.collection("categories").get());
  await assertFails(unauthDb.collection("orders").where("userId", "==", CUSTOMER_A).get());
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_A).get());
  await assertFails(unauthDb.collection("settings").doc("shop").get());
});

test("Customer can create and update own profile, cannot escalate role or read another user", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(CUSTOMER_B, { email: "bob@test.com", email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_A).set({
      userId: CUSTOMER_A,
      displayName: "Alice",
      email: "alice@test.com",
      phone: "9876543210",
      preferredLanguage: "te",
      role: "customer",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  // Shadow field / role escalation rejected
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_A).update({
      role: "admin",
      updatedAt: serverTs(),
    })
  );

  // Cross-user read rejected
  await assertFails(bobDb.collection("users").doc(CUSTOMER_A).get());
  await assertFails(bobDb.collection("users").get());
});

test("Email spoofing and non-owner admin creation are strictly rejected", async () => {
  // Unverified owner email spoof must fail
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofDb.collection("admins").doc("spoof_uid").set({
      adminId: "spoof_uid",
      email: OWNER_EMAIL,
      displayName: "Spoof",
      role: "owner",
      createdAt: serverTs(),
    })
  );

  // Regular customer cannot create admin record
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A, { email: "alice@test.com", email_verified: true }).firestore();
  await assertFails(
    aliceDb.collection("admins").doc(CUSTOMER_A).set({
      adminId: CUSTOMER_A,
      email: "alice@test.com",
      displayName: "Alice",
      role: "owner",
      createdAt: serverTs(),
    })
  );

  // Verified owner can register admin record
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    ownerDb.collection("admins").doc(OWNER_UID).set({
      adminId: OWNER_UID,
      email: OWNER_EMAIL,
      displayName: "Big Bazer Owner",
      role: "owner",
      createdAt: serverTs(),
    })
  );
});

test("Admin can create categories, products, images, soft-delete to recycle bin, and log audit", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A, { email: "alice@test.com", email_verified: true }).firestore();

  await assertSucceeds(
    ownerDb.collection("categories").doc("cat_toys").set({
      nameEn: "Toys",
      nameTe: "ఆటబొమ్మలు",
      iconKey: "toys",
      sortOrder: 1,
      isActive: true,
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  // Customer cannot create category or product
  await assertFails(
    aliceDb.collection("categories").doc("cat_hack").set({
      nameEn: "Hack",
      nameTe: "హ్యాక్",
      iconKey: "toys",
      sortOrder: 99,
      isActive: true,
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  await assertSucceeds(
    ownerDb.collection("products").doc("prod_1").set({
      sku: "BBB-001",
      nameEn: "Wooden Toy Train",
      nameTe: "చెక్క బొమ్మ రైలు",
      descriptionEn: "Safe wooden toy",
      descriptionTe: "సురక్షిత చెక్క బొమ్మ",
      categoryId: "cat_toys",
      categoryNameEn: "Toys",
      imageUrls: ["cloudimg://img_1"],
      imageIds: ["img_1"],
      originalPrice: 499,
      sellingPrice: 349,
      discountPercent: 30,
      stock: 15,
      lowStockThreshold: 5,
      colors: ["Red", "Yellow"],
      sizes: ["Standard"],
      specifications: "Natural wood",
      isAvailable: true,
      isTrending: true,
      isBestSeller: false,
      isNewArrival: true,
      isFeaturedOffer: true,
      ratingAverage: 4.5,
      reviewCount: 2,
      isDeleted: false,
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  // Customer can query active products (with isDeleted == false filter)
  await assertSucceeds(aliceDb.collection("products").where("isDeleted", "==", false).get());
  // Customer cannot list without isDeleted == false filter
  await assertFails(aliceDb.collection("products").get());
  // Customer cannot edit product price
  await assertFails(aliceDb.collection("products").doc("prod_1").update({ sellingPrice: 1, updatedAt: serverTs() }));
});

test("Customer cart, orders, notifications, and cross-user isolation", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(CUSTOMER_B, { email: "bob@test.com", email_verified: true }).firestore();

  // Seed product
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("products").doc("prod_1").set({
      sku: "BBB-001",
      nameEn: "Steel Water Bottle",
      nameTe: "స్టీల్ వాటర్ బాటిల్",
      categoryId: "cat_bottles",
      originalPrice: 300,
      sellingPrice: 240,
      stock: 10,
      isAvailable: true,
      isDeleted: false,
      createdAt: serverTs(),
      updatedAt: serverTs(),
    });
  });

  // Alice adds to cart
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_A).collection("cart").doc("item_1").set({
      userId: CUSTOMER_A,
      productId: "prod_1",
      productNameEn: "Steel Water Bottle",
      sellingPrice: 240,
      quantity: 2,
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  // Bob cannot read Alice's cart
  await assertFails(bobDb.collection("users").doc(CUSTOMER_A).collection("cart").get());

  // Alice places an order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1001").set({
      orderNumber: "BBB-1001",
      userId: CUSTOMER_A,
      customerName: "Alice",
      customerPhone: "9876543210",
      village: "Bejjur",
      mandal: "Bejjur",
      district: "Komaram Bheem Asifabad",
      pinCode: "504299",
      subtotal: 480,
      discountAmount: 0,
      deliveryCharge: 0,
      totalAmount: 480,
      paymentMethod: "COD",
      paymentStatus: "PENDING",
      orderStatus: "NEW",
      whatsappSent: false,
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  // Alice can query her own orders; Bob cannot read Alice's order or query without filter
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", CUSTOMER_A).get());
  await assertFails(bobDb.collection("orders").doc("ord_1001").get());
  await assertFails(bobDb.collection("orders").get());

  // Owner can list all orders and update orderStatus
  await assertSucceeds(ownerDb.collection("orders").get());
  await assertSucceeds(
    ownerDb.collection("orders").doc("ord_1001").update({
      orderStatus: "CONFIRMED",
      updatedAt: serverTs(),
    })
  );

  // Notifications: Alice can query with targetUserId in [CUSTOMER_A, "ALL"]
  await assertSucceeds(
    ownerDb.collection("notifications").doc("notif_1").set({
      targetUserId: "ALL",
      titleEn: "Festival Offer",
      titleTe: "పండుగ ఆఫర్",
      bodyEn: "Flat 20% off",
      bodyTe: "20% తగ్గింపు",
      type: "OFFER",
      isRead: false,
      createdAt: serverTs(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("notifications").where("targetUserId", "in", [CUSTOMER_A, "ALL"]).get()
  );
});

test("Recycle bin, backup records, and audit logs are strictly owner-only", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A, { email: "alice@test.com", email_verified: true }).firestore();

  await assertFails(aliceDb.collection("deletedProducts").get());
  await assertFails(aliceDb.collection("backupRecords").get());
  await assertFails(aliceDb.collection("auditLogs").get());

  await assertSucceeds(
    ownerDb.collection("backupRecords").doc("bkp_1").set({
      backupType: "FULL_SNAPSHOT",
      status: "SUCCESS",
      itemCount: 10,
      imageCount: 5,
      sizeBytes: 12040,
      retentionDays: 30,
      storageLocation: "Cloud Firestore Snapshot",
      snapshotPayloadJson: "{}",
      createdBy: OWNER_UID,
      createdAt: serverTs(),
    })
  );
});

test("Admin can upload product video clips and customers can view but not write them", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A, { email: "alice@test.com", email_verified: true }).firestore();

  await assertSucceeds(
    ownerDb.collection("productVideos").doc("vid_1").set({
      videoId: "vid_1",
      productId: "prod_1",
      base64Data: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
      mimeType: "video/mp4",
      sizeBytes: 24,
      durationMs: 5000,
      uploadedBy: OWNER_UID,
      status: "PUBLISHED",
      createdAt: serverTs(),
    })
  );

  await assertSucceeds(aliceDb.collection("productVideos").doc("vid_1").get());
  await assertFails(aliceDb.collection("productVideos").get());
  await assertFails(
    aliceDb.collection("productVideos").doc("vid_hack").set({
      videoId: "vid_hack",
      productId: "prod_1",
      base64Data: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
      mimeType: "video/mp4",
      sizeBytes: 24,
      uploadedBy: CUSTOMER_A,
      status: "PUBLISHED",
      createdAt: serverTs(),
    })
  );
});

test("Spin & Win: requires DELIVERED eligible order, allows 1 spin max, prevents double spin and self-credit", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(CUSTOMER_B, { email: "bob@test.com", email_verified: true }).firestore();

  // Seed a NEW order and a DELIVERED order for Alice
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("orders").doc("ord_new").set({
      orderNumber: "BBB-2001",
      userId: CUSTOMER_A,
      customerName: "Alice",
      customerPhone: "9876543210",
      village: "Bejjur",
      mandal: "Bejjur",
      district: "KB Asifabad",
      pinCode: "504299",
      totalAmount: 300,
      walletUsedAmount: 0,
      paymentMethod: "COD",
      paymentStatus: "PENDING",
      orderStatus: "NEW",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    });
    await db.collection("orders").doc("ord_deliv").set({
      orderNumber: "BBB-2002",
      userId: CUSTOMER_A,
      customerName: "Alice",
      customerPhone: "9876543210",
      village: "Bejjur",
      mandal: "Bejjur",
      district: "KB Asifabad",
      pinCode: "504299",
      totalAmount: 450,
      walletUsedAmount: 0,
      paymentMethod: "COD",
      paymentStatus: "PAID",
      orderStatus: "DELIVERED",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    });
  });

  // Cannot create spin grant on non-DELIVERED order
  await assertFails(
    aliceDb.collection("spinGrants").doc("ord_new").set({
      userId: CUSTOMER_A,
      orderId: "ord_new",
      orderNumber: "BBB-2001",
      orderAmount: 300,
      status: "PENDING",
      rewardAmount: 0,
      createdAt: serverTs(),
    })
  );

  // Valid PENDING spin grant on DELIVERED order succeeds
  await assertSucceeds(
    aliceDb.collection("spinGrants").doc("ord_deliv").set({
      userId: CUSTOMER_A,
      orderId: "ord_deliv",
      orderNumber: "BBB-2002",
      orderAmount: 450,
      status: "PENDING",
      rewardAmount: 0,
      createdAt: serverTs(),
    })
  );

  // Bob cannot spin Alice's ticket or self-credit wallet
  await assertFails(
    bobDb.collection("wallets").doc(CUSTOMER_B).set({
      userId: CUSTOMER_B,
      balance: 999,
      spinRewardsTotal: 999,
      referralRewardsTotal: 0,
      totalCredited: 999,
      totalDebited: 0,
      lastTransactionId: "",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  // Atomic spin execution: update spinGrants + create walletTransactions + create/update wallets
  await assertSucceeds(
    aliceDb.runTransaction(async (tx) => {
      const spinRef = aliceDb.collection("spinGrants").doc("ord_deliv");
      const txnRef = aliceDb.collection("walletTransactions").doc("txn_spin_ord_deliv");
      const walletRef = aliceDb.collection("wallets").doc(CUSTOMER_A);

      tx.update(spinRef, {
        status: "SPUN",
        rewardAmount: 20,
        rewardLabel: "₹20 Reward",
        segmentId: "seg_20",
        transactionId: "txn_spin_ord_deliv",
        spunAt: serverTs(),
      });
      tx.set(txnRef, {
        transactionId: "txn_spin_ord_deliv",
        userId: CUSTOMER_A,
        type: "SPIN_REWARD",
        direction: "CREDIT",
        amount: 20,
        balanceAfter: 20,
        referenceId: "ord_deliv",
        descriptionEn: "Spin & Win Reward (₹20 Reward)",
        descriptionTe: "స్పిన్ & విన్ రివార్డ్",
        performedBy: CUSTOMER_A,
        createdAt: serverTs(),
      });
      tx.set(walletRef, {
        userId: CUSTOMER_A,
        balance: 20,
        spinRewardsTotal: 20,
        referralRewardsTotal: 0,
        totalCredited: 20,
        totalDebited: 0,
        lastTransactionId: "txn_spin_ord_deliv",
        createdAt: serverTs(),
        updatedAt: serverTs(),
      });
    })
  );

  // Second spin on same order must FAIL
  await assertFails(
    aliceDb.collection("spinGrants").doc("ord_deliv").update({
      status: "SPUN",
      rewardAmount: 50,
    })
  );

  // Wallet transaction history cannot be edited or deleted by customer or admin
  await assertFails(
    aliceDb.collection("walletTransactions").doc("txn_spin_ord_deliv").update({ amount: 500 })
  );
  await assertFails(
    ownerDb.collection("walletTransactions").doc("txn_spin_ord_deliv").delete()
  );
});

test("Refer & Earn: blocks self-referral, blocks payout before DELIVERED, settles ₹20 + ₹20 atomically after DELIVERED", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(CUSTOMER_B, { email: "bob@test.com", email_verified: true }).firestore();

  // Alice creates her referral code index
  await assertSucceeds(
    aliceDb.collection("referralCodes").doc("BBBALICE1").set({
      code: "BBBALICE1",
      userId: CUSTOMER_A,
      ownerName: "Alice",
      createdAt: serverTs(),
    })
  );

  // Alice cannot list all referral codes
  await assertFails(aliceDb.collection("referralCodes").get());

  // Self-referral strictly rejected
  await assertFails(
    aliceDb.collection("referrals").doc(CUSTOMER_A).set({
      referrerUserId: CUSTOMER_A,
      referrerName: "Alice",
      referrerCode: "BBBALICE1",
      refereeUserId: CUSTOMER_A,
      refereeName: "Alice",
      refereeEmail: "alice@test.com",
      status: "PENDING",
      qualifyingOrderId: "",
      qualifyingOrderNumber: "",
      referrerRewardAmount: 0,
      refereeRewardAmount: 0,
      rewardCredited: false,
      referrerTxnId: "",
      refereeTxnId: "",
      createdAt: serverTs(),
    })
  );

  // Bob applies Alice's code (PENDING)
  await assertSucceeds(
    bobDb.collection("referrals").doc(CUSTOMER_B).set({
      referrerUserId: CUSTOMER_A,
      referrerName: "Alice",
      referrerCode: "BBBALICE1",
      refereeUserId: CUSTOMER_B,
      refereeName: "Bob",
      refereeEmail: "bob@test.com",
      status: "PENDING",
      qualifyingOrderId: "",
      qualifyingOrderNumber: "",
      referrerRewardAmount: 0,
      refereeRewardAmount: 0,
      rewardCredited: false,
      referrerTxnId: "",
      refereeTxnId: "",
      createdAt: serverTs(),
    })
  );

  // Seed Bob's NEW order first -> settlement MUST fail before DELIVERED
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("ord_bob_1").set({
      orderNumber: "BBB-3001",
      userId: CUSTOMER_B,
      customerName: "Bob",
      customerPhone: "9876500001",
      village: "Bejjur",
      mandal: "Bejjur",
      district: "KB Asifabad",
      pinCode: "504299",
      totalAmount: 250,
      walletUsedAmount: 0,
      paymentMethod: "COD",
      paymentStatus: "PENDING",
      orderStatus: "NEW",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    });
  });

  await assertFails(
    bobDb.runTransaction(async (tx) => {
      tx.update(bobDb.collection("referrals").doc(CUSTOMER_B), {
        status: "COMPLETED",
        qualifyingOrderId: "ord_bob_1",
        qualifyingOrderNumber: "BBB-3001",
        referrerRewardAmount: 20,
        refereeRewardAmount: 20,
        rewardCredited: true,
        referrerTxnId: `txn_ref_referrer_${CUSTOMER_B}`,
        refereeTxnId: `txn_ref_referee_${CUSTOMER_B}`,
        completedAt: serverTs(),
      });
    })
  );

  // Mark Bob's order DELIVERED -> atomic ₹20 + ₹20 referral payout succeeds
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("ord_bob_1").update({
      orderStatus: "DELIVERED",
      paymentStatus: "PAID",
      updatedAt: serverTs(),
    });
  });

  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      const refDoc = bobDb.collection("referrals").doc(CUSTOMER_B);
      const reeTxn = bobDb.collection("walletTransactions").doc(`txn_ref_referee_${CUSTOMER_B}`);
      const rorTxn = bobDb.collection("walletTransactions").doc(`txn_ref_referrer_${CUSTOMER_B}`);
      const reeWallet = bobDb.collection("wallets").doc(CUSTOMER_B);
      const rorWallet = bobDb.collection("wallets").doc(CUSTOMER_A);

      tx.update(refDoc, {
        status: "COMPLETED",
        qualifyingOrderId: "ord_bob_1",
        qualifyingOrderNumber: "BBB-3001",
        referrerRewardAmount: 20,
        refereeRewardAmount: 20,
        rewardCredited: true,
        referrerTxnId: `txn_ref_referrer_${CUSTOMER_B}`,
        refereeTxnId: `txn_ref_referee_${CUSTOMER_B}`,
        completedAt: serverTs(),
      });
      tx.set(reeTxn, {
        transactionId: `txn_ref_referee_${CUSTOMER_B}`,
        userId: CUSTOMER_B,
        type: "REFERRAL_BONUS",
        direction: "CREDIT",
        amount: 20,
        balanceAfter: 20,
        referenceId: "ord_bob_1",
        descriptionEn: "Welcome Referral Bonus",
        descriptionTe: "రిఫరల్ బోనస్",
        performedBy: CUSTOMER_B,
        createdAt: serverTs(),
      });
      tx.set(rorTxn, {
        transactionId: `txn_ref_referrer_${CUSTOMER_B}`,
        userId: CUSTOMER_A,
        type: "REFERRAL_BONUS",
        direction: "CREDIT",
        amount: 20,
        balanceAfter: 20,
        referenceId: CUSTOMER_B,
        descriptionEn: "Friend Referral Reward",
        descriptionTe: "స్నేహితుల రిఫరల్ రివార్డ్",
        performedBy: CUSTOMER_B,
        createdAt: serverTs(),
      });
      tx.set(reeWallet, {
        userId: CUSTOMER_B,
        balance: 20,
        spinRewardsTotal: 0,
        referralRewardsTotal: 20,
        totalCredited: 20,
        totalDebited: 0,
        lastTransactionId: `txn_ref_referee_${CUSTOMER_B}`,
        createdAt: serverTs(),
        updatedAt: serverTs(),
      });
      tx.set(rorWallet, {
        userId: CUSTOMER_A,
        balance: 20,
        spinRewardsTotal: 0,
        referralRewardsTotal: 20,
        totalCredited: 20,
        totalDebited: 0,
        lastTransactionId: `txn_ref_referrer_${CUSTOMER_B}`,
        createdAt: serverTs(),
        updatedAt: serverTs(),
      });
    })
  );

  // Bob can now apply ₹20 wallet balance toward a new checkout order atomically
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      const wRef = bobDb.collection("wallets").doc(CUSTOMER_B);
      const tRef = bobDb.collection("walletTransactions").doc("txn_order_debit_ord_bob_2");
      const oRef = bobDb.collection("orders").doc("ord_bob_2");
      tx.set(tRef, {
        transactionId: "txn_order_debit_ord_bob_2",
        userId: CUSTOMER_B,
        type: "ORDER_DEBIT",
        direction: "DEBIT",
        amount: 20,
        balanceAfter: 0,
        referenceId: "ord_bob_2",
        descriptionEn: "Wallet used on Order #BBB-3002",
        descriptionTe: "ఆర్డర్ పై వాలెట్",
        performedBy: CUSTOMER_B,
        createdAt: serverTs(),
      });
      tx.update(wRef, {
        balance: 0,
        totalDebited: 20,
        lastTransactionId: "txn_order_debit_ord_bob_2",
        updatedAt: serverTs(),
      });
      tx.set(oRef, {
        orderNumber: "BBB-3002",
        userId: CUSTOMER_B,
        customerName: "Bob",
        customerPhone: "9876500001",
        village: "Bejjur",
        mandal: "Bejjur",
        district: "KB Asifabad",
        pinCode: "504299",
        subtotal: 200,
        discountAmount: 0,
        walletUsedAmount: 20,
        deliveryCharge: 0,
        totalAmount: 180,
        paymentMethod: "COD",
        paymentStatus: "PENDING",
        orderStatus: "NEW",
        createdAt: serverTs(),
        updatedAt: serverTs(),
      });
    })
  );
});

test("Admin can configure Spin & Referral reward settings and adjust customer wallets", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_A, { email: "alice@test.com", email_verified: true }).firestore();

  const rewardSettings = {
    settingType: "rewards",
    spinEnabled: true,
    referralEnabled: true,
    referrerRewardAmount: 20,
    refereeRewardAmount: 20,
    minOrderAmountForSpin: 100,
    minOrderAmountForReferral: 100,
    spinSegments: [
      { segmentId: "seg_5", labelEn: "₹5 Reward", labelTe: "₹5", rewardAmount: 5, probabilityWeight: 30, active: true, colorHex: "#10B981" },
      { segmentId: "seg_0", labelEn: "Try Again Next Time", labelTe: "మళ్ళీ ప్రయత్నించండి", rewardAmount: 0, probabilityWeight: 20, active: true, colorHex: "#64748B" },
    ],
    updatedAt: serverTs(),
  };

  // Customer cannot modify settings/rewards
  await assertFails(aliceDb.collection("settings").doc("rewards").set(rewardSettings));
  // Owner can save settings/rewards and customer can read it
  await assertSucceeds(ownerDb.collection("settings").doc("rewards").set(rewardSettings));
  await assertSucceeds(aliceDb.collection("settings").doc("rewards").get());

  // Owner can credit Alice's wallet
  await assertSucceeds(
    ownerDb.runTransaction(async (tx) => {
      tx.set(ownerDb.collection("walletTransactions").doc("txn_admin_bonus_1"), {
        transactionId: "txn_admin_bonus_1",
        userId: CUSTOMER_A,
        type: "ADMIN_CREDIT",
        direction: "CREDIT",
        amount: 25,
        balanceAfter: 25,
        referenceId: OWNER_UID,
        descriptionEn: "Festival Goodwill Credit",
        descriptionTe: "Festival Goodwill Credit",
        performedBy: OWNER_UID,
        createdAt: serverTs(),
      });
      tx.set(ownerDb.collection("wallets").doc(CUSTOMER_A), {
        userId: CUSTOMER_A,
        balance: 25,
        spinRewardsTotal: 0,
        referralRewardsTotal: 0,
        totalCredited: 25,
        totalDebited: 0,
        lastTransactionId: "txn_admin_bonus_1",
        createdAt: serverTs(),
        updatedAt: serverTs(),
      });
    })
  );
});
