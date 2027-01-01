package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AdminCustomerAlert
import com.example.core.AdminNotificationHelper
import com.example.core.MerchantSubscription
import com.example.core.SubscriptionTier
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
    onRestoreVerification: (UserProfile) -> Unit = {}
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val sortedCustomers = remember(customers, subscriptions) {
        customers.sortedWith(
            compareByDescending<UserProfile> { customer ->
                val localSub = subscriptions.firstOrNull { sub ->
                    (sub.userId.isNotBlank() && sub.userId == customer.effectiveUid()) ||
                        (customer.email.isNotBlank() && sub.email == customer.email.trim().lowercase())
                }
                customer.isVerificationPending() ||
                    (!customer.isVerificationApproved() && !customer.isVerificationRevoked() && localSub?.isPending() == true)
            }.thenByDescending { it.effectiveLastLoginMs() }
        )
    }

    val totalCustomers = sortedCustomers.size
    val newTodayCount = remember(sortedCustomers) {
        val now = System.currentTimeMillis()
        sortedCustomers.count { u ->
            val createdMs = u.effectiveCreatedAtMs().takeIf { it > 0L } ?: u.effectiveLastLoginMs()
            AdminNotificationHelper.isSameLocalDay(createdMs, now)
        }
    }

    val filteredCustomers = remember(sortedCustomers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) sortedCustomers
        else sortedCustomers.filter { u ->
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
        // Big KPI Stats Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(HarajBlueDark, HarajBlue)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Group,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_total_customers_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Group,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD166),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "$totalCustomers",
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "إجمالي عدد العملاء المسجلين",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_new_today_customers_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    tint = Color(0xFF80ED99),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "$newTodayCount",
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "العملاء الجدد اليوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    lineHeight = 15.sp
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
                    Text("تحديث يدوي 🔄", fontWeight = FontWeight.Bold, maxLines = 1)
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
            Text(
                text = "قائمة العملاء (${filteredCustomers.size}) — حسب آخر دخول",
                style = MaterialTheme.typography.titleSmall,
                color = HarajTextPrimary,
                fontWeight = FontWeight.Bold
            )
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
                            text = if (searchQuery.isBlank()) "لا يوجد عملاء مسجلون بعد."
                            else "لا توجد نتائج مطابقة للبحث.",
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
                    onTopUpClick = { onTopUpCustomerClick(customer) },
                    onApproveVerification = { onApproveVerification(customer) },
                    onRevokeVerification = { onRevokeVerification(customer) },
                    onRestoreVerification = { onRestoreVerification(customer) },
                    onCardClick = { onCustomerClick(customer) }
                )
            }
        }
    }
}

