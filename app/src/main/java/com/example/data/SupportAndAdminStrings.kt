package com.example.data

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Localized strings (KY/RU/UZ) for the 6th Admin Studio tab, live Cloudinary config,
 * receipt cooldown banner, Tech Support chat, and loud notifications.
 */
data class SupportAndAdminStrings(
    val tabAdmin: String,
    val adminStudioBadge: (Int) -> String,

    // Receipt anti-spam & 15-min banner
    val receiptSentBannerTitle: String,
    val receiptSentBannerBody: String,
    val receiptGoToSupportBtn: String,
    val receiptPendingBlockedToast: String,

    // Profile Tech Support card
    val supportCardTitle: String,
    val supportCardSub: String,
    val supportStatusWaiting: String,
    val supportStatusNewReply: String,
    val supportStatusReady: String,

    // Support Chat Screen
    val supportScreenTitle: String,
    val supportWaitingBannerTitle: String,
    val supportWaitingBannerBody: String,
    val supportInputPlaceholder: String,
    val supportInputLockedPlaceholder: String,
    val supportEmptyUserTitle: String,
    val supportEmptyUserBody: String,
    val supportRoleAdmin: String,
    val supportRoleUser: String,
    val supportRoleSystem: String,
    val supportSendBtn: String,
    val supportWaitToast: String,

    // Admin Support Tab
    val adminSupportTab: String,
    val adminSupportEmpty: String,
    val adminSupportAwaitingBadge: String,
    val adminSupportReplyHint: String,
    val adminReceiptsTab: String,
    val adminBackToThreads: String,

    // Admin Cloudinary Config Card
    val cloudinaryCardTitle: String,
    val cloudinaryCardSub: String,
    val cloudinaryStatusReady: String,
    val cloudinaryStatusMissing: String,
    val cloudinaryCloudNameLabel: String,
    val cloudinaryPresetLabel: String,
    val cloudinarySaveBtn: String,
    val cloudinaryTestBtn: String,
    val cloudinarySavedToast: String,
    val cloudinaryTestOkToast: String,
    val cloudinaryTestFailToast: (String) -> String,
    val cloudinaryInvalidToast: String,
    val cloudinaryHint: String,

    // Book Library Admin-only PDF hint
    val bookAdminOnlyNote: String,

    // Loud Notification Strings
    val notifChannelName: String,
    val notifChannelDesc: String,
    val notifReceiptSentTitle: String,
    val notifReceiptSentBody: (Int) -> String,
    val notifTopUpApprovedTitle: String,
    val notifTopUpApprovedBody: (Int) -> String,
    val notifTopUpRejectedTitle: String,
    val notifTopUpRejectedBody: String,
    val notifSupportReplyTitle: String,
    val notifSupportReplyBody: (String) -> String,
    val notifAdminNewReceiptTitle: String,
    val notifAdminNewReceiptBody: (String, Int) -> String,
    val notifAdminNewMessageTitle: String,
    val notifAdminNewMessageBody: (String) -> String,
    val videoSizeWarning: (String) -> String
)

val LocalSupportStrings = staticCompositionLocalOf { KySupportStrings }

fun supportStringsFor(lang: AppLanguage): SupportAndAdminStrings = when (lang) {
    AppLanguage.KY -> KySupportStrings
    AppLanguage.RU -> RuSupportStrings
    AppLanguage.UZ -> UzSupportStrings
}

