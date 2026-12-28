package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalAppStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.RecipeItem
import com.example.data.UploadContentType
import com.example.ui.components.PillBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesScreen(
    recipes: List<RecipeItem>,
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    initialSelectedRecipe: RecipeItem? = null,
    onClearInitialRecipe: () -> Unit = {},
    onLockedRecipeClick: (RecipeItem) -> Unit,
    onDeleteRecipe: (RecipeItem) -> Unit,
    contentPadding: PaddingValues,
    showHeader: Boolean = true,
    listState: LazyListState = rememberLazyListState()
) {
    val s = LocalAppStrings.current
    val v2 = LocalV2Strings.current
    val w = LocalWalletStrings.current
    var activeRecipe by remember(initialSelectedRecipe) { mutableStateOf(initialSelectedRecipe) }
    var pendingDelete by remember { mutableStateOf<RecipeItem?>(null) }

    activeRecipe?.let { recipe ->
        BackHandler {
            activeRecipe = null
            onClearInitialRecipe()
        }
        val thumb by rememberBase64Bitmap(recipe.imageThumbBase64)
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(recipe.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.ExtraBold) },
                    navigationIcon = {
                        IconButton(onClick = {
                            activeRecipe = null
                            onClearInitialRecipe()
                        }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                        }
                    }
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(pad)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val bmp = thumb
                if (bmp != null && !bmp.isRecycled) {
                    val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.6f, 2.2f)
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = recipe.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(ratio)
                            .clip(RoundedCornerShape(20.dp))
                    )
                }
                Text(recipe.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                PillBadge(
                    text = v2.recipesMinutesLabel(recipe.prepMinutes),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (recipe.summary.isNotBlank()) {
                    Text(recipe.summary, style = MaterialTheme.typography.bodyLarge)
                }
                if (recipe.ingredients.isNotBlank()) {
                    HorizontalDivider()
                    Text(v2.recipesIngredientsLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(recipe.ingredients, style = MaterialTheme.typography.bodyMedium)
                }
                if (recipe.instructions.isNotBlank()) {
                    HorizontalDivider()
                    Text(v2.recipesInstructionsLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(recipe.instructions, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = if (showHeader) contentPadding.calculateTopPadding() + 12.dp else 0.dp)
    ) {
        if (showHeader) {
            Text(
                text = v2.recipesTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        if (recipes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = contentPadding.calculateBottomPadding() + 80.dp, start = 32.dp, end = 32.dp),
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
                                Icons.Outlined.RestaurantMenu,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text(
                        text = v2.recipesEmptyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 100.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(recipes, key = { it.id }) { recipe ->
                    val unlocked = isAdmin || recipe.priceKgs == 0 ||
                        purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.RECIPE, recipe.id))
                    val thumb by rememberBase64Bitmap(recipe.imageThumbBase64)

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (unlocked) activeRecipe = recipe
                                else onLockedRecipeClick(recipe)
                            }
                            .testTag("recipe_card_${recipe.id}")
                    ) {
                        Column {
                            val bmp = thumb
                            if (bmp != null && !bmp.isRecycled) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = recipe.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!unlocked) {
                                            PillBadge(
                                                text = "${recipe.priceKgs} ${w.walletCurrency}",
                                                containerColor = MaterialTheme.colorScheme.error,
                                                contentColor = Color.White
                                            )
                                        }
                                        if (recipe.isAdultContent) {
                                            PillBadge(
                                                text = "18+",
                                                containerColor = Color.Black.copy(alpha = 0.7f),
                                                contentColor = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = recipe.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (recipe.summary.isNotBlank()) {
                                        Text(
                                            text = recipe.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.AccessTime,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = v2.recipesMinutesLabel(recipe.prepMinutes),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (!unlocked) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                if (isAdmin) {
                                    IconButton(onClick = { pendingDelete = recipe }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = s.delete,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(s.delete) },
            text = { Text(item.title) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteRecipe(item)
                    pendingDelete = null
                }) { Text(s.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(s.cancel) }
            }
        )
    }
}
