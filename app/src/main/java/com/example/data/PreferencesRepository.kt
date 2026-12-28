package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mashyguu_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val LANGUAGE_SELECTED = booleanPreferencesKey("app_language_selected")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val READER_USE_SERIF = booleanPreferencesKey("reader_use_serif")
        val READER_LINE_SPACING = stringPreferencesKey("reader_line_spacing")
        val LAST_CHAPTER_ID = stringPreferencesKey("last_chapter_id")
        val DISCLAIMER_ACCEPTED = booleanPreferencesKey("disclaimer_accepted")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DISPLAY_NAME = stringPreferencesKey("profile_display_name")
        val AGE = intPreferencesKey("profile_age")
        val GENDER = stringPreferencesKey("profile_gender")
        val COUNTRY = stringPreferencesKey("profile_country")
        val REGION = stringPreferencesKey("profile_region")
        val CITY = stringPreferencesKey("profile_city")
        val ADDRESS = stringPreferencesKey("profile_address")
        val SAVED_ACCOUNTS_JSON = stringPreferencesKey("saved_accounts_json")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            language = p[Keys.LANGUAGE]?.let { raw -> enumValues<AppLanguage>().firstOrNull { it.name == raw } } ?: AppLanguage.KY,
            themeMode = p[Keys.THEME_MODE]?.let { raw -> enumValues<ThemeMode>().firstOrNull { it.name == raw } } ?: ThemeMode.SYSTEM,
            soundEnabled = p[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = p[Keys.VIBRATION_ENABLED] ?: true,
            readerFontSizeSp = (p[Keys.READER_FONT_SIZE] ?: 16f).coerceIn(13f, 24f),
            readerTheme = p[Keys.READER_THEME]?.let { raw -> enumValues<ReaderThemeMode>().firstOrNull { it.name == raw } } ?: ReaderThemeMode.LIGHT,
            readerUseSerif = p[Keys.READER_USE_SERIF] ?: true,
            readerLineSpacing = p[Keys.READER_LINE_SPACING]?.let { raw -> enumValues<ReaderLineSpacing>().firstOrNull { it.name == raw } } ?: ReaderLineSpacing.COMFORT,
            lastReadChapterId = p[Keys.LAST_CHAPTER_ID] ?: "intro",
            disclaimerAccepted = p[Keys.DISCLAIMER_ACCEPTED] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            languageSelected = p[Keys.LANGUAGE_SELECTED] ?: false,
            displayName = p[Keys.DISPLAY_NAME].orEmpty(),
            age = p[Keys.AGE] ?: 0,
            gender = p[Keys.GENDER].orEmpty(),
            country = p[Keys.COUNTRY].orEmpty(),
            region = p[Keys.REGION].orEmpty(),
            city = p[Keys.CITY].orEmpty(),
            address = p[Keys.ADDRESS].orEmpty()
        )
    }

    suspend fun setLanguage(language: AppLanguage, markSelected: Boolean = true) {
        context.dataStore.edit {
            it[Keys.LANGUAGE] = language.name
            if (markSelected) it[Keys.LANGUAGE_SELECTED] = true
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setReaderFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.READER_FONT_SIZE] = sizeSp.coerceIn(13f, 24f) }
    }

    suspend fun setReaderTheme(theme: ReaderThemeMode) {
        context.dataStore.edit { it[Keys.READER_THEME] = theme.name }
    }

    suspend fun setReaderUseSerif(useSerif: Boolean) {
        context.dataStore.edit { it[Keys.READER_USE_SERIF] = useSerif }
    }

    suspend fun setReaderLineSpacing(spacing: ReaderLineSpacing) {
        context.dataStore.edit { it[Keys.READER_LINE_SPACING] = spacing.name }
    }

    suspend fun setLastChapterId(chapterId: String) {
        context.dataStore.edit { it[Keys.LAST_CHAPTER_ID] = chapterId }
    }

    suspend fun setDisclaimerAccepted(accepted: Boolean) {
        context.dataStore.edit { it[Keys.DISCLAIMER_ACCEPTED] = accepted }
    }

    suspend fun saveProfile(
        language: AppLanguage,
        displayName: String,
        age: Int,
        gender: String,
        country: String,
        region: String,
        city: String,
        address: String,
        onboardingCompleted: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.LANGUAGE] = language.name
            it[Keys.LANGUAGE_SELECTED] = true
            it[Keys.DISPLAY_NAME] = displayName.trim().take(80)
            it[Keys.AGE] = age.coerceIn(0, 120)
            it[Keys.GENDER] = if (gender in setOf("MALE", "FEMALE")) gender else ""
            it[Keys.COUNTRY] = country.trim().take(80)
            it[Keys.REGION] = region.trim().take(80)
            it[Keys.CITY] = city.trim().take(80)
            it[Keys.ADDRESS] = address.trim().take(160)
            it[Keys.ONBOARDING_COMPLETED] = onboardingCompleted
        }
    }

    val savedAccountsFlow: Flow<List<SavedAccountEntry>> = context.dataStore.data.map { p ->
        SavedAccountsCodec.decodeList(p[Keys.SAVED_ACCOUNTS_JSON])
    }

    suspend fun upsertSavedAccount(
        uid: String,
        email: String,
        displayName: String,
        birthDate: String? = null
    ) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) return
        context.dataStore.edit { p ->
            val current = SavedAccountsCodec.decodeList(p[Keys.SAVED_ACCOUNTS_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.email.equals(cleanEmail, ignoreCase = true) }
            val existing = if (idx >= 0) current[idx] else null
            val updated = SavedAccountEntry(
                uid = uid.ifBlank { existing?.uid.orEmpty() },
                email = cleanEmail,
                displayName = displayName.trim().take(80).ifBlank { existing?.displayName.orEmpty() },
                lastUsedAt = System.currentTimeMillis(),
                passwordSaltB64 = existing?.passwordSaltB64.orEmpty(),
                passwordHashB64 = existing?.passwordHashB64.orEmpty(),
                birthDate = birthDate?.trim()?.take(20)?.ifBlank { existing?.birthDate.orEmpty() }
                    ?: existing?.birthDate.orEmpty()
            )
            if (idx >= 0) current[idx] = updated else current.add(0, updated)
            p[Keys.SAVED_ACCOUNTS_JSON] = SavedAccountsCodec.encodeList(current)
        }
    }

    suspend fun removeSavedAccount(email: String) {
        val cleanEmail = email.trim().lowercase()
        context.dataStore.edit { p ->
            val current = SavedAccountsCodec.decodeList(p[Keys.SAVED_ACCOUNTS_JSON])
                .filterNot { it.email.equals(cleanEmail, ignoreCase = true) }
            p[Keys.SAVED_ACCOUNTS_JSON] = SavedAccountsCodec.encodeList(current)
        }
    }

    suspend fun setAppPasswordForEmail(email: String, plainPassword: String) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || plainPassword.length < 4) return
        val (saltB64, hashB64) = SavedAccountsCodec.hashPassword(plainPassword)
        context.dataStore.edit { p ->
            val current = SavedAccountsCodec.decodeList(p[Keys.SAVED_ACCOUNTS_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.email.equals(cleanEmail, ignoreCase = true) }
            if (idx >= 0) {
                current[idx] = current[idx].copy(
                    passwordSaltB64 = saltB64,
                    passwordHashB64 = hashB64,
                    lastUsedAt = System.currentTimeMillis()
                )
            } else {
                current.add(
                    0,
                    SavedAccountEntry(
                        email = cleanEmail,
                        lastUsedAt = System.currentTimeMillis(),
                        passwordSaltB64 = saltB64,
                        passwordHashB64 = hashB64
                    )
                )
            }
            p[Keys.SAVED_ACCOUNTS_JSON] = SavedAccountsCodec.encodeList(current)
        }
    }

    suspend fun clearAppPasswordForEmail(email: String) {
        val cleanEmail = email.trim().lowercase()
        context.dataStore.edit { p ->
            val current = SavedAccountsCodec.decodeList(p[Keys.SAVED_ACCOUNTS_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.email.equals(cleanEmail, ignoreCase = true) }
            if (idx >= 0) {
                current[idx] = current[idx].copy(
                    passwordSaltB64 = "",
                    passwordHashB64 = ""
                )
                p[Keys.SAVED_ACCOUNTS_JSON] = SavedAccountsCodec.encodeList(current)
            }
        }
    }

    suspend fun getSavedAccountByEmail(email: String): SavedAccountEntry? {
        val cleanEmail = email.trim().lowercase()
        return savedAccountsFlow.first().firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }
    }
}
