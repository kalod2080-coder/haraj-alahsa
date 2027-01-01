package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.AdminNotificationHelper
import com.example.core.MerchantSubscription
import com.example.core.SubscriptionTier
import com.example.data.HarajAdminConfig
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.UserProfile
import com.example.ui.components.SubscriptionCountdownBanner
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary
import com.example.ui.theme.HarajWhatsApp

@Composable
fun AdminCustomerProfileScreen(
    customer: UserProfile,
    allListings: List<Listing>,
    isBusy: Boolean,
    localSubscription: MerchantSubscription? = null,
    onBack: () -> Unit,
    onStartInAppChat: (UserProfile) -> Unit,
    onTopUpCustomer: (UserProfile) -> Unit,
    onApproveVerification: (UserProfile) -> Unit = {},
    onRevokeVerification: (UserProfile) -> Unit = {},
    onRestoreVerification: (UserProfile) -> Unit = {},
    onToggleBan: (UserProfile) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val customerUid = customer.effectiveUid()
    val cleanName = customer.effectiveName()
    val cleanPhone = customer.phone.trim()
    val cleanEmail = customer.email.trim()
    val lastLoginMs = customer.effectiveLastLoginMs()
    val createdMs = customer.effectiveCreatedAtMs().takeIf { it > 0L } ?: lastLoginMs
    val lastLoginLabel = if (lastLoginMs > 0L) AdminNotificationHelper.formatDateTime(lastLoginMs) else "غير متوفر"
    val createdLabel = if (createdMs > 0L) AdminNotificationHelper.formatDateTime(createdMs) else "غير متوفر"

    val nowMs = System.currentTimeMillis()
    val isPending = customer.isVerificationPending() ||
        (!customer.isVerificationApproved() && !customer.isVerificationRevoked() && localSubscription?.isPending() == true)
    val isRevoked = customer.isVerificationRevoked() ||
        (!customer.isVerificationApproved() && !customer.isVerificationPending() && localSubscription?.isRevoked() == true)
    val isCustomerVerified = !isPending && !isRevoked &&
        (customer.effectiveVerified(nowMs) || localSubscription?.isActive(nowMs) == true)
    val requestedTier = customer.requestedSubscriptionTier()
        .takeIf { it != SubscriptionTier.NONE }
        ?: localSubscription?.tier?.takeIf { it != SubscriptionTier.NONE }
        ?: SubscriptionTier.SILVER
    val paidPoints = customer.verificationPaidPoints.takeIf { it > 0L }
        ?: localSubscription?.paidPoints?.takeIf { it > 0L }
        ?: requestedTier.pointsCost

    val customerListings = remember(allListings, customerUid) {
        allListings.filter { it.userId == customerUid }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("admin_customer_profile_back")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ملف العميل وإدارته",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = cleanName,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            // Identity Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(HarajBlueDark, HarajBlue)))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cleanName.take(1),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = cleanName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isCustomerVerified) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "عضو موثق",
                                        tint = Color(0xFF4ADE80),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "الأحساء - ${customer.defaultDistrict.ifBlank { "الهفوف" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HarajPriceGreen
                            ) {
                                Text(
                                    text = "رصيد المحفظة: 🪙 ${customer.effectivePoints()} عملة ذهبية",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (customer.isBanned) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFEE2E2)
                                ) {
                                    Text(
                                        text = "حساب محظور 🚫",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFB91C1C),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live VIP Subscription Countdown Banner (when subscribed & approved)
            item {
                val activeTier = if (isPending || isRevoked) {
                    SubscriptionTier.NONE
                } else {
                    customer.effectiveSubscriptionTier(nowMs)
                        .takeIf { it != SubscriptionTier.NONE }
                        ?: localSubscription?.takeIf { it.isActive(nowMs) }?.tier
                        ?: SubscriptionTier.NONE
                }
                val activeExpiresAt = if (isPending || isRevoked) {
                    0L
                } else {
                    maxOf(
                        customer.expiresAtMillis.takeIf { it > nowMs } ?: 0L,
                        localSubscription?.takeIf { it.isActive(nowMs) }?.expiresAtMillis ?: 0L
                    )
                }
                if (activeTier != SubscriptionTier.NONE && activeExpiresAt > nowMs) {
                    SubscriptionCountdownBanner(
                        tier = activeTier,
                        expiresAtMillis = activeExpiresAt,
                        onExpired = {}
                    )
                }
            }

            // Owner Verification & Subscription Approval / Revoke / Restore Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(
                        width = if (isPending) 1.5.dp else 0.9.dp,
                        color = when {
                            isPending -> HarajPinnedAmber
                            isCustomerVerified -> HarajPriceGreen
                            isRevoked -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                            else -> HarajDivider
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = when {
                                    isPending -> HarajPinnedAmber
                                    isCustomerVerified -> HarajPriceGreen
                                    else -> HarajTextSecondary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "إدارة التوثيق واشتراك التاجر",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HarajTextPrimary
                            )
                        }

                        when {
                            isPending -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = com.example.ui.theme.HarajPinnedSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "طلب توثيق بانتظار اعتماد الإدارة ⏳ (${requestedTier.titleAr})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = HarajTextPrimary
                                        )
                                        Text(
                                            text = "تم خصم وسداد $paidPoints عملة ذهبية من محفظة العميل ✅. اضغط اعتماد لتفعيل الشارة الخضراء وبدء العداد التنازلي (30 يوماً).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF0B4F32)
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onApproveVerification(customer) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HarajPriceGreen,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("admin_profile_approve_verif")
                                ) {
                                    Text("اعتماد وتفعيل التوثيق ✅", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onRevokeVerification(customer) },
                                    enabled = !isBusy,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_profile_reject_verif")
                                ) {
                                    Text("استبعاد / إيقاف التوثيق 🚫", fontWeight = FontWeight.Bold)
                                }
                            }
                            isCustomerVerified -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = HarajPriceGreenSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "الشارة الخضراء ✓ مفعّلة حالياً في حساب العميل وجميع إعلاناته.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0B4F32),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onRevokeVerification(customer) },
                                        enabled = !isBusy,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("admin_profile_revoke_verif")
                                    ) {
                                        Text("استبعاد / إيقاف التوثيق 🚫", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                    }
                                    Button(
                                        onClick = { onRestoreVerification(customer) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HarajPriceGreen,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .height(48.dp)
                                            .testTag("admin_profile_renew_verif")
                                    ) {
                                        Text("إرجاع / تجديد التوثيق 🔄", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                            }
                            else -> {
                                if (isRevoked) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "التوثيق موقوف أو مستبعد حالياً من قِبل الإدارة 🚫",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "هذا العميل لا يحمل شارة التوثيق حالياً. يمكنك تفعيل التوثيق والعداد التنازلي لمدة 30 يوماً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HarajTextSecondary
                                    )
                                }
                                Button(
                                    onClick = { onRestoreVerification(customer) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HarajPriceGreen,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("admin_profile_restore_verif")
                                ) {
                                    Text("إرجاع / تجديد التوثيق 🔄", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 3 Direct Communication Actions
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "التواصل المباشر مع العميل",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HarajTextPrimary
                        )

                        Button(
                            onClick = { onStartInAppChat(customer) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_profile_in_app_chat_button")
                        ) {
                            Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "مراسلة داخل التطبيق 💬",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                                    runCatching { context.startActivity(intent) }.onFailure {
                                        Toast.makeText(context, "تعذر فتح تطبيق الاتصال.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = cleanPhone.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HarajBlue,
                                    contentColor = Color.White,
                                    disabledContainerColor = HarajDivider
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_profile_call_button")
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اتصال مباشر 📞", fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    val digits = cleanPhone.filter { it.isDigit() }
                                    val intl = when {
                                        digits.startsWith("966") -> digits
                                        digits.startsWith("05") && digits.length >= 10 -> "966" + digits.drop(1)
                                        digits.startsWith("5") && digits.length == 9 -> "966$digits"
                                        else -> digits
                                    }
                                    val msg = Uri.encode("السلام عليكم $cleanName، معك إدارة حراج الأحساء.")
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$intl?text=$msg"))
                                    runCatching { context.startActivity(intent) }.onFailure {
                                        Toast.makeText(context, "تعذر فتح واتساب.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = cleanPhone.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HarajWhatsApp,
                                    contentColor = Color.White,
                                    disabledContainerColor = HarajDivider
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_profile_whatsapp_button")
                            ) {
                                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("واتساب 🟢", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = { onTopUpCustomer(customer) },
                            border = BorderStroke(1.dp, HarajBlue),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HarajBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_profile_topup_button")
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("شحن أو تعديل العملات الذهبية للمحفظة 🪙", fontWeight = FontWeight.Bold)
                        }

                        if (!HarajAdminConfig.isAdminEmail(customer.email)) {
                            Button(
                                onClick = { onToggleBan(customer) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (customer.isBanned) HarajPriceGreenSoft else Color(0xFFFEE2E2),
                                    contentColor = if (customer.isBanned) Color(0xFF0B4F32) else Color(0xFFB91C1C)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_profile_ban_button")
                            ) {
                                Text(
                                    text = if (customer.isBanned) "فك حظر الحساب وإعادته للخدمة ✅" else "حظر الحساب ومنعه من الدخول والنشر 🚫",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Customer Account Information Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "بيانات الحساب الكاملة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HarajTextPrimary
                        )
                        CustomerInfoRow(Icons.Filled.Phone, HarajBlue, "رقم الجوال", cleanPhone.ifBlank { "غير مسجل" })
                        HorizontalDivider(color = HarajDivider, thickness = 0.6.dp)
                        CustomerInfoRow(Icons.Filled.Email, HarajTextSecondary, "البريد الإلكتروني", cleanEmail.ifBlank { "غير مسجل" })
                        HorizontalDivider(color = HarajDivider, thickness = 0.6.dp)
                        CustomerInfoRow(Icons.Filled.LocationOn, HarajPriceGreen, "الحي الافتراضي", customer.defaultDistrict.ifBlank { "الهفوف" })
                        HorizontalDivider(color = HarajDivider, thickness = 0.6.dp)
                        CustomerInfoRow(Icons.Filled.Schedule, HarajPinnedAmber, "آخر تسجيل دخول", lastLoginLabel)
                        HorizontalDivider(color = HarajDivider, thickness = 0.6.dp)
                        CustomerInfoRow(Icons.Filled.Schedule, HarajTextSecondary, "تاريخ الانضمام", createdLabel)
                    }
                }
            }

            // Customer Listings Section
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(20.dp))
                    Text(
                        text = "إعلانات العميل (${customerListings.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = HarajTextPrimary
                    )
                }
            }

            if (customerListings.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(0.7.dp, HarajDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "لم ينشر هذا العميل أي إعلانات بعد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HarajTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(customerListings, key = { it.id }) { item ->
                    val imgRes = HarajConstants.drawableForKey(item.imageKey)
                    val preview = if (LocalInspectionMode.current) painterResource(imgRes) else null
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(0.7.dp, HarajDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = imgRes,
                                contentDescription = item.title,
                                placeholder = preview,
                                error = preview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = HarajTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.category} • ${item.district} • #${item.effectiveSerialNumber()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajTextSecondary
                                )
                                Text(
                                    text = HarajConstants.formatPriceSar(item.price),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HarajPriceGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (item.status == "sold") HarajBlueSoft else HarajPriceGreenSoft
                            ) {
                                Text(
                                    text = if (item.status == "sold") "مباع" else "نشط",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.status == "sold") HarajBlue else HarajPriceGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = HarajTextSecondary
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = HarajTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
