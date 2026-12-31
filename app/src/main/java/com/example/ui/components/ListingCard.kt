package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPinnedSoft
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajTextHint
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary

/**
 * Official Haraj-style horizontal white listing card.
 * Under RTL layout direction:
 * - First child (Text info column) renders on the RIGHT.
 * - Second child (Thumbnail image) renders on the LEFT.
 */
@Composable
fun HarajListingCard(
    listing: Listing,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawableRes = HarajConstants.drawableForKey(listing.imageKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("listing_card_${listing.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (listing.pinned) 2.dp else 0.5.dp),
        border = BorderStroke(
            width = if (listing.pinned) 1.2.dp else 0.8.dp,
            color = if (listing.pinned) HarajPinnedAmber.copy(alpha = 0.55f) else HarajDivider
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // RIGHT side under RTL: Title, Green Price, District, Time, Replies
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(106.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    if (listing.pinned || listing.status == "sold") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 3.dp)
                        ) {
                            if (listing.pinned) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = HarajPinnedSoft
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = "إعلان مثبت",
                                            tint = HarajPinnedAmber,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "مثبّت",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HarajPinnedAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (listing.status == "sold") {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = "تم البيع",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = HarajTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Price in official Haraj Green
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = HarajConstants.formatPriceSar(listing.price),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = HarajPriceGreen
                    )
                    if (listing.highestBid > 0 && listing.price > 0) {
                        Text(
                            text = "السوم ${HarajConstants.formatPriceSar(listing.highestBid)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HarajBlue
                        )
                    }
                }

                // Meta row: District + Relative time + replies count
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
                                tint = HarajTextHint,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = listing.district,
                                style = MaterialTheme.typography.bodySmall,
                                color = HarajTextSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = null,
                                tint = HarajTextHint,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = HarajConstants.formatRelativeTimeArabic(listing.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = HarajTextHint
                            )
                        }
                    }

                    if (listing.repliesCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Comment,
                                contentDescription = null,
                                tint = HarajTextHint,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = listing.repliesCount.toString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = HarajTextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            // LEFT side under RTL: Thumbnail photo
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = drawableRes,
                    contentDescription = listing.title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
