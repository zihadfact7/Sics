const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "mdashik904626@gmail.com";
const SECOND_ADMIN_UID = "admin_002";
const SECOND_ADMIN_EMAIL = "sinbadmd22@gmail.com";
const MEMBER_UID = "member_rahim";
const MEMBER_EMAIL = "rahim@example.com";
const OTHER_MEMBER_EMAIL = "karim@example.com";
const STRANGER_UID = "stranger_999";
const STRANGER_EMAIL = "stranger@example.com";

const FAKE_SALT = "YWJjZGVmZ2hpamtsbW5vcA=="; // 16 bytes base64
const FAKE_HASH = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="; // 32 bytes base64
const NEW_HASH = "OTg3NjU0MzIxMGZlZGNiYTk4NzY1NDMyMTBmZWRjYmE=";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function memberContext() {
  return testEnv.authenticatedContext(MEMBER_UID, {
    email: MEMBER_EMAIL,
    email_verified: true,
  });
}

function strangerContext() {
  return testEnv.authenticatedContext(STRANGER_UID, {
    email: STRANGER_EMAIL,
    email_verified: true,
  });
}

async function seedApprovedUser(db, uid, memberId, email, now) {
  await db.collection("approved_users").doc(uid).set({
    uid,
    memberId,
    email,
    approvedBy: ADMIN_UID,
    approvedAt: now,
    updatedAt: now,
  });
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("members").get());
  await assertFails(unauthDb.collection("transactions").get());
  await assertFails(unauthDb.collection("polls").get());
  await assertFails(unauthDb.collection("settings").doc("society").get());
  await assertFails(unauthDb.collection("login_requests").get());
  await assertFails(unauthDb.collection("auth_audit_logs").get());
  await assertFails(unauthDb.collection("member_phones").get());
});

test("Spoofed unverified admin email is rejected", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    spoofDb.collection("members").doc("m1").set({
      memberCode: "SM-001",
      fullName: "Fake Admin Member",
      email: MEMBER_EMAIL,
      designation: "সদস্য",
      monthlyTarget: 2000,
      totalDeposited: 0,
      status: "active",
      createdBy: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("members").get());
});

