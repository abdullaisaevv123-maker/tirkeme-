package com.example.data

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Complete KY / RU / UZ strings for V3 («Чемпион Мен»):
 * Pre-auth language picker, gender onboarding, unified Library hub,
 * Shorts vs Long video formats, WhatsApp/Telegram-style Chat hub & read ticks,
 * Profile 3-dot settings menu, Admin Users directory, and resilient PDF reader errors.
 */
data class V3Strings(
    val brandName: String,
    val brandTagline: String,
    val preAuthLangTitle: String,
    val preAuthLangSubtitle: String,
    val preAuthContinueBtn: String,

    // Gender onboarding
    val genderLabel: String,
    val genderMale: String,
    val genderFemale: String,
    val genderRequiredErr: String,

    // 5-tab bottom navigation
    val tabLibrary: String,
    val tabShorts: String,
    val tabChat: String,

    // Library Hub sub-tabs (inside Book tab)
    val libSubBooks: String,
    val libSubTraining: String,
    val libSubRecipes: String,
    val libSubVideos: String,
    val longVideosEmptyTitle: String,
    val longVideosEmptySub: String,
    val longVideoWatchBtn: String,

    // Video format selector (Admin)
    val videoFormatLabel: String,
    val videoFormatShorts: String,
    val videoFormatLong: String,

    // Chat Hub (Tab 4)
    val chatHubTitle: String,
    val chatNewsSubtitle: String,
    val chatSupportSubtitle: String,
    val chatAdminRowTitle: String,
    val chatAdminRowSub: String,
    val chatNoMessagesYet: String,
    val chatUnreadBadge: (Int) -> String,

    // Profile 3-dot menu
    val profileMenuDesc: String,
    val profileMenuTitle: String,
    val profileInfoGenderPrefix: String,

    // Admin Users Directory
    val adminCatUsers: String,
    val adminUsersTitle: String,
    val adminUsersCountLabel: (Int) -> String,
    val adminUsersEmpty: String,
    val adminUsersSearchHint: String,
    val adminUserAgeLabel: (Int) -> String,
    val adminUserNoLocation: String,

    // 4-country geolocation verification
    val countrySelectTitle: String,
    val countryVerifyBtn: String,
    val countryVerifyChecking: String,
    val countryMatchedMsg: (String) -> String,
    val countryMismatchErr: (String) -> String,
    val countryPermissionNotice: String,
    val countryRequiredErr: String,

    // Admin Chat Hub quick rows
    val chatAdminPaymentsTitle: String,
    val chatAdminPaymentsSub: String,
    val chatAdminChatsTitle: String,
    val chatAdminChatsSub: String,
    val chatAdminUsersSub: String,

    // Resilient PDF reader
    val pdfLoadErrorTitle: String,
    val pdfLoadErrorBody: String,
    val pdfRetryBtn: String,
    val pdfNoPagesTitle: String,
    val pdfNoPagesBody: String,
    val pdfOpenLegacyBtn: String,
    val pdfZoomResetHint: String
)

val LocalV3Strings = staticCompositionLocalOf { KyV3Strings }

fun v3StringsFor(lang: AppLanguage): V3Strings = when (lang) {
    AppLanguage.KY -> KyV3Strings
    AppLanguage.RU -> RuV3Strings
    AppLanguage.UZ -> UzV3Strings
}

