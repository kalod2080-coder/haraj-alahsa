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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.core.AdMobConfig
import com.example.core.AdMobDefaults
import com.example.core.AdminCustomerAlert
import com.example.core.CommissionTransfer
import com.example.core.ManualOwnerEarnings
import com.example.core.MerchantSubscription
import com.example.core.MonetizationManager
import com.example.core.OwnerEarningCategory
import com.example.core.SubscriptionTier
import com.example.data.AppSettings
import com.example.data.DEFAULT_COMMISSION_RATE
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.ListingReport
import com.example.data.PaymentRequest
import com.example.data.PromoBanner
import com.example.data.SEED_LISTING_PREFIX
import com.example.data.UserProfile
import com.example.data.formatCommissionPercent
import com.example.ui.components.HarajPriceWithRiyal
import com.example.ui.components.SaudiRiyalIcon
import com.example.ui.components.SubscriptionCountdownCompact
import java.text.NumberFormat
import java.util.Locale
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

@Composable
fun AdminPanelScreen(
    banners: List<PromoBanner>,
    allListings: List<Listing>,
    reports: List<ListingReport>,
    appSettings: AppSettings?,
    searchedUser: UserProfile?,
    searchUserMessage: String?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAddBanner: (title: String, subtitle: String, imageKey: String, imageUrl: String, targetUrl: String, themeKey: String, onDone: () -> Unit) -> Unit,
    onToggleBannerActive: (PromoBanner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onSearchUserByEmail: (String) -> Unit,
    onTopUpUser: (UserProfile, Long, String, onDone: () -> Unit) -> Unit,
    onTogglePinListing: (Listing) -> Unit,
    onDeleteListing: (Listing) -> Unit,
    onDeleteReport: (String) -> Unit,
    onSaveAppSettings: (minVersion: Long, minVersionName: String, updateUrl: String, updateMessage: String) -> Unit,
    adConfig: AdMobConfig = AdMobConfig(),
    subscriptions: List<MerchantSubscription> = emptyList(),
    commissionTransfers: List<CommissionTransfer> = emptyList(),
    manualEarnings: ManualOwnerEarnings = ManualOwnerEarnings(),
    commissionRate: Double = DEFAULT_COMMISSION_RATE,
    onSaveCommissionRate: (Double) -> Unit = {},
    onSaveAdConfig: (AdMobConfig) -> Unit = {},
    onActivateSubscription: (email: String, tier: SubscriptionTier, verified: Boolean) -> Unit = { _, _, _ -> },
    onUpdateTransferStatus: (transferId: String, status: String) -> Unit = { _, _ -> },
    onAddManualEarnings: (OwnerEarningCategory, Long) -> Unit = { _, _ -> },
    onResetOwnerEarnings: () -> Unit = {},
    customers: List<UserProfile> = emptyList(),
    customersLoaded: Boolean = false,
    isRefreshingCustomers: Boolean = false,
    onRefreshCustomers: () -> Unit = {},
    hasNotificationPermission: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onSelectUserForTopUp: (UserProfile) -> Unit = {},
    onStartDirectChatWithCustomer: (UserProfile) -> Unit = {},
    adminAlerts: List<AdminCustomerAlert> = emptyList(),
    onMarkAllAlertsRead: () -> Unit = {},
    onApproveCustomerVerification: (UserProfile) -> Unit = {},
    onRevokeCustomerVerification: (UserProfile) -> Unit = {},
    onRestoreCustomerVerification: (UserProfile) -> Unit = {},
    onToggleUserBan: (UserProfile) -> Unit = {},
    paymentRequests: List<PaymentRequest> = emptyList(),
    onApprovePaymentRequest: (PaymentRequest) -> Unit = {},
    onRejectPaymentRequest: (PaymentRequest) -> Unit = {},
    onSeedListings: () -> Unit = {},
    onDeleteSeedListings: () -> Unit = {}
) {
    var selectedCustomer by remember { mutableStateOf<UserProfile?>(null) }

    val activeCustomer = selectedCustomer?.let { sel ->
        customers.firstOrNull { it.effectiveUid() == sel.effectiveUid() } ?: sel
    }
    if (activeCustomer != null) {
        val matchedLocalSub = subscriptions.firstOrNull { sub ->
            (sub.userId.isNotBlank() && sub.userId == activeCustomer.effectiveUid()) ||
                (activeCustomer.email.isNotBlank() && sub.email == activeCustomer.email.trim().lowercase())
        }
        AdminCustomerProfileScreen(
            customer = activeCustomer,
            allListings = allListings,
            isBusy = isBusy,
            localSubscription = matchedLocalSub,
            onBack = { selectedCustomer = null },
            onStartInAppChat = onStartDirectChatWithCustomer,
            onTopUpCustomer = { user ->
                selectedCustomer = null
                onSelectUserForTopUp(user)
            },
            onApproveVerification = onApproveCustomerVerification,
            onRevokeVerification = onRevokeCustomerVerification,
            onRestoreVerification = onRestoreCustomerVerification,
            onToggleBan = onToggleUserBan
        )
        return
    }

    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val pendingPaymentsCount = remember(paymentRequests) { paymentRequests.count { it.isPending() } }
    val tabs = listOf(
        "العملاء والأعضاء 👥" to Icons.Filled.Group,
        "البنرات" to Icons.Filled.Campaign,
        "العملات" to Icons.Filled.AccountBalanceWallet,
        "الرقابة" to Icons.Filled.Gavel,
        "الأرباح" to Icons.Filled.MonetizationOn,
        "التحديث" to Icons.Filled.SystemUpdate,
        (if (pendingPaymentsCount > 0) "طلبات الشحن 💳 ($pendingPaymentsCount)" else "طلبات الشحن 💳") to Icons.Filled.CreditCard
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
            .imePadding()
    ) {
        // Admin Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Icon(Icons.Filled.Security, contentDescription = null, tint = Color(0xFFFFD166), modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "لوحة تحكم المدير",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${customers.size} عميل • ${allListings.size} إعلان • ${reports.size} بلاغ",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Scrollable Admin Tabs so Arabic labels never clip on compact screens
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 8.dp,
            containerColor = Color.White,
            contentColor = HarajBlueDark,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = HarajBlue,
                    height = 3.dp
                )
            }
        ) {
            tabs.forEachIndexed { index, (label, icon) ->
                val isSelected = selectedTab == index
                Tab(
                    selected = isSelected,
                    onClick = { selectedTab = index },
                    modifier = Modifier
                        .height(60.dp)
                        .testTag("admin_tab_$index")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        if (index == 2) {
                            Text(
                                text = "🪙",
                                fontSize = 17.sp,
                                lineHeight = 18.sp
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) HarajBlue else HarajTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) HarajBlueDark else HarajTextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> AdminCustomersSection(
                customers = customers,
                isLoaded = customersLoaded,
                isRefreshing = isRefreshingCustomers,
                onRefresh = onRefreshCustomers,
                hasNotificationPermission = hasNotificationPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onTopUpCustomerClick = { customer ->
                    onSelectUserForTopUp(customer)
                    selectedTab = 2
                },
                onCustomerClick = { customer ->
                    selectedCustomer = customer
                },
                adminAlerts = adminAlerts,
                onMarkAllAlertsRead = onMarkAllAlertsRead,
                subscriptions = subscriptions,
                isBusy = isBusy,
                onApproveVerification = onApproveCustomerVerification,
                onRevokeVerification = onRevokeCustomerVerification,
                onRestoreVerification = onRestoreCustomerVerification,
                onStartDirectChat = onStartDirectChatWithCustomer,
                onToggleBan = onToggleUserBan
            )
            1 -> AdminBannersSection(
                banners = banners,
                isBusy = isBusy,
                onAddBanner = onAddBanner,
                onToggleActive = onToggleBannerActive,
                onDeleteBanner = onDeleteBanner
            )
            2 -> AdminWalletTopUpSection(
                searchedUser = searchedUser,
                searchUserMessage = searchUserMessage,
                isBusy = isBusy,
                onSearchUserByEmail = onSearchUserByEmail,
                onTopUpUser = onTopUpUser
            )
            3 -> AdminModerationSection(
                listings = allListings,
                reports = reports,
                isBusy = isBusy,
                onTogglePin = onTogglePinListing,
                onDeleteListing = onDeleteListing,
                onDeleteReport = onDeleteReport,
                onSeedListings = onSeedListings,
                onDeleteSeedListings = onDeleteSeedListings
            )
            4 -> AdminRevenueSection(
                adConfig = adConfig,
                subscriptions = subscriptions,
                commissionTransfers = commissionTransfers,
                manualEarnings = manualEarnings,
                searchedUser = searchedUser,
                commissionRate = commissionRate,
                onSaveCommissionRate = onSaveCommissionRate,
                isBusy = isBusy,
                onSaveAdConfig = onSaveAdConfig,
                onActivateSubscription = onActivateSubscription,
                onUpdateTransferStatus = onUpdateTransferStatus,
                onAddManualEarnings = onAddManualEarnings,
                onResetOwnerEarnings = onResetOwnerEarnings
            )
            5 -> AdminForceUpdateSection(
                currentSettings = appSettings,
                isBusy = isBusy,
                onSaveAppSettings = onSaveAppSettings
            )
            6 -> AdminPaymentRequestsSection(
                requests = paymentRequests,
                isBusy = isBusy,
                onApprove = onApprovePaymentRequest,
                onReject = onRejectPaymentRequest
            )
        }
    }
}

