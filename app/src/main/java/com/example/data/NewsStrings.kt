package com.example.data

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Localized strings (KY / RU / UZ) for the News & Announcements feed,
 * Admin News publisher, Home banner, Profile card, and Auth SHA-1 helper.
 */
data class NewsStrings(
    val cardTitle: String,
    val cardSub: String,
    val badgeNew: String,
    val badgePinned: String,
    val badgeAllLangs: String,
    val homeBannerLabel: String,
    val homeSeeAllBtn: String,
    val screenTitle: String,
    val screenSubtitle: (Int) -> String,
    val filterAll: String,
    val filterPinned: String,
    val catAnnouncement: String,
    val catUpdate: String,
    val catPromo: String,
    val catTip: String,
    val emptyTitle: String,
    val emptyBody: String,
    val readMoreBtn: String,
    val shareBtn: String,
    val closeBtn: String,
    val authorAdmin: String,

    // Admin News Publisher
    val adminTabLabel: String,
    val adminFormTitle: String,
    val adminTitleLabel: String,
    val adminSummaryLabel: String,
    val adminBodyLabel: String,
    val adminLangLabel: String,
    val adminLangAll: String,
    val adminCategoryLabel: String,
    val adminPinLabel: String,
    val adminCoverBtn: String,
    val adminCoverSelected: String,
    val adminPublishBtn: String,
    val adminPublishedToast: String,
    val adminDeletedToast: String,
    val adminEmptyList: String,
    val adminDeleteConfirmTitle: String,
    val adminDeleteConfirmBody: (String) -> String,

    // Loud notification for new announcement
    val notifTitle: String,
    val notifBody: (String) -> String,

    // Auth SHA-1 diagnostic helper
    val authCertHint: String,
    val authCopyShaBtn: String,
    val authShaCopiedToast: String
)

val LocalNewsStrings = staticCompositionLocalOf { KyNewsStrings }

fun newsStringsFor(lang: AppLanguage): NewsStrings = when (lang) {
    AppLanguage.KY -> KyNewsStrings
    AppLanguage.RU -> RuNewsStrings
    AppLanguage.UZ -> UzNewsStrings
}

fun NewsStrings.categoryLabel(code: String): String = when (code) {
    "UPDATE" -> catUpdate
    "PROMO" -> catPromo
    "TIP" -> catTip
    else -> catAnnouncement
}

val KyNewsStrings = NewsStrings(
    cardTitle = "Жаңылыктар (Новости)",
    cardSub = "Негизги аккаунттун жарыялары, жаңыртуулар жана маанилүү кабарлар",
    badgeNew = "Жаңы!",
    badgePinned = "Бекитилген",
    badgeAllLangs = "Баарына",
    homeBannerLabel = "ЖАҢЫЛЫК",
    homeSeeAllBtn = "Баары",
    screenTitle = "Жаңылыктар",
    screenSubtitle = { n -> "$n жарыя" },
    filterAll = "Баары",
    filterPinned = "Бекитилген",
    catAnnouncement = "Жарыя",
    catUpdate = "Жаңыртуу",
    catPromo = "Акция",
    catTip = "Кеңеш",
    emptyTitle = "Азырынча жаңылык жок",
    emptyBody = "Башкы админ жарыя же жаңыртуу кошкондо, ал ушул жерде дароо көрүнөт.",
    readMoreBtn = "Толук окуу",
    shareBtn = "Бөлүшүү",
    closeBtn = "Жабуу",
    authorAdmin = "Башкы админ",

    adminTabLabel = "Жаңылык",
    adminFormTitle = "Жаңы жарыя чыгаруу",
    adminTitleLabel = "Баш сөзү *",
    adminSummaryLabel = "Кыскача мазмуну (милдеттүү эмес)",
    adminBodyLabel = "Толук текст *",
    adminLangLabel = "Кайсы тилге?",
    adminLangAll = "Баардык тилге",
    adminCategoryLabel = "Бөлүмү",
    adminPinLabel = "Жогоруда бекитип коюу (Pin)",
    adminCoverBtn = "Сүрөт тандоо (милдеттүү эмес)",
    adminCoverSelected = "Сүрөт тандалды ✓",
    adminPublishBtn = "Жарыялоо",
    adminPublishedToast = "Жаңылык ийгиликтүү жарыяланды! ✓",
    adminDeletedToast = "Жаңылык өчүрүлдү",
    adminEmptyList = "Азырынча жарыяланган жаңылыктар жок.",
    adminDeleteConfirmTitle = "Жаңылыкты өчүрүү",
    adminDeleteConfirmBody = { t -> "«$t» жарыясын өчүрөсүзбү?" },

    notifTitle = "Жаңы жарыя!",
    notifBody = { t -> t.ifBlank { "Жаңылыктар бөлүмүн ачып окуңуз." } },

    authCertHint = "Бул APK'нын SHA-1 ачкычын Firebase Console → Project Settings → com.aistudio.mashyguu.kqztvn ичине кошсоңуз ката биротоло жоголот:",
    authCopyShaBtn = "SHA-1 көчүрүү",
    authShaCopiedToast = "SHA-1 көчүрүлдү!"
)

