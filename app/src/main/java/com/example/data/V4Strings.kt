package com.example.data

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Localized KY / RU / UZ strings for V4 features:
 * Audio tab, QR download, 6th Admin nav tab, Multi-Admin Google Drive,
 * Owner/Co-Admin roles, and Chat photo/voice messages.
 */
data class V4Strings(
    val tabAdmin: String,
    val libSubAudio: String,
    val qrSaveBtn: String,
    val qrSavedToast: String,
    val qrSaveFailedToast: String,

    // Audio library & Admin audio upload
    val audioEmptyTitle: String,
    val audioEmptySub: String,
    val audioPlay: String,
    val audioPause: String,
    val adminCatAudio: String,
    val audioPickBtn: String,
    val audioDriveHint: String,

    // Multi-Admin Google Drive
    val driveCardTitle: String,
    val driveConnectedLabel: (String, String) -> String,
    val driveNotConnected: String,
    val driveConnectBtn: String,
    val driveFolderLabel: String,
    val driveFolderSaveBtn: String,
    val driveLinkOrIdLabel: String,
    val driveLinkHint: String,
    val drivePickFromFolderBtn: String,
    val driveConnectedToast: (String) -> String,
    val driveConnectFailedToast: String,
    val driveOrUploadDivider: String,
    val drivePreviewBadge: String,

    // Owner & Co-Admin roles
    val roleOwnerBadge: String,
    val roleAdminBadge: String,
    val rolePromoteBtn: String,
    val roleDemoteBtn: String,
    val roleAddByEmailHint: String,
    val roleAddBtn: String,
    val rolePromotedToast: String,
    val roleDemotedToast: String,
    val ownerLockedNote: String,

    // Chat Photo & Voice messages
    val chatAttachGallery: String,
    val chatAttachCamera: String,
    val chatRecordVoice: String,
    val chatRecordingLabel: (Int) -> String,
    val chatStopAndSend: String,
    val chatCancelRecord: String,
    val chatVoiceMessageLabel: String,
    val chatPhotoMessageLabel: String,
    val chatMicDeniedToast: String,
    val chatCameraDeniedToast: String
)

val LocalV4Strings = staticCompositionLocalOf { KyV4Strings }

fun v4StringsFor(lang: AppLanguage): V4Strings = when (lang) {
    AppLanguage.KY -> KyV4Strings
    AppLanguage.RU -> RuV4Strings
    AppLanguage.UZ -> UzV4Strings
}

val KyV4Strings = V4Strings(
    tabAdmin = "Админ",
    libSubAudio = "Аудио",
    qrSaveBtn = "Галереяга сактоо",
    qrSavedToast = "Галереяга скачать болду!",
    qrSaveFailedToast = "QR сүрөтүн сактоодо ката кетти",

    audioEmptyTitle = "Азырынча аудио жок",
    audioEmptySub = "Админ аудио сабак кошкондо ушул жерде көрүнөт.",
    audioPlay = "Угуу",
    audioPause = "Токтотуу",
    adminCatAudio = "Аудио кошуу",
    audioPickBtn = "Аудио файл тандоо (MP3 / M4A)",
    audioDriveHint = "Аудиону Google Дисктен же түз телефондон жүктөңүз.",

    driveCardTitle = "Google Диск (өз дискиңизди туташтыруу)",
    driveConnectedLabel = { email, folder -> "Туташкан: $email • Папка: $folder" },
    driveNotConnected = "Google Диск туташа элек — чоң видеолор (1 саат+) жана PDF үчүн туташтырыңыз.",
    driveConnectBtn = "Google Дискти туташтыруу",
    driveFolderLabel = "Папканын аты же ID",
    driveFolderSaveBtn = "Папканы бекитүү",
    driveLinkOrIdLabel = "Google Диск шилтемеси же файл ID",
    driveLinkHint = "Мисалы: https://drive.google.com/file/d/.../view",
    drivePickFromFolderBtn = "Папкадан тандоо",
    driveConnectedToast = { email -> "Google Диск туташтырылды: $email" },
    driveConnectFailedToast = "Google Дискке туташуу ишке ашпады. Шилтемени түз чаптап колдоно берсеңиз болот.",
    driveOrUploadDivider = "ЖЕ телефондон жүктөө",
    drivePreviewBadge = "Google Диск",

    roleOwnerBadge = "Владелец",
    roleAdminBadge = "Админ",
    rolePromoteBtn = "Админ кылуу",
    roleDemoteBtn = "Админден чыгаруу",
    roleAddByEmailHint = "Email боюнча админ кошуу...",
    roleAddBtn = "Кошуу",
    rolePromotedToast = "Админ укугу берилди",
    roleDemotedToast = "Админ укугу алынды",
    ownerLockedNote = "Владелец аккаунтун эч ким өчүрө же өзгөртө албайт.",

    chatAttachGallery = "Галерея",
    chatAttachCamera = "Камера",
    chatRecordVoice = "Үн жазуу",
    chatRecordingLabel = { sec -> "Жазылууда: ${sec}с" },
    chatStopAndSend = "Жөнөтүү",
    chatCancelRecord = "Жокко чыгаруу",
    chatVoiceMessageLabel = "Үн билдирүү",
    chatPhotoMessageLabel = "Сүрөт",
    chatMicDeniedToast = "Үн жазуу үчүн микрофонго уруксат бериңиз",
    chatCameraDeniedToast = "Сүрөт тартуу үчүн камерага уруксат бериңиз"
)

