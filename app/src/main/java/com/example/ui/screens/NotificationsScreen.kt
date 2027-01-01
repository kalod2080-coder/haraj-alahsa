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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AdminCustomerAlert
import com.example.core.AdminNotificationHelper
import com.example.core.CustomerWelcomeNotificationHelper
import com.example.data.CustomerNotification
import com.example.data.HarajConstants
import com.example.data.WalletLog
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajPriceGreen

@Composable
fun NotificationsScreen(
    walletLogs: List<WalletLog>,
    isGuest: Boolean,
    onOpenDrawer: () -> Unit,
    isAdmin: Boolean = false,
    adminAlerts: List<AdminCustomerAlert> = emptyList(),
    onMarkAlertRead: (String) -> Unit = {},
    onMarkAllAlertsRead: () -> Unit = {},
    unreadWelcomeCount: Int = 0,
    onMarkWelcomeRead: () -> Unit = {},
    customerNotifications: List<CustomerNotification> = emptyList(),
    onMarkCustomerNotifRead: (String) -> Unit = {},
    onMarkAllCustomerNotifsRead: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val filteredWalletLogs = walletLogs.filterNot { it.id.startsWith("welcome_") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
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
                val unreadCount = adminAlerts.count { it.isUnread }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "تنبيهات دخول العملاء (${adminAlerts.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HarajPriceGreen
                        )
                        if (unreadCount > 0) {
                            TextButton(
                                onClick = onMarkAllAlertsRead,
                                modifier = Modifier.testTag("mark_all_admin_alerts_read_button")
                            ) {
                                Text(
                                    text = "تحديد الكل كمقروء ($unreadCount)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = HarajBlue
                                )
                            }
                        }
                    }
                }
                items(adminAlerts, key = { it.id }) { alert ->
                    val phoneLabel = alert.phone.ifBlank { "غير مسجل" }
                    val isVerifAlert = alert.title.contains("توثيق") || alert.body.contains("توثيق")
                    val alertBodyText = if (alert.body.isNotBlank()) {
                        buildString {
                            append(alert.body)
                            if (alert.phone.isNotBlank() && !alert.body.contains(alert.phone)) {
                                append("\nالجوال: ${alert.phone}")
                            }
                            if (alert.email.isNotBlank()) {
                                append("\nالبريد: ${alert.email}")
                            }
                        }
                    } else {
                        buildString {
                            append("العميل: ${alert.customerName} - الجوال: $phoneLabel")
                            if (alert.email.isNotBlank()) append("\nالبريد: ${alert.email}")
                        }
                    }
                    NotificationItemCard(
                        icon = if (isVerifAlert) Icons.Filled.VerifiedUser else Icons.Filled.PersonAdd,
                        iconTint = if (isVerifAlert) Color(0xFFD97706) else HarajPriceGreen,
                        title = alert.title.ifBlank { AdminNotificationHelper.NEW_CUSTOMER_TITLE },
                        body = alertBodyText,
                        time = alert.registeredAtText,
                        isUnread = alert.isUnread,
                        onClick = if (alert.isUnread) {
                            { onMarkAlertRead(alert.id) }
                        } else null
                    )
                }
            }

            if (!isGuest && customerNotifications.isNotEmpty()) {
                val unreadCustomerCount = customerNotifications.count { !it.isRead }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إشعارات طلبات الشحن والإدارة (${customerNotifications.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HarajBlue
                        )
                        if (unreadCustomerCount > 0) {
                            TextButton(
                                onClick = onMarkAllCustomerNotifsRead,
                                modifier = Modifier.testTag("mark_all_customer_notifs_read_button")
                            ) {
                                Text(
                                    text = "تحديد كمقروء ($unreadCustomerCount)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = HarajBlue
                                )
                            }
                        }
                    }
                }
                items(customerNotifications, key = { "cn_${it.id}" }) { notif ->
                    val isRejected = notif.type == "payment_rejected"
                    val isApproved = notif.type == "payment_approved"
                    NotificationItemCard(
                        icon = when {
                            isRejected -> Icons.Filled.Cancel
                            isApproved -> Icons.Filled.CheckCircle
                            else -> Icons.Filled.Notifications
                        },
                        iconTint = when {
                            isRejected -> Color(0xFFDC2626)
                            isApproved -> HarajPriceGreen
                            else -> HarajBlue
                        },
                        title = notif.title.ifBlank { "إشعار من الإدارة" },
                        body = notif.body,
                        time = HarajConstants.formatRelativeTimeArabic(notif.createdAt),
                        isUnread = !notif.isRead,
                        onClick = if (!notif.isRead) {
                            { onMarkCustomerNotifRead(notif.id) }
                        } else null
                    )
                }
            }

            if (!isGuest && unreadWelcomeCount > 0 && !isAdmin) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "رسائل الترحيب والعمولة (3)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HarajBlue
                        )
                        TextButton(
                            onClick = onMarkWelcomeRead,
                            modifier = Modifier.testTag("mark_welcome_read_button")
                        ) {
                            Text(
                                text = "تحديد كمقروء",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HarajBlue
                            )
                        }
                    }
                }
            }

            items(CustomerWelcomeNotificationHelper.WELCOME_ALERTS, key = { it.id }) { welcome ->
                val icon = when (welcome.id) {
                    "welcome_1_intro" -> Icons.Filled.Campaign
                    "welcome_2_commission" -> Icons.Filled.VerifiedUser
                    else -> Icons.Filled.AccountBalanceWallet
                }
                val tint = when (welcome.id) {
                    "welcome_1_intro" -> HarajBlue
                    else -> HarajPriceGreen
                }
                NotificationItemCard(
                    icon = icon,
                    iconTint = tint,
                    title = welcome.title,
                    body = welcome.body,
                    time = welcome.timeLabel,
                    isUnread = !isGuest && !isAdmin && unreadWelcomeCount > 0,
                    onClick = if (!isGuest && !isAdmin && unreadWelcomeCount > 0) onMarkWelcomeRead else null
                )
            }

            if (!isGuest && filteredWalletLogs.isNotEmpty()) {
                item {
                    Text(
                        text = "تنبيهات محفظة العملات الذهبية 🪙",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
                items(filteredWalletLogs.take(15), key = { it.id }) { log ->
                    NotificationItemCard(
                        icon = Icons.Filled.AccountBalanceWallet,
                        iconTint = if (log.delta >= 0) HarajPriceGreen else Color(0xFFD97706),
                        title = log.title,
                        body = if (log.delta >= 0) "تمت إضافة +${log.delta} عملة ذهبية 🪙 إلى رصيد محفظتك."
                        else "تم خصم ${-log.delta} عملة ذهبية 🪙 لتثبيت إعلانك في المقدمة.",
                        time = HarajConstants.formatRelativeTimeArabic(log.createdAt)
                    )
                }
            } else if (filteredWalletLogs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(40.dp)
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
    time: String,
    isUnread: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isUnread) HarajPriceGreen.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isUnread) 1.2.dp else 0.7.dp,
            color = if (isUnread) HarajPriceGreen else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isUnread) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFDC2626)
                            ) {
                                Text(
                                    text = "جديد",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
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