@Composable
private fun AdminBannersSection(
    banners: List<PromoBanner>,
    isBusy: Boolean,
    onAddBanner: (title: String, subtitle: String, imageKey: String, imageUrl: String, targetUrl: String, themeKey: String, onDone: () -> Unit) -> Unit,
    onToggleActive: (PromoBanner) -> Unit,
    onDeleteBanner: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var targetUrl by remember { mutableStateOf("") }
    var selectedImageKey by remember { mutableStateOf("img_ahsa_villa") }
    var selectedTheme by remember { mutableStateOf("blue") }

    val imageChoices = listOf(
        "img_ahsa_villa" to "عقارات",
        "img_ahsa_car" to "سيارات",
        "img_ahsa_dates" to "تمور الأحساء",
        "img_ahsa_electronics" to "أجهزة"
    )
    val themeChoices = listOf(
        "blue" to "أزرق",
        "green" to "أخضر",
        "amber" to "ذهبي",
        "navy" to "كحلي"
    )

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(0.8.dp, HarajDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("إضافة بنر إعلاني جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100) },
                        label = { Text("عنوان البنر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_banner_title_input")
                    )
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it.take(200) },
                        label = { Text("وصف مختصر") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_banner_subtitle_input")
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text("رابط صورة خارجية https (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_banner_img_url_input")
                    )
                    OutlinedTextField(
                        value = targetUrl,
                        onValueChange = { targetUrl = it },
                        label = { Text("رابط فتح عند الضغط https (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_banner_target_url_input")
                    )
                    Text("صورة افتراضية من التطبيق", style = MaterialTheme.typography.labelMedium, color = HarajTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(imageChoices) { (key, label) ->
                            FilterChip(
                                selected = selectedImageKey == key,
                                onClick = { selectedImageKey = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = HarajBlueSoft, selectedLabelColor = HarajBlue)
                            )
                        }
                    }
                    Text("لون خلفية البنر", style = MaterialTheme.typography.labelMedium, color = HarajTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(themeChoices) { (key, label) ->
                            FilterChip(
                                selected = selectedTheme == key,
                                onClick = { selectedTheme = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = HarajPriceGreenSoft, selectedLabelColor = HarajPriceGreen)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onAddBanner(title, subtitle, selectedImageKey, imageUrl, targetUrl, selectedTheme) {
                                title = ""
                                subtitle = ""
                                imageUrl = ""
                                targetUrl = ""
                            }
                        },
                        enabled = !isBusy && title.trim().length >= 2,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HarajBlue,
                            contentColor = Color.White,
                            disabledContainerColor = HarajBlue.copy(alpha = 0.45f),
                            disabledContentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_add_banner_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "نشر البنر في الرئيسية",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "البنرات الحالية (${banners.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (banners.isEmpty()) {
            item {
                Text(
                    text = "لا توجد بنرات مخصصة حالياً — تُعرض البنرات الافتراضية في الرئيسية تلقائياً.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HarajTextSecondary
                )
            }
        } else {
            items(banners, key = { it.id }) { banner ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(0.7.dp, HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(banner.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (banner.subtitle.isNotBlank()) {
                                Text(banner.subtitle, style = MaterialTheme.typography.bodySmall, color = HarajTextSecondary, maxLines = 2)
                            }
                            Text(
                                text = if (banner.active) "نشط في الرئيسية" else "مخفي",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (banner.active) HarajPriceGreen else HarajPinnedAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { onToggleActive(banner) }, enabled = !isBusy) {
                            Icon(
                                imageVector = if (banner.active) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = if (banner.active) "إخفاء البنر" else "تفعيل البنر",
                                tint = HarajBlue
                            )
                        }
                        IconButton(onClick = { onDeleteBanner(banner.id) }, enabled = !isBusy, modifier = Modifier.testTag("admin_delete_banner_${banner.id}")) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف البنر", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminWalletTopUpSection(
    searchedUser: UserProfile?,
    searchUserMessage: String?,
    isBusy: Boolean,
    onSearchUserByEmail: (String) -> Unit,
    onTopUpUser: (UserProfile, Long, String, onDone: () -> Unit) -> Unit
) {
    var emailQuery by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("50") }
    var noteInput by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(0.8.dp, HarajDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("البحث عن حساب معلن بالبريد الإلكتروني", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = emailQuery,
                        onValueChange = { emailQuery = it },
                        label = { Text("البريد الإلكتروني للمستخدم") },
                        placeholder = { Text("user@gmail.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HarajBlue, unfocusedBorderColor = HarajDivider),
                        modifier = Modifier.fillMaxWidth().testTag("admin_search_email_input")
                    )
                    Button(
                        onClick = { onSearchUserByEmail(emailQuery) },
                        enabled = !isBusy && emailQuery.contains("@"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HarajBlue,
                            contentColor = Color.White,
                            disabledContainerColor = HarajBlue.copy(alpha = 0.45f),
                            disabledContentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_search_user_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "بحث عن الحساب",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (searchUserMessage != null) {
                        Text(searchUserMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (searchedUser != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, HarajPriceGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(searchedUser.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(searchedUser.email.ifBlank { "بدون بريد محفوظ" }, style = MaterialTheme.typography.bodySmall, color = HarajTextSecondary)
                        if (searchedUser.phone.isNotBlank()) {
                            Text("الجوال: ${searchedUser.phone}", style = MaterialTheme.typography.bodySmall, color = HarajTextSecondary)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = HarajPriceGreenSoft) {
                            Text(
                                text = "الرصيد الحالي: ${searchedUser.walletPoints} عملة ذهبية 🪙",
                                style = MaterialTheme.typography.titleSmall,
                                color = HarajPriceGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("15", "50", "100", "500").forEach { preset ->
                                OutlinedButton(
                                    onClick = { amountInput = preset },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("+$preset")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("عدد العملات الذهبية المراد إضافتها 🪙") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("admin_topup_amount_input")
                        )

                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it.take(120) },
                            label = { Text("ملاحظة للسجل (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val pts = amountInput.toLongOrNull() ?: 0L
                                if (pts > 0L) {
                                    onTopUpUser(searchedUser, pts, noteInput) {
                                        noteInput = ""
                                    }
                                }
                            },
                            enabled = !isBusy && (amountInput.toLongOrNull() ?: 0L) > 0L,
                            colors = ButtonDefaults.buttonColors(containerColor = HarajPriceGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_confirm_topup_button")
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("شحن رصيد المحفظة الآن", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminModerationSection(
    listings: List<Listing>,
    reports: List<ListingReport>,
    isBusy: Boolean,
    onTogglePin: (Listing) -> Unit,
    onDeleteListing: (Listing) -> Unit,
    onDeleteReport: (String) -> Unit,
    onSeedListings: () -> Unit = {},
    onDeleteSeedListings: () -> Unit = {}
) {
    var filterQuery by remember { mutableStateOf("") }
    var showReportsOnly by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Listing?>(null) }
    var showDeleteSeedsConfirm by remember { mutableStateOf(false) }

    val seedCount = remember(listings) {
        listings.count { it.isDemoListing() }
    }

    if (showDeleteSeedsConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteSeedsConfirm = false },
            containerColor = Color.White,
            title = { Text("حذف الإعلانات الافتراضية") },
            text = {
                Text("هل أنت متأكد من حذف جميع الإعلانات الافتراضية ($seedCount إعلاناً)؟ لن تتأثر إعلانات العملاء الحقيقية.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteSeedsConfirm = false
                        onDeleteSeedListings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("تأكيد الحذف", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSeedsConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Color.White,
            title = { Text("حذف الإعلان بصلاحية المدير") },
            text = { Text("هل تريد حذف إعلان «${toDelete.title}» نهائياً؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteListing(toDelete)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف نهائي", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") }
            }
        )
    }

    val filtered = remember(listings, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) listings
        else listings.filter {
            it.title.lowercase().contains(q) ||
                it.sellerName.lowercase().contains(q) ||
                it.district.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, HarajBlue.copy(alpha = 0.25f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تعبئة السوق بالإعلانات الافتراضية",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HarajTextPrimary
                            )
                            Text(
                                text = "50 إعلاناً متنوعاً بدون أرقام جوالات (أول 6 مثبتة 👑)",
                                style = MaterialTheme.typography.bodySmall,
                                color = HarajTextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (seedCount > 0) HarajPriceGreenSoft else HarajBlueSoft
                        ) {
                            Text(
                                text = "$seedCount / 50",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (seedCount > 0) HarajPriceGreen else HarajBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onSeedListings,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_seed_listings_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "نشر 50 إعلاناً واقعياً متنوعاً 📦",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { showDeleteSeedsConfirm = true },
                        enabled = !isBusy && seedCount > 0,
                        border = BorderStroke(
                            1.dp,
                            if (seedCount > 0) MaterialTheme.colorScheme.error else HarajDivider
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_delete_seed_listings_button")
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                            tint = if (seedCount > 0) MaterialTheme.colorScheme.error else HarajTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "حذف الإعلانات الافتراضية 🗑️",
                            color = if (seedCount > 0) MaterialTheme.colorScheme.error else HarajTextSecondary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showReportsOnly,
                    onClick = { showReportsOnly = false },
                    label = { Text("جميع الإعلانات (${listings.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = HarajBlueSoft, selectedLabelColor = HarajBlue)
                )
                FilterChip(
                    selected = showReportsOnly,
                    onClick = { showReportsOnly = true },
                    label = { Text("البلاغات (${reports.size})") },
                    leadingIcon = { Icon(Icons.Filled.Flag, null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.errorContainer, selectedLabelColor = MaterialTheme.colorScheme.error)
                )
            }
        }

        if (showReportsOnly) {
            if (reports.isEmpty()) {
                item {
                    Text("لا توجد بلاغات معلّقة حالياً.", style = MaterialTheme.typography.bodyMedium, color = HarajTextSecondary)
                }
            } else {
                items(reports, key = { it.id }) { report ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(report.listingTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("السبب: ${report.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            if (report.details.isNotBlank()) {
                                Text(report.details, style = MaterialTheme.typography.bodySmall, color = HarajTextSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { onDeleteReport(report.id) }, enabled = !isBusy) {
                                    Text("إغلاق البلاغ", color = HarajBlue)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("بحث بالعنوان أو المعلن أو الحي...") },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = HarajTextSecondary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filtered, key = { it.id }) { item ->
                val imgRes = HarajConstants.drawableForKey(item.imageKey)
                val preview = if (LocalInspectionMode.current) painterResource(imgRes) else null
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(0.7.dp, if (item.pinned) HarajPinnedAmber else HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = imgRes,
                                contentDescription = item.title,
                                placeholder = preview,
                                error = preview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${item.sellerName} • ${item.district} • #${item.effectiveSerialNumber()}",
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
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onTogglePin(item) },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, HarajPinnedAmber),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (item.pinned) HarajPinnedSoft else Color.White,
                                    contentColor = HarajPinnedAmber
                                ),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("admin_pin_${item.id}")
                            ) {
                                Icon(Icons.Filled.PushPin, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (item.pinned) "إلغاء التثبيت" else "تثبيت مجاني", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { pendingDelete = item },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("admin_delete_${item.id}")
                            ) {
                                Icon(Icons.Filled.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حذف الإعلان", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminForceUpdateSection(
    currentSettings: AppSettings?,
    isBusy: Boolean,
    onSaveAppSettings: (minVersion: Long, minVersionName: String, updateUrl: String, updateMessage: String) -> Unit
) {
    var minVersionInput by remember(currentSettings?.minVersion) {
        mutableStateOf((currentSettings?.minVersion ?: BuildConfig.VERSION_CODE.toLong()).toString())
    }
    var minVersionNameInput by remember(currentSettings?.minVersionName) {
        mutableStateOf(currentSettings?.minVersionName ?: BuildConfig.VERSION_NAME)
    }
    var updateUrlInput by remember(currentSettings?.updateUrl) {
        mutableStateOf(currentSettings?.updateUrl.orEmpty())
    }
    var updateMessageInput by remember(currentSettings?.updateMessage) {
        mutableStateOf(
            currentSettings?.updateMessage.orEmpty().ifBlank {
                "يتوفر إصدار أحدث من تطبيق حراج الأحساء يتضمن تحسينات مهمة في الأداء والأمان."
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(0.8.dp, HarajDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("نظام التحديث الإجباري للعملاء", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(shape = RoundedCornerShape(10.dp), color = HarajBlueSoft, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "إصدار التطبيق الحالي: ${BuildConfig.VERSION_NAME} (رمز الإصدار: ${BuildConfig.VERSION_CODE}). إذا كان رمز min_version أعلى من إصدار العميل ستظهر له نافذة التحديث الإجباري تلقائياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajBlue,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    OutlinedTextField(
                        value = minVersionInput,
                        onValueChange = { minVersionInput = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("الحد الأدنى للإصدار (min_version)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("admin_min_version_input")
                    )

                    OutlinedTextField(
                        value = minVersionNameInput,
                        onValueChange = { minVersionNameInput = it.take(30) },
                        label = { Text("اسم الإصدار الظاهر (مثال: 2.0)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = updateUrlInput,
                        onValueChange = { updateUrlInput = it },
                        label = { Text("رابط التحديث (https://...)") },
                        placeholder = { Text("https://play.google.com/store/apps/details?id=...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_update_url_input")
                    )

                    OutlinedTextField(
                        value = updateMessageInput,
                        onValueChange = { updateMessageInput = it.take(400) },
                        label = { Text("رسالة التحديث للعملاء") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val minVer = (minVersionInput.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                            onSaveAppSettings(minVer, minVersionNameInput, updateUrlInput, updateMessageInput)
                        },
                        enabled = !isBusy && (minVersionInput.toLongOrNull() ?: 0L) >= 1L,
                        colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_save_update_settings_button")
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ إعدادات التحديث الإجباري", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRevenueSection(
    adConfig: AdMobConfig,
    subscriptions: List<MerchantSubscription>,
    commissionTransfers: List<CommissionTransfer>,
    manualEarnings: ManualOwnerEarnings,
    searchedUser: UserProfile?,
    commissionRate: Double = DEFAULT_COMMISSION_RATE,
    onSaveCommissionRate: (Double) -> Unit = {},
    isBusy: Boolean = false,
    onSaveAdConfig: (AdMobConfig) -> Unit,
    onActivateSubscription: (email: String, tier: SubscriptionTier, verified: Boolean) -> Unit,
    onUpdateTransferStatus: (transferId: String, status: String) -> Unit,
    onAddManualEarnings: (OwnerEarningCategory, Long) -> Unit,
    onResetOwnerEarnings: () -> Unit
) {
    var adsEnabled by remember(adConfig.adsEnabled) { mutableStateOf(adConfig.adsEnabled) }
    var bannerId by remember(adConfig.bannerAdUnitId) { mutableStateOf(adConfig.bannerAdUnitId) }
    var interstitialId by remember(adConfig.interstitialAdUnitId) { mutableStateOf(adConfig.interstitialAdUnitId) }
    var rewardedId by remember(adConfig.rewardedAdUnitId) { mutableStateOf(adConfig.rewardedAdUnitId) }
    var savedAdMsg by remember { mutableStateOf(false) }

    var subEmail by remember(searchedUser?.email) { mutableStateOf(searchedUser?.email.orEmpty()) }
    var selectedTier by remember { mutableStateOf(SubscriptionTier.GOLD) }
    var markVerified by remember { mutableStateOf(true) }
    var subSavedMsg by remember { mutableStateOf<String?>(null) }

    var showAddEarningsDialog by remember { mutableStateOf(false) }
    var manualCategory by remember { mutableStateOf(OwnerEarningCategory.POINTS) }
    var manualAmountText by remember { mutableStateOf("") }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val summary = remember(subscriptions, commissionTransfers, manualEarnings) {
        MonetizationManager.computeOwnerEarningsSummary(subscriptions, commissionTransfers, manualEarnings)
    }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    if (showAddEarningsDialog) {
        AlertDialog(
            onDismissRequest = { showAddEarningsDialog = false },
            title = { Text("إضافة أرباح يدوياً", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("اختر مصدر الربح:", style = MaterialTheme.typography.labelLarge, color = HarajTextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(OwnerEarningCategory.entries) { cat ->
                            FilterChip(
                                selected = manualCategory == cat,
                                onClick = { manualCategory = cat },
                                label = { Text(cat.titleAr, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HarajPriceGreenSoft,
                                    selectedLabelColor = HarajPriceGreen
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = manualAmountText,
                        onValueChange = { raw -> manualAmountText = raw.filter { it.isDigit() }.take(9) },
                        label = { Text("المبلغ بالريال السعودي (ر.س)") },
                        placeholder = { Text("مثال: 250") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("owner_manual_earnings_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = manualAmountText.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onAddManualEarnings(manualCategory, amt)
                            manualAmountText = ""
                            showAddEarningsDialog = false
                        }
                    },
                    enabled = (manualAmountText.toLongOrNull() ?: 0L) > 0L,
                    colors = ButtonDefaults.buttonColors(containerColor = HarajPriceGreen, contentColor = Color.White),
                    modifier = Modifier.testTag("owner_confirm_add_earnings_button")
                ) {
                    Text("إضافة للمحفظة", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEarningsDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("تصفير أرباح المحفظة", fontWeight = FontWeight.Bold) },
            text = {
                Text("هل أنت متأكد من تصفير إجمالي الأرباح الحالية في محفظة المالك (شحن العملات الذهبية، اشتراكات التوثيق، وعمولات البيع ${formatCommissionPercent(commissionRate)})؟ سيبدأ الحساب من الصفر ابتداءً من الآن.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetOwnerEarnings()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                    modifier = Modifier.testTag("owner_confirm_reset_earnings_button")
                ) {
                    Text("تأكيد التصفير", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) { Text("تراجع") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = HarajPriceGreen)
                Text(
                    text = "محفظة المالك والأرباح 💰",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = HarajTextPrimary
                )
            }
        }

        // 0. Owner Wallet Summary Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth().testTag("owner_wallet_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(HarajBlueDark, HarajPriceGreen)))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إجمالي أرباح التطبيق",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            HarajPriceWithRiyal(
                                amount = summary.totalSar,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                badgeSize = 18.dp,
                                iconSize = 18.dp,
                                badgeColor = Color.White.copy(alpha = 0.25f),
                                badgeIconTint = Color.White,
                                showZeroAsSom = false
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    // 3 Organized Breakdown Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OwnerEarningTile(
                            label = "شحن العملات الذهبية 🪙",
                            amountText = formatter.format(summary.pointsRechargeSar),
                            modifier = Modifier.weight(1f)
                        )
                        OwnerEarningTile(
                            label = "اشتراكات التوثيق",
                            amountText = formatter.format(summary.subscriptionsSar),
                            modifier = Modifier.weight(1f)
                        )
                        OwnerEarningTile(
                            label = "عمولات ${formatCommissionPercent(commissionRate)}",
                            amountText = formatter.format(summary.commissionsSar),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Action Buttons: Add Manual Earnings + Reset Earnings
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showAddEarningsDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = HarajBlueDark),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1.3f).height(48.dp).testTag("owner_add_earnings_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة أرباح يدوياً", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { showResetConfirmDialog = true },
                            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.85f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(0.95f).height(48.dp).testTag("owner_reset_earnings_button")
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تصفير الأرباح", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 0.5. Live Commission Rate Management Card
        item {
            var commissionInput by remember(commissionRate) {
                mutableStateOf(
                    if (commissionRate == commissionRate.toLong().toDouble()) {
                        commissionRate.toLong().toString()
                    } else {
                        commissionRate.toString()
                    }
                )
            }
            var commissionSavedMsg by remember { mutableStateOf<String?>(null) }
            val currentRateLabel = remember(commissionRate) { formatCommissionPercent(commissionRate) }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, HarajPriceGreen.copy(alpha = 0.5f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_commission_rate_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Text("📊", fontSize = 20.sp)
                            Column {
                                Text(
                                    text = "نسبة عمولة التطبيق (%)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HarajTextPrimary
                                )
                                Text(
                                    text = "تعديل النسبة الرسمية التي تطبق على حاسبة ومعاهدة العمولة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HarajTextSecondary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = HarajPriceGreenSoft
                        ) {
                            Text(
                                text = "الحالية: $currentRateLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = HarajPriceGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Quick presets chips (1%, 2.5%, 5%)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "خيارات سريعة:",
                            style = MaterialTheme.typography.labelSmall,
                            color = HarajTextSecondary
                        )
                        listOf("1", "2.5", "5").forEach { preset ->
                            val isSel = commissionInput.trim() == preset
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    commissionInput = preset
                                    commissionSavedMsg = null
                                },
                                label = { Text("$preset%") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HarajPriceGreenSoft,
                                    selectedLabelColor = HarajPriceGreen
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = commissionInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { ch -> ch.isDigit() || ch == '.' }
                            commissionInput = filtered.take(6)
                            commissionSavedMsg = null
                        },
                        label = { Text("نسبة العمولة كنسبة مئوية (مثال: 2.5 أو 5)") },
                        placeholder = { Text("2.5") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HarajPriceGreen,
                            unfocusedBorderColor = HarajDivider
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_commission_rate_input")
                    )

                    Button(
                        onClick = {
                            val parsed = commissionInput.toDoubleOrNull()
                            if (parsed != null && parsed in 0.0..50.0) {
                                onSaveCommissionRate(parsed)
                                commissionSavedMsg = "تم حفظ وتطبيق نسبة العمولة (${formatCommissionPercent(parsed)}) مباشرة ✅"
                            }
                        },
                        enabled = !isBusy && (commissionInput.toDoubleOrNull()?.let { it in 0.0..50.0 } ?: false),
                        colors = ButtonDefaults.buttonColors(containerColor = HarajPriceGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_save_commission_rate_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "حفظ النسبة وتطبيقها فوراً",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    if (commissionSavedMsg != null) {
                        Text(
                            text = commissionSavedMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajPriceGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 1. Google AdMob Unit IDs Configuration
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(0.8.dp, HarajDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إدارة معرفات Google AdMob", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("يمكنك تبديل المعرفات التجريبية بالحقيقية مباشرة دون تعديل الكود", style = MaterialTheme.typography.bodySmall, color = HarajTextSecondary)
                        }
                        Switch(
                            checked = adsEnabled,
                            onCheckedChange = { adsEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = HarajPriceGreen),
                            modifier = Modifier.testTag("admin_ads_enabled_switch")
                        )
                    }

                    OutlinedTextField(
                        value = bannerId,
                        onValueChange = { bannerId = it },
                        label = { Text("معرف إعلان البانر (Banner Unit ID)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_banner_ad_id_input")
                    )
                    OutlinedTextField(
                        value = interstitialId,
                        onValueChange = { interstitialId = it },
                        label = { Text("معرف الإعلان البيني (Interstitial Unit ID)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_interstitial_ad_id_input")
                    )
                    OutlinedTextField(
                        value = rewardedId,
                        onValueChange = { rewardedId = it },
                        label = { Text("معرف إعلان المكافأة (Rewarded Unit ID)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_rewarded_ad_id_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                bannerId = AdMobDefaults.TEST_BANNER_ID
                                interstitialId = AdMobDefaults.TEST_INTERSTITIAL_ID
                                rewardedId = AdMobDefaults.TEST_REWARDED_ID
                                savedAdMsg = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(0.42f).height(52.dp)
                        ) {
                            Text("القيم التجريبية", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = {
                                onSaveAdConfig(
                                    AdMobConfig(
                                        adsEnabled = adsEnabled,
                                        bannerAdUnitId = bannerId,
                                        interstitialAdUnitId = interstitialId,
                                        rewardedAdUnitId = rewardedId
                                    )
                                )
                                savedAdMsg = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = HarajBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(0.58f).height(52.dp).testTag("admin_save_admob_button")
                        ) {
                            Text("حفظ معرفات الإعلانات", fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                        }
                    }

                    if (savedAdMsg) {
                        Text("تم حفظ وتطبيق إعدادات AdMob بنجاح ✅", style = MaterialTheme.typography.bodySmall, color = HarajPriceGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Merchant VIP Subscription & Verification Activator
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, HarajPinnedAmber.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.WorkspacePremium, null, tint = HarajPinnedAmber)
                        Text("تفعيل اشتراكات التجار وشارة التوثيق ✓", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = subEmail,
                        onValueChange = { subEmail = it },
                        label = { Text("البريد الإلكتروني للتاجر") },
                        placeholder = { Text("merchant@gmail.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth().testTag("admin_vip_email_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SubscriptionTier.entries) { tier ->
                            val label = when (tier) {
                                SubscriptionTier.NONE -> "إلغاء الباقة"
                                SubscriptionTier.SILVER -> "فضي (150 عملة 🪙)"
                                SubscriptionTier.GOLD -> "ذهبي (400 عملة 🪙)"
                                SubscriptionTier.SHOWROOM -> "معارض (900 عملة 🪙)"
                            }
                            FilterChip(
                                selected = selectedTier == tier,
                                onClick = { selectedTier = tier },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HarajPinnedSoft,
                                    selectedLabelColor = HarajPinnedAmber
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Verified, null, tint = HarajPriceGreen, modifier = Modifier.size(18.dp))
                            Text("تفعيل شارة التوثيق الخضراء ✓", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = markVerified, onCheckedChange = { markVerified = it })
                    }

                    Button(
                        onClick = {
                            val clean = subEmail.trim().lowercase()
                            if (clean.contains("@")) {
                                onActivateSubscription(clean, selectedTier, markVerified)
                                subSavedMsg = "تم تحديث اشتراك $clean إلى: ${selectedTier.titleAr}"
                            }
                        },
                        enabled = subEmail.contains("@"),
                        colors = ButtonDefaults.buttonColors(containerColor = HarajPinnedAmber, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_activate_vip_button")
                    ) {
                        Text("تفعيل الاشتراك والتوثيق الآن", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    if (subSavedMsg != null) {
                        Text(subSavedMsg!!, style = MaterialTheme.typography.bodySmall, color = HarajPriceGreen, fontWeight = FontWeight.Bold)
                    }

                    if (subscriptions.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("التجار المفعّلون (${subscriptions.size}):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        subscriptions.forEach { sub ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = HarajBackground,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(sub.email, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${sub.tier.titleAr} • ${if (sub.verified) "موثّق ✓" else "غير موثّق"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HarajTextSecondary
                                        )
                                        if (sub.isActive() && sub.expiresAtMillis > System.currentTimeMillis()) {
                                            SubscriptionCountdownCompact(
                                                tier = sub.tier,
                                                expiresAtMillis = sub.expiresAtMillis
                                            )
                                        }
                                    }
                                    TextButton(onClick = { onActivateSubscription(sub.email, SubscriptionTier.NONE, false) }) {
                                        Text("إيقاف", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Commission Transfer Reviews
        item {
            Text(
                text = "مراجعة واعتماد حوالات العمولة (${formatCommissionPercent(commissionRate)}) — (${commissionTransfers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HarajTextPrimary
            )
        }

        if (commissionTransfers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(0.7.dp, HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد طلبات تأكيد تحويل عمولة جديدة حالياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HarajTextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(commissionTransfers, key = { it.id }) { transfer ->
                val statusLabel = when (transfer.status) {
                    "approved" -> "معتمد ✓"
                    "rejected" -> "مرفوض"
                    else -> "قيد المراجعة"
                }
                val statusColor = when (transfer.status) {
                    "approved" -> HarajPriceGreen
                    "rejected" -> MaterialTheme.colorScheme.error
                    else -> HarajPinnedAmber
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(0.9.dp, statusColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(transfer.senderName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.14f)) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "المبلغ: ${transfer.amountSar}",
                                style = MaterialTheme.typography.bodySmall,
                                color = HarajTextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            SaudiRiyalIcon(tint = HarajPriceGreen, size = 14.dp)
                            Text(
                                text = "• إعلان: ${transfer.listingSerial.ifBlank { "غير محدد" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = HarajTextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (transfer.userEmail.isNotBlank()) {
                            Text("الحساب: ${transfer.userEmail}", style = MaterialTheme.typography.labelSmall, color = HarajTextSecondary)
                        }
                        if (transfer.note.isNotBlank()) {
                            Text("ملاحظة: ${transfer.note}", style = MaterialTheme.typography.labelSmall, color = HarajTextSecondary)
                        }
                        if (transfer.status == "pending") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                Button(
                                    onClick = { onUpdateTransferStatus(transfer.id, "approved") },
                                    colors = ButtonDefaults.buttonColors(containerColor = HarajPriceGreen, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("approve_transfer_${transfer.id}")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("اعتماد", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onUpdateTransferStatus(transfer.id, "rejected") },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("reject_transfer_${transfer.id}")
                                ) {
                                    Icon(Icons.Filled.Close, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("رفض", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerEarningTile(
    label: String,
    amountText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                SaudiRiyalIcon(tint = Color.White, size = 13.dp)
            }
        }
    }
}

@Composable
private fun AdminPaymentRequestsSection(
    requests: List<PaymentRequest>,
    isBusy: Boolean,
    onApprove: (PaymentRequest) -> Unit,
    onReject: (PaymentRequest) -> Unit
) {
    val pending = remember(requests) { requests.filter { it.isPending() } }
    val processed = remember(requests) { requests.filterNot { it.isPending() } }
    val totalPendingSar = remember(pending) { pending.sumOf { it.priceSar } }
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_payment_requests_list")
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(listOf(HarajBlue, HarajBlueDark))
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "طلبات شحن العملات الذهبية 💳",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "لا تُضاف أي عملات قبل مراجعة واعتماد المدير يدوياً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${pending.size} معلق",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFFFFD166),
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = nf.format(totalPendingSar),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    SaudiRiyalIcon(tint = Color.White, size = 13.dp)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pending.isEmpty() && processed.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CreditCard,
                            contentDescription = null,
                            tint = HarajTextSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "لا توجد طلبات شحن بالبطاقة حالياً",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HarajTextPrimary
                        )
                        Text(
                            text = "عند إرسال أي عميل طلب شحن، سيظهر هنا فوراً مع إشعار للمالك.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (pending.isNotEmpty()) {
            item {
                Text(
                    text = "الطلبات المعلقة بانتظار المراجعة (${pending.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD97706),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            items(pending, key = { it.id }) { req ->
                PaymentRequestAdminCard(
                    request = req,
                    isBusy = isBusy,
                    onApprove = { onApprove(req) },
                    onReject = { onReject(req) }
                )
            }
        }

        if (processed.isNotEmpty()) {
            item {
                Text(
                    text = "السجل السابق (${processed.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HarajTextSecondary,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)
                )
            }
            items(processed, key = { it.id }) { req ->
                PaymentRequestAdminCard(
                    request = req,
                    isBusy = isBusy,
                    onApprove = {},
                    onReject = {}
                )
            }
        }
    }
}

@Composable
private fun PaymentRequestAdminCard(
    request: PaymentRequest,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }
    val statusBg = when {
        request.isApproved() -> HarajPriceGreenSoft
        request.isRejected() -> Color(0xFFFEF2F2)
        else -> Color(0xFFFFFBEB)
    }
    val statusFg = when {
        request.isApproved() -> HarajPriceGreen
        request.isRejected() -> Color(0xFFDC2626)
        else -> Color(0xFFB45309)
    }
    val statusLabel = when {
        request.isApproved() -> "مكتمل ✅"
        request.isRejected() -> "مرفوض ❌"
        else -> "معلق ⏳"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(
            width = if (request.isPending()) 1.5.dp else 0.8.dp,
            color = if (request.isPending()) HarajPinnedAmber else HarajDivider
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_request_card_${request.id}")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.userName.ifBlank { "عميل حراج الأحساء" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = HarajTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = HarajConstants.formatRelativeTimeArabic(request.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = HarajTextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HarajBlueSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = request.packageLabel.ifBlank { "باقة عملات ذهبية" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = HarajBlue
                        )
                        Text(
                            text = "+${nf.format(request.points)} عملة ذهبية 🪙",
                            style = MaterialTheme.typography.labelMedium,
                            color = HarajBlueDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HarajBlue
                    ) {
                        HarajPriceWithRiyal(
                            amount = request.priceSar,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            badgeSize = 18.dp,
                            iconSize = 18.dp,
                            badgeColor = Color.White.copy(alpha = 0.22f),
                            badgeIconTint = Color.White,
                            showZeroAsSom = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (request.email.isNotBlank()) {
                    Text(
                        text = "البريد: ${request.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = HarajTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (request.phone.isNotBlank()) {
                    Text(
                        text = "الجوال: ${request.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = HarajTextSecondary
                    )
                }
                Text(
                    text = "البطاقة: •••• •••• •••• ${request.cardLast4.ifBlank { "----" }}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = HarajTextPrimary
                )
            }

            if (request.isPending()) {
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HarajBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("approve_payment_${request.id}")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "اعتماد وإضافة العملات ✅",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, Color(0xFFDC2626)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .testTag("reject_payment_${request.id}")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "رفض الطلب ❌",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