val KySupportStrings = SupportAndAdminStrings(
    tabAdmin = "Админ",
    adminStudioBadge = { n -> "Админ ($n)" },

    receiptSentBannerTitle = "Сиздин чегиңиз жөнөтүлдү!",
    receiptSentBannerBody = "Оператор сизге 15 мүнөт ичинде жооп берет. Жооп келгенче кайра чек жөнөтүүгө болбойт.",
    receiptGoToSupportBtn = "Тех колдоого өтүү",
    receiptPendingBlockedToast = "Мурунку чегиңиз каралууда. Оператор 15 мүнөт ичинде жооп берет.",

    supportCardTitle = "Тех колдоо (Поддержка)",
    supportCardSub = "Төлөм, чек же тиркеме боюнча оператор менен байланышуу",
    supportStatusWaiting = "15 мүнөт күтүү",
    supportStatusNewReply = "Жаңы жооп!",
    supportStatusReady = "Байланышуу",

    supportScreenTitle = "Тех колдоо",
    supportWaitingBannerTitle = "Азыр күтө туруңуз",
    supportWaitingBannerBody = "Сиздин чегиңиз же сурамыңыз операторго жөнөтүлдү. 15 мүнөт ичинде жооп берет — андан кийин суроо-жооп кылып жазыша аласыз.",
    supportInputPlaceholder = "Сурооңузду жазыңыз...",
    supportInputLockedPlaceholder = "Оператордун жообун күтүңүз...",
    supportEmptyUserTitle = "Тех колдоо кызматы",
    supportEmptyUserBody = "Төлөм же материалдар боюнча сурооңуз болсо жазыңыз.",
    supportRoleAdmin = "Колдоо",
    supportRoleUser = "Сиз",
    supportRoleSystem = "Билдирүү",
    supportSendBtn = "Жөнөтүү",
    supportWaitToast = "Азыр күтө туруңуз — оператор жооп бергенден кийин жаза аласыз.",

    adminSupportTab = "Колдоо",
    adminSupportEmpty = "Азырынча кардарлардан билдирүүлөр жок.",
    adminSupportAwaitingBadge = "Жооп күтүүдө",
    adminSupportReplyHint = "Кардарга жооп жазыңыз...",
    adminReceiptsTab = "Чектер",
    adminBackToThreads = "Чаттар тизмеси",

    cloudinaryCardTitle = "Cloudinary булут жөндөөлөрү",
    cloudinaryCardSub = "Видео, PDF жана сүрөттөрдү жүктөө үчүн (API Secret бул жакка жазылбайт)",
    cloudinaryStatusReady = "Даяр ✓",
    cloudinaryStatusMissing = "Туташтырыла элек",
    cloudinaryCloudNameLabel = "Cloud Name (мисалы: dxyz1234)",
    cloudinaryPresetLabel = "Unsigned Upload Preset аты",
    cloudinarySaveBtn = "Сактоо",
    cloudinaryTestBtn = "Текшерүү",
    cloudinarySavedToast = "Cloudinary жөндөөлөрү сакталды ✓",
    cloudinaryTestOkToast = "Cloudinary ийгиликтүү туташты! Эми жүктөсө болот ✓",
    cloudinaryTestFailToast = { e -> "Cloudinary катасы: $e" },
    cloudinaryInvalidToast = "Cloud Name жана Unsigned Preset атын туура жазыңыз.",
    cloudinaryHint = "Cloudinary → Settings → Upload → Upload presets → Signing Mode: Unsigned болушу шарт.",

    bookAdminOnlyNote = "Китептерди жана PDF файлдарды башкы админ гана жүктөйт.",

    notifChannelName = "Капчык жана тех колдоо",
    notifChannelDesc = "Чектерди кабыл алуу, жөнөтүү жана тех колдоо жооптору тууралуу катуу билдирүүлөр",
    notifReceiptSentTitle = "Колдоого сурам жөнөтүлдү",
    notifReceiptSentBody = { a -> "$a сомдук чегиңиз жөнөтүлдү. Оператор 15 мүнөт ичинде жооп берет." },
    notifTopUpApprovedTitle = "Кабыл алынды! ✓",
    notifTopUpApprovedBody = { a -> "Сиздин чегиңиз ырасталды! +$a сом капчыгыңызга кошулду." },
    notifTopUpRejectedTitle = "Сурам четке кагылды",
    notifTopUpRejectedBody = "Төлөм чеги ырасталган жок. Тех колдоодон тактап алыңыз.",
    notifSupportReplyTitle = "Тех колдоодон жооп келди!",
    notifSupportReplyBody = { msg -> msg.ifBlank { "Чатты ачып жоопту окуп коюңуз." } },
    notifAdminNewReceiptTitle = "Жаңы чек келди!",
    notifAdminNewReceiptBody = { name, a -> "$name: $a сомдук толуктоо чеги жөнөттү." },
    notifAdminNewMessageTitle = "Колдоого жаңы билдирүү!",
    notifAdminNewMessageBody = { name -> "$name сизге жазды." },
    videoSizeWarning = { mb -> "Файл көлөмү: $mb MB. Узун (1+ саат) видеолорду Google Drive аркылуу чектөөсүз жүктөңүз." }
)