val RuV4Strings = V4Strings(
    tabAdmin = "Админ",
    libSubAudio = "Аудио",
    qrSaveBtn = "Сохранить в галерею",
    qrSavedToast = "QR сохранён в галерею!",
    qrSaveFailedToast = "Не удалось сохранить QR",

    audioEmptyTitle = "Аудио пока нет",
    audioEmptySub = "Когда админ добавит аудиоуроки, они появятся здесь.",
    audioPlay = "Слушать",
    audioPause = "Пауза",
    adminCatAudio = "Добавить аудио",
    audioPickBtn = "Выбрать аудиофайл (MP3 / M4A)",
    audioDriveHint = "Загрузите аудио на Google Диск или выберите с телефона.",

    driveCardTitle = "Google Диск (подключение диска)",
    driveConnectedLabel = { email, folder -> "Подключено: $email • Папка: $folder" },
    driveNotConnected = "Google Диск не подключён — удобно для длинных видео (1 час+) и PDF.",
    driveConnectBtn = "Подключить Google Диск",
    driveFolderLabel = "Название или ID папки",
    driveFolderSaveBtn = "Сохранить папку",
    driveLinkOrIdLabel = "Ссылка Google Диска или ID файла",
    driveLinkHint = "Например: https://drive.google.com/file/d/.../view",
    drivePickFromFolderBtn = "Выбрать из папки",
    driveConnectedToast = { email -> "Google Диск подключён: $email" },
    driveConnectFailedToast = "Не удалось подключить Google Диск. Можно вставить ссылку напрямую.",
    driveOrUploadDivider = "ИЛИ загрузить с телефона",
    drivePreviewBadge = "Google Диск",

    roleOwnerBadge = "Владелец",
    roleAdminBadge = "Админ",
    rolePromoteBtn = "Сделать админом",
    roleDemoteBtn = "Снять админа",
    roleAddByEmailHint = "Добавить админа по email...",
    roleAddBtn = "Добавить",
    rolePromotedToast = "Права администратора выданы",
    roleDemotedToast = "Права администратора сняты",
    ownerLockedNote = "Аккаунт владельца нельзя удалить или изменить.",

    chatAttachGallery = "Галерея",
    chatAttachCamera = "Камера",
    chatRecordVoice = "Голосовое",
    chatRecordingLabel = { sec -> "Запись: ${sec}с" },
    chatStopAndSend = "Отправить",
    chatCancelRecord = "Отмена",
    chatVoiceMessageLabel = "Голосовое сообщение",
    chatPhotoMessageLabel = "Фото",
    chatMicDeniedToast = "Разрешите доступ к микрофону для записи голосового",
    chatCameraDeniedToast = "Разрешите доступ к камере для съёмки фото"
)

val UzV4Strings = V4Strings(
    tabAdmin = "Admin",
    libSubAudio = "Audio",
    qrSaveBtn = "Galereyaga saqlash",
    qrSavedToast = "QR galereyaga saqlandi!",
    qrSaveFailedToast = "QR saqlashda xatolik yuz berdi",

    audioEmptyTitle = "Hozircha audio yo‘q",
    audioEmptySub = "Admin audio dars qo‘shganda shu yerda ko‘rinadi.",
    audioPlay = "Tinglash",
    audioPause = "To‘xtatish",
    adminCatAudio = "Audio qo‘shish",
    audioPickBtn = "Audio fayl tanlash (MP3 / M4A)",
    audioDriveHint = "Audioni Google Diskka yuklang yoki telefondan tanlang.",

    driveCardTitle = "Google Disk (o‘z diskingizni ulash)",
    driveConnectedLabel = { email, folder -> "Ulangan: $email • Papka: $folder" },
    driveNotConnected = "Google Disk ulanmagan — uzun videolar (1 soat+) va PDF uchun ulang.",
    driveConnectBtn = "Google Diskni ulash",
    driveFolderLabel = "Papka nomi yoki ID",
    driveFolderSaveBtn = "Papkani saqlash",
    driveLinkOrIdLabel = "Google Disk havolasi yoki fayl ID",
    driveLinkHint = "Masalan: https://drive.google.com/file/d/.../view",
    drivePickFromFolderBtn = "Papkadan tanlash",
    driveConnectedToast = { email -> "Google Disk ulandi: $email" },
    driveConnectFailedToast = "Google Diskga ulanib bo‘lmadi. Havolani to‘g‘ridan-to‘g‘ri qo‘yishingiz mumkin.",
    driveOrUploadDivider = "YOKI telefondan yuklash",
    drivePreviewBadge = "Google Disk",

    roleOwnerBadge = "Egasi",
    roleAdminBadge = "Admin",
    rolePromoteBtn = "Admin qilish",
    roleDemoteBtn = "Adminlikdan olish",
    roleAddByEmailHint = "Email bo‘yicha admin qo‘shish...",
    roleAddBtn = "Qo‘shish",
    rolePromotedToast = "Admin huquqi berildi",
    roleDemotedToast = "Admin huquqi olindi",
    ownerLockedNote = "Egasi akkauntini hech kim o‘chira yoki o‘zgartira olmaydi.",

    chatAttachGallery = "Galereya",
    chatAttachCamera = "Kamera",
    chatRecordVoice = "Ovoz yozish",
    chatRecordingLabel = { sec -> "Yozilmoqda: ${sec}s" },
    chatStopAndSend = "Yuborish",
    chatCancelRecord = "Bekor qilish",
    chatVoiceMessageLabel = "Ovozli xabar",
    chatPhotoMessageLabel = "Rasm",
    chatMicDeniedToast = "Ovoz yozish uchun mikrofonga ruxsat bering",
    chatCameraDeniedToast = "Rasm olish uchun kameraga ruxsat bering"
)
