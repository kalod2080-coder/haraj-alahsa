package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.SubscriptionTier
import com.example.data.HarajAdminConfig
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.PIN_COST_POINTS
import com.example.data.PIN_PRICE_SAR
import com.example.data.UserProfile
import com.example.data.WalletLog
import com.example.ui.components.HarajListingCard
import com.example.ui.components.HarajPriceWithRiyal
import com.example.ui.components.SaudiRiyalIcon
import com.example.ui.components.SubscriptionCountdownBanner
import com.example.ui.theme.HarajBackground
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
import com.example.ui.theme.HarajVerifiedBlue
import com.example.ui.theme.HarajWhatsApp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun ProfileWalletScreen(
    profile: UserProfile?,
    userEmail: String?,
    walletLogs: List<WalletLog>,
    myListings: List<Listing>,
    isBusy: Boolean,
    onTopUpPoints: (Long) -> Unit,
    onOfficialPlayPurchase: (pack: com.example.data.WalletPackage, onClose: () -> Unit) -> Unit = { _, _ -> },
    onUpdateProfile: (displayName: String, phone: String, defaultDistrict: String) -> Unit = { _, _, _ -> },
    onOpenEditProfile: () -> Unit = {},
    onListingClick: (Listing) -> Unit,
    onEditListing: (listing: Listing, title: String, description: String, price: Long, district: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onPinListing: (Listing) -> Unit = {},
    onPinListingWithCard: (Listing) -> Unit = {},
    onToggleListingSold: (Listing) -> Unit = {},
    onDeleteListing: (Listing) -> Unit = {},
    isAdmin: Boolean = false,
    isVerifiedMember: Boolean = false,
    verificationStatus: String = "none",
    subscriptionTier: SubscriptionTier = SubscriptionTier.NONE,
    subscriptionExpiresAtMillis: Long = 0L,
    onSubscriptionExpired: () -> Unit = {},
    onWatchRewardedAd: () -> Unit = {},
    onOpenSubscriptions: () -> Unit = {},
    onOpenCommissionPayment: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onOpenAiAssistant: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val points = profile?.walletPoints ?: 50L
    val displayName = profile?.displayName?.ifBlank { "عضو حراج الأحساء" } ?: "عضو حراج الأحساء"

    // Edit profile dialog state
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    var editDistrict by remember { mutableStateOf("الهفوف") }

    // Edit listing dialog state
    var listingToEdit by remember { mutableStateOf<Listing?>(null) }
    var editAdTitle by remember { mutableStateOf("") }
    var editAdPrice by remember { mutableStateOf("") }
    var editAdDesc by remember { mutableStateOf("") }
    var editAdDistrict by remember { mutableStateOf("الهفوف") }

    // Delete confirmation state
    var listingToDelete by remember { mutableStateOf<Listing?>(null) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }

    // Dual-option Pin dialog state (15 Gold Coins OR 5 SAR Google Play Card)
    var listingToPin by remember { mutableStateOf<Listing?>(null) }

    // Wallet recharge packages dialog state
    var showWalletPackagesDialog by remember { mutableStateOf(false) }
    var selectedPackageIndex by remember { mutableStateOf(1) }
    var isCheckoutStep by remember { mutableStateOf(false) }

    // Interactive 5% commission calculator state
    var saleAmountInput by remember { mutableStateOf("") }
    val saleAmount = saleAmountInput.toLongOrNull() ?: 0L
    val commissionAmount = (saleAmount * 0.05).roundToLong()
    val sellerNetAmount = (saleAmount - commissionAmount).coerceAtLeast(0L)
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }

    val pinCandidate = listingToPin
    if (pinCandidate != null) {
        val canAffordPin = points >= PIN_COST_POINTS
        AlertDialog(
            onDismissRequest = { listingToPin = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.PushPin, contentDescription = null, tint = HarajPinnedAmber)
                    Text("تثبيت الإعلان في المقدمة 👑", fontWeight = FontWeight.Bold, color = HarajTextPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اختر طريقة الدفع لتثبيت «${pinCandidate.title.take(40)}» بإطار ذهبي أعلى الصفحة الرئيسية:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HarajTextSecondary
                    )
                    Button(
                        onClick = {
                            if (canAffordPin) {
                                listingToPin = null
                                onPinListing(pinCandidate)
                            } else {
                                Toast.makeText(
                                    context,
                                    "رصيدك ($points عملة) غير كافٍ — المطلوب $PIN_COST_POINTS عملة ذهبية.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HarajBlue, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dialog_pin_coins_button")
                    ) {
                        Text(
                            text = "تثبيت بـ $PIN_COST_POINTS عملة ذهبية 🪙 (رصيدك: $points)",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = {
                            listingToPin = null
                            onPinListingWithCard(pinCandidate)
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0066CC), contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dialog_pin_card_button")
                    ) {
                        Icon(Icons.Filled.CreditCard, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "تثبيت مباشر بالبطاقة ($PIN_PRICE_SAR",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            SaudiRiyalIcon(tint = Color.White, size = 14.dp)
                            Text(
                                text = ") 💳",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { listingToPin = null }) {
                    Text("إلغاء", color = HarajTextSecondary)
                }
            }
        )
    }

    if (showWalletPackagesDialog) {
        val packages = HarajAdminConfig.WALLET_PACKAGES
        val chosenPackage = packages.getOrElse(selectedPackageIndex) { packages.first() }
        AlertDialog(
            onDismissRequest = {
                showWalletPackagesDialog = false
                isCheckoutStep = false
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(HarajBlueSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCheckoutStep) Icons.Filled.Security else Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = HarajBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isCheckoutStep) "تأكيد الدفع الآمن 🔒" else "باقات شحن العملات الذهبية 🪙",
                            style = MaterialTheme.typography.titleMedium,
                            color = HarajTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (isCheckoutStep) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "باقة ${chosenPackage.points} عملة (${chosenPackage.priceSar}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajTextSecondary
                                )
                                SaudiRiyalIcon(tint = HarajTextSecondary, size = 12.dp)
                                Text(
                                    text = ")",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajTextSecondary
                                )
                            }
                        } else {
                            Text(
                                text = "(اضغط على الباقة لتحديدها، واضغط مرة ثانية للدفع الآمن)",
                                style = MaterialTheme.typography.labelSmall,
                                color = HarajTextSecondary
                            )
                        }
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isCheckoutStep) {
                        packages.forEachIndexed { index, pack ->
                            val isSelected = index == selectedPackageIndex
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) HarajBlueSoft else Color.White,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) HarajBlue else HarajDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (selectedPackageIndex == index) {
                                            isCheckoutStep = true
                                        } else {
                                            selectedPackageIndex = index
                                        }
                                    }
                                    .testTag("wallet_package_${pack.points}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${pack.points} عملة ذهبية 🪙",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) HarajBlueDark else HarajTextPrimary
                                            )
                                            if (pack.badge != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = HarajPriceGreenSoft
                                                ) {
                                                    Text(
                                                        text = pack.badge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = HarajPriceGreen,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = pack.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = HarajTextSecondary
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) HarajBlue else HarajBackground
                                    ) {
                                        HarajPriceWithRiyal(
                                            amount = pack.priceSar.toLong(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else HarajBlue,
                                            badgeSize = 18.dp,
                                            iconSize = 18.dp,
                                            badgeColor = if (isSelected) Color.White.copy(alpha = 0.22f) else HarajBlue,
                                            badgeIconTint = Color.White,
                                            showZeroAsSom = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = { isCheckoutStep = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("wallet_proceed_card_checkout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "المتابعة للدفع الآمن (Google Play) 🔒",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Button(
                            onClick = {
                                val accountInfo = userEmail?.takeIf { it.isNotBlank() } ?: displayName
                                val message = buildString {
                                    append("السلام عليكم إدارة حراج الأحساء،\n")
                                    append("أرغب في شحن باقة: ${chosenPackage.points} عملة ذهبية بسعر ${chosenPackage.priceSar} ريال.\n")
                                    append("حسابي: $accountInfo")
                                }
                                val encoded = Uri.encode(message)
                                val waUri = Uri.parse("https://wa.me/${HarajAdminConfig.ADMIN_WHATSAPP_NUMBER}?text=$encoded")
                                val intent = Intent(Intent.ACTION_VIEW, waUri)
                                runCatching {
                                    context.startActivity(intent)
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        "تعذر فتح واتساب. تأكد من تثبيت التطبيق على جهازك.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajWhatsApp,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("wallet_whatsapp_topup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Chat,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "تواصل عبر واتساب لشحن العملات الذهبية فوراً 🪙",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        // Official Secure Payment Confirmation View (No manual card fields)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TextButton(
                                onClick = { isCheckoutStep = false },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.testTag("back_to_packages_button")
                            ) {
                                Text("← رجوع لاختيار الباقات", color = HarajBlue, fontWeight = FontWeight.Bold)
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFF0FDF4),
                                border = BorderStroke(1.2.dp, HarajBlue.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = chosenPackage.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = HarajBlue
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = HarajBlue
                                        ) {
                                            Text(
                                                text = "تفعيل فوري ⚡",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "+${chosenPackage.points} عملة ذهبية 🪙",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFB45309)
                                        )
                                        HarajPriceWithRiyal(
                                            amount = chosenPackage.priceSar.toLong(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = HarajBlue,
                                            badgeSize = 18.dp,
                                            iconSize = 18.dp,
                                            showZeroAsSom = false
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = HarajBackground,
                                border = BorderStroke(0.8.dp, HarajDivider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "بوابات الدفع الرسمية المعتمدة",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = HarajTextPrimary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PaymentBadgeChip("Google Play", HarajBlue)
                                        PaymentBadgeChip("مدى", Color(0xFF005B96))
                                        PaymentBadgeChip("Apple Pay", Color(0xFF111827))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PaymentBadgeChip("VISA", Color(0xFF1A1F71))
                                        PaymentBadgeChip("MasterCard", Color(0xFFEB001B))
                                    }
                                    Text(
                                        text = "تتم العملية بالكامل عبر نظام الفوترة الرسمي الآمن في Google Play دون إدخال بيانات البطاقة داخل التطبيق.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HarajTextSecondary,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onOfficialPlayPurchase(chosenPackage) {
                                        isCheckoutStep = false
                                        showWalletPackagesDialog = false
                                    }
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HarajBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("confirm_official_payment_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isBusy) "جاري الاتصال بالمتجر..." else "إتمام الدفع الآمن وتفعيل الباقة فوراً 🔒",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        showWalletPackagesDialog = false
                        isCheckoutStep = false
                    },
                    modifier = Modifier.testTag("close_wallet_packages_button")
                ) {
                    Text("إغلاق", color = HarajTextSecondary)
                }
            }
        )
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = Color.White,
            title = {
                Text("تعديل الملف الشخصي", style = MaterialTheme.typography.titleLarge, color = HarajTextPrimary)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it.take(80) },
                        label = { Text("الاسم الكامل / اسم المعلن") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HarajBlue, unfocusedBorderColor = HarajDivider),
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text("رقم الجوال (05xxxxxxxx)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HarajBlue, unfocusedBorderColor = HarajDivider),
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_phone_input")
                    )
                    Text("الحي الافتراضي في الأحساء", style = MaterialTheme.typography.labelLarge, color = HarajTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(HarajConstants.DISTRICTS) { dist ->
                            FilterChip(
                                selected = editDistrict == dist.name,
                                onClick = { editDistrict = dist.name },
                                label = { Text(dist.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HarajBlueSoft,
                                    selectedLabelColor = HarajBlue
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(editName.trim(), editPhone.trim(), editDistrict)
                        showEditProfileDialog = false
                    },
                    enabled = !isBusy && editName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text("حفظ", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("إلغاء", color = HarajTextSecondary)
                }
            }
        )
    }

    val editingListing = listingToEdit
    if (editingListing != null) {
        AlertDialog(
            onDismissRequest = { listingToEdit = null },
            containerColor = Color.White,
            title = {
                Text("تعديل الإعلان", style = MaterialTheme.typography.titleLarge, color = HarajTextPrimary)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = editAdTitle,
                        onValueChange = { editAdTitle = it.take(120) },
                        label = { Text("عنوان الإعلان") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HarajBlue, unfocusedBorderColor = HarajDivider),
                        modifier = Modifier.fillMaxWidth().testTag("edit_ad_title_input")
                    )
                    OutlinedTextField(
                        value = editAdPrice,
                        onValueChange = { editAdPrice = it.filter { ch -> ch.isDigit() }.take(9) },
                        label = { Text("السعر (ر.س) - اتركه 0 للسوم") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HarajPriceGreen, unfocusedBorderColor = HarajDivider),
                        modifier = Modifier.fillMaxWidth().testTag("edit_ad_price_input")
                    )
                    OutlinedTextField(
                        value = editAdDesc,
                        onValueChange = { editAdDesc = it.take(2500) },
                        label = { Text("وصف السلعة") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HarajBlue, unfocusedBorderColor = HarajDivider),
                        modifier = Modifier.fillMaxWidth().testTag("edit_ad_desc_input")
                    )
                    Text("الحي", style = MaterialTheme.typography.labelLarge, color = HarajTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(HarajConstants.DISTRICTS) { dist ->
                            FilterChip(
                                selected = editAdDistrict == dist.name,
                                onClick = { editAdDistrict = dist.name },
                                label = { Text(dist.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HarajBlueSoft,
                                    selectedLabelColor = HarajBlue
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditListing(
                            editingListing,
                            editAdTitle.trim(),
                            editAdDesc.trim(),
                            editAdPrice.toLongOrNull() ?: 0L,
                            editAdDistrict
                        ) {
                            listingToEdit = null
                        }
                    },
                    enabled = !isBusy && editAdTitle.trim().length >= 3 && editAdDesc.trim().length >= 5,
                    colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                    modifier = Modifier.testTag("save_ad_edit_button")
                ) {
                    Text("تحديث الإعلان", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { listingToEdit = null }) {
                    Text("إلغاء", color = HarajTextSecondary)
                }
            }
        )
    }

    val deletingListing = listingToDelete
    if (deletingListing != null) {
        AlertDialog(
            onDismissRequest = { listingToDelete = null },
            containerColor = Color.White,
            title = { Text("تأكيد حذف الإعلان", style = MaterialTheme.typography.titleLarge) },
            text = { Text("هل أنت متأكد من حذف إعلان «${deletingListing.title}» نهائياً؟", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteListing(deletingListing)
                        listingToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_my_ad_button")
                ) {
                    Text("حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { listingToDelete = null }) {
                    Text("إلغاء", color = HarajTextSecondary)
                }
            }
        )
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) showDeleteAccountConfirm = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteForever,
                        contentDescription = null,
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "تأكيد حذف الحساب نهائياً 🗑️",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF991B1B)
                    )
                }
            },
            text = {
                Text(
                    text = "هل أنت متأكد من حذف حسابك نهائياً؟ سيتم مسح جميع بياناتك، عملاتك الذهبية، وإعلاناتك من حراج الأحساء ولا يمكن التراجع عن هذا الإجراء.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HarajTextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountConfirm = false
                        onDeleteAccount()
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("حذف الحساب نهائياً", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountConfirm = false },
                    enabled = !isBusy
                ) {
                    Text("إلغاء", color = HarajTextSecondary)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HarajBackground)
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = "حسابي والمحفظة",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Account Card (clean customer view: avatar, name, verified badge, completion bar ONLY)
            item {
                val avatarBitmap = remember(profile?.avatarData) {
                    decodeBase64Bitmap(profile?.avatarData.orEmpty())
                }
                val coverBitmap = remember(profile?.coverData) {
                    decodeBase64Bitmap(profile?.coverData.orEmpty())
                }
                val completionPercent = profile?.completionPercent() ?: 0

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (coverBitmap != null) {
                            Image(
                                bitmap = coverBitmap.asImageBitmap(),
                                contentDescription = "صورة الحائط",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                            )
                        }
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(HarajBlueSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatarBitmap != null) {
                                        Image(
                                            bitmap = avatarBitmap.asImageBitmap(),
                                            contentDescription = "الصورة الشخصية",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        Icon(Icons.Filled.Person, null, tint = HarajBlue, modifier = Modifier.size(34.dp))
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = HarajTextPrimary
                                        )
                                        if (isVerifiedMember || isAdmin) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = "حساب موثّق",
                                                tint = HarajPriceGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    if (verificationStatus == "pending" && !isAdmin) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFFFFBEB),
                                            border = BorderStroke(1.dp, HarajPinnedAmber),
                                            modifier = Modifier.testTag("profile_verification_pending_badge")
                                        ) {
                                            Text(
                                                text = "قيد المراجعة ⏳ — طلب توثيق بانتظار اعتماد الإدارة",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFB45309),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    } else if (verificationStatus == "revoked" && !isAdmin) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier.testTag("profile_verification_revoked_badge")
                                        ) {
                                            Text(
                                                text = "تم إيقاف التوثيق 🚫",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    } else if (subscriptionTier != SubscriptionTier.NONE && (isVerifiedMember || isAdmin)) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = HarajPriceGreenSoft
                                        ) {
                                            Text(
                                                text = subscriptionTier.shortBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0B4F32),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    // Profile Completion Progress Bar
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "اكتمال الملف الشخصي",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = HarajTextSecondary
                                            )
                                            Text(
                                                text = "$completionPercent%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (completionPercent == 100) HarajPriceGreen else HarajBlue
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { completionPercent / 100f },
                                            color = if (completionPercent == 100) HarajPriceGreen else HarajPinnedAmber,
                                            trackColor = Color(0xFFE2E8F0),
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .testTag("profile_completion_progress")
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onOpenEditProfile,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HarajBlue),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = HarajBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Filled.Edit, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تعديل الملف الشخصي", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            }

                        if (isAdmin) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onOpenAdminPanel,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HarajBlueDark,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("open_admin_panel_button")
                            ) {
                                Icon(Icons.Filled.Security, null, tint = Color(0xFFFFD166), modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("لوحة تحكم المدير 🛡️", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        if (verificationStatus != "pending" && verificationStatus != "revoked" && subscriptionTier != SubscriptionTier.NONE && subscriptionExpiresAtMillis > 0L) {
                            Spacer(Modifier.height(10.dp))
                            SubscriptionCountdownBanner(
                                tier = subscriptionTier,
                                expiresAtMillis = subscriptionExpiresAtMillis,
                                onExpired = onSubscriptionExpired,
                                modifier = Modifier.testTag("profile_vip_countdown")
                            )
                        }
                        }
                    }
                }
            }

            // Wallet Balance Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AccountBalanceWallet, null, tint = Color(0xFFFFD166), modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("محفظة العملات الذهبية 🪙", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "التثبيت = $PIN_COST_POINTS عملة 🪙",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFFE082),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "🪙 $points عملة ذهبية",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color(0xFFFFD166),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "استخدم عملاتك الذهبية لتثبيت إعلاناتك في مقدمة نتائج حراج الأحساء.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                15L to 0,
                                50L to 1,
                                100L to 2
                            ).forEach { (pack, dialogIndex) ->
                                Button(
                                    onClick = {
                                        selectedPackageIndex = dialogIndex
                                        showWalletPackagesDialog = true
                                    },
                                    enabled = true,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = HarajBlue,
                                        disabledContainerColor = Color.White.copy(alpha = 0.85f),
                                        disabledContentColor = HarajBlue
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("topup_${pack}_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddCircle,
                                        contentDescription = null,
                                        tint = HarajBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "+$pack 🪙",
                                        color = HarajBlue,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onWatchRewardedAd,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajPriceGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("watch_rewarded_ad_button")
                        ) {
                            Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "شاهد إعلاناً واربح 5 عملات ذهبية مجاناً 🎬🪙",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Merchant VIP Subscriptions Shortcut Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, HarajPinnedAmber.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSubscriptions)
                        .testTag("profile_vip_subscriptions_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(HarajPinnedSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.WorkspacePremium, null, tint = HarajPinnedAmber, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "باقات التجار والاشتراكات",
                                style = MaterialTheme.typography.titleSmall,
                                color = HarajTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    verificationStatus == "pending" && !isAdmin -> "قيد المراجعة ⏳ — طلب توثيق بانتظار اعتماد الإدارة"
                                    verificationStatus == "revoked" && !isAdmin -> "تم إيقاف التوثيق 🚫 — اضغط لتقديم طلب جديد"
                                    subscriptionTier != SubscriptionTier.NONE && (isVerifiedMember || isAdmin) -> "باقتك النشطة: ${subscriptionTier.titleAr}"
                                    else -> "اشترك بالعملات الذهبية لطلب التوثيق والشارة الخضراء ✓ لمدة 30 يوماً"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (verificationStatus == "pending" && !isAdmin) Color(0xFFB45309) else HarajTextSecondary
                            )
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = HarajPinnedSoft) {
                            Text(
                                text = if (verificationStatus == "pending" && !isAdmin) "مراجعة ⏳" else "VIP",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HarajPinnedAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Interactive 5% Commission Calculator Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, HarajPriceGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Calculate, null, tint = HarajPriceGreen, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "حاسبة عمولة التطبيق (5%)",
                                style = MaterialTheme.typography.titleMedium,
                                color = HarajTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "نسبة عمولة حراج الأحساء 5% من قيمة البيع أمانة في ذمة البائع.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajTextSecondary
                        )

                        OutlinedTextField(
                            value = saleAmountInput,
                            onValueChange = { saleAmountInput = it.filter { ch -> ch.isDigit() }.take(9) },
                            label = { Text("أدخل سعر البيع بالريال السعودي") },
                            placeholder = { Text("مثال: 50000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HarajPriceGreen,
                                unfocusedBorderColor = HarajDivider
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commission_calculator_input")
                        )

                        if (saleAmount > 0L) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HarajPriceGreenSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("العمولة المستحقة (5%):", style = MaterialTheme.typography.bodyMedium, color = HarajTextPrimary)
                                        HarajPriceWithRiyal(
                                            amount = commissionAmount,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = HarajPriceGreen,
                                            fontWeight = FontWeight.Bold,
                                            badgeSize = 18.dp,
                                            iconSize = 18.dp,
                                            showZeroAsSom = false,
                                            modifier = Modifier.testTag("commission_result_value")
                                        )
                                    }
                                    HorizontalDivider(color = HarajPriceGreen.copy(alpha = 0.25f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("صافي مبلغ البائع:", style = MaterialTheme.typography.bodyMedium, color = HarajTextSecondary)
                                        HarajPriceWithRiyal(
                                            amount = sellerNetAmount,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = HarajTextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            badgeSize = 18.dp,
                                            iconSize = 18.dp,
                                            showZeroAsSom = false
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val summary = "حساب عمولة حراج الأحساء (5%)\nسعر البيع: ${numFormat.format(saleAmount)} ر.س\nالعمولة (5%): ${numFormat.format(commissionAmount)} ر.س\nصافي البائع: ${numFormat.format(sellerNetAmount)} ر.س"
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, summary)
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "مشاركة حساب العمولة")) }
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HarajBlue),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_commission_button")
                            ) {
                                Icon(Icons.Filled.Share, null, tint = HarajBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة ملخص العمولة", color = HarajBlue)
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(Icons.Filled.VerifiedUser, null, tint = HarajPriceGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "مثال: على بيع بقيمة 10,000 ر.س تكون العمولة 500 ر.س.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajTextSecondary
                                )
                            }
                        }
                        Button(
                            onClick = onOpenCommissionPayment,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HarajPriceGreen, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("open_commission_payment_button")
                        ) {
                            Icon(Icons.Filled.Calculate, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "سداد العمولة وتأكيد التحويل البنكي",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // AI Assistant Card
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HarajBlueSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAiAssistant)
                        .testTag("profile_ai_assistant_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = HarajBlue, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("مساعد حراج الأحساء الذكي", style = MaterialTheme.typography.titleSmall, color = HarajBlue)
                            Text("استشارة فورية للأسعار وحساب عمولة 5% وصياغة الإعلانات", style = MaterialTheme.typography.bodySmall, color = HarajTextSecondary)
                        }
                    }
                }
            }

            // My Published Listings Management
            item {
                Text(
                    text = "إعلاناتي المنشورة (${myListings.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = HarajTextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (myListings.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(0.6.dp, HarajDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "لم تنشر أي إعلان بعد. اضغط زر «+ أضف إعلانك» بالأسفل للبدء!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HarajTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(myListings, key = { "my_${it.id}" }) { item ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HarajListingCard(
                            listing = item,
                            isVerifiedSellerOverride = isVerifiedMember,
                            onClick = { onListingClick(item) }
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(0.6.dp, HarajDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        editAdTitle = item.title
                                        editAdPrice = if (item.price > 0L) item.price.toString() else "0"
                                        editAdDesc = item.description
                                        editAdDistrict = item.district
                                        listingToEdit = item
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("edit_my_ad_${item.id}")
                                ) {
                                    Icon(Icons.Filled.Edit, null, tint = HarajBlue, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("تعديل", style = MaterialTheme.typography.labelSmall, color = HarajBlue)
                                }

                                TextButton(
                                    onClick = { listingToPin = item },
                                    enabled = !isBusy && !item.pinned,
                                    modifier = Modifier.weight(1.3f).testTag("pin_my_ad_${item.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.PushPin,
                                        null,
                                        tint = if (item.pinned) HarajTextSecondary else HarajPinnedAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = if (item.pinned) "مثبّت" else "تثبيت 👑",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.pinned) HarajTextSecondary else HarajPinnedAmber
                                    )
                                }

                                TextButton(
                                    onClick = { onToggleListingSold(item) },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("sold_my_ad_${item.id}")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = HarajPriceGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = if (item.status == "active") "مباع" else "تفعيل",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HarajPriceGreen
                                    )
                                }

                                TextButton(
                                    onClick = { listingToDelete = item },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(0.9f).testTag("delete_my_ad_${item.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("حذف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            // Organized Customer Wallet Transaction History (always visible)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سجل العمليات (إضافة / خصم)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HarajTextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HarajBlueSoft
                    ) {
                        Text(
                            text = "${walletLogs.size} عملية",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = HarajBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (walletLogs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(0.6.dp, HarajDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "لا توجد عمليات مسجلة في محفظتك بعد. اشحن العملات الذهبية أو شاهد إعلاناً لتربح 5 عملات مجاناً!",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajTextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(walletLogs.take(20), key = { it.id }) { log ->
                    val isCredit = log.delta >= 0
                    val accent = if (isCredit) HarajPriceGreen else HarajPinnedAmber
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isCredit) Icons.Filled.AddCircle else Icons.Filled.RemoveCircle,
                                contentDescription = if (isCredit) "إضافة عملات ذهبية" else "خصم عملات ذهبية",
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.title, style = MaterialTheme.typography.bodyMedium, color = HarajTextPrimary, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${if (isCredit) "إضافة" else "خصم"} • ${HarajConstants.formatRelativeTimeArabic(log.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajTextSecondary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (isCredit) "+${log.delta} عملة" else "${log.delta} عملة",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Sign out & Delete account buttons
            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تسجيل الخروج", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = { showDeleteAccountConfirm = true },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFEF2F2),
                        contentColor = Color(0xFFB91C1C),
                        disabledContainerColor = Color(0xFFFEF2F2).copy(alpha = 0.6f),
                        disabledContentColor = Color(0xFFB91C1C).copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("delete_account_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBusy) "جاري حذف الحساب..." else "حذف الحساب نهائياً 🗑️",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = com.example.data.HarajCompanyInfo.COPYRIGHT_TEXT,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = com.example.data.HarajCompanyInfo.SUPPORT_EMAIL,
                        style = MaterialTheme.typography.labelSmall,
                        color = HarajBlue.copy(alpha = 0.88f),
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun PaymentBadgeChip(
    label: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