val RuSupportStrings = SupportAndAdminStrings(
    tabAdmin = "Админ",
    adminStudioBadge = { n -> "Админ ($n)" },

    receiptSentBannerTitle = "Ваш чек отправлен!",
    receiptSentBannerBody = "Оператор ответит в течение 15 минут. До ответа повторная отправка чека недоступна.",
    receiptGoToSupportBtn = "Открыть техподдержку",
    receiptPendingBlockedToast = "Предыдущий чек уже на проверке. Оператор ответит в течение 15 минут.",

    supportCardTitle = "Техподдержка",
    supportCardSub = "Чат с оператором по оплате, чекам и материалам",
    supportStatusWaiting = "Ожидание 15 мин",
    supportStatusNewReply = "Новый ответ!",
    supportStatusReady = "Написать",

    supportScreenTitle = "Техподдержка",
    supportWaitingBannerTitle = "Пожалуйста, подождите",
    supportWaitingBannerBody = "Ваш чек отправлен оператору. Ответ придёт в течение 15 минут — после этого вы сможете продолжить переписку.",
    supportInputPlaceholder = "Напишите ваш вопрос...",
    supportInputLockedPlaceholder = "Дождитесь ответа оператора...",
    supportEmptyUserTitle = "Служба поддержки",
    supportEmptyUserBody = "Задайте вопрос по оплате или контенту.",
    supportRoleAdmin = "Поддержка",
    supportRoleUser = "Вы",
    supportRoleSystem = "Уведомление",
    supportSendBtn = "Отправить",
    supportWaitToast = "Подождите — писать можно после ответа оператора.",

    adminSupportTab = "Поддержка",
    adminSupportEmpty = "Сообщений от пользователей пока нет.",
    adminSupportAwaitingBadge = "Ждёт ответа",
    adminSupportReplyHint = "Ответить пользователю...",
    adminReceiptsTab = "Чеки",
    adminBackToThreads = "Все диалоги",

    cloudinaryCardTitle = "Настройки облака Cloudinary",
    cloudinaryCardSub = "Для загрузки видео, PDF и фото (API Secret сюда не вводится)",
    cloudinaryStatusReady = "Готово ✓",
    cloudinaryStatusMissing = "Не настроено",
    cloudinaryCloudNameLabel = "Cloud Name (например: dxyz1234)",
    cloudinaryPresetLabel = "Имя Unsigned Upload Preset",
    cloudinarySaveBtn = "Сохранить",
    cloudinaryTestBtn = "Проверить",
    cloudinarySavedToast = "Настройки Cloudinary сохранены ✓",
    cloudinaryTestOkToast = "Cloudinary успешно подключён! Можно загружать ✓",
    cloudinaryTestFailToast = { e -> "Ошибка Cloudinary: $e" },
    cloudinaryInvalidToast = "Введите корректные Cloud Name и Unsigned Preset.",
    cloudinaryHint = "В Cloudinary → Settings → Upload → Upload presets выберите Signing Mode: Unsigned.",

    bookAdminOnlyNote = "Книги и PDF загружает только главный администратор.",

    notifChannelName = "Кошелёк и поддержка",
    notifChannelDesc = "Громкие уведомления о статусе чеков и ответах поддержки",
    notifReceiptSentTitle = "Запрос отправлен в поддержку",
    notifReceiptSentBody = { a -> "Чек на $a сом отправлен. Оператор ответит в течение 15 минут." },
    notifTopUpApprovedTitle = "Принято! ✓",
    notifTopUpApprovedBody = { a -> "Ваш чек подтверждён! +$a сом зачислено на кошелёк." },
    notifTopUpRejectedTitle = "Заявка отклонена",
    notifTopUpRejectedBody = "Платёж не подтверждён. Уточните детали в техподдержке.",
    notifSupportReplyTitle = "Ответ от техподдержки!",
    notifSupportReplyBody = { msg -> msg.ifBlank { "Откройте чат, чтобы прочитать ответ." } },
    notifAdminNewReceiptTitle = "Поступил новый чек!",
    notifAdminNewReceiptBody = { name, a -> "$name отправил(а) чек на $a сом." },
    notifAdminNewMessageTitle = "Новое сообщение в поддержку!",
    notifAdminNewMessageBody = { name -> "$name написал(а) вам." },
    videoSizeWarning = { mb -> "Размер файла: $mb МБ. Для длинных видео (1+ час) подключайте Google Drive без лимита." }
)