val KyV3Strings = V3Strings(
    brandName = "Chempion Men",
    brandTagline = "Өзүңдүн мыкты версияңа кадам ташта",
    preAuthLangTitle = "Тилди тандаңыз",
    preAuthLangSubtitle = "Тиркемени колдонуу үчүн ыңгайлуу тилди тандап, улантыңыз.",
    preAuthContinueBtn = "Улантуу",

    genderLabel = "Жынысыңыз",
    genderMale = "Эркек",
    genderFemale = "Кыз / Аял",
    genderRequiredErr = "Жынысыңызды тандаңыз",

    tabLibrary = "Китеп",
    tabShorts = "Шортс",
    tabChat = "Чат",

    libSubBooks = "Китеп",
    libSubTraining = "Тренинг",
    libSubRecipes = "Рецепт",
    libSubVideos = "Видео",
    longVideosEmptyTitle = "Азырынча узун видео жок",
    longVideosEmptySub = "Админ узун форматтагы видео жүктөгөндө бул жерде көрүнөт.",
    longVideoWatchBtn = "Көрүү",

    videoFormatLabel = "Видеонун форматы",
    videoFormatShorts = "Шортс (тик)",
    videoFormatLong = "Узун видео (Китепте)",

    chatHubTitle = "Чат",
    chatNewsSubtitle = "Жаңылыктар жана маанилүү жарыялар",
    chatSupportSubtitle = "Админ менен түз байланыш жана чектер",
    chatAdminRowTitle = "Админ панель",
    chatAdminRowSub = "Контент, чектер, колдонуучулар жана колдоо",
    chatNoMessagesYet = "Азырынча билдирүү жок",
    chatUnreadBadge = { n -> if (n > 99) "99+" else "$n" },

    profileMenuDesc = "Жөндөөлөр менюсу",
    profileMenuTitle = "Жөндөөлөр",
    profileInfoGenderPrefix = "Жынысы",

    adminCatUsers = "Колдонуучулар",
    adminUsersTitle = "Колдонуучулар",
    adminUsersCountLabel = { n -> "Жалпы: $n колдонуучу" },
    adminUsersEmpty = "Азырынча катталган колдонуучулар жок.",
    adminUsersSearchHint = "Аты же email боюнча издөө...",
    adminUserAgeLabel = { a -> "$a жаш" },
    adminUserNoLocation = "Дареги көрсөтүлгөн эмес",

    countrySelectTitle = "Өлкөңүздү тандаңыз",
    countryVerifyBtn = "Жайгашкан жерди текшерүү",
    countryVerifyChecking = "Текшерилүүдө...",
    countryMatchedMsg = { c -> "Тастыкталды: $c" },
    countryMismatchErr = { detected -> "Туура тандаңыз! Сиздин жайгашкан жериңиз: $detected" },
    countryPermissionNotice = "Өлкөңүздү текшерүү үчүн геолокацияга уруксат бериңиз.",
    countryRequiredErr = "Төрт өлкөнүн бирин тандаңыз",

    chatAdminPaymentsTitle = "Төлөмдөр",
    chatAdminPaymentsSub = "Келген чектерди текшерүү жана балансты толтуруу",
    chatAdminChatsTitle = "Колдонуучулар чаттары",
    chatAdminChatsSub = "Бардык жазышкан колдонуучулар",
    chatAdminUsersSub = "Аты, жашы, жынысы жана шаары",

    pdfLoadErrorTitle = "Бет жүктөлгөн жок",
    pdfLoadErrorBody = "Интернет байланышты текшерип, кайра аракет кылыңыз.",
    pdfRetryBtn = "Кайра аракет кылуу",
    pdfNoPagesTitle = "Китеп беттери табылган жок",
    pdfNoPagesBody = "Бул PDF китептин беттери азырынча жеткиликсиз. Кайра аракет кылыңыз же админге жазыңыз.",
    pdfOpenLegacyBtn = "Файлды жүктөп ачуу",
    pdfZoomResetHint = "Чоңойтуу үчүн эки жолу басыңыз"
)

val RuV3Strings = V3Strings(
    brandName = "Chempion Men",
    brandTagline = "Стань лучшей версией себя",
    preAuthLangTitle = "Выберите язык",
    preAuthLangSubtitle = "Выберите удобный язык приложения, чтобы продолжить.",
    preAuthContinueBtn = "Продолжить",

    genderLabel = "Пол",
    genderMale = "Мужчина",
    genderFemale = "Девушка / Женщина",
    genderRequiredErr = "Выберите пол",

    tabLibrary = "Книги",
    tabShorts = "Шортс",
    tabChat = "Чат",

    libSubBooks = "Книги",
    libSubTraining = "Тренинг",
    libSubRecipes = "Рецепты",
    libSubVideos = "Видео",
    longVideosEmptyTitle = "Длинных видео пока нет",
    longVideosEmptySub = "Когда админ загрузит длинное видео, оно появится здесь.",
    longVideoWatchBtn = "Смотреть",

    videoFormatLabel = "Формат видео",
    videoFormatShorts = "Шортс (лента)",
    videoFormatLong = "Длинное видео (в Книгах)",

    chatHubTitle = "Чат",
    chatNewsSubtitle = "Новости и важные объявления",
    chatSupportSubtitle = "Прямая связь с поддержкой и чеки",
    chatAdminRowTitle = "Админ панель",
    chatAdminRowSub = "Контент, чеки, пользователи и поддержка",
    chatNoMessagesYet = "Сообщений пока нет",
    chatUnreadBadge = { n -> if (n > 99) "99+" else "$n" },

    profileMenuDesc = "Меню настроек",
    profileMenuTitle = "Настройки",
    profileInfoGenderPrefix = "Пол",

    adminCatUsers = "Пользователи",
    adminUsersTitle = "Пользователи",
    adminUsersCountLabel = { n -> "Всего: $n пользователей" },
    adminUsersEmpty = "Зарегистрированных пользователей пока нет.",
    adminUsersSearchHint = "Поиск по имени или email...",
    adminUserAgeLabel = { a -> "$a лет" },
    adminUserNoLocation = "Адрес не указан",

    countrySelectTitle = "Выберите страну",
    countryVerifyBtn = "Проверить геолокацию",
    countryVerifyChecking = "Проверка...",
    countryMatchedMsg = { c -> "Подтверждено: $c" },
    countryMismatchErr = { detected -> "Выберите правильно! Ваше местоположение: $detected" },
    countryPermissionNotice = "Разрешите доступ к геолокации для проверки страны.",
    countryRequiredErr = "Выберите одну из четырёх стран",

    chatAdminPaymentsTitle = "Платежи",
    chatAdminPaymentsSub = "Проверка чеков и пополнение баланса",
    chatAdminChatsTitle = "Чаты пользователей",
    chatAdminChatsSub = "Все переписки с поддержкой",
    chatAdminUsersSub = "Имя, возраст, пол и город",

    pdfLoadErrorTitle = "Страница не загрузилась",
    pdfLoadErrorBody = "Проверьте интернет и попробуйте снова.",
    pdfRetryBtn = "Повторить",
    pdfNoPagesTitle = "Страницы книги не найдены",
    pdfNoPagesBody = "Страницы этого PDF сейчас недоступны. Попробуйте обновить или напишите в поддержку.",
    pdfOpenLegacyBtn = "Скачать файл",
    pdfZoomResetHint = "Двойное нажатие — зум"
)

