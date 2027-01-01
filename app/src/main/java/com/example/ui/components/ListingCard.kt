package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.core.ListingMediaStore
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPinnedSoft
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajTitleTeal
import com.example.ui.theme.HarajTitleTealDark
import com.example.ui.theme.HarajVerifiedBlue
import com.example.ui.theme.LocalHarajIsDark
import java.text.NumberFormat
import java.util.Locale

/**
 * Official Haraj-style full-width edge-to-edge stacked listing row:
 * - Zero horizontal outer margins, zero rounded corners, separated by thin hairline divider.
 * - Under RTL:
 *   - RIGHT side: Dark teal title (#00695C), district + time ("الآن"), new Saudi Riyal badge + price, seller + verified badge.
 *   - LEFT side: Crisp square thumbnail photo.
 */
@Composable
fun HarajListingCard(
    listing: Listing,
    onClick: () -> Unit,
    isVerifiedSellerOverride: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalHarajIsDark.current
    val titleColor = if (isDark) HarajTitleTealDark else HarajTitleTeal
    val drawableRes = remember(listing.imageKey) { HarajConstants.drawableForKey(listing.imageKey) }
    val attachedMedia = remember(listing.id) { ListingMediaStore.getMedia(context, listing.id) }
    val thumbModel: Any = attachedMedia.photoUris.firstOrNull() ?: drawableRes
    val imageRequest = remember(thumbModel, context) {
        ImageRequest.Builder(context)
            .data(thumbModel)
            .crossfade(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    val formattedNumber = remember(listing.price) {
        if (listing.price > 0L) NumberFormat.getNumberInstance(Locale.US).format(listing.price) else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (listing.pinned) {
                    Modifier.border(1.6.dp, Color(0xFFD4AF37))
                } else {
                    Modifier
                }
            )
            .background(
                if (listing.pinned) {
                    if (isDark) HarajPinnedAmber.copy(alpha = 0.12f) else Color(0xFFFFFBEB)
                } else {
                    MaterialTheme.colorScheme.surface
                }
            )
            .testTag("listing_card_${listing.id}")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // RIGHT side under RTL: Title (dark teal), District + Time, New SAR + Price, Seller + Verified
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(96.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    if (listing.pinned || listing.status == "sold") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            if (listing.pinned) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = "إعلان مثبت",
                                        tint = HarajPinnedAmber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = "مثبّت",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HarajPinnedAmber
                                    )
                                }
                            }
                            if (listing.status == "sold") {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = "تم البيع",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = titleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Meta line: District + Relative Time ("الآن") + Replies
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = listing.district,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = HarajConstants.formatRelativeTimeArabic(listing.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = "عدد المشاهدات",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = remember(listing.id, listing.viewsCount, listing.createdAt) {
                                    NumberFormat.getNumberInstance(Locale.US).format(listing.effectiveViewsCount())
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (listing.repliesCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Comment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = listing.repliesCount.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Bottom row: New Saudi Riyal symbol + Price (left/start) & Seller + Verified Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Seller Name + Icon + Blue Verified Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = listing.sellerName.ifBlank { "عضو حراج الأحساء" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val showVerifiedBadge = isVerifiedSellerOverride ?: listing.verifiedSeller
                        if (showVerifiedBadge) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "معلن موثق",
                                tint = HarajPriceGreen,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // New Saudi Riyal stylized badge + bold green price
                    if (formattedNumber != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formattedNumber,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = HarajPriceGreen
                            )
                            Spacer(Modifier.width(4.dp))
                            SaudiRiyalSymbolBadge()
                        }
                    } else {
                        Text(
                            text = "على السوم",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = HarajPriceGreen
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            // LEFT side under RTL: Crisp fixed 96.dp square photo for jitter-free 60fps scrolling
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = listing.title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Thin official hairline divider separating full-width rows
        HorizontalDivider(
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outline
        )
    }
}

/**
 * Crisp Canvas-drawn glyph representing the new Saudi Riyal currency symbol beside prices
 * (guaranteed to render sharply on all devices regardless of font glyph coverage).
 */
@Composable
private fun SaudiRiyalSymbolBadge() {
    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .size(width = 14.dp, height = 14.dp)
    ) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        // Two crisp vertical stems
        drawLine(
            color = HarajPriceGreen,
            start = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.14f),
            end = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.80f),
            strokeWidth = stroke,
            cap = cap
        )
        drawLine(
            color = HarajPriceGreen,
            start = androidx.compose.ui.geometry.Offset(w * 0.62f, h * 0.10f),
            end = androidx.compose.ui.geometry.Offset(w * 0.62f, h * 0.72f),
            strokeWidth = stroke,
            cap = cap
        )
        // Upper diagonal cross stroke
        drawLine(
            color = HarajPriceGreen,
            start = androidx.compose.ui.geometry.Offset(w * 0.14f, h * 0.48f),
            end = androidx.compose.ui.geometry.Offset(w * 0.86f, h * 0.34f),
            strokeWidth = stroke,
            cap = cap
        )
        // Lower diagonal cross stroke
        drawLine(
            color = HarajPriceGreen,
            start = androidx.compose.ui.geometry.Offset(w * 0.14f, h * 0.72f),
            end = androidx.compose.ui.geometry.Offset(w * 0.86f, h * 0.58f),
            strokeWidth = stroke,
            cap = cap
        )
        // Bottom right tick
        drawLine(
            color = HarajPriceGreen,
            start = androidx.compose.ui.geometry.Offset(w * 0.62f, h * 0.84f),
            end = androidx.compose.ui.geometry.Offset(w * 0.88f, h * 0.77f),
            strokeWidth = stroke,
            cap = cap
        )
    }
}
