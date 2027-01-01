package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.FavoriteItem
import com.example.data.Listing
import com.example.ui.components.HarajListingCard
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark

@Composable
fun FavoritesScreen(
    favorites: List<FavoriteItem>,
    allListings: List<Listing>,
    verifiedSellerIds: Set<String> = emptySet(),
    expiredSellerIds: Set<String> = emptySet(),
    onListingClick: (Listing) -> Unit,
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("favorites_menu_button")) {
                Icon(Icons.Filled.Menu, contentDescription = "القائمة الجانبية", tint = Color.White)
            }
            Text(
                text = "المفضلة (${favorites.size})",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(58.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "قائمة المفضلة فارغة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "اضغط على أيقونة القلب داخل أي إعلان لحفظه والرجوع إليه بسهولة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val mapById = allListings.associateBy { it.id }
            LazyColumn(
                contentPadding = PaddingValues(top = 0.dp, bottom = 116.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                }
                items(favorites, key = { it.listingId }) { fav ->
                    val item = mapById[fav.listingId] ?: Listing(
                        id = fav.listingId,
                        title = fav.title,
                        price = fav.price,
                        district = fav.district,
                        category = fav.category,
                        imageKey = fav.imageKey,
                        pinned = fav.pinned,
                        createdAt = fav.createdAt
                    )
                    val isSellerVerified = verifiedSellerIds.contains(item.userId) ||
                        (item.verifiedSeller && !expiredSellerIds.contains(item.userId))
                    HarajListingCard(
                        listing = item,
                        isVerifiedSellerOverride = isSellerVerified,
                        onClick = { onListingClick(item) }
                    )
                }
            }
        }
    }
}