@Composable
private fun CustomerAdminCard(
    customer: UserProfile,
    localSubscription: MerchantSubscription? = null,
    isBusy: Boolean = false,
    onCall: (String) -> Unit,
    onWhatsApp: (String, String) -> Unit,
    onTopUpClick: () -> Unit,
    onApproveVerification: () -> Unit = {},
    onRevokeVerification: () -> Unit = {},
    onRestoreVerification: () -> Unit = {},
    onCardClick: () -> Unit
) {
    val cleanName = customer.effectiveName()
    val cleanPhone = customer.phone.trim()
    val customerUid = customer.effectiveUid()
    val createdMs = customer.effectiveCreatedAtMs().takeIf { it > 0L } ?: customer.effectiveLastLoginMs()
    val lastLoginMs = customer.effectiveLastLoginMs()
    val isNewToday = AdminNotificationHelper.isSameLocalDay(createdMs)
    val lastLoginText = if (lastLoginMs > 0L) {
        AdminNotificationHelper.formatDateTime(lastLoginMs)
    } else {
        "غير متوفر"
    }

    val nowMs = System.currentTimeMillis()
    val isPending = customer.isVerificationPending() ||
        (!customer.isVerificationApproved() && !customer.isVerificationRevoked() && localSubscription?.isPending() == true)
    val isRevoked = customer.isVerificationRevoked() ||
        (!customer.isVerificationApproved() && !customer.isVerificationPending() && localSubscription?.isRevoked() == true)
    val isVerifiedCustomer = !isPending && !isRevoked &&
        (customer.effectiveVerified(nowMs) || localSubscription?.isActive(nowMs) == true)
    val requestedTier = customer.requestedSubscriptionTier()
        .takeIf { it != SubscriptionTier.NONE }
        ?: localSubscription?.tier?.takeIf { it != SubscriptionTier.NONE }
        ?: SubscriptionTier.SILVER
    val paidPoints = customer.verificationPaidPoints.takeIf { it > 0L }
        ?: localSubscription?.paidPoints?.takeIf { it > 0L }
        ?: requestedTier.pointsCost

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(
            width = if (isPending || isNewToday) 1.4.dp else 0.8.dp,
            color = when {
                isPending -> HarajPinnedAmber
                isNewToday -> HarajPriceGreen.copy(alpha = 0.65f)
                else -> HarajDivider
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onCardClick)
            .testTag("admin_customer_card_$customerUid")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row: Avatar + Name + Points pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isNewToday) HarajPriceGreenSoft else HarajBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cleanName.take(1),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isNewToday) HarajPriceGreen else HarajBlue
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = cleanName,
                            style = MaterialTheme.typography.titleSmall,
                            color = HarajTextPrimary,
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
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        if (isPending) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = HarajPinnedSoft
                            ) {
                                Text(
                                    text = "قيد المراجعة ⏳",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajPinnedAmber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (isRevoked) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = "موقوف 🚫",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isNewToday) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = HarajPriceGreenSoft
                            ) {
                                Text(
                                    text = "جديد اليوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajPriceGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (customer.defaultDistrict.isNotBlank()) {
                        Text(
                            text = "الأحساء - ${customer.defaultDistrict}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HarajTextSecondary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = HarajPriceGreenSoft
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = HarajPriceGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${customer.effectivePoints()} عملة 🪙",
                            style = MaterialTheme.typography.labelMedium,
                            color = HarajPriceGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            HorizontalDivider(color = HarajDivider, thickness = 0.6.dp)

            // Contact & Timestamp Details
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Phone, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (cleanPhone.isNotBlank()) cleanPhone else "رقم الجوال غير مسجل",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cleanPhone.isNotBlank()) HarajTextPrimary else HarajTextSecondary,
                        fontWeight = if (cleanPhone.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null, tint = HarajTextSecondary, modifier = Modifier.size(15.dp))
                    Text(
                        text = customer.email.ifBlank { "بدون بريد إلكتروني" },
                        style = MaterialTheme.typography.bodySmall,
                        color = HarajTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = HarajPinnedAmber, modifier = Modifier.size(15.dp))
                    Text(
                        text = "آخر دخول: $lastLoginText • اضغط لفتح الملف والمراسلة",
                        style = MaterialTheme.typography.labelSmall,
                        color = HarajTextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            val nowBannerMs = System.currentTimeMillis()
            val cardTier = customer.effectiveSubscriptionTier(nowBannerMs)
                .takeIf { it != SubscriptionTier.NONE }
                ?: localSubscription?.takeIf { it.isActive(nowBannerMs) }?.tier
                ?: SubscriptionTier.NONE
            val cardExpiresAt = maxOf(
                customer.expiresAtMillis.takeIf { it > nowBannerMs } ?: 0L,
                localSubscription?.takeIf { it.isActive(nowBannerMs) }?.expiresAtMillis ?: 0L
            )
            if (isPending) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HarajPinnedSoft,
                    border = BorderStroke(1.dp, HarajPinnedAmber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "طلب توثيق واشتراك جديد • ${requestedTier.titleAr}",
                            style = MaterialTheme.typography.labelLarge,
                            color = HarajTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تم خصم وسداد $paidPoints عملة ذهبية من محفظة العميل ✅ بانتظار اعتمادك.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0B4F32),
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onApproveVerification,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HarajPriceGreen,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("admin_approve_verif_$customerUid")
                            ) {
                                Text("اعتماد وتفعيل التوثيق ✅", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onRevokeVerification,
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("admin_reject_verif_$customerUid")
                            ) {
                                Text("استبعاد 🚫", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            } else if (isVerifiedCustomer) {
                if (cardTier != SubscriptionTier.NONE && cardExpiresAt > nowBannerMs) {
                    SubscriptionCountdownCompact(
                        tier = cardTier,
                        expiresAtMillis = cardExpiresAt
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRevokeVerification,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_revoke_verif_$customerUid")
                    ) {
                        Text("استبعاد / إيقاف التوثيق 🚫", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onRestoreVerification,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, HarajPriceGreen),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HarajPriceGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .testTag("admin_renew_verif_$customerUid")
                    ) {
                        Text("تجديد 30 ي 🔄", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onRestoreVerification,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, HarajPriceGreen),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HarajPriceGreenSoft.copy(alpha = 0.45f),
                        contentColor = Color(0xFF0B4F32)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_restore_verif_$customerUid")
                ) {
                    Text(
                        text = if (isRevoked) "إرجاع / تجديد التوثيق 🔄" else "تفعيل التوثيق 30 يوماً ✅",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            // Quick Call, WhatsApp & Top-Up Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onCall(cleanPhone) },
                    enabled = cleanPhone.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HarajBlue,
                        contentColor = Color.White,
                        disabledContainerColor = HarajDivider,
                        disabledContentColor = HarajTextSecondary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_call_customer_$customerUid")
                ) {
                    Icon(Icons.Filled.Call, contentDescription = "اتصال", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("اتصال", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                Button(
                    onClick = { onWhatsApp(cleanPhone, cleanName) },
                    enabled = cleanPhone.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HarajWhatsApp,
                        contentColor = Color.White,
                        disabledContainerColor = HarajDivider,
                        disabledContentColor = HarajTextSecondary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_wa_customer_$customerUid")
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = "واتساب", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("واتساب", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onTopUpClick,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HarajPriceGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HarajPriceGreen),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_topup_customer_$customerUid")
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = "شحن", modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("شحن", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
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
