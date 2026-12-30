package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.BookLikesStore
import com.example.data.LocalAppStrings
import com.example.data.LocalV2Strings
import com.example.data.PurchaseItem
import com.example.data.SharedPdfItem
import com.example.data.UploadContentType

/**
 * Clean Books Library matching the requested minimalist design:
 * - Centered "Китептер" header with book count, back arrow, and top-right Heart filter button
 * - No category chips
 * - Tall rounded portrait cover with circular white Heart button in its top-right corner
 * - Bold title, circular monogram + author, and soft rounded "Окуу" pill button
 * - Tapping a book opens BookDetailScreen inline (preserving exact scroll position on Back)
 */
@Composable
fun BookLibraryScreen(
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    visibleSharedPdfs: List<SharedPdfItem>,
    downloadingSharedPdfId: String?,
    onOpenSharedPdf: (SharedPdfItem) -> Unit,
    onDeleteSharedPdf: (SharedPdfItem) -> Unit,
    contentPadding: PaddingValues,
    showHeader: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    currentUserId: String = "",
    onBack: (() -> Unit)? = null,
    onAdminAddClick: (() -> Unit)? = null
) {
    val s = LocalAppStrings.current
    val v2 = LocalV2Strings.current
    val context = LocalContext.current

    LaunchedEffect(currentUserId) {
        BookLikesStore.ensureLoaded(context, currentUserId)
    }
    val likesMap by BookLikesStore.likesByUser.collectAsStateWithLifecycle()
    val uidKey = currentUserId.trim().ifBlank { "default" }
    val likedIds = likesMap[uidKey].orEmpty()

    var showLikedOnly by remember { mutableStateOf(false) }
    var selectedBook by remember { mutableStateOf<SharedPdfItem?>(null) }
    var pendingDelete by remember { mutableStateOf<SharedPdfItem?>(null) }

    // If user is in liked-only filter, Back returns to full Books list first
    BackHandler(enabled = showLikedOnly && selectedBook == null) {
        showLikedOnly = false
    }

    val displayedBooks = remember(visibleSharedPdfs, likedIds, showLikedOnly) {
        if (showLikedOnly) visibleSharedPdfs.filter { likedIds.contains(it.id) }
        else visibleSharedPdfs
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Crisp clean header with back arrow, centered title + count, optional admin +, and Heart icon
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null || showLikedOnly) {
                        IconButton(
                            onClick = {
                                if (showLikedOnly) showLikedOnly = false else onBack?.invoke()
                            },
                            modifier = Modifier.testTag("books_header_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Артка",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (showLikedOnly) "Жаккан китептер" else "Китептер",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${displayedBooks.size} китеп",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isAdmin && onAdminAddClick != null) {
                        IconButton(
                            onClick = onAdminAddClick,
                            modifier = Modifier.testTag("books_header_add_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Китеп кошуу",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = { showLikedOnly = !showLikedOnly },
                        modifier = Modifier.testTag("books_header_heart_btn")
                    ) {
                        Icon(
                            imageVector = if (showLikedOnly) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Жаккан китептер",
                            tint = if (showLikedOnly || likedIds.isNotEmpty()) {
                                Color(0xFFE11D48)
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            }
                        )
                    }
                }
            }

            if (displayedBooks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            bottom = contentPadding.calculateBottomPadding() + 80.dp,
                            start = 32.dp,
                            end = 32.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (showLikedOnly) {
                                Color(0xFFE11D48).copy(alpha = 0.1f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (showLikedOnly) Icons.Outlined.FavoriteBorder else Icons.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = if (showLikedOnly) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Text(
                            text = if (showLikedOnly) {
                                "Жүрөкчө басылган китептер жок"
                            } else {
                                v2.bookEmptyTitle
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (showLikedOnly) {
                            Text(
                                text = "Китептин бурчундагы жүрөкчөнү бассаңыз, алар ушул жерде сакталат.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 10.dp,
                        bottom = contentPadding.calculateBottomPadding() + 104.dp
                    )
                ) {
                    items(displayedBooks, key = { it.id }) { pdf ->
                        val unlocked = isAdmin || pdf.priceKgs == 0 ||
                            purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.PDF, pdf.id))
                        val isLiked = likedIds.contains(pdf.id)
                        val isLoading = downloadingSharedPdfId == pdf.id

                        BookShowcaseRow(
                            pdf = pdf,
                            isLiked = isLiked,
                            isUnlocked = unlocked,
                            isAdmin = isAdmin,
                            isLoading = isLoading,
                            onToggleLike = {
                                BookLikesStore.toggle(context, currentUserId, pdf.id)
                            },
                            onOpenDetail = { selectedBook = pdf },
                            onDeleteClick = { pendingDelete = pdf }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // Inline Book Detail overlay so Back returns cleanly to exact scroll position
        selectedBook?.let { detailBook ->
            val unlocked = isAdmin || detailBook.priceKgs == 0 ||
                purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.PDF, detailBook.id))
            val isLiked = likedIds.contains(detailBook.id)
            BookDetailScreen(
                book = detailBook,
                isLiked = isLiked,
                isUnlocked = unlocked,
                isLoading = downloadingSharedPdfId == detailBook.id,
                onToggleLike = {
                    BookLikesStore.toggle(context, currentUserId, detailBook.id)
                },
                onStartReading = {
                    onOpenSharedPdf(detailBook)
                },
                onBack = { selectedBook = null }
            )
        }
    }

    pendingDelete?.let { pdf ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(s.sharedDeleteTitle) },
            text = { Text(s.sharedDeleteBody(pdf.title)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSharedPdf(pdf)
                    if (selectedBook?.id == pdf.id) selectedBook = null
                    pendingDelete = null
                }) { Text(s.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun BookShowcaseRow(
    pdf: SharedPdfItem,
    isLiked: Boolean,
    isUnlocked: Boolean,
    isAdmin: Boolean,
    isLoading: Boolean,
    onToggleLike: () -> Unit,
    onOpenDetail: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val thumb by rememberBase64Bitmap(pdf.coverThumbBase64)
    val author = pdf.uploadedByName.ifBlank { "Chempion Men" }
    val monogram = remember(author) { buildAuthorMonogram(author) }
    val isPaid = pdf.priceKgs > 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .padding(vertical = 2.dp)
            .testTag("book_cover_card_${pdf.id}"),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tall portrait cover with crisp circular white heart button in top-right corner
        Box(
            modifier = Modifier
                .width(114.dp)
                .height(158.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.1f)
                )
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            val bmp = thumb
            when {
                pdf.coverImageUrl.isNotBlank() -> {
                    AsyncImage(
                        model = pdf.coverImageUrl,
                        contentDescription = pdf.title,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                bmp != null && !bmp.isRecycled -> {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = pdf.title,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.secondaryContainer
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Heart toggle button with full 48dp accessible touch target and crisp 32dp white circle
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .clickable(onClick = onToggleLike)
                    .testTag("book_like_btn_${pdf.id}"),
                contentAlignment = Alignment.TopEnd
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .padding(top = 8.dp, end = 8.dp)
                        .size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Лайкты алуу" else "Лайк басуу",
                            tint = if (isLiked) Color(0xFFE11D48) else Color(0xFF1F2937),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Right column: title, monogram + author, subtle paid/free badge, and soft "Окуу" pill button
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = pdf.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        lineHeight = 23.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isAdmin) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("book_delete_${pdf.id}")
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Өчүрүү",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Author row with circular monogram
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = monogram,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenDetail,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("book_read_pill_${pdf.id}")
                ) {
                    Text(
                        text = "Окуу",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp)
                    )
                }

                Text(
                    text = when {
                        !isPaid -> "Акысыз"
                        isUnlocked -> "Сатып алынган"
                        else -> "${pdf.priceKgs} сом"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        !isPaid || isUnlocked -> Color(0xFF15803D)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun buildAuthorMonogram(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "CM"
    }
}
