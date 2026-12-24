import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-mashyguu';
const DATABASE_ID = 'ai-studio-android-4f8b1d73-5a5b-4295-8d21-daf92dd18345';
const RULES = fs.readFileSync('firestore.rules', 'utf8');

function pastDate() {
  return new Date(Date.now() - 2000);
}

function validPrefs(userId, extra = {}) {
  return {
    userId,
    language: 'KY',
    themeMode: 'SYSTEM',
    soundEnabled: true,
    vibrationEnabled: true,
    readerFontSizeSp: 16,
    readerTheme: 'LIGHT',
    readerUseSerif: true,
    readerLineSpacing: 'COMFORT',
    lastReadChapterId: 'intro',
    disclaimerAccepted: false,
    createdAt: pastDate(),
    updatedAt: pastDate(),
    ...extra,
  };
}

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: RULES,
      host: '127.0.0.1',
      port: 8085,
      databaseId: DATABASE_ID,
    },
  });
});

test.after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

test('Unauthenticated users cannot read or write any collection', async () => {
  const anon = testEnv.unauthenticatedContext().firestore({ databaseId: DATABASE_ID });
  await assertFails(anon.doc('users/u1/profile/settings').get());
  await assertFails(anon.collection('sharedPdfs').get());
  await assertFails(anon.collection('sharedVideos').get());
  await assertFails(anon.collection('sharedCourses').get());
});

test('Owner can save onboarding profile fields (name, age, optional location) while cross-user and invalid age fail', async () => {
  const u1 = testEnv.authenticatedContext('u1', { email: 'user1@example.com', email_verified: true })
    .firestore({ databaseId: DATABASE_ID });
  const u2 = testEnv.authenticatedContext('u2', { email: 'user2@example.com', email_verified: true })
    .firestore({ databaseId: DATABASE_ID });

  const ref = u1.doc('users/u1/profile/settings');
  await assertSucceeds(ref.set(validPrefs('u1', {
    onboardingCompleted: true,
    displayName: 'Айбек',
    age: 24,
    country: 'Кыргызстан',
    region: 'Ош',
    city: 'Ош',
  })));
  await assertSucceeds(ref.update({
    displayName: 'Айбек Т.',
    age: 25,
    address: 'Курманжан Датка 10',
    updatedAt: pastDate(),
  }));
  await assertFails(ref.update({ age: 200, updatedAt: pastDate() }));
  await assertFails(u2.doc('users/u1/profile/settings').get());
});

