package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.core.AdminCustomerAlert
import com.example.core.AdminNotificationHelper
import com.example.core.MerchantSubscription
import com.example.core.SubscriptionTier
import com.example.data.HarajAdminConfig
import com.example.data.UserProfile
import com.example.ui.components.SubscriptionCountdownCompact
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPinnedSoft
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary
import com.example.ui.theme.HarajWhatsApp

private enum class CustomerFilterMode {
    ALL,
    NEW_TODAY,
    ONLINE_FIRST,
    BANNED_ONLY
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AdminCustomersSection(
    customers: List<UserProfile>,
    isLoaded: Boolean,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onTopUpCustomerClick: (UserProfile) -> Unit,
    onCustomerClick: (UserProfile) -> Unit = {},
    adminAlerts: List<AdminCustomerAlert> = emptyList(),
    onMarkAllAlertsRead: () -> Unit = {},
    subscriptions: List<MerchantSubscription> = emptyList(),
    isBusy: Boolean = false,
    onApproveVerification: (UserProfile) -> Unit = {},
    onRevokeVerification: (UserProfile) -> Unit = {},
    onRestoreVerification: (UserProfile) -> Unit = {},
    onStartDirectChat: (UserProfile) -> Unit = {},
    onToggleBan: (UserProfile) -> Unit = {}
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(CustomerFilterMode.ALL) }
    var nowTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showActiveAccountsPopup by remember { mutableStateOf(false) }
    var showBannedAccountsPopup by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowTickMs = System.currentTimeMillis()
        }
    }

    val sortedCustomers = remember(customers, subscriptions, nowTickMs, filterMode) {
        val baseComparator = when (filterMode) {
            CustomerFilterMode.ONLINE_FIRST -> {
                compareByDescending<UserProfile> { it.isCurrentlyOnline(nowTickMs) }
                    .thenByDescending { it.lastActiveAtMillis.takeIf { ts -> ts > 0L } ?: it.effectiveLastLoginMs() }
            }
            else -> {
                compareByDescending<UserProfile> { it.isCurrentlyOnline(nowTickMs) }
                    .thenByDescending { customer ->
                        val localSub = subscriptions.firstOrNull { sub ->
                            (sub.userId.isNotBlank() && sub.userId == customer.effectiveUid()) ||
                                (customer.email.isNotBlank() && sub.email == customer.email.trim().lowercase())
                        }
                        customer.isVerificationPending() ||
                            (!customer.isVerificationApproved() && !customer.isVerificationRevoked() && localSub?.isPending() == true)
                    }
                    .thenByDescending { it.effectiveLastLoginMs() }
            }
        }
        customers.sortedWith(baseComparator)
    }

    val totalCustomers = sortedCustomers.size
    val newTodayCount = remember(sortedCustomers, nowTickMs) {
        sortedCustomers.count { u ->
            val createdMs = u.effectiveCreatedAtMs().takeIf { it > 0L } ?: u.effectiveLastLoginMs()
            AdminNotificationHelper.isSameLocalDay(createdMs, nowTickMs)
        }
    }
    val onlineCount = remember(sortedCustomers, nowTickMs) {
        sortedCustomers.count { it.isCurrentlyOnline(nowTickMs) }
    }
    val bannedCount = remember(sortedCustomers) {
        sortedCustomers.count { it.isBanned }
    }

    val filteredCustomers = remember(sortedCustomers, searchQuery, filterMode, nowTickMs) {
        val byFilter = when (filterMode) {
            CustomerFilterMode.ALL, CustomerFilterMode.ONLINE_FIRST -> sortedCustomers
            CustomerFilterMode.NEW_TODAY -> sortedCustomers.filter { u ->
                val createdMs = u.effectiveCreatedAtMs().takeIf { it > 0L } ?: u.effectiveLastLoginMs()
                AdminNotificationHelper.isSameLocalDay(createdMs, nowTickMs)
            }
            CustomerFilterMode.BANNED_ONLY -> sortedCustomers.filter { it.isBanned }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byFilter
        else byFilter.filter { u ->
            u.effectiveName().lowercase().contains(q) ||
                u.phone.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.defaultDistrict.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Big KPI Stats Card (2 rows x 2 clickable filter cards)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(HarajBlueDark, HarajBlue)))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Group,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "إحصائيات العملاء والأعضاء",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = HarajPriceGreen
                        ) {
                            Text(
                                text = "مباشر",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Row 1: Total Customers + New Today
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = if (filterMode == CustomerFilterMode.ALL) 0.24f else 0.14f),
                            border = if (filterMode == CustomerFilterMode.ALL) BorderStroke(1.5.dp, Color(0xFFFFD166)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { filterMode = CustomerFilterMode.ALL }
                                .testTag("admin_total_customers_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Group,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD166),
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "$totalCustomers",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "إجمالي العملاء المسجلين",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    lineHeight = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = if (filterMode == CustomerFilterMode.NEW_TODAY) 0.24f else 0.14f),
                            border = if (filterMode == CustomerFilterMode.NEW_TODAY) BorderStroke(1.5.dp, Color(0xFF80ED99)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    filterMode = if (filterMode == CustomerFilterMode.NEW_TODAY) {
                                        CustomerFilterMode.ALL
                                    } else {
                                        CustomerFilterMode.NEW_TODAY
                                    }
                                }
                                .testTag("admin_new_today_customers_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    tint = Color(0xFF80ED99),
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "$newTodayCount",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "العملاء الجدد اليوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    lineHeight = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Row 2: Active Online Accounts + Banned Accounts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = if (filterMode == CustomerFilterMode.ONLINE_FIRST) 0.24f else 0.14f),
                            border = if (filterMode == CustomerFilterMode.ONLINE_FIRST) BorderStroke(1.5.dp, Color(0xFF4ADE80)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        filterMode = if (filterMode == CustomerFilterMode.ONLINE_FIRST) {
                                            CustomerFilterMode.ALL
                                        } else {
                                            CustomerFilterMode.ONLINE_FIRST
                                        }
                                    },
                                    onDoubleClick = { showActiveAccountsPopup = true }
                                )
                                .testTag("admin_active_customers_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF4ADE80))
                                    )
                                    Text(
                                        text = "أونلاين الآن",
                                        fontSize = 10.sp,
                                        color = Color(0xFFBBF7D0),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "$onlineCount",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "اضغط مرتين للعرض",
                                    fontSize = 9.5.sp,
                                    color = Color(0xFFDCFCE7).copy(alpha = 0.9f),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "الحسابات النشطة 🟢",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.94f),
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (filterMode == CustomerFilterMode.BANNED_ONLY) {
                                Color(0xFF991B1B).copy(alpha = 0.55f)
                            } else {
                                Color(0xFF7F1D1D).copy(alpha = 0.34f)
                            },
                            border = BorderStroke(
                                width = if (filterMode == CustomerFilterMode.BANNED_ONLY) 1.6.dp else 0.8.dp,
                                color = if (filterMode == CustomerFilterMode.BANNED_ONLY) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        filterMode = if (filterMode == CustomerFilterMode.BANNED_ONLY) {
                                            CustomerFilterMode.ALL
                                        } else {
                                            CustomerFilterMode.BANNED_ONLY
                                        }
                                    },
                                    onDoubleClick = { showBannedAccountsPopup = true }
                                )
                                .testTag("admin_banned_customers_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = null,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "$bannedCount",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "اضغط مرتين للعرض",
                                    fontSize = 9.5.sp,
                                    color = Color(0xFFFEE2E2).copy(alpha = 0.9f),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "الحسابات المحظورة 🚫",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFEE2E2),
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Notification permission banner for Android 13+ if not granted yet
        if (!hasNotificationPermission) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HarajPinnedSoft,
                    border = BorderStroke(1.dp, HarajPinnedAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = HarajPinnedAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تفعيل إشعارات الجوال للمالك",
                                style = MaterialTheme.typography.titleSmall,
                                color = HarajTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "اسمح بالإشعارات لتصلك رسالة فورية عند تسجيل أي عميل جديد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = HarajTextSecondary
                            )
                        }
                        Button(
                            onClick = onRequestNotificationPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajPinnedAmber,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_enable_notifications_button")
                        ) {
                            Text("تفعيل", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Manual Refresh Button Row
        item {
            OutlinedButton(
                onClick = onRefresh,
                enabled = !isRefreshing,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, HarajBlue),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = HarajBlue
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_manual_refresh_customers_button")
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = HarajBlue,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("جاري التحديث من الخادم...", fontWeight = FontWeight.Bold, maxLines = 1)
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = "تحديث يدوي", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تحديث يدوي", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // Live Entry Alerts Feed inside Customers Tab
        if (adminAlerts.isNotEmpty()) {
            val unreadCount = adminAlerts.count { it.isUnread }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(
                        width = if (unreadCount > 0) 1.2.dp else 0.8.dp,
                        color = if (unreadCount > 0) HarajPriceGreen else HarajDivider
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_customers_alerts_feed")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = HarajPriceGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "تنبيهات الدخول المباشرة (${adminAlerts.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = HarajTextPrimary
                                )
                            }
                            if (unreadCount > 0) {
                                TextButton(onClick = onMarkAllAlertsRead) {
                                    Text(
                                        text = "تحديد كمقروء ($unreadCount)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HarajBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        adminAlerts.take(6).forEach { alert ->
                            val phoneLabel = alert.phone.ifBlank { "غير مسجل" }
                            val isVerifAlert = alert.title.contains("توثيق") || alert.body.contains("توثيق")
                            val subtitleText = alert.body.ifBlank {
                                "الجوال: $phoneLabel${if (alert.email.isNotBlank()) " • ${alert.email}" else ""}"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isVerifAlert && alert.isUnread -> HarajPinnedSoft
                                    alert.isUnread -> HarajPriceGreenSoft.copy(alpha = 0.7f)
                                    else -> HarajBlueSoft.copy(alpha = 0.45f)
                                },
                                border = if (isVerifAlert && alert.isUnread) BorderStroke(1.dp, HarajPinnedAmber) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (isVerifAlert) alert.title else alert.customerName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = HarajTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (alert.isUnread) {
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = if (isVerifAlert) HarajPinnedAmber else Color(0xFFDC2626)
                                                ) {
                                                    Text(
                                                        text = if (isVerifAlert) "طلب توثيق" else "جديد",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = subtitleText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HarajTextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = alert.registeredAtText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HarajBlue,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("بحث بالاسم أو الجوال أو البريد...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = HarajTextSecondary) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = HarajBlue,
                    unfocusedBorderColor = HarajDivider
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_customers_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val listHeading = when (filterMode) {
                    CustomerFilterMode.ALL -> "قائمة العملاء (${filteredCustomers.size}) — المتصلون أولاً"
                    CustomerFilterMode.NEW_TODAY -> "العملاء الجدد اليوم (${filteredCustomers.size})"
                    CustomerFilterMode.ONLINE_FIRST -> "الحسابات النشطة (${onlineCount} متصل • ${(totalCustomers - onlineCount).coerceAtLeast(0)} غير متصل)"
                    CustomerFilterMode.BANNED_ONLY -> "الحسابات المحظورة (${filteredCustomers.size})"
                }
                Text(
                    text = listHeading,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (filterMode == CustomerFilterMode.BANNED_ONLY) Color(0xFFB91C1C) else HarajTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (filterMode != CustomerFilterMode.ALL) {
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { filterMode = CustomerFilterMode.ALL },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HarajBlue),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HarajBlueDark),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("admin_clear_customer_filter_button")
                    ) {
                        Text(
                            text = "عرض الكل",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (!isLoaded && filteredCustomers.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = HarajBlue)
                }
            }
        } else if (filteredCustomers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(0.7.dp, HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = null,
                            tint = HarajTextSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> "لا توجد نتائج مطابقة للبحث."
                                filterMode == CustomerFilterMode.BANNED_ONLY -> "لا توجد حسابات محظورة حالياً ✅"
                                filterMode == CustomerFilterMode.NEW_TODAY -> "لا يوجد عملاء جدد اليوم."
                                else -> "لا يوجد عملاء مسجلون بعد."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = HarajTextSecondary
                        )
                    }
                }
            }
        } else {
            items(filteredCustomers, key = { it.effectiveUid() }) { customer ->
                val matchedLocalSub = subscriptions.firstOrNull { sub ->
                    (sub.userId.isNotBlank() && sub.userId == customer.effectiveUid()) ||
                        (customer.email.isNotBlank() && sub.email == customer.email.trim().lowercase())
                }
                CustomerAdminCard(
                    customer = customer,
                    isOnlineNow = customer.isCurrentlyOnline(nowTickMs),
                    localSubscription = matchedLocalSub,
                    isBusy = isBusy,
                    onCall = { phone ->
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        runCatching { context.startActivity(intent) }.onFailure {
                            Toast.makeText(context, "تعذر فتح تطبيق الاتصال.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onWhatsApp = { phone, name ->
                        val international = toSaudiInternationalPhone(phone)
                        val msg = Uri.encode("السلام عليكم $name، معك إدارة حراج الأحساء.")
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$international?text=$msg"))
                        runCatching { context.startActivity(intent) }.onFailure {
                            Toast.makeText(context, "تعذر فتح واتساب.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onStartDirectChat = { onStartDirectChat(customer) },
                    onTopUpClick = { onTopUpCustomerClick(customer) },
                    onApproveVerification = { onApproveVerification(customer) },
                    onRevokeVerification = { onRevokeVerification(customer) },
                    onRestoreVerification = { onRestoreVerification(customer) },
                    onToggleBan = { onToggleBan(customer) },
                    onCardClick = { onCustomerClick(customer) }
                )
            }
        }
    }

    if (showActiveAccountsPopup) {
        ActiveAccountsPopupDialog(
            customers = customers,
            subscriptions = subscriptions,
            nowTickMs = nowTickMs,
            isBusy = isBusy,
            onToggleBan = onToggleBan,
            onCustomerClick = onCustomerClick,
            onDismiss = { showActiveAccountsPopup = false }
        )
    }

    if (showBannedAccountsPopup) {
        BannedAccountsPopupDialog(
            customers = customers,
            subscriptions = subscriptions,
            nowTickMs = nowTickMs,
            isBusy = isBusy,
            onToggleBan = onToggleBan,
            onCustomerClick = onCustomerClick,
            onDismiss = { showBannedAccountsPopup = false }
        )
    }
}

@Composable
private fun CustomerAdminCard(
    customer: UserProfile,
    isOnlineNow: Boolean = false,
    localSubscription: MerchantSubscription? = null,
    isBusy: Boolean = false,
    onCall: (String) -> Unit,
    onWhatsApp: (String, String) -> Unit,
    onStartDirectChat: () -> Unit,
    onTopUpClick: () -> Unit,
    onApproveVerification: () -> Unit = {},
    onRevokeVerification: () -> Unit = {},
    onRestoreVerification: () -> Unit = {},
    onToggleBan: () -> Unit = {},
    onCardClick: () -> Unit
) {
    val cleanName = customer.effectiveName()
    val cleanPhone = customer.phone.trim()
    val customerUid = customer.effectiveUid()
    val createdMs = customer.effectiveCreatedAtMs().takeIf { it > 0L } ?: customer.effectiveLastLoginMs()
    val isNewToday = AdminNotificationHelper.isSameLocalDay(createdMs)
    val isAdminAccount = HarajAdminConfig.isAdminEmail(customer.email)
    val isBanned = customer.isBanned

    val nowMs = System.currentTimeMillis()
    val isPending = !isBanned && (
        customer.isVerificationPending() ||
            (!customer.isVerificationApproved() && !customer.isVerificationRevoked() && localSubscription?.isPending() == true)
        )
    val isRevoked = !isBanned && (
        customer.isVerificationRevoked() ||
            (!customer.isVerificationApproved() && !customer.isVerificationPending() && localSubscription?.isRevoked() == true)
        )
    val isVerifiedCustomer = !isBanned && !isPending && !isRevoked &&
        (customer.effectiveVerified(nowMs) || localSubscription?.isActive(nowMs) == true)
    val requestedTier = customer.requestedSubscriptionTier()
        .takeIf { it != SubscriptionTier.NONE }
        ?: localSubscription?.tier?.takeIf { it != SubscriptionTier.NONE }
        ?: SubscriptionTier.SILVER
    val paidPoints = customer.verificationPaidPoints.takeIf { it > 0L }
        ?: localSubscription?.paidPoints?.takeIf { it > 0L }
        ?: requestedTier.pointsCost

    val cardTier = customer.effectiveSubscriptionTier(nowMs)
        .takeIf { it != SubscriptionTier.NONE }
        ?: localSubscription?.takeIf { it.isActive(nowMs) }?.tier
        ?: SubscriptionTier.NONE
    val cardExpiresAt = maxOf(
        customer.expiresAtMillis.takeIf { it > nowMs } ?: 0L,
        localSubscription?.takeIf { it.isActive(nowMs) }?.expiresAtMillis ?: 0L
    )

    val avatarBitmap = remember(customer.avatarData) {
        if (customer.avatarData.isNotBlank()) decodeBase64Bitmap(customer.avatarData) else null
    }

    val contactLine = "${cleanPhone.ifBlank { "بدون جوال" }} • ${customer.email.ifBlank { "بدون بريد" }}"

    val cardContainerColor = if (isBanned) Color(0xFFFEF2F2) else Color.White
    val cardBorder = BorderStroke(
        width = if (isBanned || isOnlineNow || isPending || isNewToday) 1.2.dp else 0.8.dp,
        color = when {
            isBanned -> Color(0xFFEF4444)
            isOnlineNow -> Color(0xFF22C55E).copy(alpha = 0.7f)
            isPending -> HarajPinnedAmber
            isNewToday -> HarajPriceGreen.copy(alpha = 0.65f)
            else -> HarajDivider
        }
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardContainerColor,
        border = cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onCardClick)
            .testTag("admin_customer_card_$customerUid")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Customer Identity + Online/Offline Presence Dot + Coins Badge + 1-line Phone & Email
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(40.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isBanned -> Color(0xFFFEE2E2)
                                    isNewToday -> HarajPriceGreenSoft
                                    else -> HarajBlueSoft
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap.asImageBitmap(),
                                contentDescription = cleanName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = cleanName.take(1),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isBanned -> Color(0xFFB91C1C)
                                    isNewToday -> HarajPriceGreen
                                    else -> HarajBlue
                                }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(if (isOnlineNow) Color(0xFF22C55E) else Color(0xFF9CA3AF))
                            .border(1.5.dp, Color.White, CircleShape)
                    )
                }

                Spacer(Modifier.width(8.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = cleanName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isBanned) Color(0xFF991B1B) else HarajTextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isVerifiedCustomer) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "عضو موثق",
                                tint = HarajPriceGreen,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isOnlineNow) Color(0xFFDCFCE7) else Color(0xFFF3F4F6)
                        ) {
                            Text(
                                text = if (isOnlineNow) "متصل الآن 🟢" else "غير متصل ⚫",
                                fontSize = 9.sp,
                                color = if (isOnlineNow) Color(0xFF15803D) else Color(0xFF6B7280),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        if (isBanned) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFFEE2E2),
                                border = BorderStroke(0.6.dp, Color(0xFFEF4444))
                            ) {
                                Text(
                                    text = "محظور 🚫",
                                    fontSize = 9.sp,
                                    color = Color(0xFFB91C1C),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        } else if (isPending) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = HarajPinnedSoft
                            ) {
                                Text(
                                    text = "مراجعة ⏳",
                                    fontSize = 9.sp,
                                    color = HarajPinnedAmber,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (customer.defaultDistrict.isNotBlank()) "$contactLine • ${customer.defaultDistrict}" else contactLine,
                        fontSize = 11.sp,
                        color = HarajTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = HarajPriceGreenSoft
                ) {
                    Text(
                        text = "${customer.effectivePoints()} 🪙",
                        fontSize = 11.5.sp,
                        color = Color(0xFF0B4F32),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }

            // Row 2: Compact Subscription Status/Countdown + 3 Circular Quick-Contact Icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    when {
                        isBanned -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFEE2E2)
                            ) {
                                Text(
                                    text = "ممنوع من الدخول والنشر 🚫",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFFB91C1C),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        isPending -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HarajPinnedSoft
                            ) {
                                Text(
                                    text = "طلب ${requestedTier.titleAr} • $paidPoints 🪙",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF92400E),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        isVerifiedCustomer && cardTier != SubscriptionTier.NONE && cardExpiresAt > nowMs -> {
                            SubscriptionCountdownCompact(
                                tier = cardTier,
                                expiresAtMillis = cardExpiresAt
                            )
                        }
                        isVerifiedCustomer -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HarajPriceGreenSoft
                            ) {
                                Text(
                                    text = "موثق ✓",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF0B4F32),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        isRevoked -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF1F5F9)
                            ) {
                                Text(
                                    text = "التوثيق موقوف",
                                    fontSize = 10.5.sp,
                                    color = HarajTextSecondary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF8FAFC)
                            ) {
                                Text(
                                    text = "عضو غير مشترك",
                                    fontSize = 10.5.sp,
                                    color = HarajTextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // 3 Small Circular Quick-Contact Icons (Call, WhatsApp, Chat)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hasPhone = cleanPhone.isNotBlank()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (hasPhone) HarajBlueSoft else Color(0xFFF1F5F9))
                            .clickable(enabled = hasPhone) { onCall(cleanPhone) }
                            .testTag("admin_call_customer_$customerUid"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "اتصال",
                            tint = if (hasPhone) HarajBlue else HarajTextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (hasPhone) Color(0xFFE6F9ED) else Color(0xFFF1F5F9))
                            .clickable(enabled = hasPhone) { onWhatsApp(cleanPhone, cleanName) }
                            .testTag("admin_wa_customer_$customerUid"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = "واتساب",
                            tint = if (hasPhone) HarajWhatsApp else HarajTextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(HarajPriceGreenSoft)
                            .clickable { onStartDirectChat() }
                            .testTag("admin_chat_customer_$customerUid"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = "مراسلة",
                            tint = Color(0xFF0B4F32),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Row 3: Unified 36dp Admin Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val verifyActionLabel = when {
                    isPending -> "اعتماد ✅"
                    isVerifiedCustomer -> "إيقاف ✓"
                    else -> "توثيق ✓"
                }
                val verifyActionTag = when {
                    isPending -> "admin_approve_verif_$customerUid"
                    isVerifiedCustomer -> "admin_revoke_verif_$customerUid"
                    else -> "admin_restore_verif_$customerUid"
                }
                Button(
                    onClick = {
                        when {
                            isPending -> onApproveVerification()
                            isVerifiedCustomer -> onRevokeVerification()
                            else -> onRestoreVerification()
                        }
                    },
                    enabled = !isBusy && !isBanned,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVerifiedCustomer) HarajBlueSoft else HarajPriceGreenSoft,
                        contentColor = if (isVerifiedCustomer) HarajBlueDark else Color(0xFF0B4F32),
                        disabledContainerColor = Color(0xFFF1F5F9),
                        disabledContentColor = HarajTextSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag(verifyActionTag)
                ) {
                    Text(
                        text = verifyActionLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onRestoreVerification,
                    enabled = !isBusy && !isBanned,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(0.8.dp, if (isBanned) HarajDivider else HarajBlue.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = HarajBlueDark,
                        disabledContentColor = HarajTextSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("admin_renew_verif_$customerUid")
                ) {
                    Text(
                        text = "تجديد 30ي",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onTopUpClick,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(0.8.dp, HarajPriceGreen.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0B4F32)),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("admin_topup_customer_$customerUid")
                ) {
                    Text(
                        text = "شحن 🪙",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onToggleBan,
                    enabled = !isBusy && !isAdminAccount,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBanned) HarajPriceGreen else Color(0xFFFEE2E2),
                        contentColor = if (isBanned) Color.White else Color(0xFFB91C1C),
                        disabledContainerColor = Color(0xFFF1F5F9),
                        disabledContentColor = HarajTextSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("admin_ban_customer_$customerUid")
                ) {
                    Text(
                        text = if (isBanned) "فك الحظر ✅" else "حظر 🚫",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun toSaudiInternationalPhone(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    return when {
        digits.startsWith("966") -> digits
        digits.startsWith("05") && digits.length >= 10 -> "966" + digits.drop(1)
        digits.startsWith("5") && digits.length == 9 -> "966$digits"
        else -> digits
    }
}
