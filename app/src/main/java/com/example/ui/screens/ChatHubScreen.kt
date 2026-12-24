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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalNewsStrings
import com.example.data.LocalSupportStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalV3Strings
import com.example.data.LocalV4Strings
import com.example.data.NewsItem
import com.example.data.SupportThreadItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * WhatsApp/Telegram-style Chat Hub (Tab 4):
 * - Жаңылыктар (with unread count badge)
 * - Тех колдоо / Поддержка (with unread count badge & latest preview)
 * - For Admin: ALL management & content publishing tools live directly here in a single clean list (no duplicate Admin Panel):
 *   • Төлөмдөр & Банктар, Тех. колдоо / Чаттар, Колдонуучулар, Жаңылык жарыялоо
 *   • PDF китеп, Видео, Аудио, Рецепт, Көнүгүү/Тренинг, Макала, Башкаруу
 */
@Composable
fun ChatHubScreen(
    isAdmin: Boolean,
    latestNews: NewsItem?,
    unreadNewsCount: Int,
    supportThread: SupportThreadItem?,
    unreadSupportCount: Int,
    adminPendingReceiptsCount: Int = 0,
    adminUnreadSupportCount: Int = 0,
    adminUsersCount: Int = 0,
    adminTotalManagedCount: Int = 0,
    adminNewsCount: Int = 0,
    onOpenNews: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenAdminSection: (Int) -> Unit,
    contentPadding: PaddingValues
) {
    val v2 = LocalV2Strings.current
    val v3 = LocalV3Strings.current
    val v4 = LocalV4Strings.current
    val ns = LocalNewsStrings.current
    val sp = LocalSupportStrings.current
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val newsTime = remember(latestNews?.createdAtMillis) {
        val ms = latestNews?.createdAtMillis ?: 0L
        if (ms > 0L) timeFmt.format(Date(ms)) else ""
    }
    val supportTime = remember(supportThread?.updatedAtMillis) {
        val ms = supportThread?.updatedAtMillis ?: 0L
        if (ms > 0L) timeFmt.format(Date(ms)) else ""
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Text(
                    text = v3.chatHubTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // News channel row
        item {
            ChatChannelRow(
                title = ns.screenTitle,
                subtitle = latestNews?.title?.ifBlank { latestNews.summary } ?: v3.chatNewsSubtitle,
                timeLabel = newsTime,
                unreadCount = unreadNewsCount,
                icon = Icons.Outlined.Campaign,
                iconBg = Color(0xFF0EA5E9).copy(alpha = 0.14f),
                iconTint = Color(0xFF0284C7),
                badgeColor = Color(0xFF0EA5E9),
                onClick = onOpenNews,
                testTag = "chat_row_news"
            )
        }

        // Regular user Tech Support row
        if (!isAdmin) {
            item {
                ChatChannelRow(
                    title = sp.supportScreenTitle,
                    subtitle = supportThread?.lastMessage?.takeIf { it.isNotBlank() } ?: v3.chatSupportSubtitle,
                    timeLabel = supportTime,
                    unreadCount = unreadSupportCount,
                    icon = Icons.Outlined.SupportAgent,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    badgeColor = MaterialTheme.colorScheme.primary,
                    onClick = onOpenSupport,
                    testTag = "chat_row_support"
                )
            }
        } else {
            // Unified admin list directly inside Chat (no separate Admin Panel tab or duplicate screen)
            item {
                ChatChannelRow(
                    title = v2.adminCatReceiptsBanks,
                    subtitle = v3.chatAdminPaymentsSub,
                    timeLabel = "",
                    unreadCount = adminPendingReceiptsCount,
                    icon = Icons.Outlined.AccountBalance,
                    iconBg = Color(0xFF16A34A).copy(alpha = 0.14f),
                    iconTint = Color(0xFF15803D),
                    badgeColor = Color(0xFF16A34A),
                    onClick = { onOpenAdminSection(6) }, // SEC_RECEIPTS_BANKS
                    testTag = "chat_row_admin_payments"
                )
            }
            item {
                ChatChannelRow(
                    title = v3.chatAdminChatsTitle,
                    subtitle = v3.chatAdminChatsSub,
                    timeLabel = "",
                    unreadCount = adminUnreadSupportCount,
                    icon = Icons.Outlined.Forum,
                    iconBg = Color(0xFFEA580C).copy(alpha = 0.14f),
                    iconTint = Color(0xFFC2410C),
                    badgeColor = Color(0xFFEA580C),
                    onClick = { onOpenAdminSection(7) }, // SEC_SUPPORT
                    testTag = "chat_row_admin_chats"
                )
            }
            item {
                ChatChannelRow(
                    title = if (adminUsersCount > 0) "${v3.adminCatUsers} ($adminUsersCount)" else v3.adminCatUsers,
                    subtitle = v3.chatAdminUsersSub,
                    timeLabel = "",
                    unreadCount = 0,
                    icon = Icons.Outlined.People,
                    iconBg = Color(0xFF0284C7).copy(alpha = 0.14f),
                    iconTint = Color(0xFF0369A1),
                    badgeColor = Color(0xFF0284C7),
                    onClick = { onOpenAdminSection(9) }, // SEC_USERS
                    testTag = "chat_row_admin_users"
                )
            }
            item {
                ChatChannelRow(
                    title = if (adminNewsCount > 0) "${v2.adminCatNews} ($adminNewsCount)" else v2.adminCatNews,
                    subtitle = v3.chatNewsSubtitle,
                    timeLabel = "",
                    unreadCount = 0,
                    icon = Icons.Outlined.Campaign,
                    iconBg = Color(0xFF0891B2).copy(alpha = 0.14f),
                    iconTint = Color(0xFF0E7490),
                    badgeColor = Color(0xFF0891B2),
                    onClick = { onOpenAdminSection(5) }, // SEC_NEWS
                    testTag = "chat_row_admin_news_publish"
                )
            }
        }
    }
}

@Composable
private fun ChatChannelRow(
    title: String,
    subtitle: String,
    timeLabel: String,
    unreadCount: Int,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    badgeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val v3 = LocalV3Strings.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (unreadCount > 0) 1.5.dp else 1.dp,
            color = if (unreadCount > 0) {
                badgeColor.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (unreadCount > 0) 3.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconBg,
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (timeLabel.isNotBlank()) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unreadCount > 0) badgeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.size(8.dp))
                    if (unreadCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = badgeColor
                        ) {
                            Text(
                                text = v3.chatUnreadBadge(unreadCount),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
