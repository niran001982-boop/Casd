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

function past(ms = 10000) {
  return new Date(Date.now() - ms);
}

function future(ms = 120000) {
  return new Date(Date.now() + ms);
}

function validUserProfile(uid, ts = past()) {
  return {
    userId: uid,
    displayName: "Collector Alice",
    walletUsd: 250.0,
    currency: "THB",
    totalPacksOpened: 0,
    totalSpentUsd: 0.0,
    totalFmvPulledUsd: 0.0,
    termsVersion: "",
    clientSeed: "alice123-deadbeef",
    pullNonce: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validWhiteLabelConfig(uid, ts = past()) {
  return {
    userId: uid,
    brandName: "CardVault",
    brandSlug: "cardvault.mysterybox.th",
    tagline: "Zero-Stock Graded Slab Mystery Box & Partner Vault",
    accentKey: "INDIGO",
    partnerVault: "PSA Vault (Delaware, US)",
    webhookUrl: "https://partner-vault.example.com/webhooks/fulfill",
    buybackRatePct: 90,
    sellerFeePct: 6,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPayoutKycProfile(uid, ts = past()) {
  return {
    userId: uid,
    accountHolderName: "Somchai Collector",
    bankName: "Kasikornbank (KBANK)",
    accountNumberMasked: "••••4321",
    promptPayId: "0812345678",
    taxIdLast4: "9876",
    kycStatus: "PENDING_REVIEW",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validWithdrawalRequest(uid, ts = past()) {
  return {
    userId: uid,
    amountUsd: 50.0,
    payoutMethod: "PromptPay",
    destinationLabel: "PromptPay 0812345678",
    status: "REQUESTED",
    referenceCode: "WD-481920",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validVaultCard(uid, ts = past()) {
  return {
    userId: uid,
    name: "Umbreon VMAX - Alternate Art",
    setName: "2021 Evolving Skies",
    grade: "PSA 10 GEM MINT",
    category: "Pokémon",
    imageUrl: "https://images.pokemontcg.io/swsh7/215_hires.png",
    fmvUsd: 1180.0,
    buybackUsd: 1062.0,
    certNumber: "#8472910",
    packName: "Pokémon Pro Pack",
    tier: "Grail",
    status: "VAULTED",
    partnerVault: "PSA Vault (Delaware, US)",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPullHistory(uid, ts = past()) {
  return {
    userId: uid,
    cardName: "Umbreon VMAX - Alternate Art",
    grade: "PSA 10 GEM MINT",
    imageUrl: "https://images.pokemontcg.io/swsh7/215_hires.png",
    packName: "Pokémon Pro Pack",
    packPriceUsd: 50.0,
    fmvUsd: 1180.0,
    tier: "Grail",
    resolution: "เก็บเข้าคลัง (Vaulted)",
    certNumber: "#8472910",
    serverSeedHash: "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
    serverSeed: "00112233445566778899aabbccddeeff",
    clientSeed: "alice123-deadbeef",
    nonce: 0,
    rollValue: 99.42,
    createdAt: ts,
  };
}

function validDropshipOrder(uid, vaultCardId = "card_1", ts = past()) {
  return {
    userId: uid,
    vaultCardId,
    cardName: "Umbreon VMAX - Alternate Art",
    grade: "PSA 10 GEM MINT",
    certNumber: "#8472910",
    partnerVault: "PSA Vault (Delaware, US)",
    recipientName: "Somchai Collector",
    recipientPhone: "0812345678",
    shippingAddress: "123 Sukhumvit Road, Bangkok 10110",
    shippingFeeUsd: 12.0,
    status: "QUEUED",
    trackingCode: "PV-491820-TH",
    webhookStatus: "SANDBOX",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMarketListing(sellerId, vaultCardId = "card_1", ts = past()) {
  return {
    sellerId,
    sellerName: "Collector Alice",
    vaultCardId,
    cardName: "Umbreon VMAX - Alternate Art",
    setName: "2021 Evolving Skies",
    grade: "PSA 10 GEM MINT",
    category: "Pokémon",
    imageUrl: "https://images.pokemontcg.io/swsh7/215_hires.png",
    fmvUsd: 1180.0,
    priceUsd: 1120.0,
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied across all collections and subcollections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.doc(`users/${ALICE_UID}`).get());
  await assertFails(unauth.doc(`users/${ALICE_UID}`).set(validUserProfile(ALICE_UID)));
  await assertFails(unauth.doc(`users/${ALICE_UID}/config/whitelabel`).get());
  await assertFails(unauth.doc(`users/${ALICE_UID}/payout_profile/default`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/withdrawal_requests`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/vault_cards`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/pull_history`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/dropship_orders`).get());
  await assertFails(unauth.collection("market_listings").where("status", "==", "ACTIVE").get());
  await assertFails(
    unauth.collection("market_listings").doc("listing_1").set(validMarketListing(ALICE_UID))
  );
});

test("Cross-user isolation blocks reading or writing another user's private collections & KYC", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${BOB_UID}`).set(validUserProfile(BOB_UID));
    await db.doc(`users/${BOB_UID}/config/whitelabel`).set(validWhiteLabelConfig(BOB_UID));
    await db.doc(`users/${BOB_UID}/payout_profile/default`).set(validPayoutKycProfile(BOB_UID));
    await db.doc(`users/${BOB_UID}/withdrawal_requests/w1`).set(validWithdrawalRequest(BOB_UID));
    await db.doc(`users/${BOB_UID}/vault_cards/bob_card`).set(validVaultCard(BOB_UID));
    await db.doc(`users/${BOB_UID}/pull_history/bob_pull`).set(validPullHistory(BOB_UID));
    await db
      .doc(`users/${BOB_UID}/dropship_orders/bob_order`)
      .set(validDropshipOrder(BOB_UID, "bob_card"));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.doc(`users/${BOB_UID}`).get());
  await assertFails(alice.doc(`users/${BOB_UID}`).update({ walletUsd: 9999, updatedAt: past(1000) }));
  await assertFails(alice.doc(`users/${BOB_UID}/config/whitelabel`).get());
  await assertFails(alice.doc(`users/${BOB_UID}/payout_profile/default`).get());
  await assertFails(alice.collection(`users/${BOB_UID}/withdrawal_requests`).get());
  await assertFails(alice.collection(`users/${BOB_UID}/vault_cards`).get());
  await assertFails(alice.collection(`users/${BOB_UID}/pull_history`).get());
  await assertFails(alice.collection(`users/${BOB_UID}/dropship_orders`).get());
  await assertFails(
    alice.doc(`users/${BOB_UID}/dropship_orders/bob_order`).update({
      status: "SHIPPED",
      updatedAt: past(1000),
    })
  );
});

test("UserProfile, WhiteLabelConfig, PayoutKycProfile & WithdrawalRequest validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = alice.doc(`users/${ALICE_UID}`);
  const cfgRef = alice.doc(`users/${ALICE_UID}/config/whitelabel`);
  const kycRef = alice.doc(`users/${ALICE_UID}/payout_profile/default`);
  const wdRef = alice.doc(`users/${ALICE_UID}/withdrawal_requests/wd_1`);

  // Reject ghost `id` field or future timestamp on create
  await assertFails(userRef.set({ ...validUserProfile(ALICE_UID), id: ALICE_UID }));
  await assertFails(userRef.set(validUserProfile(ALICE_UID, future())));

  // Valid create
  await assertSucceeds(userRef.set(validUserProfile(ALICE_UID)));
  await assertSucceeds(cfgRef.set(validWhiteLabelConfig(ALICE_UID)));
  await assertSucceeds(kycRef.set(validPayoutKycProfile(ALICE_UID)));
  await assertSucceeds(wdRef.set(validWithdrawalRequest(ALICE_UID)));

  // Reject KYC self-escalation to VERIFIED and withdrawal updates
  await assertFails(
    kycRef.update({
      kycStatus: "VERIFIED",
      updatedAt: past(1000),
    })
  );
  await assertFails(
    wdRef.update({
      status: "SETTLED",
      updatedAt: past(1000),
    })
  );

  // Valid partial updates from CardVaultRepository
  await assertSucceeds(
    userRef.update({
      walletUsd: 500.0,
      currency: "USD",
      termsVersion: "2026.1",
      clientSeed: "custom-seed-99",
      pullNonce: 1,
      totalPacksOpened: 1,
      totalSpentUsd: 50.0,
      totalFmvPulledUsd: 120.0,
      updatedAt: past(1000),
    })
  );

  await assertSucceeds(
    cfgRef.update({
      brandName: "SiamSlabs",
      brandSlug: "siamslabs.th",
      tagline: "Thailand #1 Partner Vault",
      accentKey: "GOLD",
      partnerVault: "Tokyo Slab Hub (JP)",
      webhookUrl: "https://siamslabs.th/hook",
      buybackRatePct: 92,
      sellerFeePct: 4,
      updatedAt: past(1000),
    })
  );

  // Immutable createdAt and out-of-range bounds fail
  await assertFails(
    userRef.update({
      createdAt: past(500),
      updatedAt: past(500),
    })
  );
  await assertFails(
    cfgRef.update({
      buybackRatePct: 99,
      updatedAt: past(500),
    })
  );
});

test("VaultCard lifecycle & Provably Fair PullHistory immutability", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const cardRef = alice.doc(`users/${ALICE_UID}/vault_cards/card_1`);
  const pullRef = alice.doc(`users/${ALICE_UID}/pull_history/pull_1`);

  const created = past();
  await assertSucceeds(cardRef.set(validVaultCard(ALICE_UID, created)));
  await assertSucceeds(pullRef.set(validPullHistory(ALICE_UID, created)));

  // PullHistory is append-only (no update)
  await assertFails(pullRef.update({ resolution: "Tampered" }));

  // Owner lists card on market: status -> LISTED + listingId
  await assertSucceeds(
    cardRef.update({
      status: "LISTED",
      listingId: "listing_1",
      updatedAt: past(2000),
    })
  );

  // Owner delists card removing listingId
  await assertSucceeds(
    cardRef.set({
      ...validVaultCard(ALICE_UID, created),
      status: "VAULTED",
      updatedAt: past(1000),
    })
  );

  // Cannot mutate fmvUsd on vault_card update
  await assertFails(
    cardRef.update({
      fmvUsd: 99999,
      updatedAt: past(500),
    })
  );
});

test("DropshipOrder creation, webhookStatus updates & terminal DELIVERED lock", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const orderRef = alice.doc(`users/${ALICE_UID}/dropship_orders/order_1`);

  // Must start as QUEUED
  await assertFails(
    alice.doc(`users/${ALICE_UID}/dropship_orders/bad_order`).set({
      ...validDropshipOrder(ALICE_UID),
      status: "SHIPPED",
    })
  );

  await assertSucceeds(orderRef.set(validDropshipOrder(ALICE_UID)));
  await assertSucceeds(
    orderRef.update({ status: "PACKING", webhookStatus: "LIVE_DELIVERED", updatedAt: past(3000) })
  );
  await assertSucceeds(orderRef.update({ status: "SHIPPED", updatedAt: past(2000) }));
  await assertSucceeds(orderRef.update({ status: "DELIVERED", updatedAt: past(1000) }));

  // Cannot update after DELIVERED
  await assertFails(orderRef.update({ status: "QUEUED", updatedAt: past(500) }));

  // Cannot mutate shippingAddress after creation
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/dropship_orders/order_2`).set(validDropshipOrder(ALICE_UID))
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/dropship_orders/order_2`).update({
      shippingAddress: "Changed address",
      updatedAt: past(500),
    })
  );
});

test("P2P MarketListings: query alignment, seller edits/cancels, and buyer purchase transition", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const listingRef = alice.doc("market_listings/listing_1");

  await assertSucceeds(listingRef.set(validMarketListing(ALICE_UID)));

  await assertFails(
    alice.doc("market_listings/listing_bad").set({
      ...validMarketListing(ALICE_UID),
      status: "SOLD",
      buyerId: BOB_UID,
    })
  );

  await assertSucceeds(bob.collection("market_listings").where("status", "==", "ACTIVE").get());
  await assertSucceeds(alice.collection("market_listings").where("sellerId", "==", ALICE_UID).get());

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc("market_listings/sold_by_other").set({
      ...validMarketListing("carol_789"),
      status: "SOLD",
      buyerId: "dave_000",
    });
  });
  await assertFails(bob.collection("market_listings").get());

  await assertSucceeds(
    listingRef.update({
      priceUsd: 990.0,
      updatedAt: past(2000),
    })
  );

  await assertFails(
    listingRef.update({
      status: "SOLD",
      buyerId: ALICE_UID,
      updatedAt: past(1500),
    })
  );

  const bobListingRef = bob.doc("market_listings/listing_1");
  await assertSucceeds(
    bobListingRef.update({
      status: "SOLD",
      buyerId: BOB_UID,
      updatedAt: past(1000),
    })
  );

  await assertFails(listingRef.delete());
  await assertFails(
    bobListingRef.update({
      priceUsd: 500.0,
      updatedAt: past(500),
    })
  );
});
