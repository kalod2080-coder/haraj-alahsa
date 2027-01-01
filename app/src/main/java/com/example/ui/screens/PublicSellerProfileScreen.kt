package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.PublicSellerProfile
import com.example.ui.components.HarajListingCard
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary

@Composable
fun PublicSellerProfileScreen(
    sellerKey: String,
    sellerName: String,
    sellerDistrict: String,
    isVerified: Boolean,
    publicProfile: PublicSellerProfile?,
    followersCount: Int,
    isFollowing: Boolean,
    isOwnProfile: Boolean,
    isGuest: Boolean,
    isBusy: Boolean,
    sellerListings: List<Listing>,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onListingClick: (Listing) -> Unit,
    onStartChat: (() -> Unit)? = null
) {
    BackHandler { onBack() }

    val displayName = publicProfile?.displayName?.takeIf { it.isNotBlank() } ?: sellerName.ifBlank { "عضو حراج الأحساء" }
    val displayDistrict = publicProfile?.district?.takeIf { it.isNotBlank() } ?: sellerDistrict.ifBlank { "الأحساء" }
    val effectiveVerified = isVerified || (publicProfile?.isVerified == true)
    val bioText = publicProfile?.bio?.takeIf { it.isNotBlank() }
        ?: "معلن نشط في حراج الأحساء — تصفّح أحدث العروض وتواصل مباشرة عبر المحادثة داخل التطبيق."

    val avatarBitmap = remember(publicProfile?.avatarData) {
        decodeBase64Bitmap(publicProfile?.avatarData.orEmpty())
    }
    val coverBitmap = remember(publicProfile?.coverData) {
        decodeBase64Bitmap(publicProfile?.coverData.orEmpty())
    }

    val joinMillis = remember(publicProfile?.joinedAtMillis, sellerListings) {
        publicProfile?.joinedAtMillis?.takeIf { it > 0L }
            ?: sellerListings.mapNotNull { it.createdAt?.toDate()?.time }.minOrNull()
            ?: 0L
    }
    val joinDateLabel = remember(joinMillis) {
        HarajConstants.formatJoinDateArabic(joinMillis)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
            .navigationBarsPadding()
    ) {
        // Top App Bar
        Surface(
            color = HarajBlue,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("seller_profile_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = Color.White
                    )
                }
                Text(
                    text = "ملف المعلن",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Cover + Avatar + Name + Bio + Actions
            item(key = "seller_header") {
                Surface(
                    color = Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        ) {
                            // Cover Banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(HarajBlueDark, HarajBlue, Color(0xFF198754))
                                        )
                                    )
                            ) {
                                if (coverBitmap != null) {
                                    Image(
                                        bitmap = coverBitmap.asImageBitmap(),
                                        contentDescription = "غلاف المعلن",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            // Circular Avatar overlapping cover bottom edge
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .border(3.dp, Color.White, CircleShape)
                                    .background(Color(0xFFE8F5E9)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBitmap != null) {
                                    Image(
                                        bitmap = avatarBitmap.asImageBitmap(),
                                        contentDescription = displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = displayName,
                                        tint = HarajBlue,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HarajTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (effectiveVerified) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "حساب موثق",
                                        tint = HarajPriceGreen,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = HarajTextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "الأحساء - $displayDistrict",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HarajTextSecondary
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = bioText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HarajTextSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )

                            Spacer(Modifier.height(14.dp))

                            // 3-Column Stats Row: Followers | Listings | Joined Date
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = HarajBackground,
                                border = BorderStroke(0.8.dp, HarajDivider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SellerStatCell(
                                        value = followersCount.toString(),
                                        label = "المتابعون",
                                        valueTag = "seller_followers_count",
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(34.dp)
                                            .background(HarajDivider)
                                    )
                                    SellerStatCell(
                                        value = sellerListings.size.toString(),
                                        label = "الإعلانات",
                                        valueTag = "seller_listings_count",
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(34.dp)
                                            .background(HarajDivider)
                                    )
                                    SellerStatCell(
                                        value = joinDateLabel,
                                        label = "تاريخ الانضمام",
                                        valueTag = "seller_join_date",
                                        modifier = Modifier.weight(1.1f)
                                    )
                                }
                            }

                            // Follow & Direct Chat Buttons
                            if (!isOwnProfile) {
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (isFollowing) {
                                        Button(
                                            onClick = onToggleFollow,
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = HarajBlueDark,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("follow_seller_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "متابَع ✓",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = onToggleFollow,
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = HarajBlue,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("follow_seller_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "متابعة +",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (onStartChat != null) {
                                        OutlinedButton(
                                            onClick = onStartChat,
                                            border = BorderStroke(1.2.dp, HarajPriceGreen),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HarajPriceGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(0.8f)
                                                .height(48.dp)
                                                .testTag("seller_profile_chat_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Message,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "مراسلة",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            if (isGuest && !isOwnProfile) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "سجّل دخولك لمتابعة هذا المعلن والحصول على تحديثات عروضه.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 0.8.dp, color = HarajDivider)
            }

            // Seller Active Listings Section Header
            item(key = "seller_listings_header") {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إعلانات المعلن",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HarajTextPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${sellerListings.size} عرض",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = HarajBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.8.dp, color = HarajDivider)
            }

            if (sellerListings.isEmpty()) {
                item(key = "seller_listings_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لا توجد إعلانات نشطة لهذا المعلن حالياً.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HarajTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(
                    items = sellerListings,
                    key = { it.id },
                    contentType = { "listing" }
                ) { listing ->
                    HarajListingCard(
                        listing = listing,
                        isVerifiedSellerOverride = effectiveVerified,
                        onClick = { onListingClick(listing) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SellerStatCell(
    value: String,
    label: String,
    valueTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(horizontal = 4.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = HarajBlue,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(valueTag)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HarajTextSecondary,
            maxLines = 1
        )
    }
}
