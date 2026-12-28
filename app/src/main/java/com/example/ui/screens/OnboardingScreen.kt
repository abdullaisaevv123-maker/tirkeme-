package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Female
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Male
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.util.Calendar
import com.example.data.AppLanguage
import com.example.data.CountryCheckResult
import com.example.data.LocationCountryVerifier
import com.example.data.SupportedCountry
import com.example.data.extendedStringsFor
import com.example.data.v3StringsFor
import com.example.ui.components.PillBadge
import kotlinx.coroutines.launch

/**
 * 2-step post-auth Onboarding:
 * Step 1: Name + Age + Gender (Эркек / Кыз) — required
 * Step 2: Country (KG / UZ / KZ / RU) with foreground coarse-location verification + City/Address
 */
@Composable
fun OnboardingScreen(
    initialLanguage: AppLanguage,
    initialName: String,
    onLanguagePreviewChange: (AppLanguage) -> Unit,
    onComplete: (
        language: AppLanguage,
        displayName: String,
        age: Int,
        gender: String,
        country: String,
        region: String,
        city: String,
        address: String
    ) -> Unit,
    onSetupOptionalAccountSecurity: (birthDate: String, optionalPassword: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) } // 0=Identity+Gender, 1=Country (verified)+Location
    val selectedLang = initialLanguage
    var name by remember { mutableStateOf(initialName.take(80)) }
    var birthDateText by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var optionalPassword by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") } // "MALE" or "FEMALE"
    var selectedCountry by remember { mutableStateOf<SupportedCountry?>(null) }
    var region by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var showIdentityError by remember { mutableStateOf(false) }
    var showCountryError by remember { mutableStateOf(false) }
    var isCheckingLocation by remember { mutableStateOf(false) }
    var checkResult by remember { mutableStateOf<CountryCheckResult?>(null) }

    val ex = extendedStringsFor(selectedLang)
    val v3 = v3StringsFor(selectedLang)
    val parsedAge = ageText.trim().toIntOrNull()
    val ageValid = parsedAge != null && parsedAge in 10..120
    val nameValid = name.trim().length >= 2
    val genderValid = gender == "MALE" || gender == "FEMALE"

    val runCountryCheck: (SupportedCountry) -> Unit = { target ->
        isCheckingLocation = true
        scope.launch {
            val res = LocationCountryVerifier.verifyCountry(context, target)
            checkResult = res
            if (res is CountryCheckResult.Matched && city.isBlank() && res.cityHint.isNotBlank()) {
                city = res.cityHint.take(80)
            }
            if (res is CountryCheckResult.Unavailable && city.isBlank() && res.cityHint.isNotBlank()) {
                city = res.cityHint.take(80)
            }
            isCheckingLocation = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = selectedCountry
        if (granted && target != null) {
            runCountryCheck(target)
        } else if (!granted) {
            checkResult = CountryCheckResult.PermissionDenied
        }
    }

    LaunchedEffect(selectedCountry) {
        val target = selectedCountry ?: return@LaunchedEffect
        showCountryError = false
        if (LocationCountryVerifier.hasCoarseLocationPermission(context)) {
            runCountryCheck(target)
        } else {
            checkResult = null
        }
    }

    val isCountryMismatch = checkResult is CountryCheckResult.Mismatch

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
                PillBadge(
                    text = ex.onboardStepLabel(step + 1, 2),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.size(48.dp))
            }

            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (step + 1) / 2f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                strokeCap = StrokeCap.Round
            )

            Spacer(Modifier.height(22.dp))

            AnimatedContent(
                targetState = step,
                label = "onboardingStep",
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) { currentStep ->
                if (currentStep == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(ex.onboardIdentityTitle, style = MaterialTheme.typography.displaySmall)
                        Text(
                            ex.onboardIdentitySubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(80); showIdentityError = false },
                            label = { Text(ex.onboardNameLabel) },
                            singleLine = true,
                            isError = showIdentityError && !nameValid,
                            supportingText = if (showIdentityError && !nameValid) {
                                { Text(ex.onboardNameRequiredErr) }
                            } else null,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("onboard_name_input")
                        )
                        OutlinedTextField(
                            value = birthDateText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' || it == '-' || it == '/' }.take(10)
                                birthDateText = filtered
                                val yearMatch = Regex("(\\d{4})").find(filtered)?.groupValues?.get(1)?.toIntOrNull()
                                if (yearMatch != null) {
                                    val nowYear = Calendar.getInstance().get(Calendar.YEAR)
                                    val computed = nowYear - yearMatch
                                    if (computed in 10..120) {
                                        ageText = computed.toString()
                                    }
                                }
                                showIdentityError = false
                            },
                            label = {
                                Text(
                                    when (selectedLang) {
                                        AppLanguage.KY -> "Туулган күнү (мис. 15.05.1995)"
                                        AppLanguage.RU -> "Дата рождения (напр. 15.05.1995)"
                                        AppLanguage.UZ -> "Tug‘ilgan sana (mas. 15.05.1995)"
                                    }
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("onboard_birthdate_input")
                        )
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { raw ->
                                ageText = raw.filter { it.isDigit() }.take(3)
                                showIdentityError = false
                            },
                            label = { Text(ex.onboardAgeLabel) },
                            singleLine = true,
                            isError = showIdentityError && !ageValid,
                            supportingText = if (showIdentityError && !ageValid) {
                                { Text(ex.onboardAgeRequiredErr) }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("onboard_age_input")
                        )
                        OutlinedTextField(
                            value = optionalPassword,
                            onValueChange = { optionalPassword = it.take(32) },
                            label = {
                                Text(
                                    when (selectedLang) {
                                        AppLanguage.KY -> "Кирүү сырсөзү (кааласаңыз, мин. 4)"
                                        AppLanguage.RU -> "Пароль входа (по желанию, мин. 4)"
                                        AppLanguage.UZ -> "Kirish paroli (ixtiyoriy, kamida 4)"
                                    }
                                )
                            },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("onboard_password_input")
                        )
                        Text(
                            text = v3.genderLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                Triple("MALE", v3.genderMale, Icons.Outlined.Male),
                                Triple("FEMALE", v3.genderFemale, Icons.Outlined.Female)
                            ).forEach { (value, label, icon) ->
                                val selected = gender == value
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else if (showIdentityError && !genderValid) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clickable {
                                            gender = value
                                            showIdentityError = false
                                        }
                                        .testTag("onboard_gender_${value.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (showIdentityError && !genderValid) {
                            Text(
                                text = v3.genderRequiredErr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (ageValid) {
                            val adult = (parsedAge ?: 0) >= 18
                            Surface(
                                color = if (adult) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.Shield,
                                        contentDescription = null,
                                        tint = if (adult) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        if (adult) ex.onboardAgeAdultNotice else ex.onboardAgeMinorNotice,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Text(v3.countrySelectTitle, style = MaterialTheme.typography.displaySmall)
                        Text(
                            v3.countryPermissionNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // 4 required country choices: KG, UZ, KZ, RU
                        SupportedCountry.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { countryOption ->
                                    val isSelected = selectedCountry == countryOption
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected && isCountryMismatch) MaterialTheme.colorScheme.error
                                            else if (isSelected) MaterialTheme.colorScheme.primary
                                            else if (showCountryError && selectedCountry == null) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .clickable { selectedCountry = countryOption }
                                            .testTag("onboard_country_${countryOption.isoCode.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = countryOption.labelFor(selectedLang),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showCountryError && selectedCountry == null) {
                            Text(
                                text = v3.countryRequiredErr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        // Foreground location verification trigger & live status banner
                        if (selectedCountry != null) {
                            OutlinedButton(
                                onClick = {
                                    if (LocationCountryVerifier.hasCoarseLocationPermission(context)) {
                                        runCountryCheck(selectedCountry!!)
                                    } else {
                                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    }
                                },
                                enabled = !isCheckingLocation,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("onboard_verify_location_btn")
                            ) {
                                if (isCheckingLocation) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(v3.countryVerifyChecking)
                                } else {
                                    Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(v3.countryVerifyBtn, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            when (val res = checkResult) {
                                is CountryCheckResult.Matched -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text(
                                                text = v3.countryMatchedMsg(res.country.labelFor(selectedLang)),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                is CountryCheckResult.Mismatch -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                            Text(
                                                text = v3.countryMismatchErr(res.detected.labelFor(selectedLang)),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                                else -> Unit
                            }
                        }

                        OutlinedTextField(
                            value = region,
                            onValueChange = { region = it.take(80) },
                            label = { Text(ex.onboardRegionLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("onboard_region_input")
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it.take(80) },
                            label = { Text(ex.onboardCityLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("onboard_city_input")
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it.take(160) },
                            label = { Text(ex.onboardAddressLabel) },
                            maxLines = 2,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("onboard_address_input")
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (step == 1) {
                Button(
                    onClick = {
                        val chosen = selectedCountry
                        if (chosen == null) {
                            showCountryError = true
                            return@Button
                        }
                        if (isCountryMismatch) {
                            return@Button
                        }
                        onSetupOptionalAccountSecurity(
                            birthDateText.trim(),
                            optionalPassword.trim()
                        )
                        onComplete(
                            selectedLang,
                            name.trim(),
                            parsedAge ?: 18,
                            gender,
                            chosen.labelFor(selectedLang),
                            region.trim(),
                            city.trim(),
                            address.trim()
                        )
                    },
                    enabled = !isCountryMismatch && !isCheckingLocation,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboard_finish_button")
                ) {
                    Text(ex.onboardFinish, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        if (nameValid && ageValid && genderValid) {
                            step = 1
                        } else {
                            showIdentityError = true
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboard_next_button")
                ) {
                    Text(ex.onboardNext, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}
