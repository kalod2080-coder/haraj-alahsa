package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.FavoriteItem
import com.example.data.Listing
import com.example.ui.components.HarajListingCard
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajTextHint
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary

@Composable
fun FavoritesScreen(
    favorites: List<FavoriteItem>,
    allListings: List<Listing>,
    onListingClick: (Listing) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HarajBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HarajBlue)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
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
                        tint = HarajTextHint,
                        modifier = Modifier.size(58.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "قائمة المفضلة فارغة",
                        style = MaterialTheme.typography.titleMedium,
                        color = HarajTextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "اضغط على أيقونة القلب داخل أي إعلان لحفظه والرجوع إليه بسهولة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HarajTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val mapById = allListings.associateBy { it.id }
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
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
                    HarajListingCard(
                        listing = item,
                        onClick = { onListingClick(item) }
                    )
                }
            }
        }
    }
}