val RuNewsStrings = NewsStrings(
    cardTitle = "Новости и объявления",
    cardSub = "Объявления, обновления и важные сообщения от администрации",
    badgeNew = "Новое!",
    badgePinned = "Закреплено",
    badgeAllLangs = "Всем",
    homeBannerLabel = "НОВОСТЬ",
    homeSeeAllBtn = "Все",
    screenTitle = "Новости",
    screenSubtitle = { n -> "$n публ." },
    filterAll = "Все",
    filterPinned = "Закреплённые",
    catAnnouncement = "Объявление",
    catUpdate = "Обновление",
    catPromo = "Акция",
    catTip = "Совет",
    emptyTitle = "Новостей пока нет",
    emptyBody = "Когда главный админ опубликует новость или обновление, она сразу появится здесь.",
    readMoreBtn = "Читать полностью",
    shareBtn = "Поделиться",
    closeBtn = "Закрыть",
    authorAdmin = "Главный админ",

    adminTabLabel = "Новости",
    adminFormTitle = "Опубликовать новость",
    adminTitleLabel = "Заголовок *",
    adminSummaryLabel = "Краткое описание (необязательно)",
    adminBodyLabel = "Полный текст *",
    adminLangLabel = "Для какого языка?",
    adminLangAll = "Для всех",
    adminCategoryLabel = "Категория",
    adminPinLabel = "Закрепить наверху (Pin)",
    adminCoverBtn = "Выбрать обложку (необязательно)",
    adminCoverSelected = "Фото выбрано ✓",
    adminPublishBtn = "Опубликовать",
    adminPublishedToast = "Новость опубликована! ✓",
    adminDeletedToast = "Новость удалена",
    adminEmptyList = "Опубликованных новостей пока нет.",
    adminDeleteConfirmTitle = "Удалить новость",
    adminDeleteConfirmBody = { t -> "Удалить «$t»?" },

    notifTitle = "Новое объявление!",
    notifBody = { t -> t.ifBlank { "Откройте раздел новостей, чтобы прочитать." } },

    authCertHint = "Добавьте SHA-1 этого APK в Firebase Console → Project Settings → com.aistudio.mashyguu.kqztvn, чтобы ошибка исчезла навсегда:",
    authCopyShaBtn = "Скопировать SHA-1",
    authShaCopiedToast = "SHA-1 скопирован!"
)

val UzNewsStrings = NewsStrings(
    cardTitle = "Yangiliklar va e‘lonlar",
    cardSub = "Bosh adminning e‘lonlari, yangilanishlar va muhim xabarlari",
    badgeNew = "Yangi!",
    badgePinned = "Mahkamlangan",
    badgeAllLangs = "Barchaga",
    homeBannerLabel = "YANGILIK",
    homeSeeAllBtn = "Barchasi",
    screenTitle = "Yangiliklar",
    screenSubtitle = { n -> "$n ta e‘lon" },
    filterAll = "Barchasi",
    filterPinned = "Mahkamlangan",
    catAnnouncement = "E‘lon",
    catUpdate = "Yangilanish",
    catPromo = "Aksiya",
    catTip = "Maslahat",
    emptyTitle = "Hozircha yangiliklar yo‘q",
    emptyBody = "Bosh admin yangilik yoki yangilanish joylaganda bu yerda darhol ko‘rinadi.",
    readMoreBtn = "To‘liq o‘qish",
    shareBtn = "Ulashish",
    closeBtn = "Yopish",
    authorAdmin = "Bosh admin",

    adminTabLabel = "Yangilik",
    adminFormTitle = "Yangi e‘lon chiqarish",
    adminTitleLabel = "Sarlavha *",
    adminSummaryLabel = "Qisqa tavsif (ixtiyoriy)",
    adminBodyLabel = "To‘liq matn *",
    adminLangLabel = "Qaysi tilga?",
    adminLangAll = "Barcha tillarga",
    adminCategoryLabel = "Bo‘lim",
    adminPinLabel = "Yuqoriga mahkamlash (Pin)",
    adminCoverBtn = "Rasm tanlash (ixtiyoriy)",
    adminCoverSelected = "Rasm tanlandi ✓",
    adminPublishBtn = "Joylashtirish",
    adminPublishedToast = "Yangilik muvaffaqiyatli joylashtirildi! ✓",
    adminDeletedToast = "Yangilik o‘chirildi",
    adminEmptyList = "Hozircha joylangan yangiliklar yo‘q.",
    adminDeleteConfirmTitle = "Yangilikni o‘chirish",
    adminDeleteConfirmBody = { t -> "«$t» e‘lonini o‘chirasizmi?" },

    notifTitle = "Yangi e‘lon!",
    notifBody = { t -> t.ifBlank { "O‘qish uchun yangiliklar bo‘limini oching." } },

    authCertHint = "Xato butunlay yo‘qolishi uchun ushbu APK SHA-1 kalitini Firebase Console → Project Settings → com.aistudio.mashyguu.kqztvn ga qo‘shing:",
    authCopyShaBtn = "SHA-1 nusxalash",
    authShaCopiedToast = "SHA-1 nusxalandi!"
)
