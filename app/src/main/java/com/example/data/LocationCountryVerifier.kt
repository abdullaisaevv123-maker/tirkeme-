package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

/**
 * The 4 supported countries in «Чемпион Мен».
 */
enum class SupportedCountry(
    val isoCode: String,
    val labelKy: String,
    val labelRu: String,
    val labelUz: String
) {
    KG("KG", "Кыргызстан", "Кыргызстан", "Qirg‘iziston"),
    UZ("UZ", "Өзбекстан", "Узбекистан", "O‘zbekiston"),
    KZ("KZ", "Казакстан", "Казахстан", "Qozog‘iston"),
    RU("RU", "Россия", "Россия", "Rossiya");

    fun labelFor(lang: AppLanguage): String = when (lang) {
        AppLanguage.KY -> labelKy
        AppLanguage.RU -> labelRu
        AppLanguage.UZ -> labelUz
    }

    companion object {
        fun fromIso(code: String?): SupportedCountry? {
            if (code.isNullOrBlank()) return null
            val upper = code.trim().uppercase(Locale.US)
            return entries.firstOrNull { it.isoCode == upper }
        }

        fun fromLabelOrIso(raw: String?): SupportedCountry? {
            if (raw.isNullOrBlank()) return null
            val clean = raw.trim()
            return entries.firstOrNull {
                it.isoCode.equals(clean, ignoreCase = true) ||
                    it.labelKy.equals(clean, ignoreCase = true) ||
                    it.labelRu.equals(clean, ignoreCase = true) ||
                    it.labelUz.equals(clean, ignoreCase = true)
            }
        }
    }
}

sealed class CountryCheckResult {
    data class Matched(val country: SupportedCountry, val cityHint: String) : CountryCheckResult()
    data class Mismatch(val detected: SupportedCountry, val selected: SupportedCountry) : CountryCheckResult()
    data class Unavailable(val cityHint: String = "") : CountryCheckResult()
    data object PermissionDenied : CountryCheckResult()
}

/**
 * Foreground-only coarse location check to verify the user's selected country
 * matches their current location among the 4 supported countries (KG, UZ, KZ, RU).
 * Never runs in the background and never collects precise GPS trails.
 */
object LocationCountryVerifier {

    fun hasCoarseLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun verifyCountry(
        context: Context,
        selected: SupportedCountry
    ): CountryCheckResult = withContext(Dispatchers.IO) {
        if (!hasCoarseLocationPermission(context)) {
            return@withContext CountryCheckResult.PermissionDenied
        }
        val locManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext CountryCheckResult.Unavailable()

        val lastKnown = runCatching {
            val providers = locManager.getProviders(true)
            providers.mapNotNull { provider ->
                runCatching { locManager.getLastKnownLocation(provider) }.getOrNull()
            }.maxByOrNull { it.time }
        }.getOrNull()

        val location = lastKnown ?: return@withContext CountryCheckResult.Unavailable()
        resolveLocationCountry(context, location, selected)
    }

    private suspend fun resolveLocationCountry(
        context: Context,
        location: Location,
        selected: SupportedCountry
    ): CountryCheckResult {
        val (isoCode, city) = reverseGeocode(context, location.latitude, location.longitude)
        val detected = SupportedCountry.fromIso(isoCode)
        return when {
            detected == null -> CountryCheckResult.Unavailable(cityHint = city)
            detected == selected -> CountryCheckResult.Matched(detected, cityHint = city)
            else -> CountryCheckResult.Mismatch(detected = detected, selected = selected)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(
        context: Context,
        lat: Double,
        lon: Double
    ): Pair<String?, String> {
        if (!Geocoder.isPresent()) return null to ""
        val geocoder = Geocoder(context, Locale.US)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(lat, lon, 1) { addresses ->
                        val first = addresses.firstOrNull()
                        val code = first?.countryCode
                        val city = first?.locality ?: first?.adminArea.orEmpty()
                        if (cont.isActive) cont.resume(code to city)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null to "")
                }
            }
        } else {
            runCatching {
                val first = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                val city = first?.locality ?: first?.adminArea.orEmpty()
                first?.countryCode to city
            }.getOrDefault(null to "")
        }
    }
}
