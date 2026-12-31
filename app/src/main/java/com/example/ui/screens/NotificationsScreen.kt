package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AdminCustomerAlert
import com.example.core.AdminNotificationHelper
import com.example.data.HarajConstants
import com.example.data.WalletLog
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajPriceGreen

@Composable
fun NotificationsScreen(
    walletLogs: List<WalletLog>,
    isGuest: Boolean,
    onOpenDrawer: () -> Unit,
    isAdmin: Boolean = false,
    adminAlerts: List<AdminCustomerAlert> = emptyList(),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HarajBlue)
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("notifications_menu_button")) {
                Icon(Icons.Filled.Menu, contentDescription = "القائمة الجانبية", tint = Color.White)
            }
            Text(
                text = "الإشعارات",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isAdmin && adminAlerts.isNotEmpty()) {
                item {
                    Text(
                        text = "تنبيهات انضمام العملاء الجدد (المالك)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = HarajPriceGreen,
                        modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                    )
                }
                items(adminAlerts, key = { it.id }) { alert ->
                    val phoneLabel = alert.phone.ifBlank { "غير مسجل" }
                    NotificationItemCard(
                        icon = Icons.Filled.PersonAdd,
                        iconTint = HarajPriceGreen,
                        title = AdminNotificationHelper.NEW_CUSTOMER_TITLE,
                        body = buildString {
                            append("الاسم: ${alert.customerName}\n")
                            append("الجوال: $phoneLabel")
                            if (alert.email.isNotBlank()) append("\nالبريد: ${alert.email}")
                        },
                        time = alert.registeredAtText
                    )
                }
            }

            item {
                NotificationItemCard(
                    icon = Icons.Filled.Campaign,
                    iconTint = HarajBlue,
                    title = "أهلاً بك في حراج الأحساء المحدّث",
                    body = "تصفح عروض الهفوف والمبرز والعيون والعمران والجفر والقرى بسرعة مع دعم الوضع الليلي والعمل دون اتصال.",
                    time = "الآن"
                )
            }

            item {
                NotificationItemCard(
                    icon = Icons.Filled.VerifiedUser,
                    iconTint = HarajPriceGreen,
                    title = "تذكير بعمولة التطبيق (5%)",
                    body = "عمولة حراج الأحساء 5% من قيمة البيع خلال 7 أيام من إتمام الصفقة، أمانة في ذمة البائع.",
                    time = "تنبيه مهم"
                )
            }

            if (!isGuest && walletLogs.isNotEmpty()) {
                item {
                    Text(
                        text = "تنبيهات المحفظة والنقاط",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
                items(walletLogs.take(15), key = { it.id }) { log ->
                    NotificationItemCard(
                        icon = Icons.Filled.AccountBalanceWallet,
                        iconTint = if (log.delta >= 0) HarajPriceGreen else Color(0xFFD97706),
                        title = log.title,
                        body = if (log.delta >= 0) "تمت إضافة +${log.delta} نقطة إلى رصيد محفظتك."
                        else "تم خصم ${-log.delta} نقطة لتثبيت إعلانك في المقدمة.",
                        time = HarajConstants.formatRelativeTimeArabic(log.createdAt)
                    )
                }
            } else if (walletLogs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "ستصلك هنا تنبيهات المحفظة والردود الجديدة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    body: String,
    time: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = time,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