test('Only verified admin can publish/delete sharedPdfs, sharedVideos, and sharedCourses; signed-in users can read', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const member = testEnv.authenticatedContext('member_uid', {
    email: 'other@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });

  const pdfPayload = {
    title: 'Кыргызча PDF',
    description: 'Толук сүрөттүү китеп',
    secureUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_pdfs/book.pdf',
    publicId: 'mashyguu_pdfs/book',
    pageCount: 120,
    fileSizeBytes: 2048000,
    language: 'KY',
    isAdultContent: true,
    uploadedByUid: 'admin_uid',
    uploadedByName: 'Admin',
    createdAt: pastDate(),
  };

  // Non-admin cannot create
  await assertFails(member.doc('sharedPdfs/pdf_1').set({ ...pdfPayload, uploadedByUid: 'member_uid' }));
  // Bad URL rejected even for admin
  await assertFails(admin.doc('sharedPdfs/pdf_bad').set({ ...pdfPayload, secureUrl: 'https://evil.example/x.pdf' }));
  // Admin create succeeds
  await assertSucceeds(admin.doc('sharedPdfs/pdf_1').set(pdfPayload));
  // Member can read, cannot update or delete
  await assertSucceeds(member.doc('sharedPdfs/pdf_1').get());
  await assertFails(member.doc('sharedPdfs/pdf_1').update({ title: 'hack' }));
  await assertFails(member.doc('sharedPdfs/pdf_1').delete());
  // Admin delete succeeds
  await assertSucceeds(admin.doc('sharedPdfs/pdf_1').delete());

  // Videos
  const videoPayload = {
    title: 'Shorts сабак',
    description: 'Кыска видео',
    videoUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_videos/v1.mp4',
    videoPublicId: 'mashyguu_videos/v1',
    fileSizeBytes: 4000000,
    durationSec: 45,
    language: 'RU',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    uploadedByName: 'Admin',
    createdAt: pastDate(),
  };
  await assertFails(member.doc('sharedVideos/vid_1').set({ ...videoPayload, uploadedByUid: 'member_uid' }));
  await assertSucceeds(admin.doc('sharedVideos/vid_1').set(videoPayload));
  await assertSucceeds(member.collection('sharedVideos').get());
  await assertFails(member.doc('sharedVideos/vid_1').delete());
  await assertSucceeds(admin.doc('sharedVideos/vid_1').delete());

  // Courses
  const coursePayload = {
    title: 'Эртең мененки көнүгүү',
    summary: 'Кыска нускама',
    instructions: '1-кадам...\n2-кадам...',
    durationMinutes: 15,
    category: 'Жылытуу',
    imageUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_images/c1.jpg',
    imagePublicId: 'mashyguu_images/c1',
    language: 'UZ',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    uploadedByName: 'Admin',
    createdAt: pastDate(),
  };
  await assertFails(member.doc('sharedCourses/crs_1').set({ ...coursePayload, uploadedByUid: 'member_uid' }));
  await assertSucceeds(admin.doc('sharedCourses/crs_1').set(coursePayload));
  await assertSucceeds(member.collection('sharedCourses').get());
  await assertSucceeds(admin.doc('sharedCourses/crs_1').delete());
});

test('Owner can manage completedDays, measurements, bookmarks, and readingProgress', async () => {
  const u1 = testEnv.authenticatedContext('u1').firestore({ databaseId: DATABASE_ID });
  const u2 = testEnv.authenticatedContext('u2').firestore({ databaseId: DATABASE_ID });

  await assertSucceeds(u1.doc('users/u1/completedDays/w1_d0').set({
    userId: 'u1',
    weekNumber: 1,
    dayIndex: 0,
    completedAt: pastDate(),
  }));
  await assertSucceeds(u1.doc('users/u1/measurements/m1').set({
    userId: 'u1',
    lengthCm: 15.2,
    girthCm: 12.1,
    note: 'ok',
    createdAt: pastDate(),
  }));
  await assertSucceeds(u1.doc('users/u1/bookmarks/ch1').set({
    userId: 'u1',
    savedAt: pastDate(),
  }));
  await assertSucceeds(u1.doc('users/u1/readingProgress/ch1').set({
    userId: 'u1',
    lastBlockIndex: 5,
    totalBlocks: 20,
    updatedAt: pastDate(),
  }));
  await assertFails(u2.doc('users/u1/measurements/m1').delete());
});

test('Wallet top-up requests, payment settings, and atomic purchases are strictly enforced', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const buyer = testEnv.authenticatedContext('buyer_uid', {
    email: 'buyer@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const other = testEnv.authenticatedContext('other_uid', {
    email: 'other@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });

  // Only admin writes paymentSettings; signed-in users can read
  const payCfg = {
    mbankNumber: '+996700112233',
    mbankName: 'А. Исаев',
    obankNumber: '+996500112233',
    obankName: 'А. Исаев',
    note: 'Чекти тиркеңиз',
    updatedAt: pastDate(),
  };
  await assertFails(buyer.doc('appConfig/paymentSettings').set(payCfg));
  await assertSucceeds(admin.doc('appConfig/paymentSettings').set(payCfg));
  await assertSucceeds(buyer.doc('appConfig/paymentSettings').get());

  // Paid PDF created by admin
  await assertSucceeds(admin.doc('sharedPdfs/paid_pdf_1').set({
    title: 'Премиум китеп',
    previewText: 'Бул кызыктуу үзүндү...',
    priceKgs: 300,
    secureUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_pdfs/p1.pdf',
    publicId: 'mashyguu_pdfs/p1',
    pageCount: 80,
    fileSizeBytes: 1500000,
    language: 'KY',
    isAdultContent: true,
    uploadedByUid: 'admin_uid',
    createdAt: pastDate(),
  }));

  // Buyer CANNOT initialize wallet with positive balance
  await assertFails(buyer.doc('users/buyer_uid/wallet/account').set({
    userId: 'buyer_uid',
    balanceKgs: 500,
    updatedAt: pastDate(),
  }));
  // Buyer CAN initialize wallet with 0 balance
  await assertSucceeds(buyer.doc('users/buyer_uid/wallet/account').set({
    userId: 'buyer_uid',
    balanceKgs: 0,
    updatedAt: pastDate(),
  }));
  // Buyer CANNOT self-increment balance
  await assertFails(buyer.doc('users/buyer_uid/wallet/account').update({
    balanceKgs: 1000,
    updatedAt: pastDate(),
  }));

  // Buyer submits PENDING top-up request via MBank
  await assertFails(buyer.doc('topUpRequests/req_bad').set({
    userId: 'buyer_uid',
    bank: 'MBANK',
    amountKgs: 500,
    status: 'APPROVED',
    createdAt: pastDate(),
  }));
  await assertSucceeds(buyer.doc('topUpRequests/req_1').set({
    userId: 'buyer_uid',
    userName: 'Айбек',
    bank: 'MBANK',
    amountKgs: 500,
    senderPhone: '+996700998877',
    status: 'PENDING',
    createdAt: pastDate(),
  }));
  // Other user cannot read or approve
  await assertFails(other.doc('topUpRequests/req_1').get());
  await assertFails(buyer.doc('topUpRequests/req_1').update({
    status: 'APPROVED',
    processedAt: pastDate(),
  }));

  // Admin approves top-up & credits wallet atomically
  const approveBatch = admin.batch();
  approveBatch.update(admin.doc('topUpRequests/req_1'), {
    status: 'APPROVED',
    processedAt: pastDate(),
  });
  approveBatch.update(admin.doc('users/buyer_uid/wallet/account'), {
    balanceKgs: 500,
    updatedAt: pastDate(),
  });
  await assertSucceeds(approveBatch.commit());

  // Forged cheap purchase MUST fail (price 100 != real 300)
  const cheatBatch = buyer.batch();
  cheatBatch.update(buyer.doc('users/buyer_uid/wallet/account'), {
    balanceKgs: 400,
    lastPurchaseId: 'pdf_paid_pdf_1',
    updatedAt: pastDate(),
  });
  cheatBatch.set(buyer.doc('users/buyer_uid/purchases/pdf_paid_pdf_1'), {
    userId: 'buyer_uid',
    itemType: 'PDF',
    itemId: 'paid_pdf_1',
    title: 'Премиум китеп',
    priceKgs: 100,
    purchasedAt: pastDate(),
  });
  await assertFails(cheatBatch.commit());

  // Valid atomic purchase for exact price (500 - 300 = 200) MUST succeed
  const buyBatch = buyer.batch();
  buyBatch.update(buyer.doc('users/buyer_uid/wallet/account'), {
    balanceKgs: 200,
    lastPurchaseId: 'pdf_paid_pdf_1',
    updatedAt: pastDate(),
  });
  buyBatch.set(buyer.doc('users/buyer_uid/purchases/pdf_paid_pdf_1'), {
    userId: 'buyer_uid',
    itemType: 'PDF',
    itemId: 'paid_pdf_1',
    title: 'Премиум китеп',
    priceKgs: 300,
    purchasedAt: pastDate(),
  });
  await assertSucceeds(buyBatch.commit());
});

test('Only admin can update non-secret Cloudinary settings; api_secret is forbidden', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const member = testEnv.authenticatedContext('member_uid', {
    email: 'member@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });

  const validCfg = {
    cloudName: 'demo-cloud-123',
    uploadPreset: 'mashyguu_unsigned',
    updatedAt: pastDate(),
  };
  await assertFails(member.doc('appConfig/cloudinarySettings').set(validCfg));
  await assertFails(admin.doc('appConfig/cloudinarySettings').set({
    ...validCfg,
    api_secret: 'should-never-be-allowed',
  }));
  await assertFails(admin.doc('appConfig/cloudinarySettings').set({
    cloudName: 'INVALID CLOUD!',
    uploadPreset: 'mashyguu_unsigned',
    updatedAt: pastDate(),
  }));
  await assertSucceeds(admin.doc('appConfig/cloudinarySettings').set(validCfg));
  await assertSucceeds(member.doc('appConfig/cloudinarySettings').get());
});

test('Support thread locks user messages after receipt until admin replies, then unlocks Q&A', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const user = testEnv.authenticatedContext('user_uid', {
    email: 'user@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const other = testEnv.authenticatedContext('other_uid', {
    email: 'other@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });

  // User creates support thread locked while waiting for admin receipt review
  await assertSucceeds(user.doc('supportThreads/user_uid').set({
    userId: 'user_uid',
    userName: 'Айбек',
    userEmail: 'user@example.com',
    lastMessage: 'MBank: 500 сом',
    awaitingAdminReply: true,
    hasUnreadForAdmin: true,
    hasUnreadForUser: false,
    lastTopUpAmountKgs: 500,
    lastTopUpBank: 'MBank',
    updatedAt: pastDate(),
  }));

  // SYSTEM receipt message allowed while locked
  await assertSucceeds(user.doc('supportThreads/user_uid/messages/m_sys').set({
    senderUid: 'user_uid',
    senderRole: 'SYSTEM',
    text: 'Сиздин чегиңиз жөнөтүлдү!',
    createdAt: pastDate(),
  }));

  // USER message MUST FAIL while awaitingAdminReply == true
  await assertFails(user.doc('supportThreads/user_uid/messages/m_user_locked').set({
    senderUid: 'user_uid',
    senderRole: 'USER',
    text: 'Тез карап бериңизчи',
    createdAt: pastDate(),
  }));

  // Cross-user read & non-admin list MUST FAIL
  await assertFails(other.doc('supportThreads/user_uid').get());
  await assertFails(user.collection('supportThreads').get());

  // Admin can list, reply, and unlock thread
  await assertSucceeds(admin.collection('supportThreads').get());
  await assertSucceeds(admin.doc('supportThreads/user_uid').update({
    lastMessage: 'Кабыл алынды!',
    awaitingAdminReply: false,
    hasUnreadForAdmin: false,
    hasUnreadForUser: true,
    updatedAt: pastDate(),
  }));
  await assertSucceeds(admin.doc('supportThreads/user_uid/messages/m_admin').set({
    senderUid: 'admin_uid',
    senderRole: 'ADMIN',
    text: 'Саламатсызбы, чегиңиз кабыл алынды!',
    createdAt: pastDate(),
  }));

  // Now that awaitingAdminReply == false, user CAN send follow-up Q&A messages
  await assertSucceeds(user.doc('supportThreads/user_uid/messages/m_user_ok').set({
    senderUid: 'user_uid',
    senderRole: 'USER',
    text: 'Чоң рахмат!',
    createdAt: pastDate(),
  }));
});

test('Only verified admin can publish, update, and delete news; signed-in users can read', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const member = testEnv.authenticatedContext('member_uid', {
    email: 'member@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const anon = testEnv.unauthenticatedContext().firestore({ databaseId: DATABASE_ID });

  const validNews = {
    title: 'Жаңы версия чыкты!',
    summary: 'Жаңылыктар бөлүмү кошулду',
    body: 'Эми баардык жарыяларды ушул жерден окусаңыз болот.',
    category: 'UPDATE',
    language: 'ALL',
    isPinned: true,
    authorUid: 'admin_uid',
    authorName: 'Башкы админ',
    createdAt: pastDate(),
  };

  await assertFails(member.doc('news/n1').set({ ...validNews, authorUid: 'member_uid' }));
  await assertFails(admin.doc('news/n_bad_cat').set({ ...validNews, category: 'RANDOM' }));
  await assertFails(admin.doc('news/n_bad_lang').set({ ...validNews, language: 'EN' }));
  await assertSucceeds(admin.doc('news/n1').set(validNews));

  await assertFails(anon.doc('news/n1').get());
  await assertSucceeds(member.doc('news/n1').get());
  await assertSucceeds(member.collection('news').get());
  await assertFails(member.doc('news/n1').update({ isPinned: false }));
  await assertFails(member.doc('news/n1').delete());

  await assertSucceeds(admin.doc('news/n1').update({ isPinned: false }));
  await assertSucceeds(admin.doc('news/n1').delete());

  // News with valid Cloudinary coverImageUrl
  await assertSucceeds(admin.doc('news/n2').set({
    ...validNews,
    coverImageUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_news/cover.jpg',
  }));
});

test('V2: paged PDFs & pages, chunked videos + likes/comments', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const u1 = testEnv.authenticatedContext('u1', { email: 'u1@example.com', email_verified: true })
    .firestore({ databaseId: DATABASE_ID });
  const u2 = testEnv.authenticatedContext('u2', { email: 'u2@example.com', email_verified: true })
    .firestore({ databaseId: DATABASE_ID });

  // Paged PDF mode (secureUrl == '', freePreviewPages == 3)
  await assertSucceeds(admin.doc('sharedPdfs/paged_1').set({
    title: 'Сүрөттүү китеп',
    priceKgs: 250,
    freePreviewPages: 3,
    isPagedMode: true,
    secureUrl: '',
    publicId: 'paged_paged_1',
    pageCount: 10,
    fileSizeBytes: 5000000,
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    createdAt: pastDate(),
  }));
  await assertFails(u1.doc('sharedPdfs/paged_1/pages/p_0').set({
    index: 0,
    imageUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_book_pages/p0.jpg',
  }));
  await assertSucceeds(admin.doc('sharedPdfs/paged_1/pages/p_0').set({
    index: 0,
    imageUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_book_pages/p0.jpg',
  }));
  await assertSucceeds(u1.doc('sharedPdfs/paged_1/pages/p_0').get());

  // Chunked Video + chunks + likes + comments
  await assertSucceeds(admin.doc('sharedVideos/chunk_v1').set({
    title: 'Узун сабак',
    priceKgs: 0,
    videoUrl: '',
    videoPublicId: 'chunked_chunk_v1',
    chunkCount: 3,
    fileSizeBytes: 20000000,
    durationSec: 180,
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    createdAt: pastDate(),
  }));
  await assertSucceeds(admin.doc('sharedVideos/chunk_v1/chunks/c_0').set({
    index: 0,
    chunkUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_video_chunks/p0.bin',
  }));
  await assertSucceeds(u1.doc('sharedVideos/chunk_v1/chunks/c_0').get());

  // Likes (only own uid)
  await assertFails(u1.doc('sharedVideos/chunk_v1/likes/u2').set({ userId: 'u2', createdAt: pastDate() }));
  await assertSucceeds(u1.doc('sharedVideos/chunk_v1/likes/u1').set({ userId: 'u1', createdAt: pastDate() }));
  await assertSucceeds(u2.collection('sharedVideos/chunk_v1/likes').get());
  await assertFails(u2.doc('sharedVideos/chunk_v1/likes/u1').delete());
  await assertSucceeds(u1.doc('sharedVideos/chunk_v1/likes/u1').delete());

  // Comments (create own, only author/admin deletes)
  await assertSucceeds(u1.doc('sharedVideos/chunk_v1/comments/cm_1').set({
    authorUid: 'u1',
    authorName: 'Айбек',
    text: 'Мыкты сабак экен!',
    createdAt: pastDate(),
  }));
  await assertFails(u2.doc('sharedVideos/chunk_v1/comments/cm_1').delete());
  await assertSucceeds(u1.doc('sharedVideos/chunk_v1/comments/cm_1').delete());
  await assertSucceeds(u2.doc('sharedVideos/chunk_v1/comments/cm_2').set({
    authorUid: 'u2',
    authorName: 'Нурбек',
    text: 'Рахмат!',
    createdAt: pastDate(),
  }));
  await assertSucceeds(admin.doc('sharedVideos/chunk_v1/comments/cm_2').delete());
});

test('V2: recipes + atomic purchase, articles, paymentBanks, and dynamic topUpRequests', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const buyer = testEnv.authenticatedContext('buyer_uid', {
    email: 'buyer@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });

  // Recipe admin write, buyer read & purchase
  await assertFails(buyer.doc('recipes/rc_1').set({
    title: 'Энергия бал',
    summary: 'Кыскача',
    prepMinutes: 15,
    priceKgs: 150,
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'buyer_uid',
    createdAt: pastDate(),
  }));
  await assertSucceeds(admin.doc('recipes/rc_1').set({
    title: 'Энергия бал',
    summary: 'Кыскача',
    ingredients: 'Бал, жаңгак',
    instructions: 'Аралаштырыңыз',
    prepMinutes: 15,
    priceKgs: 150,
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    createdAt: pastDate(),
  }));
  await assertSucceeds(buyer.doc('recipes/rc_1').get());

  // Article linked to recipe
  await assertSucceeds(admin.doc('articles/ar_1').set({
    title: 'Пайдалуу кеңеш',
    subtitle: 'Толук маалымат',
    body: 'Макала тексти...',
    linkedType: 'RECIPE',
    linkedItemId: 'rc_1',
    linkedItemTitle: 'Энергия бал',
    language: 'ALL',
    isPinned: true,
    authorUid: 'admin_uid',
    createdAt: pastDate(),
  }));
  await assertSucceeds(buyer.collection('articles').get());

  // Dynamic payment bank with QR
  await assertFails(buyer.doc('paymentBanks/bk_1').set({
    name: 'MBank',
    sortOrder: 0,
    updatedAt: pastDate(),
  }));
  await assertSucceeds(admin.doc('paymentBanks/bk_1').set({
    name: 'Optima Bank',
    accountNumber: '+996700111222',
    recipientName: 'А. Исаев',
    qrImageUrl: 'https://res.cloudinary.com/demo-cloud/raw/upload/v1/mashyguu_qrs/qr.jpg',
    sortOrder: 0,
    updatedAt: pastDate(),
  }));
  await assertSucceeds(buyer.collection('paymentBanks').get());

  // Dynamic top-up with amountKgs == 0 & admin approval setting exact approvedAmountKgs
  await assertSucceeds(buyer.doc('users/buyer_uid/wallet/account').set({
    userId: 'buyer_uid',
    balanceKgs: 0,
    updatedAt: pastDate(),
  }));
  await assertSucceeds(buyer.doc('topUpRequests/req_dyn').set({
    userId: 'buyer_uid',
    bank: 'CUSTOM',
    bankId: 'bk_1',
    bankName: 'Optima Bank',
    amountKgs: 0,
    status: 'PENDING',
    createdAt: pastDate(),
  }));
  const batch = admin.batch();
  batch.update(admin.doc('topUpRequests/req_dyn'), {
    status: 'APPROVED',
    approvedAmountKgs: 300,
    processedAt: pastDate(),
  });
  batch.update(admin.doc('users/buyer_uid/wallet/account'), {
    balanceKgs: 300,
    updatedAt: pastDate(),
  });
  await assertSucceeds(batch.commit());

  // Buyer purchases recipe atomically (300 - 150 = 150)
  const rBuy = buyer.batch();
  rBuy.update(buyer.doc('users/buyer_uid/wallet/account'), {
    balanceKgs: 150,
    lastPurchaseId: 'recipe_rc_1',
    updatedAt: pastDate(),
  });
  rBuy.set(buyer.doc('users/buyer_uid/purchases/recipe_rc_1'), {
    userId: 'buyer_uid',
    itemType: 'RECIPE',
    itemId: 'rc_1',
    title: 'Энергия бал',
    priceKgs: 150,
    purchasedAt: pastDate(),
  });
  await assertSucceeds(rBuy.commit());
});

test('V3: Cloudinary image/video URLs, videoFormat, profile gender, userDirectory, and chat read receipts', async () => {
  const admin = testEnv.authenticatedContext('admin_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const u1 = testEnv.authenticatedContext('u1', { email: 'u1@example.com', email_verified: true })
    .firestore({ databaseId: DATABASE_ID });
  const u2 = testEnv.authenticatedContext('u2', { email: 'u2@example.com', email_verified: true })
    .firestore({ databaseId: DATABASE_ID });

  // Cloudinary /image/upload/ and /video/upload/ accepted for paged books and videos
  await assertSucceeds(admin.doc('sharedPdfs/v3_pdf').set({
    title: 'V3 Китеп',
    priceKgs: 100,
    freePreviewPages: 3,
    isPagedMode: true,
    secureUrl: '',
    publicId: 'paged_v3_pdf',
    pageCount: 5,
    fileSizeBytes: 123456,
    coverImageUrl: 'https://res.cloudinary.com/demo-cloud/image/upload/v1/mashyguu_book_pages/cover.jpg',
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    createdAt: pastDate(),
  }));
  await assertSucceeds(admin.doc('sharedPdfs/v3_pdf/pages/p_0').set({
    index: 0,
    imageUrl: 'https://res.cloudinary.com/demo-cloud/image/upload/v1/mashyguu_book_pages/p0.jpg',
  }));
  await assertSucceeds(admin.doc('sharedVideos/v3_long').set({
    title: 'V3 Узун видео',
    priceKgs: 0,
    videoUrl: 'https://res.cloudinary.com/demo-cloud/video/upload/v1/mashyguu_videos/long.mp4',
    videoPublicId: 'mashyguu_videos/long',
    videoFormat: 'LONG',
    fileSizeBytes: 9000000,
    durationSec: 600,
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    createdAt: pastDate(),
  }));
  await assertFails(admin.doc('sharedVideos/v3_bad_fmt').set({
    title: 'Bad Format',
    priceKgs: 0,
    videoUrl: 'https://res.cloudinary.com/demo-cloud/video/upload/v1/mashyguu_videos/bad.mp4',
    videoPublicId: 'mashyguu_videos/bad',
    videoFormat: 'REEL',
    fileSizeBytes: 1000,
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'admin_uid',
    createdAt: pastDate(),
  }));

  // Profile gender validation
  await assertSucceeds(u1.doc('users/u1/profile/settings').set(validPrefs('u1', {
    onboardingCompleted: true,
    displayName: 'Бекзат',
    age: 26,
    gender: 'MALE',
    country: 'Кыргызстан',
  })));
  await assertFails(u1.doc('users/u1/profile/settings').update({
    gender: 'OTHER',
    updatedAt: pastDate(),
  }));

  // userDirectory: owner writes own entry; other users denied; admin reads/lists
  await assertSucceeds(u1.doc('userDirectory/u1').set({
    userId: 'u1',
    displayName: 'Бекзат',
    age: 26,
    gender: 'MALE',
    email: 'u1@example.com',
    country: 'Кыргызстан',
    region: 'Чуй',
    city: 'Бишкек',
    language: 'KY',
    updatedAt: pastDate(),
  }));
  await assertFails(u1.doc('userDirectory/u2').set({
    userId: 'u2',
    displayName: 'Fake',
    updatedAt: pastDate(),
  }));
  await assertFails(u1.doc('userDirectory/u1').get());
  await assertFails(u2.doc('userDirectory/u1').get());
  await assertFails(u2.collection('userDirectory').get());
  await assertSucceeds(admin.doc('userDirectory/u1').get());
  await assertSucceeds(admin.collection('userDirectory').get());

  // Chat unread counts & read receipts (readByAdmin / readByUser)
  await assertSucceeds(u1.doc('supportThreads/u1').set({
    userId: 'u1',
    userName: 'Бекзат',
    userEmail: 'u1@example.com',
    lastMessage: 'Салам',
    awaitingAdminReply: false,
    hasUnreadForAdmin: true,
    hasUnreadForUser: false,
    unreadCountForAdmin: 1,
    unreadCountForUser: 0,
    updatedAt: pastDate(),
  }));
  await assertSucceeds(u1.doc('supportThreads/u1/messages/m1').set({
    senderUid: 'u1',
    senderRole: 'USER',
    text: 'Салам, суроом бар',
    readByAdmin: false,
    readByUser: true,
    createdAt: pastDate(),
  }));
  // User cannot spoof readByAdmin on own message
  await assertFails(u1.doc('supportThreads/u1/messages/m1').update({ readByAdmin: true }));
  // Admin can mark user message as read
  await assertSucceeds(admin.doc('supportThreads/u1/messages/m1').update({ readByAdmin: true }));
  // Admin sends reply
  await assertSucceeds(admin.doc('supportThreads/u1/messages/m2').set({
    senderUid: 'admin_uid',
    senderRole: 'ADMIN',
    text: 'Саламатсызбы, жардам берейин!',
    readByAdmin: true,
    readByUser: false,
    createdAt: pastDate(),
  }));
  await assertSucceeds(admin.doc('supportThreads/u1').update({
    lastMessage: 'Саламатсызбы, жардам берейин!',
    hasUnreadForAdmin: false,
    hasUnreadForUser: true,
    unreadCountForAdmin: 0,
    unreadCountForUser: 1,
    updatedAt: pastDate(),
  }));
  // User can mark admin message as read and clear unreadCountForUser
  await assertSucceeds(u1.doc('supportThreads/u1/messages/m2').update({ readByUser: true }));
  await assertSucceeds(u1.doc('supportThreads/u1').update({
    hasUnreadForUser: false,
    unreadCountForUser: 0,
    updatedAt: pastDate(),
  }));
  // Other user cannot mark u1 messages as read
  await assertFails(u2.doc('supportThreads/u1/messages/m2').update({ readByUser: true }));
});

test('V4: Owner/co-admin roles, immutable owner, Drive connections, Drive media, sharedAudios + purchase, and chat media', async () => {
  const owner = testEnv.authenticatedContext('owner_uid', {
    email: 'abdullaisaevv123@gmail.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const coAdmin = testEnv.authenticatedContext('co_uid', {
    email: 'CoAdmin@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });
  const user = testEnv.authenticatedContext('user_uid', {
    email: 'buyer_v4@example.com',
    email_verified: true,
  }).firestore({ databaseId: DATABASE_ID });

  // Owner cannot be added/modified/deleted as co-admin doc
  await assertFails(owner.doc('adminRoles/abdullaisaevv123@gmail.com').set({
    email: 'abdullaisaevv123@gmail.com',
    displayName: 'Abdulla',
    updatedAt: pastDate(),
  }));
  // Non-owner cannot promote themselves
  await assertFails(user.doc('adminRoles/buyer_v4@example.com').set({
    email: 'buyer_v4@example.com',
    updatedAt: pastDate(),
  }));
  // Owner promotes co-admin
  await assertSucceeds(owner.doc('adminRoles/coadmin@example.com').set({
    email: 'CoAdmin@example.com',
    displayName: 'Co Admin',
    addedBy: 'abdullaisaevv123@gmail.com',
    updatedAt: pastDate(),
  }));
  // Co-admin CANNOT promote another admin or remove owner
  await assertFails(coAdmin.doc('adminRoles/buyer_v4@example.com').set({
    email: 'buyer_v4@example.com',
    updatedAt: pastDate(),
  }));
  await assertFails(coAdmin.doc('adminRoles/abdullaisaevv123@gmail.com').delete());
  await assertFails(coAdmin.doc('adminRoles/coadmin@example.com').delete());

  // Co-admin CAN read own role & manage own Google Drive connection
  await assertSucceeds(coAdmin.doc('adminRoles/coadmin@example.com').get());
  await assertFails(user.doc('driveConnections/coadmin@example.com').get());
  await assertSucceeds(coAdmin.doc('driveConnections/coadmin@example.com').set({
    email: 'CoAdmin@example.com',
    displayName: 'Co Admin',
    folderId: '1AbCdEfGhIjKlMnOpQrStUvWxYz',
    folderName: 'ChempionMen',
    updatedAt: pastDate(),
  }));
  // Co-admin cannot overwrite owner Drive connection
  await assertFails(coAdmin.doc('driveConnections/abdullaisaevv123@gmail.com').set({
    email: 'abdullaisaevv123@gmail.com',
    folderId: 'fake_folder',
    updatedAt: pastDate(),
  }));

  // Co-admin can publish Google Drive PDF, Video, and Audio
  await assertSucceeds(coAdmin.doc('sharedPdfs/drv_pdf_1').set({
    title: 'Drive Китеп',
    secureUrl: 'https://drive.google.com/uc?export=download&id=1AbC123',
    publicId: 'drive_1AbC123',
    driveFileId: '1AbC123',
    driveOwnerEmail: 'coadmin@example.com',
    pageCount: 1,
    fileSizeBytes: 0,
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'co_uid',
    createdAt: pastDate(),
  }));
  await assertSucceeds(coAdmin.doc('sharedVideos/drv_vid_1').set({
    title: 'Drive 1-саат видео',
    videoUrl: '',
    videoPublicId: 'drive_vid1',
    driveFileId: '1VidFileId',
    driveOwnerEmail: 'coadmin@example.com',
    videoFormat: 'LONG',
    fileSizeBytes: 50000000,
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'co_uid',
    createdAt: pastDate(),
  }));
  await assertSucceeds(coAdmin.doc('sharedAudios/aud_1').set({
    title: 'Медитация аудио',
    priceKgs: 120,
    audioUrl: 'https://drive.google.com/uc?export=download&id=1AudId',
    driveFileId: '1AudId',
    driveOwnerEmail: 'coadmin@example.com',
    durationSec: 600,
    fileSizeBytes: 3000000,
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'co_uid',
    createdAt: pastDate(),
  }));
  await assertSucceeds(user.doc('sharedAudios/aud_1').get());

  // Atomic AUDIO purchase works via wallet debit (200 - 120 = 80)
  await assertSucceeds(owner.doc('users/user_uid/wallet/account').set({
    userId: 'user_uid',
    balanceKgs: 200,
    updatedAt: pastDate(),
  }));
  const audioBuy = user.batch();
  audioBuy.update(user.doc('users/user_uid/wallet/account'), {
    balanceKgs: 80,
    lastPurchaseId: 'audio_aud_1',
    updatedAt: pastDate(),
  });
  audioBuy.set(user.doc('users/user_uid/purchases/audio_aud_1'), {
    userId: 'user_uid',
    itemType: 'AUDIO',
    itemId: 'aud_1',
    title: 'Медитация аудио',
    priceKgs: 120,
    purchasedAt: pastDate(),
  });
  await assertSucceeds(audioBuy.commit());

  // Support chat IMAGE & AUDIO messages with empty text succeed
  await assertSucceeds(user.doc('supportThreads/user_uid').set({
    userId: 'user_uid',
    userName: 'Айбек',
    userEmail: 'buyer_v4@example.com',
    lastMessage: 'Фото',
    awaitingAdminReply: false,
    hasUnreadForAdmin: true,
    hasUnreadForUser: false,
    updatedAt: pastDate(),
  }));
  await assertSucceeds(user.doc('supportThreads/user_uid/messages/img_1').set({
    senderUid: 'user_uid',
    senderRole: 'USER',
    text: '',
    mediaType: 'IMAGE',
    receiptThumbBase64: 'data_b64_thumb',
    readByAdmin: false,
    readByUser: true,
    createdAt: pastDate(),
  }));
  await assertSucceeds(coAdmin.doc('supportThreads/user_uid/messages/aud_1').set({
    senderUid: 'co_uid',
    senderRole: 'ADMIN',
    text: '',
    mediaType: 'AUDIO',
    audioBase64: 'AAAAIGZ0eXBNNEEg',
    audioDurationSec: 5,
    readByAdmin: true,
    readByUser: false,
    createdAt: pastDate(),
  }));
  // Empty text without mediaType still fails
  await assertFails(user.doc('supportThreads/user_uid/messages/empty_bad').set({
    senderUid: 'user_uid',
    senderRole: 'USER',
    text: '',
    createdAt: pastDate(),
  }));

  // Owner can revoke co-admin, and revoked co-admin immediately loses access
  await assertSucceeds(owner.doc('adminRoles/coadmin@example.com').delete());
  await assertFails(coAdmin.doc('sharedAudios/aud_2').set({
    title: 'Unauthorized',
    audioUrl: 'https://drive.google.com/uc?export=download&id=1Aud2',
    language: 'KY',
    isAdultContent: false,
    uploadedByUid: 'co_uid',
    createdAt: pastDate(),
  }));
});
