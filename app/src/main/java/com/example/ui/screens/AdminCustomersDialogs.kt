package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.MerchantSubscription
import com.example.data.HarajAdminConfig
import com.example.data.UserProfile
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ActiveAccountsPopupDialog(
    customers: List<UserProfile>,
    subscriptions: List<MerchantSubscription>,
    nowTickMs: Long,
    isBusy: Boolean,
    onToggleBan: (UserProfile) -> Unit,
    onCustomerClick: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val nonBanned = remember(customers) {
        customers.filter { !it.isBanned }
    }
    val onlineUsers = remember(nonBanned, nowTickMs) {
        nonBanned
            .filter { it.isCurrentlyOnline(nowTickMs) }
            .sortedByDescending { it.effectiveLastSeenMs() }
    }
    val offlineUsers = remember(nonBanned, nowTickMs) {
        nonBanned
            .filterNot { it.isCurrentlyOnline(nowTickMs) }
            .sortedByDescending { it.effectiveLastSeenMs() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = HarajBackground,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f)
                .testTag("active_accounts_popup_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(HarajBlueDark, HarajPriceGreen)))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "الحسابات النشطة 🟢",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${onlineUsers.size} متصل الآن • ${offlineUsers.size} غير متصل",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFDCFCE7),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("active_popup_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "header_online") {
                        PopupSectionHeader(
                            title = "المتصلون الآن 🟢 (${onlineUsers.size})",
                            backgroundColor = Color(0xFFDCFCE7),
                            textColor = Color(0xFF15803D)
                        )
                    }

                    if (onlineUsers.isEmpty()) {
                        item(key = "empty_online") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(0.6.dp, HarajDivider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "لا يوجد عملاء متصلون الآن.",
                                    fontSize = 11.5.sp,
                                    color = HarajTextSecondary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    } else {
                        items(onlineUsers, key = { "popup_online_${it.effectiveUid()}" }) { customer ->
                            PopupCustomerRow(
                                customer = customer,
                                subscriptions = subscriptions,
                                isOnlineNow = true,
                                isBannedMode = false,
                                nowTickMs = nowTickMs,
                                isBusy = isBusy,
                                onToggleBan = { onToggleBan(customer) },
                                onRowClick = {
                                    onDismiss()
                                    onCustomerClick(customer)
                                }
                            )
                        }
                    }

                    item(key = "header_offline") {
                        PopupSectionHeader(
                            title = "غير المتصلين ⚫ (${offlineUsers.size})",
                            backgroundColor = Color(0xFFF1F5F9),
                            textColor = Color(0xFF475569),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    if (offlineUsers.isEmpty()) {
                        item(key = "empty_offline") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(0.6.dp, HarajDivider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "لا يوجد عملاء غير متصلين.",
                                    fontSize = 11.5.sp,
                                    color = HarajTextSecondary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    } else {
                        items(offlineUsers, key = { "popup_offline_${it.effectiveUid()}" }) { customer ->
                            PopupCustomerRow(
                                customer = customer,
                                subscriptions = subscriptions,
                                isOnlineNow = false,
                                isBannedMode = false,
                                nowTickMs = nowTickMs,
                                isBusy = isBusy,
                                onToggleBan = { onToggleBan(customer) },
                                onRowClick = {
                                    onDismiss()
                                    onCustomerClick(customer)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BannedAccountsPopupDialog(
    customers: List<UserProfile>,
    subscriptions: List<MerchantSubscription>,
    nowTickMs: Long,
    isBusy: Boolean,
    onToggleBan: (UserProfile) -> Unit,
    onCustomerClick: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val bannedUsers = remember(customers) {
        customers
            .filter { it.isBanned }
            .sortedByDescending { it.effectiveBanOrLastSeenMs() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = HarajBackground,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f)
                .testTag("banned_accounts_popup_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF7F1D1D), Color(0xFFB91C1C))))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "الحسابات المحظورة 🚫",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${bannedUsers.size} حساب محظور من الدخول والنشر",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFEE2E2),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("banned_popup_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                if (bannedUsers.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = HarajPriceGreen,
                            modifier = Modifier.size(52.dp)
                        )
                        Text(
                            text = "لا توجد حسابات محظورة حالياً ✅",
                            style = MaterialTheme.typography.titleSmall,
                            color = HarajTextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        Text(
                            text = "جميع الحسابات المسجلة نشطة وتعمل بشكل طبيعي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajTextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(bannedUsers, key = { "popup_banned_${it.effectiveUid()}" }) { customer ->
                            PopupCustomerRow(
                                customer = customer,
                                subscriptions = subscriptions,
                                isOnlineNow = false,
                                isBannedMode = true,
                                nowTickMs = nowTickMs,
                                isBusy = isBusy,
                                onToggleBan = { onToggleBan(customer) },
                                onRowClick = {
                                    onDismiss()
                                    onCustomerClick(customer)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupSectionHeader(
    title: String,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = backgroundColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PopupCustomerRow(
    customer: UserProfile,
    subscriptions: List<MerchantSubscription>,
    isOnlineNow: Boolean,
    isBannedMode: Boolean,
    nowTickMs: Long,
    isBusy: Boolean,
    onToggleBan: () -> Unit,
    onRowClick: () -> Unit
) {
    val cleanName = customer.effectiveName()
    val cleanUid = customer.effectiveUid()
    val cleanEmail = customer.email.trim().ifBlank { "بدون بريد" }
    val cleanPhone = customer.phone.trim().ifBlank { "بدون جوال" }
    val isAdminAccount = HarajAdminConfig.isAdminEmail(customer.email)

    val matchedLocalSub = subscriptions.firstOrNull { sub ->
        (sub.userId.isNotBlank() && sub.userId == cleanUid) ||
            (customer.email.isNotBlank() && sub.email == customer.email.trim().lowercase())
    }
    val isVerifiedCustomer = if (isBannedMode) {
        customer.verified || customer.isVerified || customer.isVerificationApproved()
    } else {
        !customer.isVerificationPending() &&
            !customer.isVerificationRevoked() &&
            (customer.effectiveVerified(nowTickMs) || matchedLocalSub?.isActive(nowTickMs) == true)
    }

    val avatarBitmap = remember(customer.avatarData) {
        if (customer.avatarData.isNotBlank()) decodeBase64Bitmap(customer.avatarData) else null
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isBannedMode) Color(0xFFFEF2F2) else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isBannedMode -> Color(0xFFFCA5A5)
                isOnlineNow -> Color(0xFF4ADE80)
                else -> HarajDivider
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onRowClick)
            .testTag("popup_customer_row_$cleanUid")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(36.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isBannedMode) Color(0xFFFEE2E2) else HarajBlueSoft),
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
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBannedMode) Color(0xFFB91C1C) else HarajBlue
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(
                            when {
                                isBannedMode -> Color(0xFFEF4444)
                                isOnlineNow -> Color(0xFF22C55E)
                                else -> Color(0xFF9CA3AF)
                            }
                        )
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
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isBannedMode) Color(0xFF991B1B) else HarajTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isVerifiedCustomer) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "عضو موثق",
                            tint = HarajPriceGreen,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Text(
                    text = "$cleanEmail • $cleanPhone",
                    fontSize = 10.5.sp,
                    color = HarajTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val statusText = when {
                    isBannedMode -> "وقت الحظر/الظهور: ${formatDateTimeMinuteArabic(customer.effectiveBanOrLastSeenMs())}"
                    isOnlineNow -> "متصل الآن 🟢"
                    else -> "آخر ظهور: ${formatDateTimeMinuteArabic(customer.effectiveLastSeenMs())}"
                }
                val statusColor = when {
                    isBannedMode -> Color(0xFFB91C1C)
                    isOnlineNow -> Color(0xFF15803D)
                    else -> Color(0xFF6B7280)
                }
                Text(
                    text = statusText,
                    fontSize = 10.sp,
                    fontWeight = if (isOnlineNow) FontWeight.Bold else FontWeight.Medium,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(6.dp))

            val canAction = !isBusy && (isBannedMode || !isAdminAccount)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(enabled = canAction, onClick = onToggleBan)
                    .testTag(
                        if (isBannedMode) "popup_unban_customer_$cleanUid"
                        else "popup_ban_customer_$cleanUid"
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = when {
                        isBannedMode -> HarajPriceGreen
                        !canAction -> Color(0xFFF1F5F9)
                        else -> Color(0xFFFEE2E2)
                    },
                    border = if (isBannedMode) null else BorderStroke(
                        0.7.dp,
                        if (canAction) Color(0xFFFCA5A5) else HarajDivider
                    )
                ) {
                    Text(
                        text = when {
                            isBannedMode -> "فك الحظر ✅"
                            isAdminAccount -> "إدارة"
                            else -> "حظر 🚫"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isBannedMode -> Color.White
                            !canAction -> HarajTextSecondary
                            else -> Color(0xFFB91C1C)
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

private fun formatDateTimeMinuteArabic(millis: Long): String {
    if (millis <= 0L) return "غير محدد"
    val fmt = SimpleDateFormat("yyyy/MM/dd • hh:mm a", Locale.US)
    return fmt.format(Date(millis))
        .replace("AM", "ص")
        .replace("PM", "م")
}
