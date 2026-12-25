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
const MEMBER_UID = "member_rahim";
const MEMBER_EMAIL = "rahim@example.com";
const OTHER_MEMBER_EMAIL = "karim@example.com";
const STRANGER_UID = "stranger_999";
const STRANGER_EMAIL = "stranger@example.com";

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
      monthlyTarget: 1000,
      totalDeposited: 0,
      status: "active",
      createdBy: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("members").get());
});

test("Admin can create member, authorize email, and update society settings", async () => {
  const db = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("members").doc("m_rahim").set({
      memberCode: "SM-001",
      fullName: "রহিম উদ্দিন",
      email: MEMBER_EMAIL,
      phone: "01711000000",
      designation: "সদস্য",
      monthlyTarget: 1000,
      totalDeposited: 5000,
      status: "active",
      note: "নিয়মিত সদস্য",
      createdBy: ADMIN_UID,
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
      societyName: "একতা সঞ্চয় সমিতি",
      tagline: "একতাই শক্তি",
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    db.collection("members").doc("m_bad").set({
      id: "m_bad",
      memberCode: "SM-999",
      fullName: "Bad Payload",
      email: "bad@example.com",
      designation: "সদস্য",
      monthlyTarget: 500,
      totalDeposited: 0,
      status: "active",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Member can read ONLY their own member doc and cannot modify member or ledger data", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("members").doc("m_rahim").set({
      memberCode: "SM-001",
      fullName: "রহিম উদ্দিন",
      email: MEMBER_EMAIL,
      phone: "01711000000",
      designation: "সদস্য",
      monthlyTarget: 1000,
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
      designation: "সদস্য",
      monthlyTarget: 1000,
      totalDeposited: 2000,
      status: "active",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.collection("authorized_emails").doc(MEMBER_EMAIL).set({
      email: MEMBER_EMAIL,
      memberId: "m_rahim",
      active: true,
      addedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.collection("transactions").doc("tx_1").set({
      type: "income",
      category: "মাসিক চাঁদা",
      title: "ডিসেম্বর চাঁদা",
      amount: 1000,
      dateMillis: Date.now() - 1000,
      memberId: "m_rahim",
      memberName: "রহিম উদ্দিন",
      memberEmail: MEMBER_EMAIL,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const memDb = memberContext().firestore();
  // Own profile query allowed
  await assertSucceeds(memDb.collection("members").where("email", "==", MEMBER_EMAIL).get());
  await assertSucceeds(memDb.collection("members").doc("m_rahim").get());
  // Other member profile & unfiltered list denied
  await assertFails(memDb.collection("members").doc("m_karim").get());
  await assertFails(memDb.collection("members").get());
  // Member cannot edit own account
  await assertFails(memDb.collection("members").doc("m_rahim").update({ totalDeposited: 999999, updatedAt: new Date(Date.now() - 500) }));
  // Member can read society transactions (read-only)
  await assertSucceeds(memDb.collection("transactions").get());
  // Member cannot add/edit/delete transactions
  await assertFails(
    memDb.collection("transactions").doc("tx_hack").set({
      type: "income",
      category: "ভুয়া",
      title: "হ্যাক",
      amount: 50000,
      dateMillis: Date.now() - 500,
      createdBy: MEMBER_UID,
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(memDb.collection("transactions").doc("tx_1").delete());

  // Stranger cannot read society transactions or members
  const strDb = strangerContext().firestore();
  await assertFails(strDb.collection("transactions").get());
  await assertFails(strDb.collection("members").where("email", "==", MEMBER_EMAIL).get());
  // Stranger can read society branding settings to see society logo/name on pending screen
  await assertSucceeds(strDb.collection("settings").doc("society").get());
  await assertFails(strDb.collection("settings").doc("society").set({ societyName: "Hacked", updatedBy: STRANGER_UID, updatedAt: new Date(Date.now() - 500) }));
});

test("Member can vote once on active poll, cannot change vote, cannot vote on closed poll", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("authorized_emails").doc(MEMBER_EMAIL).set({
      email: MEMBER_EMAIL,
      memberId: "m_rahim",
      active: true,
      addedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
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
  // Vote allowed on active poll with valid index
  await assertSucceeds(
    memDb.collection("polls").doc("poll_active").collection("votes").doc(MEMBER_UID).set({
      voterUid: MEMBER_UID,
      voterName: "রহিম উদ্দিন",
      optionIndex: 1,
      createdAt: new Date(Date.now() - 500),
    })
  );
  // Changing vote denied
  await assertFails(
    memDb.collection("polls").doc("poll_active").collection("votes").doc(MEMBER_UID).update({
      optionIndex: 0,
    })
  );
  // Voting out-of-range option denied
  await assertFails(
    memDb.collection("polls").doc("poll_active").collection("votes").doc("other_uid").set({
      voterUid: MEMBER_UID,
      voterName: "রহিম",
      optionIndex: 5,
      createdAt: new Date(Date.now() - 500),
    })
  );
  // Voting on closed poll denied
  await assertFails(
    memDb.collection("polls").doc("poll_closed").collection("votes").doc(MEMBER_UID).set({
      voterUid: MEMBER_UID,
      voterName: "রহিম উদ্দিন",
      optionIndex: 0,
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Future timestamp is rejected by rules", async () => {
  const db = adminContext().firestore();
  await assertFails(
    db.collection("transactions").doc("tx_future").set({
      type: "expense",
      category: "অন্যান্য",
      title: "ভবিষ্যৎ তারিখ",
      amount: 500,
      dateMillis: Date.now(),
      createdBy: ADMIN_UID,
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});
