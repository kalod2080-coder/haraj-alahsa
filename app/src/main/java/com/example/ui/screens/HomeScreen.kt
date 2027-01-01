package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AdMobConfig
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.PromoBanner
import com.example.ui.UiState
import com.example.ui.components.HarajBannerAd
import com.example.ui.components.HarajListingCard
import com.example.ui.components.PromoBannerCarousel
import com.example.ui.theme.HarajBlue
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
    modifier: Modifier = Modifier
) {
    var showDistrictMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    var isHeaderVisible by remember { mutableStateOf(true) }
    var scrollAccumulator by remember { mutableFloatStateOf(0f) }

    val nestedScrollConnection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < -4f) {
                    scrollAccumulator = (scrollAccumulator + delta).coerceAtMost(0f)
                    if (scrollAccumulator < -20f &&
                        (listState.canScrollForward || listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)
                    ) {
                        isHeaderVisible = false
                    }
                } else if (delta > 4f) {
                    scrollAccumulator = (scrollAccumulator + delta).coerceAtLeast(0f)
                    if (scrollAccumulator > 16f) {
                        isHeaderVisible = true
                    }
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(selectedCategory, selectedDistrict, selectedSortMode, nearbyOnly, searchQuery) {
        isHeaderVisible = true
        scrollAccumulator = 0f
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                listState.isScrollInProgress
            )
        }.collect { (index, offset, scrolling) ->
            if (!scrolling && index == 0 && offset <= 8) {
                isHeaderVisible = true
                scrollAccumulator = 0f
            }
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
                onCategorySelected("نوادر الأحساء")
            },
            QuickStory("cars", "سيارات", Icons.Filled.DirectionsCar, Color(0xFF0284C7), Color(0xFF38BDF8)) {
                onSearchQueryChanged("")
                onCategorySelected("سيارات")
            },
            QuickStory("realestate", "عقارات", Icons.Filled.HomeWork, Color(0xFF0F766E), Color(0xFF14B8A6)) {
                onSearchQueryChanged("")
                onCategorySelected("عقارات الأحساء")
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Slim HarajBlue status-bar safe strip so system icons never clash with collapsing content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HarajBlue)
                .statusBarsPadding()
        )

        // Collapsing Top Header: Blue Search Bar (+ Bell & AI), Quick Stories, Categories, and Filter Chips
        AnimatedVisibility(
            visible = isHeaderVisible,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(durationMillis = 240)
            ) + fadeIn(animationSpec = tween(durationMillis = 200)),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(durationMillis = 220)
            ) + fadeOut(animationSpec = tween(durationMillis = 160))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. Official Haraj Blue Top Bar (#0077CC):
                // RTL Start (Right): Menu (☰) | Center: White Rounded Search | RTL End (Left): Bell + AI
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HarajBlue)
                        .padding(horizontal = 6.dp, vertical = 10.dp),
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
                    modifier = Modifier.size(26.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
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
                        modifier = Modifier.size(19.dp)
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
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(6.dp))

            // Luxurious Gold Coins Counter Pill (Clicks through to Gold Wallet)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFFFBEB),
                border = BorderStroke(1.2.dp, Color(0xFFD4AF37)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .height(38.dp)
                    .clickable(onClick = onOpenWallet)
                    .testTag("home_top_gold_coins_badge")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "🪙",
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (isGuest) "دخول" else "$walletPoints",
                        fontSize = 13.sp,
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
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "مساعد حراج الأحساء الذكي",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
                // 2. Quick Circular Stories / Suggestions Strip
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(quickStories, key = { it.id }) { story ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(66.dp)
                            .clickable(onClick = story.onSelectAction)
                            .testTag("story_chip_${story.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(2.dp, story.ringColor, CircleShape)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(story.tint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = story.icon,
                                contentDescription = story.label,
                                tint = story.tint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = story.label,
                            fontSize = 11.sp,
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

        // 3. Flat Text Categories Strip with Blue Bottom Underline
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(HarajConstants.CATEGORIES) { category ->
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
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(vertical = 11.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)

        // 4. Compact Filter Bar: (كل الأحياء ▼ | تصفية | القريب)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // District Dropdown Chip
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
                            .height(40.dp)
                            .clickable { showDistrictMenu = true }
                            .testTag("district_dropdown_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = if (selectedDistrict != "كل الأحياء") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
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

                    DropdownMenu(
                        expanded = showDistrictMenu,
                        onDismissRequest = { showDistrictMenu = false }
                    ) {
                        HarajConstants.DISTRICT_NAMES.forEach { dist ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = dist,
                                        fontWeight = if (dist == selectedDistrict) FontWeight.Bold else FontWeight.Normal,
                                        color = if (dist == selectedDistrict) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onDistrictSelected(dist)
                                    showDistrictMenu = false
                                }
                            )
                        }
                    }
                }

                // Filter / Sort Dropdown Chip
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
                            .height(40.dp)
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
                                modifier = Modifier.size(16.dp)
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

                // Nearby Toggle Chip
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (nearbyOnly) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        0.8.dp,
                        if (nearbyOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(40.dp)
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
                            modifier = Modifier.size(15.dp)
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
        }

        // 5. Moving Promo Banners Carousel — stays visible at the top above pinned gold-bordered ads
        val activeBanners = banners.filter { it.active }
        if (activeBanners.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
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

        // Merchant Banner Booking Entry Strip (48dp accessible touch target)
        Surface(
            shape = RoundedCornerShape(12.dp),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "احجز بنرك الإعلاني في الرئيسية 📢",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF78350F),
                        maxLines = 1
                    )
                }
                Text(
                    text = "200 🪙 أو 59 ر.س ←",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0B4F32),
                    maxLines = 1
                )
            }
        }


        // 6. Full-Width Stacked Haraj Listing Rows (NO outer side padding, NO rounded card corners)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
        ) {
            when (listingsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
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

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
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

                is UiState.Success -> {
                    val listings = listingsState.data
                    if (listings.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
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
                    } else {
                        val (pinnedListings, regularListings) = remember(listings) {
                            val pinned = listings.filter { it.pinned }
                            val regular = listings.filter { !it.pinned }.sortedByDescending { it.createdAt }
                            pinned to regular
                        }

                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(top = 0.dp, bottom = 14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(key = "top_divider") {
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                            }

                            // 1. Pinned Ads Section
                            if (pinnedListings.isNotEmpty()) {
                                item(key = "pinned_section_header") {
                                    Surface(
                                        color = Color(0xFFFFFBEB),
                                        border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pinned_listings_header")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(text = "👑", fontSize = 16.sp)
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
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                items(pinnedListings, key = { "pinned_${it.id}" }) { listing ->
                                    val isSellerVerified = verifiedSellerIds.contains(listing.userId) ||
                                        (listing.verifiedSeller && !expiredSellerIds.contains(listing.userId))
                                    HarajListingCard(
                                        listing = listing,
                                        isVerifiedSellerOverride = isSellerVerified,
                                        onClick = { onListingClick(listing) }
                                    )
                                }
                            }

                            // 2. Latest Listings Section
                            if (regularListings.isNotEmpty()) {
                                item(key = "regular_section_header") {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("latest_listings_header")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(text = "📢", fontSize = 15.sp)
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
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                items(regularListings, key = { "reg_${it.id}" }) { listing ->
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
            }
        }

        // 7. Commercial AdMob Banner Strip anchored cleanly above HarajBottomBar
        if (adConfig.adsEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 80.dp)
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
