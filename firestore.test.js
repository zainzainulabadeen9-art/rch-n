const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_player_1";
const BOB_UID = "bob_player_2";
const ADMIN_UID = "admin_owner_1";
const ADMIN_EMAIL = "zainalizain2399@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Player One",
    email: "player@example.com",
    walletBalance: 0,
    totalDeposited: 0,
    totalWithdrawn: 0,
    totalWagered: 0,
    totalWon: 0,
    accountStatus: "active",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validConfigPayload(overrides = {}) {
  return {
    commissionPercent: 4.0,
    minBet: 10,
    maxBet: 50000,
    minDeposit: 200,
    minWithdraw: 500,
    depositsEnabled: true,
    withdrawalsEnabled: true,
    crashEnabled: true,
    elevatorEnabled: true,
    chickenEnabled: true,
    ludoEnabled: true,
    slotsEnabled: true,
    teenPattiEnabled: true,
    dragonTigerEnabled: true,
    plinkoEnabled: true,
    minesEnabled: true,
    diceEnabled: true,
    wheelEnabled: true,
    coinFlipEnabled: true,
    crashPatternMode: "balanced",
    crashPaused: false,
    crashManualTarget: 0,
    crashForceTriggerId: 0,
    elevatorManualMode: false,
    elevatorManualRunning: false,
    elevatorManualTarget: 0,
    elevatorForceDropId: 0,
    houseEdgeChicken: 5.0,
    easypaisaNumber: "03451234567",
    easypaisaTitle: "RCH Merchant",
    jazzcashNumber: "03001234567",
    jazzcashTitle: "RCH Merchant",
    paykassmaMerchantId: "",
    paykassmaApiBaseUrl: "https://api.paykassma.example",
    paykassmaWebhookUrl: "",
    paykassmaSandboxMode: true,
    paykassmaEnabled: false,
    qrPayload: "",
    requireConfiguredGateway: true,
    updatedAt: new Date(Date.now() - 1000),
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Verified admin can save full 12-game AppConfig with Elevator manual controls & QR payload", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(adminDb.collection("app_config").doc("main").set(validConfigPayload()));
  await assertSucceeds(
    adminDb.collection("app_config").doc("main").update({
      elevatorManualMode: true,
      elevatorManualRunning: true,
      elevatorForceDropId: 1,
      qrPayload: "EP:03451234567|RCH",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("app_config").doc("main").update({
      elevatorManualMode: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Ludo rooms: host creates waiting room, guest joins, turn-locked play works", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("ludo_rooms").doc("RCH123").set({
      roomCode: "RCH123",
      hostUid: ALICE_UID,
      hostName: "Alice",
      guestUid: "",
      guestName: "",
      stake: 100,
      hostPos: 0,
      guestPos: 0,
      turnUid: ALICE_UID,
      lastDice: 0,
      status: "waiting",
      winnerUid: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Guest joins waiting room
  await assertSucceeds(
    bobDb.collection("ludo_rooms").doc("RCH123").update({
      guestUid: BOB_UID,
      guestName: "Bob",
      status: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Out-of-turn move by Bob fails
  await assertFails(
    bobDb.collection("ludo_rooms").doc("RCH123").update({
      guestPos: 4,
      lastDice: 4,
      turnUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // In-turn move by Alice succeeds
  await assertSucceeds(
    aliceDb.collection("ludo_rooms").doc("RCH123").update({
      hostPos: 6,
      lastDice: 6,
      turnUid: BOB_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("New bet history game types (elevator, ludo, teen_patti, dragon_tiger, plinko, coin_flip) allowed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const games = ["elevator", "ludo", "teen_patti", "dragon_tiger", "plinko", "coin_flip"];
  for (const g of games) {
    await assertSucceeds(
      aliceDb.collection("bet_history").doc(`bet_${g}`).set({
        userId: ALICE_UID,
        maskedPlayer: "Ali***12",
        game: g,
        betAmount: 100,
        multiplier: 2.0,
        payout: 192,
        commission: 8,
        outcome: "won",
        createdAt: new Date(Date.now() - 1000),
      })
    );
  }
});

test("User profile isolation and email spoofing blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofDb = testEnv
    .authenticatedContext("spoof", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(aliceDb.collection("users").get());
  await assertFails(spoofDb.collection("app_config").doc("main").set(validConfigPayload()));
});

test("Admin custom claim grants access without email match", async () => {
  const claimAdminDb = testEnv
    .authenticatedContext("claim_admin_1", { admin: true, email: "host@example.com", email_verified: true })
    .firestore();
  await assertSucceeds(claimAdminDb.collection("app_config").doc("main").set(validConfigPayload()));
  await assertSucceeds(claimAdminDb.collection("users").get());
});

test("Legacy profile stays writable and owner can update name/phone but cannot self-elevate role or verification", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "player@example.com", email_verified: false })
    .firestore();

  // Create legacy doc without optional fields
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Owner updates name and phone details cleanly
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      firstName: "Ali",
      lastName: "Khan",
      displayName: "Ali Khan",
      countryCode: "+92",
      phoneNumber: "3001234567",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot self-assign admin role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Cannot spoof phoneVerified
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phoneVerified: true,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Cannot spoof emailVerified when token email_verified is false
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      emailVerified: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cannot create profile with role: admin
  const eveDb = testEnv.authenticatedContext("eve_attacker").firestore();
  await assertFails(
    eveDb.collection("users").doc("eve_attacker").set(
      validUserPayload("eve_attacker", { role: "admin" })
    )
  );
});

test("Dynamic game catalog and live matches: admin-only writes, HTTPS stream enforced, match bet settlement restricted", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Admin creates dynamic game entry; player cannot
  const gameDoc = {
    title: "Royal Slots",
    subtitle: "3-Reel Classic",
    category: "classic",
    engineType: "slots",
    commissionPercent: 4,
    minBet: 10,
    maxBet: 50000,
    enabled: true,
    featured: false,
    sortOrder: 6,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("games").doc("slots_v1").set(gameDoc));
  await assertFails(aliceDb.collection("games").doc("hacked").set(gameDoc));
  await assertSucceeds(aliceDb.collection("games").doc("slots_v1").get());

  // Admin creates live match with HTTPS stream; javascript/http blocked
  const matchDoc = {
    title: "Lahore vs Karachi",
    sport: "Cricket",
    teamA: "Lahore Qalandars",
    teamB: "Karachi Kings",
    oddsA: 1.85,
    oddsB: 1.95,
    commissionPercent: 5,
    streamUrl: "https://example.com/live",
    status: "live",
    winner: "",
    scoreA: "142/3",
    scoreB: "0/0",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("live_matches").doc("m_1").set(matchDoc));
  await assertFails(
    adminDb.collection("live_matches").doc("m_bad").set({ ...matchDoc, streamUrl: "http://insecure.test" })
  );
  await assertFails(aliceDb.collection("live_matches").doc("m_p").set(matchDoc));

  // Player places pending match bet; cannot self-mark won
  const betDoc = {
    matchId: "m_1",
    matchTitle: "Lahore vs Karachi",
    userId: ALICE_UID,
    userName: "Alice",
    selectedTeam: "team_a",
    teamName: "Lahore Qalandars",
    betAmount: 500,
    odds: 1.85,
    commissionPercent: 5,
    potentialPayout: 903.75,
    actualPayout: 0,
    status: "pending",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(aliceDb.collection("match_bets").doc("bet_1").set(betDoc));
  await assertFails(
    aliceDb.collection("match_bets").doc("bet_1").update({
      status: "won",
      actualPayout: 903.75,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    adminDb.collection("match_bets").doc("bet_1").update({
      status: "won",
      actualPayout: 903.75,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Payment gateways, Crash manual mode, and referral/bonus rules enforce security", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Admin can save Crash manual + welcome bonus + referral settings
  await assertSucceeds(
    adminDb.collection("app_config").doc("main").set(
      validConfigPayload({
        crashManualMode: true,
        crashManualRunning: false,
        welcomeBonusEnabled: true,
        welcomeBonusAmount: 100,
        referralEnabled: true,
        referralCommissionPercent: 5,
        referralFixedBonus: 50,
        referralMinDeposit: 500,
      })
    )
  );

  // Admin can create HTTPS payment gateway metadata; raw secretKey field & HTTP blocked
  const gwDoc = {
    name: "Paykassma PK Live",
    provider: "paykassma",
    mode: "sandbox",
    enabled: true,
    apiEndpointUrl: "https://api.paykassma.example/v1",
    webhookUrl: "https://hook.example.com/paykassma",
    merchantId: "MCH-1001",
    publicKey: "pk_test_123",
    secretEnvKeyName: "PAYKASSMA_SECRET_KEY",
    accountNumber: "",
    accountTitle: "RCH Merchant",
    minAmount: 200,
    maxAmount: 500000,
    instructions: "Pay and enter TRX ID",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("payment_gateways").doc("gw_pk").set(gwDoc));
  await assertSucceeds(aliceDb.collection("payment_gateways").doc("gw_pk").get());
  await assertFails(aliceDb.collection("payment_gateways").doc("gw_hack").set(gwDoc));
  await assertFails(
    adminDb.collection("payment_gateways").doc("gw_http").set({ ...gwDoc, apiEndpointUrl: "http://insecure.example" })
  );
  await assertFails(
    adminDb.collection("payment_gateways").doc("gw_secret").set({ ...gwDoc, secretKey: "sk_live_danger" })
  );

  // Player cannot tamper referralEarnings or referralCount
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, { referralCode: "RCHALICE1" })));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      referralEarnings: 9999,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      referredByCode: "RCHBOB01",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Staff RBAC: camera_operator, match_operator, game_host, and finance_viewer obey strict least privilege", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const camDb = testEnv
    .authenticatedContext("cam_uid", { email: "cam@rch.test", email_verified: true })
    .firestore();
  const hostDb = testEnv
    .authenticatedContext("host_uid", { email: "host@rch.test", email_verified: true })
    .firestore();
  const finDb = testEnv
    .authenticatedContext("fin_uid", { email: "fin@rch.test", email_verified: true })
    .firestore();
  const matchOpDb = testEnv
    .authenticatedContext("mop_uid", { email: "match@rch.test", email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@rch.test", email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  // Admin creates staff profiles
  const baseStaff = (email, role) => ({
    email,
    displayName: `Staff ${role}`,
    role,
    active: true,
    assignedArea: "Studio A",
    notes: "Assigned shift",
    createdByUid: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(adminDb.collection("staff").doc("cam@rch.test").set(baseStaff("cam@rch.test", "camera_operator")));
  await assertSucceeds(adminDb.collection("staff").doc("host@rch.test").set(baseStaff("host@rch.test", "game_host")));
  await assertSucceeds(adminDb.collection("staff").doc("fin@rch.test").set(baseStaff("fin@rch.test", "finance_viewer")));
  await assertSucceeds(adminDb.collection("staff").doc("match@rch.test").set(baseStaff("match@rch.test", "match_operator")));

  // Staff can read ONLY their own doc; cannot list all staff or modify roles
  await assertSucceeds(camDb.collection("staff").doc("cam@rch.test").get());
  await assertFails(camDb.collection("staff").doc("host@rch.test").get());
  await assertFails(camDb.collection("staff").get());
  await assertFails(camDb.collection("staff").doc("cam@rch.test").update({ role: "game_host", updatedAt: now }));

  // Seed live match & app_config & pending tx
  await assertSucceeds(adminDb.collection("app_config").doc("main").set(validConfigPayload()));
  await assertSucceeds(
    adminDb.collection("live_matches").doc("m_cam").set({
      title: "PSL Final Live",
      sport: "Cricket",
      teamA: "Lahore",
      teamB: "Multan",
      oddsA: 1.9,
      oddsB: 1.9,
      commissionPercent: 4,
      streamUrl: "https://stream.example/old",
      cameraSourceType: "device_back",
      cameraLabel: "Main Cam",
      status: "live",
      winner: "",
      scoreA: "100/2",
      scoreB: "0/0",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("wallet_transactions").doc("tx_1").set({
      userId: ALICE_UID,
      userEmail: "alice@rch.test",
      userName: "Alice",
      type: "deposit",
      method: "easypaisa",
      amount: 1000,
      accountNumber: "03451234567",
      accountTitle: "Alice",
      referenceId: "TRX99",
      status: "pending",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // camera_operator can update streamUrl/cameraSourceType/cameraLabel only
  await assertSucceeds(
    camDb.collection("live_matches").doc("m_cam").update({
      streamUrl: "https://stream.example/usb-cam",
      cameraSourceType: "external_usb",
      cameraLabel: "USB Studio Cam 1",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // camera_operator cannot tamper odds or delete match or edit config or use http://
  await assertFails(
    camDb.collection("live_matches").doc("m_cam").update({
      streamUrl: "http://insecure.example/cam",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    camDb.collection("live_matches").doc("m_cam").update({
      oddsA: 9.9,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(camDb.collection("live_matches").doc("m_cam").delete());
  await assertFails(camDb.collection("users").get());

  // game_host can toggle game switches and manual controls, NOT commission/limits/gateways
  await assertSucceeds(
    hostDb.collection("app_config").doc("main").update({
      crashPaused: true,
      slotsEnabled: false,
      elevatorManualMode: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    hostDb.collection("app_config").doc("main").update({
      commissionPercent: 45,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(hostDb.collection("wallet_transactions").get());

  // match_operator can update score/odds (non-settled) and cannot settle match or delete
  await assertSucceeds(
    matchOpDb.collection("live_matches").doc("m_cam").update({
      scoreA: "118/2",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    matchOpDb.collection("live_matches").doc("m_cam").update({
      status: "settled",
      winner: "team_a",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(matchOpDb.collection("live_matches").doc("m_cam").delete());

  // finance_viewer can list wallet_transactions read-only, cannot approve or edit
  await assertSucceeds(finDb.collection("wallet_transactions").get());
  await assertFails(
    finDb.collection("wallet_transactions").doc("tx_1").update({
      status: "completed",
      adminNote: "Trying to self approve",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(finDb.collection("users").get());
});
