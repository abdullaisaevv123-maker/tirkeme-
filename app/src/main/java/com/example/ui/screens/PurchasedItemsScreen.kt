package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalAppStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.PurchasedFilter
import com.example.data.UploadContentType
import com.example.ui.components.PillBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchasedItemsScreen(
    filter: PurchasedFilter,
    purchases: List<PurchaseItem>,
    onOpenPurchase: (PurchaseItem) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val v2 = LocalV2Strings.current
    val v4 = LocalV4Strings.current
    val w = LocalWalletStrings.current

    val targetType = when (filter) {
        PurchasedFilter.BOOK -> UploadContentType.PDF
        PurchasedFilter.VIDEO -> UploadContentType.VIDEO
        PurchasedFilter.TRAINING -> UploadContentType.COURSE
        PurchasedFilter.RECIPE -> UploadContentType.RECIPE
        PurchasedFilter.AUDIO -> UploadContentType.AUDIO
        PurchasedFilter.EXERCISE -> UploadContentType.EXERCISE
    }
    val title = when (filter) {
        PurchasedFilter.BOOK -> v2.profileMyBooks
        PurchasedFilter.VIDEO -> v2.profileMyVideos
        PurchasedFilter.TRAINING -> v2.profileMyTraining
        PurchasedFilter.RECIPE -> v2.profileMyRecipes
        PurchasedFilter.AUDIO -> v4.libSubAudio
        PurchasedFilter.EXERCISE -> "Көнүгүүлөр"
    }
    val emptyText = when (filter) {
        PurchasedFilter.BOOK -> v2.purchasedEmptyBook
        PurchasedFilter.VIDEO -> v2.purchasedEmptyVideo
        PurchasedFilter.TRAINING -> v2.purchasedEmptyTraining
        PurchasedFilter.RECIPE -> v2.purchasedEmptyRecipe
        PurchasedFilter.AUDIO -> v4.audioEmptyTitle
        PurchasedFilter.EXERCISE -> "Сатып алынган көнүгүүлөр жок"
    }
    val icon = when (filter) {
        PurchasedFilter.BOOK -> Icons.AutoMirrored.Outlined.MenuBook
        PurchasedFilter.VIDEO -> Icons.Outlined.PlayCircleOutline
        PurchasedFilter.TRAINING -> Icons.Outlined.FitnessCenter
        PurchasedFilter.RECIPE -> Icons.Outlined.RestaurantMenu
        PurchasedFilter.AUDIO -> Icons.Outlined.Headphones
        PurchasedFilter.EXERCISE -> Icons.Outlined.FitnessCenter
    }
    val filtered = purchases.filter { it.itemType == targetType }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPurchase(item) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                PillBadge(
                                    text = "${item.priceKgs} ${w.walletCurrency}",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