test("Admin can create member with email, phone-only, or both; rejects member with neither", async () => {
  const db = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  // Both email & phone
  await assertSucceeds(
    db.collection("members").doc("m_rahim").set({
      memberCode: "SM-001",
      fullName: "রহিম উদ্দিন",
      email: MEMBER_EMAIL,
      phone: "01711000000",
      phoneKey: "01711000000",
      designation: "সদস্য",
      shareCount: 2,
      monthlyTarget: 4000,
      totalDeposited: 5000,
      status: "active",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Phone only (no email)
  await assertSucceeds(
    db.collection("members").doc("m_phone_only").set({
      memberCode: "SM-002",
      fullName: "সেলিম মিয়া",
      phone: "+8801812345678",
      phoneKey: "01812345678",
      designation: "সদস্য",
      shareCount: 1,
      monthlyTarget: 2000,
      totalDeposited: 0,
      status: "active",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Neither email nor phone -> rejected!
  await assertFails(
    db.collection("members").doc("m_no_contact").set({
      memberCode: "SM-003",
      fullName: "No Contact",
      designation: "সদস্য",
      shareCount: 1,
      monthlyTarget: 2000,
      totalDeposited: 0,
      status: "active",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Phone uniqueness registry
  await assertSucceeds(
    db.collection("member_phones").doc("01711000000").set({
      phoneKey: "01711000000",
      memberId: "m_rahim",
      active: true,
      addedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("authorized_emails").doc(MEMBER_EMAIL).set({
      email: MEMBER_EMAIL,
      memberId: "m_rahim",
      active: true,
      addedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("settings").doc("society").set({
      societyName: "SICS",
      tagline: "Savings and Investment Cooperative Society",
      openingDeposit: 50000,
      openingExpense: 12000,
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );
});

test("Approved member can read ONLY own profile & read-only society data; unapproved denied", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("members").doc("m_rahim").set({
      memberCode: "SM-001",
      fullName: "রহিম উদ্দিন",
      email: MEMBER_EMAIL,
      phone: "01711000000",
      phoneKey: "01711000000",
      linkedUid: MEMBER_UID,
      designation: "সদস্য",
      monthlyTarget: 2000,
      totalDeposited: 3000,
      status: "active",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.collection("members").doc("m_karim").set({
      memberCode: "SM-002",
      fullName: "করিম মিয়া",
      email: OTHER_MEMBER_EMAIL,
      phone: "01811000000",
      phoneKey: "01811000000",
      designation: "সদস্য",
      monthlyTarget: 2000,
      totalDeposited: 2000,
      status: "active",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.collection("transactions").doc("tx_1").set({
      type: "income",
      category: "মাসিক চাঁদা",
      title: "ডিসেম্বর চাঁদা",
      amount: 2000,
      dateMillis: Date.now() - 1000,
      memberId: "m_rahim",
      memberName: "রহিম উদ্দিন",
      memberEmail: MEMBER_EMAIL,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  // BEFORE Admin approval -> MEMBER is completely blocked!
  const memDb = memberContext().firestore();
  await assertFails(memDb.collection("transactions").get());
  await assertFails(memDb.collection("members").doc("m_rahim").get());
  await assertFails(memDb.collection("rules").get());

  // Admin approves member
  await assertSucceeds(seedApprovedUser(adminContext().firestore(), MEMBER_UID, "m_rahim", MEMBER_EMAIL, new Date(Date.now() - 500)));

  // AFTER Admin approval -> read-only own profile & ledger work!
  await assertSucceeds(memDb.collection("members").where("linkedUid", "==", MEMBER_UID).get());
  await assertSucceeds(memDb.collection("members").doc("m_rahim").get());
  await assertFails(memDb.collection("members").doc("m_karim").get());
  await assertFails(memDb.collection("members").get());
  await assertSucceeds(memDb.collection("transactions").get());
  await assertFails(memDb.collection("transactions").doc("tx_1").delete());

  // Late Payment Fine goes directly to society fund (admin-only, member blocked)
  await assertSucceeds(
    adminContext().firestore().collection("transactions").doc("tx_fine_1").set({
      type: "income",
      category: "জরিমানা আদায়",
      title: "Late Payment Fine – 100 BDT",
      amount: 100,
      dateMillis: Date.now() - 500,
      paymentKind: "late_fine",
      isReturnable: false,
      returnedAmount: 0,
      archived: false,
      createdBy: ADMIN_UID,
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    memDb.collection("transactions").doc("tx_fine_bad").set({
      type: "income",
      category: "জরিমানা আদায়",
      title: "Late Payment Fine – 100 BDT",
      amount: 100,
      dateMillis: Date.now() - 500,
      paymentKind: "late_fine",
      createdBy: MEMBER_UID,
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Member cannot enumerate phone registry
  await assertFails(memDb.collection("member_phones").get());
});

test("Login request approval gate: member cannot self-approve; reset preserves password until admin approves", async () => {
  const now = new Date(Date.now() - 2000);
  const strDb = strangerContext().firestore();
  const adminDb = adminContext().firestore();

  // Stranger tries to directly create approved request -> DENIED
  await assertFails(
    strDb.collection("login_requests").doc(STRANGER_UID).set({
      uid: STRANGER_UID,
      googleEmail: STRANGER_EMAIL,
      memberName: "Attacker",
      email: STRANGER_EMAIL,
      passwordSalt: FAKE_SALT,
      passwordHash: FAKE_HASH,
      hashIterations: 120000,
      status: "approved",
      requestedAt: now,
      updatedAt: now,
    })
  );

  // Stranger tries to create own approved_users doc -> DENIED
  await assertFails(
    strDb.collection("approved_users").doc(STRANGER_UID).set({
      uid: STRANGER_UID,
      approvedBy: STRANGER_UID,
      approvedAt: now,
      updatedAt: now,
    })
  );

  // Stranger submits valid pending request (email matching Google verified email)
  await assertSucceeds(
    strDb.collection("login_requests").doc(STRANGER_UID).set({
      uid: STRANGER_UID,
      googleEmail: STRANGER_EMAIL,
      memberName: "তারিক হাসান",
      memberCode: "SM-010",
      email: STRANGER_EMAIL,
      phone: "01755667788",
      phoneKey: "01755667788",
      passwordSalt: FAKE_SALT,
      passwordHash: FAKE_HASH,
      hashIterations: 120000,
      status: "pending",
      hasPendingReset: false,
      requestedAt: now,
      updatedAt: now,
    })
  );

  // Stranger cannot list other login_requests or self-approve
  await assertFails(strDb.collection("login_requests").get());
  await assertFails(
    strDb.collection("login_requests").doc(STRANGER_UID).update({
      status: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin approves request + writes approved_users doc
  await assertSucceeds(
    adminDb.collection("login_requests").doc(STRANGER_UID).update({
      status: "approved",
      reviewedBy: ADMIN_UID,
      reviewedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(seedApprovedUser(adminDb, STRANGER_UID, "", STRANGER_EMAIL, new Date(Date.now() - 500)));

  // Approved user submits Forgot Password reset request (keeps existing hash intact!)
  await assertSucceeds(
    strDb.collection("login_requests").doc(STRANGER_UID).update({
      hasPendingReset: true,
      pendingResetSalt: FAKE_SALT,
      pendingResetHash: NEW_HASH,
      pendingResetIterations: 120000,
      resetRequestedAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Approved user can change own password (Case C: only passwordSalt/passwordHash/hashIterations/updatedAt)
  await assertSucceeds(
    strDb.collection("login_requests").doc(STRANGER_UID).update({
      passwordSalt: FAKE_SALT,
      passwordHash: NEW_HASH,
      hashIterations: 120000,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Approved user cannot tamper with linkedMemberId or status while changing password
  await assertFails(
    strDb.collection("login_requests").doc(STRANGER_UID).update({
      passwordHash: NEW_HASH,
      linkedMemberId: "m_fake",
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Immutable Audit Logs: user can log REQUEST_SUBMITTED, cannot log APPROVED, nobody can edit/delete
  await assertSucceeds(
    strDb.collection("auth_audit_logs").doc("log_1").set({
      action: "REQUEST_SUBMITTED",
      actorUid: STRANGER_UID,
      actorEmail: STRANGER_EMAIL,
      targetUid: STRANGER_UID,
      identifier: STRANGER_EMAIL,
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    strDb.collection("auth_audit_logs").doc("log_fake").set({
      action: "APPROVED",
      actorUid: STRANGER_UID,
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(strDb.collection("auth_audit_logs").get());
  await assertSucceeds(adminDb.collection("auth_audit_logs").get());
  await assertFails(adminDb.collection("auth_audit_logs").doc("log_1").delete());
  await assertFails(adminDb.collection("auth_audit_logs").doc("log_1").update({ note: "tamper" }));
});

test("Member can vote once on active poll, cannot change vote, cannot vote on closed poll", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await seedApprovedUser(db, MEMBER_UID, "m_rahim", MEMBER_EMAIL, now);
    await db.collection("polls").doc("poll_active").set({
      question: "বার্ষিক সভা কবে হবে?",
      options: ["শুক্রবার", "শনিবার"],
      status: "active",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("polls").doc("poll_closed").set({
      question: "পুরাতন পোল",
      options: ["হ্যাঁ", "না"],
      status: "closed",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const memDb = memberContext().firestore();
  await assertSucceeds(memDb.collection("polls").get());
  await assertSucceeds(
    memDb.collection("polls").doc("poll_active").collection("votes").doc(MEMBER_UID).set({
      voterUid: MEMBER_UID,
      voterName: "রহিম উদ্দিন",
      optionIndex: 1,
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    memDb.collection("polls").doc("poll_active").collection("votes").doc(MEMBER_UID).update({
      optionIndex: 0,
    })
  );
  await assertFails(
    memDb.collection("polls").doc("poll_closed").collection("votes").doc(MEMBER_UID).set({
      voterUid: MEMBER_UID,
      voterName: "রহিম উদ্দিন",
      optionIndex: 0,
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Society rules: admin CRUD allowed, approved member read-only, unapproved denied", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();

  await assertSucceeds(
    adminDb.collection("rules").doc("rule_1").set({
      title: "মাসিক চাঁদার নিয়ম",
      body: "প্রতি মাসের ১ থেকে ১৫ তারিখের মধ্যে চাঁদা পরিশোধ করতে হবে।",
      category: "চাঁদা ও জরিমানা",
      orderIndex: 1,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  const memDb = memberContext().firestore();
  await assertFails(memDb.collection("rules").get());

  await assertSucceeds(seedApprovedUser(adminDb, MEMBER_UID, "m_rahim", MEMBER_EMAIL, new Date(Date.now() - 500)));

  await assertSucceeds(memDb.collection("rules").get());
  await assertFails(memDb.collection("rules").doc("rule_1").update({ title: "Hacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(memDb.collection("rules").doc("rule_1").delete());

  await assertSucceeds(adminDb.collection("rules").doc("rule_1").delete());
});

test("Contacts & Payment Methods: admin CRUD allowed, approved member read-only, unapproved denied", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const memDb = memberContext().firestore();

  await assertSucceeds(
    adminDb.collection("contacts").doc("c_1").set({
      name: "মোঃ করিম",
      designation: "সভাপতি",
      phone: "01711223344",
      orderIndex: 1,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Contact photoBase64 valid update succeeds, oversized fails
  await assertSucceeds(
    adminDb.collection("contacts").doc("c_1").update({
      photoBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("contacts").doc("c_1").update({
      photoBase64: "a".repeat(140001),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("payment_methods").doc("pm_1").set({
      methodType: "bkash",
      label: "bKash Personal",
      accountName: "SICS Fund",
      accountNumber: "01711223344",
      orderIndex: 1,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unapproved denied
  await assertFails(memDb.collection("contacts").get());
  await assertFails(memDb.collection("payment_methods").get());

  // Approve member
  await assertSucceeds(seedApprovedUser(adminDb, MEMBER_UID, "m_rahim", MEMBER_EMAIL, new Date(Date.now() - 500)));

  // Approved read allowed, write denied
  await assertSucceeds(memDb.collection("contacts").get());
  await assertSucceeds(memDb.collection("payment_methods").get());
  await assertFails(memDb.collection("contacts").doc("c_1").delete());
  await assertFails(memDb.collection("payment_methods").doc("pm_1").update({ accountNumber: "01900000000", updatedAt: new Date(Date.now() - 500) }));

  // Member submits pending payment proof (cannot self-approve)
  await assertFails(
    memDb.collection("payment_submissions").doc("sub_bad").set({
      memberName: "রহিম উদ্দিন",
      submittedByUid: MEMBER_UID,
      methodLabel: "bKash Personal",
      amount: 2000,
      transactionId: "TXN999",
      status: "approved",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    memDb.collection("payment_submissions").doc("sub_1").set({
      memberId: "m_rahim",
      memberCode: "SM-001",
      memberName: "রহিম উদ্দিন",
      submittedByUid: MEMBER_UID,
      methodId: "pm_1",
      methodLabel: "bKash Personal",
      amount: 2000,
      transactionId: "TXN12345",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Member can query own submissions, cannot self-approve, cannot read all
  await assertSucceeds(memDb.collection("payment_submissions").where("submittedByUid", "==", MEMBER_UID).get());
  await assertFails(memDb.collection("payment_submissions").get());
  await assertFails(memDb.collection("payment_submissions").doc("sub_1").update({ status: "approved", updatedAt: new Date(Date.now() - 300) }));

  // Admin can list & approve
  await assertSucceeds(adminDb.collection("payment_submissions").get());
  await assertSucceeds(
    adminDb.collection("payment_submissions").doc("sub_1").update({
      status: "approved",
      reviewedBy: ADMIN_UID,
      reviewedAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Second bootstrapped admin (sinbadmd22@gmail.com) has full admin access only when email_verified is true", async () => {
  const now = new Date(Date.now() - 1000);
  const verifiedSecondAdmin = testEnv.authenticatedContext(SECOND_ADMIN_UID, {
    email: SECOND_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofedSecondAdmin = testEnv.authenticatedContext("spoof_second_uid", {
    email: SECOND_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedSecondAdmin.collection("contacts").doc("c_spoof").set({
      name: "Spoof",
      designation: "Fake",
      phone: "01700000000",
      orderIndex: 1,
      createdBy: "spoof_second_uid",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    verifiedSecondAdmin.collection("contacts").doc("c_admin2").set({
      name: "সিনবাদ",
      designation: "অ্যাডমিন",
      phone: "01711000000",
      orderIndex: 1,
      createdBy: SECOND_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(verifiedSecondAdmin.collection("members").get());
  await assertSucceeds(verifiedSecondAdmin.collection("login_requests").get());
  await assertSucceeds(verifiedSecondAdmin.collection("payment_submissions").get());
});

test("Public member directory: approved members read-only, admin write, unapproved denied", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const memDb = memberContext().firestore();

  await assertSucceeds(
    adminDb.collection("public_members").doc("m_rahim").set({
      memberId: "m_rahim",
      memberCode: "SM-001",
      fullName: "রহিম উদ্দিন",
      designation: "সদস্য",
      shareCount: 2,
      monthlyTarget: 4000,
      totalDeposited: 12000,
      status: "active",
      archived: false,
      updatedAt: now,
    })
  );

  await assertFails(memDb.collection("public_members").get());
  await assertSucceeds(seedApprovedUser(adminDb, MEMBER_UID, "m_rahim", MEMBER_EMAIL, new Date(Date.now() - 500)));

  await assertSucceeds(memDb.collection("public_members").get());
  await assertFails(
    memDb.collection("public_members").doc("m_rahim").update({
      totalDeposited: 999999,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(memDb.collection("public_members").doc("m_rahim").delete());
});

test("Investments & Proposed Investments: admin CRUD + soft-delete, approved members read-only, unapproved denied", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const memDb = memberContext().firestore();

  await assertSucceeds(
    adminDb.collection("investments").doc("inv_1").set({
      investmentType: "land_lease",
      title: "কৃষি জমি লিজ",
      amount: 150000,
      sellerName: "মোঃ জব্বার",
      details: "৫ বছরের চুক্তি",
      dateMillis: Date.now() - 1000,
      archived: false,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("proposed_investments").doc("prop_1").set({
      investmentType: "shop_purchase",
      location: "মিরপুর ১০ বাজার",
      proposedAmount: 500000,
      proposerName: "কমিটি",
      durationYears: 10,
      expectedProfit: "১৫% বার্ষিক",
      status: "proposed",
      archived: false,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unapproved denied
  await assertFails(memDb.collection("investments").get());
  await assertFails(memDb.collection("proposed_investments").get());

  // Approve member
  await assertSucceeds(seedApprovedUser(adminDb, MEMBER_UID, "m_rahim", MEMBER_EMAIL, new Date(Date.now() - 500)));

  // Approved read allowed, write/archive denied
  await assertSucceeds(memDb.collection("investments").get());
  await assertSucceeds(memDb.collection("proposed_investments").get());
  await assertFails(
    memDb.collection("investments").doc("inv_1").update({ archived: true, updatedAt: new Date(Date.now() - 300) })
  );
  await assertFails(
    memDb.collection("proposed_investments").doc("prop_1").delete()
  );

  // Admin soft-delete (archive) and undo allowed
  await assertSucceeds(
    adminDb.collection("investments").doc("inv_1").update({ archived: true, updatedAt: new Date(Date.now() - 300) })
  );
  await assertSucceeds(
    adminDb.collection("investments").doc("inv_1").update({ archived: false, updatedAt: new Date(Date.now() - 200) })
  );
  await assertSucceeds(
    adminDb.collection("proposed_investments").doc("prop_1").update({ archived: true, updatedAt: new Date(Date.now() - 300) })
  );
});

test("Rank board: loans strictly excluded; admin can ONLY update status (no timestamp/amount tampering)", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const memDb = memberContext().firestore();

  await assertSucceeds(seedApprovedUser(adminDb, MEMBER_UID, "m_rahim", MEMBER_EMAIL, new Date(Date.now() - 1000)));

  // Loan entry MUST be rejected!
  await assertFails(
    memDb.collection("rank_board").doc("sub_loan").set({
      submissionId: "sub_loan",
      memberId: "m_rahim",
      memberCode: "SM-001",
      memberName: "রহিম উদ্দিন",
      monthKey: "2026-12",
      year: 2026,
      paymentKind: "loan",
      amount: 10000,
      submittedAtMillis: Date.now() - 500,
      transactionId: "TXN_LOAN_1",
      status: "pending",
      createdAt: now,
    })
  );

  // Advance savings entry succeeds as pending
  await assertSucceeds(
    memDb.collection("rank_board").doc("sub_adv").set({
      submissionId: "sub_adv",
      memberId: "m_rahim",
      memberCode: "SM-001",
      memberName: "রহিম উদ্দিন",
      monthKey: "2026-12",
      year: 2026,
      paymentKind: "advance",
      amount: 4000,
      submittedAtMillis: Date.now() - 500,
      transactionId: "TXN_ADV_1",
      status: "pending",
      createdAt: now,
    })
  );

  // Monthly savings entry succeeds as pending
  await assertSucceeds(
    memDb.collection("rank_board").doc("sub_mon").set({
      submissionId: "sub_mon",
      memberId: "m_rahim",
      memberCode: "SM-001",
      memberName: "রহিম উদ্দিন",
      monthKey: "2026-12",
      year: 2026,
      paymentKind: "monthly",
      amount: 2000,
      submittedAtMillis: Date.now() - 400,
      transactionId: "TXN_MON_1",
      status: "pending",
      createdAt: now,
    })
  );

  // Admin CANNOT alter submittedAtMillis, amount, or paymentKind
  await assertFails(
    adminDb.collection("rank_board").doc("sub_mon").update({
      submittedAtMillis: 1000000,
    })
  );
  await assertFails(
    adminDb.collection("rank_board").doc("sub_mon").update({
      amount: 50000,
    })
  );
  await assertFails(
    adminDb.collection("rank_board").doc("sub_mon").update({
      paymentKind: "advance",
    })
  );

  // Admin CAN update status only
  await assertSucceeds(
    adminDb.collection("rank_board").doc("sub_mon").update({
      status: "approved",
    })
  );
  await assertSucceeds(
    adminDb.collection("rank_board").doc("sub_adv").update({
      status: "approved",
    })
  );

  // Approved member can read rank_board
  await assertSucceeds(memDb.collection("rank_board").get());
});

test("Approved member can update ONLY own photoBase64 and updatedAt on members and public_members", async () => {
  const now = new Date(Date.now() - 3000);
  const later = new Date(Date.now() - 500);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await seedApprovedUser(db, MEMBER_UID, "m_rahim", MEMBER_EMAIL, now);
    await db.collection("members").doc("m_rahim").set({
      memberCode: "SM-001",
      fullName: "রহিম উদ্দিন",
      email: MEMBER_EMAIL,
      phone: "01711000000",
      phoneKey: "01711000000",
      linkedUid: MEMBER_UID,
      designation: "সদস্য",
      shareCount: 2,
      monthlyTarget: 4000,
      totalDeposited: 12000,
      status: "active",
      archived: false,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("members").doc("m_karim").set({
      memberCode: "SM-002",
      fullName: "করিম মিয়া",
      email: OTHER_MEMBER_EMAIL,
      phone: "01811000000",
      phoneKey: "01811000000",
      designation: "সদস্য",
      shareCount: 1,
      monthlyTarget: 2000,
      totalDeposited: 4000,
      status: "active",
      archived: false,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("public_members").doc("m_rahim").set({
      memberId: "m_rahim",
      memberCode: "SM-001",
      fullName: "রহিম উদ্দিন",
      designation: "সদস্য",
      shareCount: 2,
      monthlyTarget: 4000,
      totalDeposited: 12000,
      status: "active",
      archived: false,
      updatedAt: now,
    });
    await db.collection("public_members").doc("m_karim").set({
      memberId: "m_karim",
      memberCode: "SM-002",
      fullName: "করিম মিয়া",
      designation: "সদস্য",
      shareCount: 1,
      monthlyTarget: 2000,
      totalDeposited: 4000,
      status: "active",
      archived: false,
      updatedAt: now,
    });
  });

  const memDb = memberContext().firestore();
  const samplePhoto = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==";

  // Allowed: own photoBase64 + updatedAt on /members and /public_members
  await assertSucceeds(
    memDb.collection("members").doc("m_rahim").update({
      photoBase64: samplePhoto,
      updatedAt: later,
    })
  );
  await assertSucceeds(
    memDb.collection("public_members").doc("m_rahim").update({
      photoBase64: samplePhoto,
      updatedAt: later,
    })
  );

  // Denied: modifying protected fields alongside or without photoBase64
  await assertFails(
    memDb.collection("members").doc("m_rahim").update({
      photoBase64: samplePhoto,
      fullName: "Fake Name",
      updatedAt: later,
    })
  );
  await assertFails(
    memDb.collection("members").doc("m_rahim").update({
      photoBase64: samplePhoto,
      monthlyTarget: 0,
      updatedAt: later,
    })
  );
  await assertFails(
    memDb.collection("members").doc("m_rahim").update({
      photoBase64: samplePhoto,
      totalDeposited: 999999,
      updatedAt: later,
    })
  );
  await assertFails(
    memDb.collection("members").doc("m_rahim").update({
      memberCode: "SM-999",
      updatedAt: later,
    })
  );
  await assertFails(
    memDb.collection("members").doc("m_rahim").update({
      designation: "সভাপতি",
      updatedAt: later,
    })
  );
  await assertFails(
    memDb.collection("public_members").doc("m_rahim").update({
      photoBase64: samplePhoto,
      fullName: "Fake Name",
      updatedAt: later,
    })
  );

  // Denied: updating another member's photoBase64
  await assertFails(
    memDb.collection("members").doc("m_karim").update({
      photoBase64: samplePhoto,
      updatedAt: later,
    })
  );
  await assertFails(
    memDb.collection("public_members").doc("m_karim").update({
      photoBase64: samplePhoto,
      updatedAt: later,
    })
  );

  // Allowed: approved_users.memberId link even when linkedUid is missing/blank and email differs
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("approved_users").doc("uid_phone_only").set({
      uid: "uid_phone_only",
      memberId: "m_phone",
      email: "",
      phoneKey: "01911000000",
      approvedBy: ADMIN_UID,
      approvedAt: now,
      updatedAt: now,
    });
    await db.collection("members").doc("m_phone").set({
      memberCode: "SM-003",
      fullName: "ফোন সদস্য",
      phone: "01911000000",
      phoneKey: "01911000000",
      designation: "সদস্য",
      shareCount: 0, // legacy doc to also verify Admin photoBase64 fast-path
      monthlyTarget: 2000,
      totalDeposited: 2000,
      status: "active",
      archived: false,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });
  const phoneMemDb = testEnv.authenticatedContext("uid_phone_only", { email_verified: false }).firestore();
  await assertSucceeds(
    phoneMemDb.collection("members").doc("m_phone").update({
      photoBase64: samplePhoto,
      updatedAt: later,
    })
  );

  // Allowed: Admin fast-path updates photoBase64 even on legacy member doc
  const admDb = adminContext().firestore();
  await assertSucceeds(
    admDb.collection("members").doc("m_phone").update({
      photoBase64: samplePhoto,
      updatedAt: later,
    })
  );
});

test("Payment submission screenshotBase64: valid image allowed, oversized rejected, member cannot tamper after submit", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const memDb = memberContext().firestore();

  await assertSucceeds(seedApprovedUser(adminDb, MEMBER_UID, "m_rahim", MEMBER_EMAIL, now));

  const validImg = "a".repeat(2000);
  await assertSucceeds(
    memDb.collection("payment_submissions").doc("sub_img_ok").set({
      memberId: "m_rahim",
      memberCode: "SM-001",
      memberName: "রহিম উদ্দিন",
      submittedByUid: MEMBER_UID,
      methodLabel: "bKash Personal (01711223344)",
      paymentKind: "monthly",
      amount: 2000,
      fineAmount: 0,
      transactionId: "TXNIMG01",
      screenshotBase64: validImg,
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Oversized screenshot (> 300,000 chars) must be rejected
  await assertFails(
    memDb.collection("payment_submissions").doc("sub_img_big").set({
      memberId: "m_rahim",
      memberName: "রহিম উদ্দিন",
      submittedByUid: MEMBER_UID,
      methodLabel: "bKash Personal",
      amount: 2000,
      transactionId: "TXNBIG01",
      screenshotBase64: "x".repeat(300001),
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can read attached screenshot
  await assertSucceeds(adminDb.collection("payment_submissions").doc("sub_img_ok").get());

  // Member cannot alter screenshotBase64 after submission
  await assertFails(
    memDb.collection("payment_submissions").doc("sub_img_ok").update({
      screenshotBase64: "b".repeat(500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Transaction paymentMethod, receivedBy, and proofBase64 validation", async () => {
  const now = new Date(Date.now() - 1000);
  const adminDb = adminContext().firestore();

  // Valid hand_cash transaction with receivedBy
  await assertSucceeds(
    adminDb.collection("transactions").doc("tx_cash_ok").set({
      type: "income",
      category: "মাসিক শেয়ার সঞ্চয়",
      title: "মাসিক সঞ্চয় - রহিম",
      amount: 2000,
      dateMillis: Date.now() - 500,
      paymentMethod: "hand_cash",
      receivedBy: "মোঃ করিম (কোষাধ্যক্ষ)",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid bkash transaction with proofBase64
  await assertSucceeds(
    adminDb.collection("transactions").doc("tx_bkash_ok").set({
      type: "income",
      category: "মাসিক শেয়ার সঞ্চয়",
      title: "মাসিক সঞ্চয় - করিম",
      amount: 2000,
      dateMillis: Date.now() - 500,
      paymentMethod: "bkash",
      proofBase64: "a".repeat(1200),
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid paymentMethod must fail
  await assertFails(
    adminDb.collection("transactions").doc("tx_bad_method").set({
      type: "income",
      category: "মাসিক শেয়ার সঞ্চয়",
      title: "Invalid Method",
      amount: 2000,
      dateMillis: Date.now() - 500,
      paymentMethod: "crypto",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Oversized proofBase64 must fail (> 280000 chars)
  await assertFails(
    adminDb.collection("transactions").doc("tx_big_proof").set({
      type: "income",
      category: "মাসিক শেয়ার সঞ্চয়",
      title: "Big Proof",
      amount: 2000,
      dateMillis: Date.now() - 500,
      paymentMethod: "bank",
      proofBase64: "z".repeat(280001),
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Society monthly snapshot in /settings/society: admin writes, approved member reads only", async () => {
  const now = new Date(Date.now() - 1000);
  const adminDb = adminContext().firestore();
  const memDb = memberContext().firestore();

  await assertSucceeds(seedApprovedUser(adminDb, MEMBER_UID, "m_rahim", MEMBER_EMAIL, now));

  await assertSucceeds(
    adminDb.collection("settings").doc("society").set({
      societyName: "SICS",
      monthlySnapshotKey: "2026-12",
      monthlySnapshotDay: 27,
      monthlySnapshotCollected: 12000,
      monthlySnapshotDue: 4200,
      monthlySnapshotExpense: 1500,
      monthlySnapshotTxCount: 8,
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );

  await assertSucceeds(memDb.collection("settings").doc("society").get());

  await assertFails(
    memDb.collection("settings").doc("society").update({
      monthlySnapshotDue: 0,
      updatedBy: MEMBER_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    adminDb.collection("settings").doc("society").update({
      monthlySnapshotDay: 40,
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

