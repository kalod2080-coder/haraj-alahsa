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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.data.AppSettings
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.ListingReport
import com.example.data.PromoBanner
import com.example.data.UserProfile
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
    onSaveAppSettings: (minVersion: Long, minVersionName: String, updateUrl: String, updateMessage: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "البنرات" to Icons.Filled.Campaign,
        "شحن النقاط" to Icons.Filled.AccountBalanceWallet,
        "الرقابة" to Icons.Filled.Gavel,
        "التحديث الإجباري" to Icons.Filled.SystemUpdate
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
    ) {
        // Admin Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HarajBlueDark)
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
                    text = "إدارة حراج الأحساء (${allListings.size} إعلان • ${reports.size} بلاغ)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        // Balanced 4 Admin Tabs with stacked icon + full Arabic label (no clipping on compact screens)
        TabRow(
            selectedTabIndex = selectedTab,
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
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) HarajBlue else HarajTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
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
            0 -> AdminBannersSection(
                banners = banners,
                isBusy = isBusy,
                onAddBanner = onAddBanner,
                onToggleActive = onToggleBannerActive,
                onDeleteBanner = onDeleteBanner
            )
            1 -> AdminWalletTopUpSection(
                searchedUser = searchedUser,
                searchUserMessage = searchUserMessage,
                isBusy = isBusy,
                onSearchUserByEmail = onSearchUserByEmail,
                onTopUpUser = onTopUpUser
            )
            2 -> AdminModerationSection(
                listings = allListings,
                reports = reports,
                isBusy = isBusy,
                onTogglePin = onTogglePinListing,
                onDeleteListing = onDeleteListing,
                onDeleteReport = onDeleteReport
            )
            3 -> AdminForceUpdateSection(
                currentSettings = appSettings,
                isBusy = isBusy,
                onSaveAppSettings = onSaveAppSettings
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
                                text = "الرصيد الحالي: ${searchedUser.walletPoints} نقطة",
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
                            label = { Text("عدد النقاط المراد إضافتها") },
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
    onDeleteReport: (String) -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    var showReportsOnly by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Listing?>(null) }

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
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_update_settings_button")
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ إعدادات التحديث الإجباري", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
