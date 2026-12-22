const fs = require('node:fs');
const { describe, it, before, after, beforeEach } = require('node:test');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const RULES = fs.readFileSync('firestore.rules', 'utf8');

let testEnv;

const nowDate = () => new Date(Date.now() - 1000);
const futureDate = () => new Date(Date.now() + 60 * 60 * 1000);

function validUserProfile(uid) {
  return {
    userId: uid,
    displayName: 'Alice Tester',
    email: 'alice@example.com',
    preferredCurrency: 'USD',
    usdToInrRate: 84.5,
    exchangeRateDate: '2026-12-14',
    utilizationAlertThreshold: 30,
    themeMode: 'PREMIUM_LIGHT',
    reminderDaysCsv: '7,3,1,0',
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

function validCreditCard(uid) {
  return {
    userId: uid,
    bankName: 'Chase',
    cardName: 'Sapphire Reserve',
    network: 'VISA',
    lastFourDigits: '4821',
    cardholderName: 'Alice Tester',
    currency: 'USD',
    creditLimit: 25000,
    currentBalance: 3200,
    statementBalance: 2800,
    minimumPaymentDue: 55,
    statementClosingDay: 18,
    paymentDueDay: 12,
    paymentDueDate: '2026-12-20',
    paymentStatus: 'DUE_SOON',
    lastPaymentAmount: 1900,
    lastPaymentDate: '2026-11-12',
    annualFee: 550,
    openingDate: '2023-06-15',
    renewalDate: '2027-06-15',
    activeTracking: true,
    rewardProgram: 'Ultimate Rewards',
    pointsBalance: 84500,
    pointsEarnedMonth: 4200,
    pointsEarnedYear: 52000,
    pointsRedeemed: 25000,
    cashbackEarned: 0,
    pointValueCents: 2.0,
    pointsExpiringSoon: 0,
    pointsExpirationDate: '',
    baseRewardRate: 1.0,
    diningRate: 3.0,
    groceryRate: 1.0,
    travelRate: 3.0,
    gasRate: 1.0,
    shoppingRate: 1.0,
    cardColorHex: '#14213D',
    cardImageUrl: 'https://creditcards.chase.com/content/dam/jpmc-marketplace/card-art/sapphire_reserve_card.png',
    dataSource: 'MANUAL',
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

function validTransaction(uid, cardId) {
  return {
    userId: uid,
    cardId,
    cardName: 'Sapphire Reserve',
    merchant: 'Whole Foods Market',
    amount: 142.35,
    currency: 'USD',
    category: 'GROCERIES',
    transactionDate: '2026-12-10',
    transactionType: 'PURCHASE',
    rewardPointsEarned: 427,
    cashbackEarned: 0,
    alertStatus: 'NONE',
    alertReason: '',
    notes: 'Weekly groceries',
    dataSource: 'MANUAL',
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

function validPayment(uid, cardId) {
  return {
    userId: uid,
    cardId,
    cardName: 'Sapphire Reserve',
    bankName: 'Chase',
    amount: 2800,
    currency: 'USD',
    paymentDate: '2026-12-14',
    paymentType: 'FULL',
    confirmationRef: 'MANUAL-20261214',
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

function validOffer(uid, cardId) {
  return {
    userId: uid,
    cardId,
    cardName: 'Sapphire Reserve',
    bankName: 'Chase',
    title: '10% back at Starbucks',
    merchant: 'Starbucks',
    category: 'DINING',
    discountPercent: 10,
    cashbackAmount: 0,
    bonusPoints: 0,
    minSpend: 10,
    maxReward: 5,
    currency: 'USD',
    startDate: '2026-12-01',
    expirationDate: '2027-01-15',
    terms: 'Valid on purchases up to $50.',
    activated: true,
    favorite: false,
    used: false,
    sourceLabel: 'MANUAL',
    lastVerifiedDate: '2026-12-14',
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

function validWelcomeBonus(uid, cardId) {
  return {
    userId: uid,
    cardId,
    cardName: 'Sapphire Reserve',
    bankName: 'Chase',
    bonusAmount: 60000,
    rewardType: 'POINTS',
    estimatedValue: 1200,
    currency: 'USD',
    minimumSpend: 4000,
    qualifyingSpend: 2500,
    openingDate: '2026-10-01',
    deadlineDate: '2027-01-01',
    expectedFulfillmentDate: '2027-01-25',
    bonusReceived: false,
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

function validBenefit(uid, cardId) {
  return {
    userId: uid,
    cardId,
    cardName: 'Sapphire Reserve',
    bankName: 'Chase',
    benefitName: 'Annual Travel Credit',
    category: 'TRAVEL',
    totalValue: 300,
    usedValue: 180,
    currency: 'USD',
    expirationDate: '2027-06-15',
    cashEquivalent: true,
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

function validSubscription(uid, cardId) {
  return {
    userId: uid,
    cardId,
    cardName: 'Sapphire Reserve',
    merchant: 'Netflix',
    amount: 22.99,
    previousAmount: 19.99,
    currency: 'USD',
    frequency: 'MONTHLY',
    nextBillingDate: '2027-01-05',
    active: true,
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

function validFamilyMember(uid) {
  return {
    userId: uid,
    memberName: 'Sam Tester',
    memberEmail: 'sam@example.com',
    role: 'EDITOR',
    inviteStatus: 'INVITED',
    sharedCardIdsCsv: 'card_1',
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

function validReminder(uid, cardId) {
  return {
    userId: uid,
    cardId,
    title: 'Due in 3d: Sapphire Reserve',
    message: 'Statement balance $2,800 due 2026-12-20.',
    reminderType: 'PAYMENT_DUE',
    dueDate: '2026-12-20',
    read: false,
    snoozedUntil: '',
    resolved: false,
    createdAt: nowDate(),
    updatedAt: nowDate()
  };
}

describe('CardWise Firestore Security Rules', () => {
  before(async () => {
    const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085').split(':');
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host,
        port: Number(portStr),
        rules: RULES
      }
    });
  });

  after(async () => {
    await testEnv.cleanup();
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  it('denies all unauthenticated reads and writes', async () => {
    const unauthDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(unauthDb.doc('users/alice').get());
    await assertFails(unauthDb.doc('users/alice').set(validUserProfile('alice')));
    await assertFails(unauthDb.collection('users/alice/creditCards').get());
  });

  it('allows owner to create, read, update, and delete own user profile and blocks listing /users', async () => {
    const aliceDb = testEnv.authenticatedContext('alice').firestore();
    const bobDb = testEnv.authenticatedContext('bob').firestore();

    await assertSucceeds(aliceDb.doc('users/alice').set(validUserProfile('alice')));
    await assertSucceeds(aliceDb.doc('users/alice').get());
    await assertSucceeds(
      aliceDb.doc('users/alice').update({
        preferredCurrency: 'USD',
        usdToInrRate: 85.2,
        themeMode: 'PREMIUM_DARK',
        updatedAt: nowDate()
      })
    );
    await assertSucceeds(
      aliceDb.doc('users/alice').update({
        themeMode: 'LIQUID_GLASS',
        updatedAt: nowDate()
      })
    );
    await assertFails(
      aliceDb.doc('users/alice').update({
        themeMode: 'INVALID_THEME',
        updatedAt: nowDate()
      })
    );

    // Block listing all users and cross-user reads/writes
    await assertFails(aliceDb.collection('users').get());
    await assertFails(bobDb.doc('users/alice').get());
    await assertFails(bobDb.doc('users/alice').update({ themeMode: 'LIGHT', updatedAt: nowDate() }));

    // Block immutable field tampering and shadow fields
    await assertFails(aliceDb.doc('users/alice').update({ userId: 'bob', updatedAt: nowDate() }));
    await assertFails(aliceDb.doc('users/alice').update({ isAdmin: true, updatedAt: nowDate() }));
    await assertFails(aliceDb.doc('users/alice').update({ createdAt: nowDate(), updatedAt: nowDate() }));

    await assertSucceeds(aliceDb.doc('users/alice').delete());
  });

  it('validates CreditCard CRUD, rejects @DocumentId id payload, invalid last4, and future timestamps', async () => {
    const aliceDb = testEnv.authenticatedContext('alice').firestore();
    const bobDb = testEnv.authenticatedContext('bob').firestore();
    const cardRef = aliceDb.doc('users/alice/creditCards/card_1');

    // Reject @DocumentId 'id' serialized in payload
    await assertFails(cardRef.set({ ...validCreditCard('alice'), id: 'card_1' }));
    // Reject full card number in lastFourDigits
    await assertFails(cardRef.set({ ...validCreditCard('alice'), lastFourDigits: '4111111111111111' }));
    // Reject future timestamp
    await assertFails(cardRef.set({ ...validCreditCard('alice'), createdAt: futureDate() }));
    // Reject mismatched userId
    await assertFails(cardRef.set(validCreditCard('bob')));

    // Valid create
    await assertSucceeds(cardRef.set(validCreditCard('alice')));
    // Valid list query & get
    await assertSucceeds(aliceDb.collection('users/alice/creditCards').get());
    await assertSucceeds(cardRef.get());
    // Valid partial payment balance update (matches CardWiseRepository.recordPayment)
    await assertSucceeds(
      cardRef.update({
        currentBalance: 400,
        statementBalance: 0,
        paymentStatus: 'PAID',
        lastPaymentAmount: 2800,
        lastPaymentDate: '2026-12-14',
        updatedAt: nowDate()
      })
    );
    // Valid partial web metadata update (matches CardWiseRepository.updateCardWebMetadata)
    await assertSucceeds(
      cardRef.update({
        annualFee: 550,
        cardImageUrl: 'https://example.com/card.png',
        cardColorHex: '#0F2D6B',
        updatedAt: nowDate()
      })
    );
    // Reject oversized cardImageUrl
    await assertFails(cardRef.update({ cardImageUrl: 'https://example.com/' + 'a'.repeat(500), updatedAt: nowDate() }));

    // Cross-user isolation
    await assertFails(bobDb.doc('users/alice/creditCards/card_1').get());
    await assertFails(bobDb.collection('users/alice/creditCards').get());
    await assertFails(bobDb.doc('users/alice/creditCards/card_1').delete());

    await assertSucceeds(cardRef.delete());
  });

  it('validates all remaining 8 user subcollections (transactions, payments, offers, welcomeBonuses, cardBenefits, subscriptions, familyMembers, reminders)', async () => {
    const aliceDb = testEnv.authenticatedContext('alice').firestore();
    const bobDb = testEnv.authenticatedContext('bob').firestore();

    // Transactions
    const txRef = aliceDb.doc('users/alice/transactions/tx_1');
    await assertSucceeds(txRef.set(validTransaction('alice', 'card_1')));
    await assertSucceeds(txRef.update({ alertStatus: 'LEGITIMATE', notes: 'Verified', updatedAt: nowDate() }));
    await assertFails(bobDb.doc('users/alice/transactions/tx_1').get());

    // Payments
    const payRef = aliceDb.doc('users/alice/payments/pay_1');
    await assertSucceeds(payRef.set(validPayment('alice', 'card_1')));
    await assertSucceeds(payRef.update({ confirmationRef: 'CONF-999', updatedAt: nowDate() }));
    await assertFails(payRef.update({ amount: 9999, updatedAt: nowDate() })); // amount immutable on payment record

    // Offers
    const offerRef = aliceDb.doc('users/alice/offers/off_1');
    await assertSucceeds(offerRef.set(validOffer('alice', 'card_1')));
    await assertSucceeds(offerRef.update({ activated: true, favorite: true, used: false, updatedAt: nowDate() }));

    // Welcome Bonuses
    const wbRef = aliceDb.doc('users/alice/welcomeBonuses/wb_1');
    await assertSucceeds(wbRef.set(validWelcomeBonus('alice', 'card_1')));
    await assertSucceeds(wbRef.update({ qualifyingSpend: 3500, bonusReceived: false, updatedAt: nowDate() }));

    // Card Benefits
    const benRef = aliceDb.doc('users/alice/cardBenefits/ben_1');
    await assertSucceeds(benRef.set(validBenefit('alice', 'card_1')));
    await assertSucceeds(benRef.update({ usedValue: 250, updatedAt: nowDate() }));

    // Subscriptions
    const subRef = aliceDb.doc('users/alice/subscriptions/sub_1');
    await assertSucceeds(subRef.set(validSubscription('alice', 'card_1')));
    await assertSucceeds(subRef.update({ active: false, updatedAt: nowDate() }));

    // Family Members
    const famRef = aliceDb.doc('users/alice/familyMembers/fam_1');
    await assertSucceeds(famRef.set(validFamilyMember('alice')));
    await assertSucceeds(famRef.update({ role: 'VIEWER', inviteStatus: 'ACTIVE', updatedAt: nowDate() }));

    // Reminders
    const remRef = aliceDb.doc('users/alice/reminders/rem_1');
    await assertSucceeds(remRef.set(validReminder('alice', 'card_1')));
    await assertSucceeds(remRef.update({ read: true, snoozedUntil: '2026-12-17', resolved: false, updatedAt: nowDate() }));

    // Cross-user isolation on subcollections
    await assertFails(bobDb.collection('users/alice/reminders').get());
    await assertFails(bobDb.doc('users/alice/familyMembers/fam_1').update({ role: 'ADMIN', updatedAt: nowDate() }));

    // Statement Uploads
    const uploadRef = aliceDb.doc('users/alice/statementUploads/up_1');
    await assertSucceeds(uploadRef.set({
      userId: 'alice',
      fileName: 'chase_dec.pdf',
      fileFormat: 'PDF',
      fileHash: 'abc123',
      bankName: 'Chase',
      cardId: 'card_1',
      cardName: 'Sapphire Reserve',
      lastFourDigits: '4821',
      statementPeriod: '2026-12-01 to 2026-12-31',
      openingBalance: 1200,
      closingBalance: 2800,
      uploadDate: '2026-12-18',
      extractedCount: 12,
      importedCount: 10,
      duplicatesSkippedCount: 2,
      reviewRequiredCount: 0,
      status: 'IMPORTED',
      notes: 'Parsed cleanly',
      createdAt: nowDate(),
      updatedAt: nowDate()
    }));
    await assertFails(bobDb.doc('users/alice/statementUploads/up_1').get());

    // Budgets
    const budgetRef = aliceDb.doc('users/alice/budgets/bud_1');
    await assertSucceeds(budgetRef.set({
      userId: 'alice',
      category: 'GROCERIES',
      period: 'MONTHLY',
      limitAmount: 800,
      currency: 'USD',
      alertAt50: true,
      alertAt75: true,
      alertAt90: true,
      alertAt100: true,
      rolloverEnabled: false,
      active: true,
      createdAt: nowDate(),
      updatedAt: nowDate()
    }));
    await assertSucceeds(budgetRef.update({ limitAmount: 950, active: true, updatedAt: nowDate() }));
    await assertFails(bobDb.doc('users/alice/budgets/bud_1').get());

    // Merchant Rules
    const ruleRef = aliceDb.doc('users/alice/merchantRules/rule_1');
    await assertSucceeds(ruleRef.set({
      userId: 'alice',
      matchPattern: 'TRADER JOE',
      normalizedMerchant: "Trader Joe's",
      defaultCategory: 'GROCERIES',
      defaultSubcategory: 'Supermarket',
      businessDefault: false,
      active: true,
      createdAt: nowDate(),
      updatedAt: nowDate()
    }));
    await assertSucceeds(ruleRef.update({ normalizedMerchant: "Trader Joe's Market", updatedAt: nowDate() }));
    await assertFails(bobDb.doc('users/alice/merchantRules/rule_1').delete());

    // Global International Card, Multi-Currency Transaction & Travel Trip
    const ukCardRef = aliceDb.doc('users/alice/creditCards/card_uk');
    await assertSucceeds(ukCardRef.set({
      ...validCreditCard('alice'),
      bankName: 'Barclays',
      cardName: 'Barclaycard Avios Plus',
      network: 'MASTERCARD',
      currency: 'GBP',
      countryCode: 'GB',
      issuerId: 'barclays_uk',
      foreignTransactionFeePercent: 2.99,
      noForeignTransactionFee: false,
      billingCycleDay: 20,
      artworkVariantId: 'gb_barclays_avios'
    }));
    await assertSucceeds(aliceDb.doc('users/alice/transactions/tx_fx').set({
      ...validTransaction('alice', 'card_uk'),
      currency: 'GBP',
      amount: 95.5,
      originalAmount: 14800,
      originalCurrency: 'JPY',
      settlementAmount: 95.5,
      settlementCurrency: 'GBP',
      merchantCountryCode: 'JP',
      cardCountryCode: 'GB',
      fxRateApplied: 0.00645,
      fxRateTimestamp: '2026-12-21T10:00:00Z',
      fxRateSource: 'Frankfurter / ECB',
      foreignTransactionFeeAmount: 0,
      tripId: 'trip_tokyo'
    }));

    const tripRef = aliceDb.doc('users/alice/trips/trip_tokyo');
    await assertSucceeds(tripRef.set({
      userId: 'alice',
      name: 'Tokyo Winter Trip',
      destinationCountryCode: 'JP',
      destinationCurrency: 'JPY',
      budgetCurrency: 'GBP',
      budgetAmount: 2500,
      startDate: '2026-12-22',
      endDate: '2027-01-02',
      packedCardIdsCsv: 'card_1,card_uk',
      notes: 'Use 0% FX card for dining and Suica',
      createdAt: nowDate(),
      updatedAt: nowDate()
    }));
    await assertSucceeds(tripRef.update({ budgetAmount: 2800, updatedAt: nowDate() }));
    await assertFails(bobDb.doc('users/alice/trips/trip_tokyo').get());
  });
});