val UzV3Strings = V3Strings(
    brandName = "Chempion Men",
    brandTagline = "O‘zingizning eng yaxshi versiyangizga qadam qo‘ying",
    preAuthLangTitle = "Tilni tanlang",
    preAuthLangSubtitle = "Ilovadan foydalanish uchun qulay tilni tanlang.",
    preAuthContinueBtn = "Davom etish",

    genderLabel = "Jinsingiz",
    genderMale = "Erkak",
    genderFemale = "Qiz / Ayol",
    genderRequiredErr = "Jinsingizni tanlang",

    tabLibrary = "Kitob",
    tabShorts = "Shorts",
    tabChat = "Chat",

    libSubBooks = "Kitob",
    libSubTraining = "Trening",
    libSubRecipes = "Retsept",
    libSubVideos = "Video",
    longVideosEmptyTitle = "Hozircha uzun video yo‘q",
    longVideosEmptySub = "Admin uzun video yuklaganda shu yerda ko‘rinadi.",
    longVideoWatchBtn = "Ko‘rish",

    videoFormatLabel = "Video formati",
    videoFormatShorts = "Shorts (lenta)",
    videoFormatLong = "Uzun video (Kitobda)",

    chatHubTitle = "Chat",
    chatNewsSubtitle = "Yangiliklar va muhim e’lonlar",
    chatSupportSubtitle = "Qo‘llab-quvvatlash bilan aloqa va cheklar",
    chatAdminRowTitle = "Admin panel",
    chatAdminRowSub = "Kontent, cheklar, foydalanuvchilar va yordam",
    chatNoMessagesYet = "Hozircha xabar yo‘q",
    chatUnreadBadge = { n -> if (n > 99) "99+" else "$n" },

    profileMenuDesc = "Sozlamalar menyusi",
    profileMenuTitle = "Sozlamalar",
    profileInfoGenderPrefix = "Jinsi",

    adminCatUsers = "Foydalanuvchilar",
    adminUsersTitle = "Foydalanuvchilar",
    adminUsersCountLabel = { n -> "Jami: $n foydalanuvchi" },
    adminUsersEmpty = "Hozircha ro‘yxatdan o‘tgan foydalanuvchilar yo‘q.",
    adminUsersSearchHint = "Ism yoki email bo‘yicha qidirish...",
    adminUserAgeLabel = { a -> "$a yosh" },
    adminUserNoLocation = "Manzil ko‘rsatilmagan",

    countrySelectTitle = "Mamlakatingizni tanlang",
    countryVerifyBtn = "Geolokatsiyani tekshirish",
    countryVerifyChecking = "Tekshirilmoqda...",
    countryMatchedMsg = { c -> "Tasdiqlandi: $c" },
    countryMismatchErr = { detected -> "To‘g‘ri tanlang! Sizning joylashuvingiz: $detected" },
    countryPermissionNotice = "Mamlakatni tekshirish uchun geolokatsiyaga ruxsat bering.",
    countryRequiredErr = "To‘rtta davlatdan birini tanlang",

    chatAdminPaymentsTitle = "To‘lovlar",
    chatAdminPaymentsSub = "Cheklarni tekshirish va balansni to‘ldirish",
    chatAdminChatsTitle = "Foydalanuvchilar chatlari",
    chatAdminChatsSub = "Barcha yozishmalar",
    chatAdminUsersSub = "Ism, yosh, jins va shahar",

    pdfLoadErrorTitle = "Sahifa yuklanmadi",
    pdfLoadErrorBody = "Internet aloqasini tekshirib, qayta urinib ko‘ring.",
    pdfRetryBtn = "Qayta urinish",
    pdfNoPagesTitle = "Kitob sahifalari topilmadi",
    pdfNoPagesBody = "Ushbu PDF sahifalari hozircha mavjud emas. Qayta urinib ko‘ring yoki adminga yozing.",
    pdfOpenLegacyBtn = "Faylni yuklab ochish",
    pdfZoomResetHint = "Kattalashtirish uchun ikki marta bosing"
)
