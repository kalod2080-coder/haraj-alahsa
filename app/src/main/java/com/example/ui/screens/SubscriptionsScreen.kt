package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SubscriptionTier
import com.example.ui.components.HarajPriceWithRiyal
import com.example.ui.components.SaudiRiyalIcon
import com.example.ui.components.SubscriptionCountdownBanner
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary

@Composable
fun SubscriptionsScreen(
    currentTier: SubscriptionTier,
    userDisplayName: String,
    userEmail: String?,
    walletPoints: Long = 0L,
    expiresAtMillis: Long = 0L,
    verificationStatus: String = "none",
    requestedTier: SubscriptionTier = SubscriptionTier.NONE,
    isGuest: Boolean = false,
    isBusy: Boolean = false,
    onRequireAuth: (String) -> Unit = {},
    onSubscribeWithPoints: (SubscriptionTier) -> Unit = {},
    onSubscribeWithCard: (SubscriptionTier) -> Unit = {},
    onOpenBannerBooking: () -> Unit = {},
    onOpenWalletRecharge: () -> Unit = {},
    onSubscriptionExpired: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var pendingConfirmTier by remember { mutableStateOf<SubscriptionTier?>(null) }
    var insufficientTier by remember { mutableStateOf<SubscriptionTier?>(null) }

    val tiers = listOf(
        SubscriptionTier.SILVER,
        SubscriptionTier.GOLD,
        SubscriptionTier.SHOWROOM
    )

    val confirmTier = pendingConfirmTier
    if (confirmTier != null) {
        AlertDialog(
            onDismissRequest = { pendingConfirmTier = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = HarajPriceGreen)
                    Text("تأكيد طلب التوثيق والاشتراك", fontWeight = FontWeight.Bold, color = HarajTextPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "هل تريد طلب «${confirmTier.titleAr}» لمدة 30 يوماً؟",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = HarajTextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HarajPriceGreenSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "• الخصم الفوري: ${confirmTier.pointsCost} عملة ذهبية من محفظتك",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF0B4F32),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• رصيدك بعد الخصم: ${(walletPoints - confirmTier.pointsCost).coerceAtLeast(0L)} عملة ذهبية",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF0B4F32)
                            )
                            Text(
                                text = "• تصبح حالتك «قيد المراجعة ⏳» مع إشعار فوري للمالك",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF0B4F32)
                            )
                            Text(
                                text = "• فور اعتماد المالك: تتفعّل الشارة الخضراء ✓ والعداد التنازلي 30 يوماً",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF0B4F32)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirmTier = null
                        onSubscribeWithPoints(confirmTier)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = HarajPriceGreen, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_vip_subscribe_button")
                ) {
                    Text("خصم ${confirmTier.pointsCost} عملة ذهبية وإرسال الطلب", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmTier = null }) {
                    Text("إلغاء", color = HarajTextSecondary)
                }
            }
        )
    }

    val lowBalanceTier = insufficientTier
    if (lowBalanceTier != null) {
        val missing = (lowBalanceTier.pointsCost - walletPoints).coerceAtLeast(0L)
        AlertDialog(
            onDismissRequest = { insufficientTier = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = HarajPinnedAmber)
                    Text("رصيد العملات الذهبية غير كافٍ", fontWeight = FontWeight.Bold, color = HarajTextPrimary)
                }
            },
            text = {
                Text(
                    text = "رصيد محفظتك الحالي هو $walletPoints عملة ذهبية، وسعر ${lowBalanceTier.titleAr} هو ${lowBalanceTier.pointsCost} عملة ذهبية (ينقصك $missing عملة ذهبية).\n\nيمكنك شحن محفظتك الآن ثم العودة لتفعيل الباقة فوراً.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HarajTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        insufficientTier = null
                        onOpenWalletRecharge()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HarajBlue, contentColor = Color.White),
                    modifier = Modifier.testTag("go_to_wallet_recharge_button")
                ) {
                    Text("شحن المحفظة الآن", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { insufficientTier = null }) {
                    Text("إغلاق", color = HarajTextSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Blue Haraj Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HarajBlue)
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("subscriptions_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color(0xFFFFD166), modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "باقات التجار والاشتراكات VIP",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "خصم من العملات الذهبية • مراجعة واعتماد المالك • الشارة الخضراء ✓ 30 يوماً",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Hero Banner + Wallet Balance
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF0B4F32), Color(0xFF15803D))))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF86EFAC), modifier = Modifier.size(22.dp))
                                Text(
                                    text = "توثيق التاجر وشارة الثقة الخضراء ✓",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "اشترك بالعملات الذهبية من محفظتك ليصل طلبك فوراً لإدارة حراج الأحساء؛ وبمجرد الاعتماد تتفعّل شارة التوثيق الخضراء ✓ لمدة 30 يوماً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = Color(0xFFF5DC7A), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (isGuest) "سجّل الدخول لعرض الرصيد" else "رصيد محفظتك: 🪙 $walletPoints عملة ذهبية",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (!isGuest) {
                                OutlinedButton(
                                    onClick = onOpenWalletRecharge,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("شحن عملات", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Pending / Revoked / Active Countdown Status Banner
            if (!isGuest && verificationStatus == "pending") {
                item {
                    val requestedLabel = requestedTier.takeIf { it != SubscriptionTier.NONE }?.titleAr ?: "طلب توثيق العضوية"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.5.dp, HarajPinnedAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subscription_pending_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(HarajPinnedAmber.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(24.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "قيد المراجعة ⏳ — طلب توثيق بانتظار اعتماد الإدارة",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E)
                                )
                                Text(
                                    text = "تم خصم العملات الذهبية من محفظتك لباقة «$requestedLabel» وإرسال إشعار فوري للمالك لاعتماد الشارة الخضراء وبدء عداد 30 يوماً.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF78350F)
                                )
                            }
                        }
                    }
                }
            } else if (!isGuest && verificationStatus == "revoked") {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subscription_revoked_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(26.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تم إيقاف التوثيق 🚫",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "تم إيقاف شارة التوثيق من قِبل الإدارة. يمكنك إعادة التقديم من الباقات أدناه أو التواصل مع الدعم.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            } else if (!isGuest && currentTier != SubscriptionTier.NONE && expiresAtMillis > 0L) {
                item {
                    SubscriptionCountdownBanner(
                        tier = currentTier,
                        expiresAtMillis = expiresAtMillis,
                        onExpired = onSubscriptionExpired
                    )
                }
            }

            // Merchant Banner Booking Promo Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.3.dp, HarajPinnedAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subscriptions_banner_booking_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(HarajPinnedAmber.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Campaign,
                                contentDescription = null,
                                tint = Color(0xFF92400E),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "احجز بنرك الإعلاني في الرئيسية 📢",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF78350F)
                            )
                            Text(
                                text = "أظهر متجرك أو عرضك في الشريط المتحرك أعلى التطبيق (200 عملة ذهبية)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF92400E),
                                softWrap = true
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "أو دفع مباشر: 59",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF78350F)
                                )
                                SaudiRiyalIcon(tint = Color(0xFF78350F), size = 13.dp)
                            }
                        }
                        Button(
                            onClick = {
                                if (isGuest) {
                                    onRequireAuth("سجّل دخولك أولاً لحجز بنرك الإعلاني في الصفحة الرئيسية.")
                                } else {
                                    onOpenBannerBooking()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF92400E),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("subscriptions_open_banner_booking_button")
                        ) {
                            Text("احجز الآن", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }

            items(tiers, key = { it.storageKey }) { tier ->
                val isCurrent = currentTier == tier && verificationStatus != "pending" && verificationStatus != "revoked"
                val isPendingAny = !isGuest && verificationStatus == "pending"
                val isPendingThisTier = isPendingAny && (requestedTier == tier || (requestedTier == SubscriptionTier.NONE && tier == SubscriptionTier.SILVER))
                val canAfford = !isGuest && walletPoints >= tier.pointsCost
                val accentColor = when (tier) {
                    SubscriptionTier.SILVER -> Color(0xFF0B4F32)
                    SubscriptionTier.GOLD -> HarajPinnedAmber
                    SubscriptionTier.SHOWROOM -> HarajBlueDark
                    SubscriptionTier.NONE -> HarajBlue
                }
                val icon = when (tier) {
                    SubscriptionTier.SILVER -> Icons.Filled.Verified
                    SubscriptionTier.GOLD -> Icons.Filled.WorkspacePremium
                    SubscriptionTier.SHOWROOM -> Icons.Filled.Storefront
                    SubscriptionTier.NONE -> Icons.Filled.Verified
                }
                val tagText = when (tier) {
                    SubscriptionTier.GOLD -> "الأكثر طلباً"
                    SubscriptionTier.SHOWROOM -> "للمعارض والشركات"
                    else -> null
                }

                val subscriptionActive = isCurrent
                val cardContainerColor = if (subscriptionActive) Color(0xFFF0FDF4) else MaterialTheme.colorScheme.surface
                val cardBorderColor = if (subscriptionActive) Color(0xFF0B4F32) else accentColor.copy(alpha = 0.65f)
                val buttonContainerColor = when {
                    isPendingThisTier -> HarajPinnedAmber
                    isPendingAny -> MaterialTheme.colorScheme.surfaceVariant
                    subscriptionActive -> Color(0xFF0B4F32)
                    else -> Color(0xFF0066CC) // Vibrant Royal Blue when not subscribed
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardContainerColor,
                    border = BorderStroke(
                        width = if (tier == SubscriptionTier.GOLD || subscriptionActive) 2.dp else 1.dp,
                        color = cardBorderColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tier.titleAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = true
                                )
                                if (tagText != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = accentColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = tagText,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor,
                                            softWrap = true,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = HarajPriceGreen, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (isCurrent) "توثيق أخضر مفعّل ✓ لمدة 30 يوماً" else "توثيق أخضر ✓ لمدة 30 يوماً",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HarajPriceGreen,
                                        fontWeight = FontWeight.SemiBold,
                                        softWrap = true
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accentColor.copy(alpha = 0.12f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    HarajPriceWithRiyal(
                                        amount = tier.priceSarPerMonth.toLong(),
                                        color = accentColor,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        badgeSize = 16.dp,
                                        iconSize = 16.dp,
                                        badgeColor = accentColor,
                                        badgeIconTint = Color.White,
                                        showZeroAsSom = false
                                    )
                                    Text(
                                        text = "${tier.pointsCost} عملة",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        softWrap = true,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            tier.benefits.forEach { benefit ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = HarajPriceGreen,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Text(
                                        text = benefit,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    when {
                                        isGuest -> onRequireAuth("سجّل دخولك أولاً للاشتراك في باقات التجار والحصول على شارة التوثيق الخضراء.")
                                        !canAfford -> insufficientTier = tier
                                        else -> pendingConfirmTier = tier
                                    }
                                },
                                enabled = !isBusy && !isPendingAny,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        isPendingThisTier -> HarajPinnedAmber
                                        isPendingAny -> MaterialTheme.colorScheme.surfaceVariant
                                        subscriptionActive -> Color(0xFF0B4F32)
                                        else -> HarajBlue
                                    },
                                    contentColor = Color.White,
                                    disabledContainerColor = if (isPendingThisTier) HarajPinnedAmber.copy(alpha = 0.85f) else Color(0xFF94A3B8),
                                    disabledContentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 58.dp)
                                    .testTag("subscribe_tier_${tier.storageKey}")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = when {
                                                isPendingThisTier -> "بانتظار الاعتماد ⏳"
                                                isPendingAny -> "قيد المراجعة"
                                                else -> "تفعيل بالعملات 🪙"
                                            },
                                            fontSize = 11.5.sp,
                                            lineHeight = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                            softWrap = true,
                                            maxLines = 2
                                        )
                                        Text(
                                            text = "${tier.pointsCost} عملة",
                                            fontSize = 10.sp,
                                            color = Color(0xFFF5DC7A),
                                            textAlign = TextAlign.Center,
                                            softWrap = true,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (isGuest) {
                                        onRequireAuth("سجّل دخولك أولاً للدفع عبر Google Play وتفعيل الباقة فوراً.")
                                    } else {
                                        onSubscribeWithCard(tier)
                                    }
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF0066CC),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 58.dp)
                                    .testTag("subscribe_tier_card_${tier.storageKey}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "دفع مباشر بالبطاقة 💳",
                                        fontSize = 11.5.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        softWrap = true,
                                        maxLines = 2
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${tier.priceSarPerMonth}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        SaudiRiyalIcon(
                                            tint = Color.White,
                                            size = 13.dp
                                        )
                                        Text(
                                            text = "• فوري",
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.92f),
                                            maxLines = 1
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
}

