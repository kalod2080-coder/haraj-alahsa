package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.runtime.remember
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.HarajAdminConfig
import com.example.data.HarajConstants
import com.example.data.PromoBanner
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPriceGreen
import kotlinx.coroutines.delay

@Composable
fun PromoBannerCarousel(
    banners: List<PromoBanner>,
    onBannerCategoryClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeBanners = banners.filter { it.active }
    if (activeBanners.isEmpty()) return

    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { activeBanners.size })

    LaunchedEffect(activeBanners.size) {
        if (activeBanners.size > 1) {
            while (true) {
                delay(4500L)
                val next = (pagerState.currentPage + 1) % activeBanners.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_banner_carousel")
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(122.dp)
        ) { page ->
            val banner = activeBanners[page]
            val gradient = bannerGradient(banner.themeKey)
            val safeTargetUrl = banner.targetUrl.trim().takeIf { HarajAdminConfig.isSafeHttpUrl(it) }
            val imageModel: Any = if (banner.imageUrl.isNotBlank() && HarajAdminConfig.isSafeHttpUrl(banner.imageUrl)) {
                banner.imageUrl.trim()
            } else {
                HarajConstants.drawableForKey(banner.imageKey)
            }
            val imageRequest = remember(imageModel, context) {
                ImageRequest.Builder(context)
                    .data(imageModel)
                    .crossfade(true)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
            }
            val fallbackRes = HarajConstants.drawableForKey(banner.imageKey)
            val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null

            val targetCat = banner.targetCategory.trim()
            val isClickable = safeTargetUrl != null || targetCat.isNotEmpty()
            Surface(
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = isClickable) {
                        when {
                            safeTargetUrl != null -> runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeTargetUrl)))
                            }
                            targetCat.isNotEmpty() -> onBannerCategoryClick(targetCat)
                        }
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle background image with rich gradient scrim
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = banner.title,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        gradient.first.copy(alpha = 0.92f),
                                        gradient.second.copy(alpha = 0.72f),
                                        gradient.second.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Campaign,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "إعلان مميز",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (safeTargetUrl != null) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "فتح الرابط",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = banner.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (banner.subtitle.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = banner.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeBanners.size > 1) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(activeBanners.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (selected) 18.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (selected) HarajBlue else HarajBlue.copy(alpha = 0.28f))
                    )
                }
            }
        }
    }
}

private fun bannerGradient(themeKey: String): Pair<Color, Color> = when (themeKey) {
    "green" -> Color(0xFF064E3B) to Color(0xFF047857) // Dark Emerald Green
    "amber" -> Color(0xFF92400E) to Color(0xFFD97706) // Deep Gold / Amber
    "navy" -> Color(0xFF1E3A8A) to Color(0xFF3B82F6)  // Royal Navy Blue
    "burgundy" -> Color(0xFF7C2D12) to Color(0xFF9A3412) // Rich Burgundy / Red-Brown
    else -> Color(0xFF0F172A) to Color(0xFF1E293B)     // Dark Slate / Luxury Navy
}