val UzSupportStrings = SupportAndAdminStrings(
    tabAdmin = "Admin",
    adminStudioBadge = { n -> "Admin ($n)" },

    receiptSentBannerTitle = "Chekingiz yuborildi!",
    receiptSentBannerBody = "Operator 15 daqiqa ichida javob beradi. Javob kelguncha qayta chek yuborib bo‘lmaydi.",
    receiptGoToSupportBtn = "Texnik yordamga o‘tish",
    receiptPendingBlockedToast = "Oldingi chekingiz tekshirilmoqda. Operator 15 daqiqa ichida javob beradi.",

    supportCardTitle = "Texnik yordam",
    supportCardSub = "To‘lov, chek va materiallar bo‘yicha operator bilan aloqa",
    supportStatusWaiting = "15 daq kutish",
    supportStatusNewReply = "Yangi javob!",
    supportStatusReady = "Bog‘lanish",

    supportScreenTitle = "Texnik yordam",
    supportWaitingBannerTitle = "Iltimos, kuting",
    supportWaitingBannerBody = "Chekingiz operatorga yuborildi. 15 daqiqa ichida javob keladi — shundan so‘ng savol-javob qilib yozisha olasiz.",
    supportInputPlaceholder = "Savolingizni yozing...",
    supportInputLockedPlaceholder = "Operator javobini kuting...",
    supportEmptyUserTitle = "Qo‘llab-quvvatlash",
    supportEmptyUserBody = "To‘lov yoki kontent bo‘yicha savol bering.",
    supportRoleAdmin = "Operator",
    supportRoleUser = "Siz",
    supportRoleSystem = "Xabar",
    supportSendBtn = "Yuborish",
    supportWaitToast = "Kuting — operator javob bergandan keyin yozishingiz mumkin.",

    adminSupportTab = "Yordam",
    adminSupportEmpty = "Hozircha foydalanuvchilardan xabarlar yo‘q.",
    adminSupportAwaitingBadge = "Javob kutilmoqda",
    adminSupportReplyHint = "Foydalanuvchiga javob yozing...",
    adminReceiptsTab = "Cheklar",
    adminBackToThreads = "Chatlar ro‘yxati",

    cloudinaryCardTitle = "Cloudinary bulut sozlamalari",
    cloudinaryCardSub = "Video, PDF va rasmlarni yuklash uchun (API Secret kiritilmaydi)",
    cloudinaryStatusReady = "Tayyor ✓",
    cloudinaryStatusMissing = "Sozlanmagan",
    cloudinaryCloudNameLabel = "Cloud Name (masalan: dxyz1234)",
    cloudinaryPresetLabel = "Unsigned Upload Preset nomi",
    cloudinarySaveBtn = "Saqlash",
    cloudinaryTestBtn = "Tekshirish",
    cloudinarySavedToast = "Cloudinary sozlamalari saqlandi ✓",
    cloudinaryTestOkToast = "Cloudinary muvaffaqiyatli ulandi! Yuklash mumkin ✓",
    cloudinaryTestFailToast = { e -> "Cloudinary xatosi: $e" },
    cloudinaryInvalidToast = "Cloud Name va Unsigned Preset nomini to‘g‘ri kiriting.",
    cloudinaryHint = "Cloudinary → Settings → Upload → Upload presets → Signing Mode: Unsigned bo‘lishi kerak.",

    bookAdminOnlyNote = "Kitoblar va PDF fayllarni faqat bosh admin yuklaydi.",

    notifChannelName = "Hamyon va texnik yordam",
    notifChannelDesc = "Cheklar holati va operator javoblari haqida baland bildirishnomalar",
    notifReceiptSentTitle = "So‘rov yuborildi",
    notifReceiptSentBody = { a -> "$a somlik chekingiz yuborildi. Operator 15 daqiqa ichida javob beradi." },
    notifTopUpApprovedTitle = "Qabul qilindi! ✓",
    notifTopUpApprovedBody = { a -> "Chekingiz tasdiqlandi! +$a som hamyoningizga qo‘shildi." },
    notifTopUpRejectedTitle = "So‘rov rad etildi",
    notifTopUpRejectedBody = "To‘lov tasdiqlanmadi. Texnik yordamdan aniqlashtiring.",
    notifSupportReplyTitle = "Operator javob berdi!",
    notifSupportReplyBody = { msg -> msg.ifBlank { "Javobni o‘qish uchun chatni oching." } },
    notifAdminNewReceiptTitle = "Yangi chek keldi!",
    notifAdminNewReceiptBody = { name, a -> "$name: $a somlik chek yubordi." },
    notifAdminNewMessageTitle = "Yangi xabar keldi!",
    notifAdminNewMessageBody = { name -> "$name sizga yozdi." },
    videoSizeWarning = { mb -> "Fayl hajmi: $mb MB. Uzun (1+ soat) videolarni Google Drive orqali cheklovsiz yuklang." }
)
