package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AdMobConfig
import com.example.data.HarajCompanyInfo
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.PromoBanner
import com.example.ui.UiState
import com.example.ui.components.HarajBannerAd
import com.example.ui.components.HarajListingCard
import com.example.ui.components.LocationPickerDialog
import com.example.ui.components.PromoBannerCarousel
import com.example.ui.components.SaudiRiyalIcon
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPriceGreen

private data class QuickStory(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val ringColor: Color,
    val onSelectAction: () -> Unit
)

/**
 * Single LazyColumn HomeScreen architecture for silky-smooth 60fps scrolling:
 * - Fixed sleek top search bar (Royal Dark Green) with statusBarsPadding.
 * - ONE unified LazyColumn hosting Quick Stories (72dp), Categories strip,
 *   Filter bar, Promo Banners (135dp), Merchant Booking CTA, Pinned Listings,
 *   and Latest Listings — zero nested vertical scrolls, zero bouncing NestedScrollConnection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    searchQuery: String,
    selectedCategory: String,
    selectedDistrict: String,
    listingsState: UiState<List<Listing>>,
    walletPoints: Long,
    isGuest: Boolean = false,
    banners: List<PromoBanner> = HarajConstants.DEFAULT_PROMO_BANNERS,
    adConfig: AdMobConfig = AdMobConfig(),
    selectedSortMode: String = "default",
    nearbyOnly: Boolean = false,
    verifiedSellerIds: Set<String> = emptySet(),
    expiredSellerIds: Set<String> = emptySet(),
    isRefreshing: Boolean = false,
    scrollToTopTrigger: Int = 0,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onDistrictSelected: (String) -> Unit,
    onSortModeSelected: (String) -> Unit = {},
    onToggleNearby: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onListingClick: (Listing) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenWallet: () -> Unit,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenBannerBooking: () -> Unit = {},
    onOpenAboutApp: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenDeleteAccountRequest: () -> Unit = {},
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDistrictMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    var localRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val quickStories = remember {
        listOf(
            QuickStory("nearby", "عروض قريبة", Icons.Filled.NearMe, HarajBlue, HarajBlue.copy(alpha = 0.7f)) {
                onToggleNearby()
            },
            QuickStory("lost", "مفقودات", Icons.Filled.TravelExplore, Color(0xFFD97706), Color(0xFFF59E0B)) {
                onCategorySelected("الكل")
                onSearchQueryChanged("مفقود")
            },
            QuickStory("dates", "تمر الأحساء", Icons.Filled.Spa, HarajPriceGreen, HarajPriceGreen) {
                onSearchQueryChanged("")
                onCategorySelected("تمر الأحساء ومنتجات زراعية")
            },
            QuickStory("cars", "سيارات", Icons.Filled.DirectionsCar, Color(0xFF0284C7), Color(0xFF38BDF8)) {
                onSearchQueryChanged("")
                onCategorySelected("سيارات")
            },
            QuickStory("realestate", "عقارات", Icons.Filled.HomeWork, Color(0xFF0F766E), Color(0xFF14B8A6)) {
                onSearchQueryChanged("")
                onCategorySelected("عقارات")
            }
        )
    }

    val activeBanners = remember(banners) { banners.filter { it.active } }

    if (showDistrictMenu) {
        LocationPickerDialog(
            selectedLocation = selectedDistrict,
            includeAllOption = true,
            title = "مدن الشرقية وأحياء وقرى الأحساء",
            onSelect = { onDistrictSelected(it) },
            onDismiss = { showDistrictMenu = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Fixed sleek Royal Navy top search bar (stable, zero layout jump while scrolling)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("home_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "القائمة الجانبية",
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "بحث",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "ابحث في حراج الأحساء...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChanged,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(HarajBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChanged("") },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "مسح البحث",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.2.dp, Color(0xFFD4AF37)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .height(36.dp)
                        .clickable(onClick = onOpenWallet)
                        .testTag("home_top_gold_coins_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(text = "🪙", fontSize = 14.sp)
                        Text(
                            text = if (isGuest) "دخول" else "$walletPoints",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFB45309)
                        )
                        Text(
                            text = "عملة",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB45309)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenAiAssistant,
                    modifier = Modifier.testTag("open_ai_assistant_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "مساعد حراج الأحساء الذكي",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Single unified LazyColumn for the entire Home feed (60fps, zero nested vertical scrolls)
        val bottomListPadding = if (adConfig.adsEnabled) 8.dp else 90.dp
        PullToRefreshBox(
            isRefreshing = isRefreshing || localRefreshing,
            onRefresh = {
                localRefreshing = true
                onRefresh()
                coroutineScope.launch {
                    kotlinx.coroutines.delay(650L)
                    localRefreshing = false
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 0.dp, bottom = bottomListPadding),
                modifier = Modifier.fillMaxSize()
            ) {
            // 1. Compact Quick Stories Strip (72.dp height)
            item(key = "quick_stories", contentType = "stories") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(quickStories, key = { it.id }) { story ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .width(62.dp)
                                    .clickable(onClick = story.onSelectAction)
                                    .testTag("story_chip_${story.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(1.8.dp, story.ringColor, CircleShape)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(story.tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = story.icon,
                                        contentDescription = story.label,
                                        tint = story.tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = story.label,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline)
            }

            // 2. Flat Text Categories Strip with Royal Green Underline
            item(key = "categories_strip", contentType = "categories") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(HarajConstants.CATEGORIES, key = { it }) { category ->
                            val isSelected = category == selectedCategory
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(IntrinsicSize.Max)
                                    .clickable { onCategorySelected(category) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("category_chip_$category")
                            ) {
                                Text(
                                    text = category,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline)
            }

            // 3. Compact Filter Bar (كل الأحياء ▼ | تصفية | القريب)
            item(key = "filter_bar", contentType = "filters") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1.25f)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedDistrict != "كل الأحياء") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selectedDistrict != "كل الأحياء") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clickable { showDistrictMenu = true }
                                    .testTag("district_dropdown_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = if (selectedDistrict != "كل الأحياء") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = selectedDistrict,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selectedDistrict != "كل الأحياء") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            val sortLabel = when (selectedSortMode) {
                                "latest" -> "الأحدث"
                                "price_low" -> "الأرخص"
                                "price_high" -> "الأغلى"
                                else -> "تصفية"
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedSortMode != "default") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selectedSortMode != "default") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clickable { showFilterMenu = true }
                                    .testTag("filter_sort_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FilterList,
                                        contentDescription = null,
                                        tint = if (selectedSortMode != "default") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = sortLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selectedSortMode != "default") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showFilterMenu,
                                onDismissRequest = { showFilterMenu = false }
                            ) {
                                listOf(
                                    "default" to "المثبّتة والأحدث",
                                    "latest" to "الأحدث فقط",
                                    "price_low" to "الأقل سعراً",
                                    "price_high" to "الأعلى سعراً"
                                ).forEach { (key, title) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = title,
                                                fontWeight = if (key == selectedSortMode) FontWeight.Bold else FontWeight.Normal,
                                                color = if (key == selectedSortMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            onSortModeSelected(key)
                                            showFilterMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (nearbyOnly) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                0.8.dp,
                                if (nearbyOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(0.95f)
                                .height(38.dp)
                                .clickable(onClick = onToggleNearby)
                                .testTag("filter_nearby_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NearMe,
                                    contentDescription = null,
                                    tint = if (nearbyOnly) MaterialTheme.colorScheme.primary else HarajPriceGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "القريب",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (nearbyOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 4. Compact Promo Banners Carousel (~135.dp total height)
            if (activeBanners.isNotEmpty()) {
                item(key = "promo_banners", contentType = "banners") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        PromoBannerCarousel(
                            banners = activeBanners,
                            onBannerCategoryClick = { category ->
                                onSearchQueryChanged("")
                                onCategorySelected(category)
                            }
                        )
                    }
                }
            }

            // 5. Compact Merchant Banner Booking Strip (48.dp touch target)
            item(key = "banner_booking_strip", contentType = "banner_cta") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, HarajPinnedAmber.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .height(48.dp)
                        .clickable { onOpenBannerBooking() }
                        .testTag("home_book_banner_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "احجز بنرك الإعلاني في الرئيسية 📢",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF78350F),
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "200 🪙 أو 59",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = HarajBlue,
                                maxLines = 1
                            )
                            SaudiRiyalIcon(tint = HarajBlue, size = 13.dp)
                            Text(
                                text = "←",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = HarajBlue,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline)
            }

            // 6. Listings States (Loading / Error / Empty / Pinned + Latest)
            when (listingsState) {
                is UiState.Loading -> {
                    item(key = "loading_state", contentType = "placeholder") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = HarajBlue)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "جاري تحميل عروض الأحساء...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "error_state", contentType = "placeholder") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "تعذر تحديث القائمة الآن، يتم عرض آخر البيانات المحفوظة.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val listings = listingsState.data
                    if (listings.isEmpty()) {
                        item(key = "empty_state", contentType = "placeholder") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.SearchOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(54.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "لا توجد عروض مطابقة لبحثك حالياً",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "جرّب تغيير الحي أو التصنيف أو أضف عرضك الجديد الآن.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        val pinnedListings = listings.filter { it.pinned }
                        val regularListings = listings.filter { !it.pinned }

                        if (pinnedListings.isNotEmpty()) {
                            item(key = "pinned_section_header", contentType = "section_header") {
                                Surface(
                                    color = Color(0xFFFFFBEB),
                                    border = BorderStroke(0.8.dp, Color(0xFFD4AF37).copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pinned_listings_header")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(text = "👑", fontSize = 15.sp)
                                            Text(
                                                text = "الإعلانات المثبتة 👑",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF92400E)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFFEF3C7),
                                            border = BorderStroke(0.8.dp, Color(0xFFD4AF37))
                                        ) {
                                            Text(
                                                text = "${pinnedListings.size} إعلان مميز",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFB45309),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            items(
                                items = pinnedListings,
                                key = { it.id },
                                contentType = { "listing" }
                            ) { listing ->
                                val isSellerVerified = verifiedSellerIds.contains(listing.userId) ||
                                    (listing.verifiedSeller && !expiredSellerIds.contains(listing.userId))
                                HarajListingCard(
                                    listing = listing,
                                    isVerifiedSellerOverride = isSellerVerified,
                                    onClick = { onListingClick(listing) }
                                )
                            }
                        }

                        if (regularListings.isNotEmpty()) {
                            item(key = "regular_section_header", contentType = "section_header") {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("latest_listings_header")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(text = "📢", fontSize = 14.sp)
                                            Text(
                                                text = "أحدث العروض",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface
                                        ) {
                                            Text(
                                                text = "${regularListings.size} عرض",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            items(
                                items = regularListings,
                                key = { it.id },
                                contentType = { "listing" }
                            ) { listing ->
                                val isSellerVerified = verifiedSellerIds.contains(listing.userId) ||
                                    (listing.verifiedSeller && !expiredSellerIds.contains(listing.userId))
                                HarajListingCard(
                                    listing = listing,
                                    isVerifiedSellerOverride = isSellerVerified,
                                    onClick = { onListingClick(listing) }
                                )
                            }
                        }
                    }
                }
            }

            // Official Company Copyright & Compliance Footer
            item(key = "home_company_footer", contentType = "footer") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                            .testTag("home_company_footer")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = HarajCompanyInfo.COPYRIGHT_TEXT,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "الدعم الفني: ${HarajCompanyInfo.SUPPORT_EMAIL}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = HarajBlue,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${HarajCompanyInfo.SUPPORT_EMAIL}"))
                                        runCatching { context.startActivity(intent) }
                                            .onFailure {
                                                Toast.makeText(
                                                    context,
                                                    "الدعم الفني: ${HarajCompanyInfo.SUPPORT_EMAIL}",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "عن التطبيق",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HarajBlue,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onOpenAboutApp)
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                        .testTag("footer_about_link")
                                )
                                Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "سياسة الخصوصية",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HarajBlue,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onOpenPrivacyPolicy)
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                        .testTag("footer_privacy_link")
                                )
                                Text("•", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "طلب حذف الحساب",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB91C1C),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onOpenDeleteAccountRequest)
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                        .testTag("footer_delete_account_link")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Commercial AdMob Banner Strip anchored cleanly above HarajBottomBar
        if (adConfig.adsEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp)
            ) {
                HarajBannerAd(
                    adUnitId = adConfig.effectiveBannerId(),
                    adsEnabled = adConfig.adsEnabled,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
