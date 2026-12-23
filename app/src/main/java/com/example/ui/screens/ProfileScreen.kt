package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalNewsStrings
import com.example.data.LocalSupportStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchasedFilter
import com.example.data.UploadContentType
import com.example.ui.MainUiState
import com.example.ui.components.PillBadge
import com.example.ui.theme.ThemeMode

/**
 * Clean V2 ProfileScreen in exact requested top-to-bottom order:
 * 1. Name & Avatar header
 * 2. Капчык (Wallet)
 * 3. Тех колдоо (Tech Support)
 * 4. Сатып алгандар (Китеп, Видео, Тренинг, Рецепттер)
 * 5. Жаңылыктар (News)
 * 6. Админ панель (Admin only -> opens full-screen!)
 * 7. Settings & Sign out
 */
@Composable
fun ProfileScreen(
    uiState: MainUiState,
    userEmail: String,
    userDisplayName: String,
    isAdmin: Boolean,
    balanceKgs: Long,
    pendingTopUpCount: Int,
    supportAwaitingAdmin: Boolean,
    supportHasNewReply: Boolean,
    hasUnreadNews: Boolean = false,
    onOpenWallet: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenPurchased: (PurchasedFilter) -> Unit,
    onOpenNews: () -> Unit,
    onOpenAdminStudio: () -> Unit,
    onSaveProfile: (name: String, age: Int, country: String, region: String, city: String, address: String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onResetData: () -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    val sp = LocalSupportStrings.current
    val ns = LocalNewsStrings.current
    val v2 = LocalV2Strings.current

    var showEditDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val displayName = uiState.prefs.displayName.ifBlank { userDisplayName.ifBlank { ex.homeDefaultName } }
    val booksCount = uiState.purchases.count { it.itemType == UploadContentType.PDF }
    val videosCount = uiState.purchases.count { it.itemType == UploadContentType.VIDEO }
    val coursesCount = uiState.purchases.count { it.itemType == UploadContentType.COURSE }
    val recipesCount = uiState.purchases.count { it.itemType == UploadContentType.RECIPE }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Name & Avatar Header
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.AccountCircle,
                                contentDescription = displayName,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("profile_edit_btn")) {
                        Icon(Icons.Outlined.Edit, contentDescription = ex.profileEditBtn)
                    }
                }
            }
        }

        // 2. Wallet (Капчык)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenWallet)
                    .testTag("profile_wallet_card")
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = w.walletTitle, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            w.walletTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            "$balanceKgs ${w.walletCurrency}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (pendingTopUpCount > 0) {
                        PillBadge(
                            text = "$pendingTopUpCount",
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                    Button(
                        onClick = onOpenWallet,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(w.walletTopUpBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Tech Support (Тех колдоо)
        item {
            ProfileActionRow(
                icon = Icons.Outlined.SupportAgent,
                title = sp.supportCardTitle,
                subtitle = if (supportAwaitingAdmin) sp.supportStatusWaiting else sp.supportCardSub,
                badgeText = if (supportHasNewReply) sp.supportStatusNewReply else null,
                onClick = onOpenSupport,
                testTag = "profile_support_card"
            )
        }

        // 4. My Purchases (Китеп, Видео, Тренинг, Рецепттер)
        item {
            Text(
                text = v2.profileMyLibraryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PurchasedTile(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        label = v2.profileMyBooks,
                        count = booksCount,
                        onClick = { onOpenPurchased(PurchasedFilter.BOOK) },
                        modifier = Modifier.weight(1f)
                    )
                    PurchasedTile(
                        icon = Icons.Outlined.PlayCircleOutline,
                        label = v2.profileMyVideos,
                        count = videosCount,
                        onClick = { onOpenPurchased(PurchasedFilter.VIDEO) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PurchasedTile(
                        icon = Icons.Outlined.FitnessCenter,
                        label = v2.profileMyTraining,
                        count = coursesCount,
                        onClick = { onOpenPurchased(PurchasedFilter.TRAINING) },
                        modifier = Modifier.weight(1f)
                    )
                    PurchasedTile(
                        icon = Icons.Outlined.RestaurantMenu,
                        label = v2.profileMyRecipes,
                        count = recipesCount,
                        onClick = { onOpenPurchased(PurchasedFilter.RECIPE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. News (Жаңылыктар)
        item {
            ProfileActionRow(
                icon = Icons.Outlined.Campaign,
                title = ns.cardTitle,
                subtitle = ns.cardSub,
                badgeText = if (hasUnreadNews) ns.badgeNew else null,
                onClick = onOpenNews,
                testTag = "profile_news_card"
            )
        }

        // 6. Admin Panel (admin ONLY -> opens full-screen, hides bottom bar!)
        if (isAdmin) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAdminStudio)
                        .testTag("profile_admin_panel_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.AdminPanelSettings,
                                    contentDescription = v2.profileAdminPanelTitle,
                                    tint = MaterialTheme.colorScheme.onSecondary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                v2.profileAdminPanelTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                v2.profileAdminPanelSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                maxLines = 2
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // 7. Settings Card (Language, Theme, Sound/Vibration, Sign out)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.languageSection, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = uiState.prefs.language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang.nativeLabel) }
                            )
                        }
                    }
                    HorizontalDivider()
                    Text(s.themeSection, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { tm ->
                            FilterChip(
                                selected = uiState.prefs.themeMode == tm,
                                onClick = { onThemeChange(tm) },
                                label = { Text(s.themeLabel(tm)) }
                            )
                        }
                    }
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.soundTitle, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = uiState.prefs.soundEnabled, onCheckedChange = onSoundChange)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.vibrationTitle, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = uiState.prefs.vibrationEnabled, onCheckedChange = onVibrationChange)
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.clearDataBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.signOutBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(uiState.prefs.displayName) }
        var ageInput by remember { mutableStateOf(uiState.prefs.age.takeIf { it > 0 }?.toString().orEmpty()) }
        var countryInput by remember { mutableStateOf(uiState.prefs.country) }
        var regionInput by remember { mutableStateOf(uiState.prefs.region) }
        var cityInput by remember { mutableStateOf(uiState.prefs.city) }
        var addressInput by remember { mutableStateOf(uiState.prefs.address) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(ex.profileEditBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it.take(80) }, label = { Text(ex.onboardNameLabel) }, singleLine = true)
                    OutlinedTextField(value = ageInput, onValueChange = { ageInput = it.filter(Char::isDigit).take(3) }, label = { Text(ex.onboardAgeLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = countryInput, onValueChange = { countryInput = it.take(80) }, label = { Text(ex.onboardCountryLabel) }, singleLine = true)
                    OutlinedTextField(value = regionInput, onValueChange = { regionInput = it.take(80) }, label = { Text(ex.onboardRegionLabel) }, singleLine = true)
                    OutlinedTextField(value = cityInput, onValueChange = { cityInput = it.take(80) }, label = { Text(ex.onboardCityLabel) }, singleLine = true)
                    OutlinedTextField(value = addressInput, onValueChange = { addressInput = it.take(160) }, label = { Text(ex.onboardAddressLabel) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveProfile(nameInput, ageInput.toIntOrNull() ?: uiState.prefs.age, countryInput, regionInput, cityInput, addressInput)
                    showEditDialog = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(s.clearDataDialogTitle) },
            text = { Text(s.clearDataDialogBody) },
            confirmButton = {
                Button(
                    onClick = { onResetData(); showResetConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!badgeText.isNullOrBlank()) {
                        PillBadge(text = badgeText, containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)
                    }
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PurchasedTile(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (count > 0) "$count" else "0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
