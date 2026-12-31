package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.Reply
import com.example.ui.components.AhsaMapCard
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPinnedSoft
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary
import com.example.ui.theme.HarajWhatsApp

@Composable
fun ListingDetailScreen(
    listing: Listing,
    currentUserId: String,
    isFavorite: Boolean,
    replies: List<Reply>,
    isBusy: Boolean,
    bidAdviceText: String,
    bidAdviceBusy: Boolean,
    bidAdviceError: String?,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onStartChat: () -> Unit,
    onPostReply: (text: String, bidAmount: Long, onDone: () -> Unit) -> Unit,
    onRequestBidAdvice: () -> Unit,
    onToggleSold: () -> Unit,
    onDeleteListing: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isOwner = listing.userId == currentUserId

    var replyText by remember { mutableStateOf("") }
    var bidText by remember { mutableStateOf("") }

    // Multi-photo gallery for pager swipe feel
    val galleryRes = remember(listing.imageKey) {
        val main = HarajConstants.drawableForKey(listing.imageKey)
        listOf(main, HarajConstants.drawableForKey("img_ahsa_dates"))
    }
    val pagerState = rememberPagerState(pageCount = { galleryRes.size })

    val cleanPhone = listing.contactPhone.ifBlank { "0500000000" }
    val waPhone = cleanPhone.replaceFirst(Regex("^0"), "966").replace("+", "")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
    ) {
        // Blue Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HarajBlue)
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Text(
                text = listing.category,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("detail_favorite_button")) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                    tint = if (isFavorite) Color(0xFFFFD166) else Color.White
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Swipeable Image Gallery
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .background(Color.Black.copy(alpha = 0.08f))
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val res = galleryRes[page]
                        val previewPainter = if (LocalInspectionMode.current) painterResource(res) else null
                        AsyncImage(
                            model = res,
                            contentDescription = "${listing.title} - صورة ${page + 1}",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Pager indicator
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(galleryRes.size) { index ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (pagerState.currentPage == index) Color.White else Color.White.copy(alpha = 0.45f))
                            )
                        }
                    }

                    if (listing.pinned) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = HarajPinnedSoft,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.PushPin, null, tint = HarajPinnedAmber, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("إعلان مثبّت", style = MaterialTheme.typography.labelSmall, color = HarajPinnedAmber, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Listing Header Card
            item {
                Surface(
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = listing.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = HarajTextPrimary
                        )
                        Spacer(Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = HarajConstants.formatPriceSar(listing.price),
                                style = MaterialTheme.typography.displaySmall,
                                color = HarajPriceGreen
                            )
                            if (listing.highestBid > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = HarajBlueSoft
                                ) {
                                    Text(
                                        text = "أعلى سوم: ${HarajConstants.formatPriceSar(listing.highestBid)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HarajBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationOn, null, tint = HarajBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("الأحساء - ${listing.district}", style = MaterialTheme.typography.bodyMedium, color = HarajTextSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AccessTime, null, tint = HarajTextSecondary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(HarajConstants.formatRelativeTimeArabic(listing.createdAt), style = MaterialTheme.typography.bodyMedium, color = HarajTextSecondary)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Person, null, tint = HarajTextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(listing.sellerName, style = MaterialTheme.typography.titleSmall, color = HarajTextPrimary)
                            Spacer(Modifier.width(10.dp))
                            if (listing.commissionPledged) {
                                Surface(shape = RoundedCornerShape(6.dp), color = HarajPriceGreenSoft) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Filled.VerifiedUser, null, tint = HarajPriceGreen, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("متعهد بالعمولة 5%", style = MaterialTheme.typography.labelSmall, color = HarajPriceGreen)
                                    }
                                }
                            }
                        }

                        if (isOwner) {
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = onToggleSold,
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("toggle_sold_button")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = HarajPriceGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (listing.status == "active") "تحديد كمباع" else "إعادة تفعيل")
                                }
                                OutlinedButton(
                                    onClick = onDeleteListing,
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("delete_listing_button")
                                ) {
                                    Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("حذف")
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = HarajDivider)

                        Text("وصف السلعة", style = MaterialTheme.typography.titleMedium, color = HarajTextPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = listing.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = HarajTextPrimary
                        )
                    }
                }
            }

            // AI Bid Advisor Card
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, HarajBlue.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, null, tint = HarajBlue, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مستشار السوم الذكي", style = MaterialTheme.typography.titleSmall, color = HarajBlue)
                            }
                            OutlinedButton(
                                onClick = onRequestBidAdvice,
                                enabled = !bidAdviceBusy,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("ai_bid_advice_button")
                            ) {
                                if (bidAdviceBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("حلّل السعر", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        if (bidAdviceText.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = bidAdviceText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HarajTextPrimary
                            )
                        } else if (bidAdviceError != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = bidAdviceError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "اضغط لتحليل السعر المطلوب والحصول على نصيحة سوم عادلة حسب سوق الأحساء.",
                                style = MaterialTheme.typography.bodySmall,
                                color = HarajTextSecondary
                            )
                        }
                    }
                }
            }

            // Neighborhood Map Card
            item {
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                        text = "موقع الإعلان في ${listing.district}",
                        style = MaterialTheme.typography.titleMedium,
                        color = HarajTextPrimary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    AhsaMapCard(
                        latitude = listing.latitude,
                        longitude = listing.longitude,
                        selectedDistrict = listing.district,
                        interactivePicker = false
                    )
                }
            }

            // Replies & Bids Section Header
            item {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
                    Text(
                        text = "الردود والسوم (${replies.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = HarajTextPrimary
                    )
                    Spacer(Modifier.height(10.dp))

                    // Add Reply / Bid Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(0.8.dp, HarajDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = { Text("اكتب ردك أو سومتك هنا...") },
                                minLines = 2,
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HarajBlue, unfocusedBorderColor = HarajDivider),
                                modifier = Modifier.fillMaxWidth().testTag("reply_text_input")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = bidText,
                                    onValueChange = { bidText = it.filter { ch -> ch.isDigit() } },
                                    placeholder = { Text("السوم ر.س (اختياري)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HarajPriceGreen, unfocusedBorderColor = HarajDivider),
                                    modifier = Modifier.weight(1f).testTag("reply_bid_input")
                                )
                                Button(
                                    onClick = {
                                        val amount = bidText.toLongOrNull() ?: 0L
                                        val text = replyText.trim().ifBlank {
                                            if (amount > 0) "أسوم بـ ${HarajConstants.formatPriceSar(amount)}" else ""
                                        }
                                        if (text.isNotBlank()) {
                                            onPostReply(text, amount) {
                                                replyText = ""
                                                bidText = ""
                                            }
                                        }
                                    },
                                    enabled = !isBusy && (replyText.isNotBlank() || bidText.isNotBlank()),
                                    colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(52.dp).testTag("submit_reply_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال الرد", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("إرسال")
                                }
                            }
                        }
                    }
                }
            }

            // Live Replies List
            if (replies.isEmpty()) {
                item {
                    Text(
                        text = "لا توجد ردود أو سومات بعد، كن أول من يبادر!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HarajTextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(replies, key = { it.id }) { reply ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(0.6.dp, HarajDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(reply.authorName, style = MaterialTheme.typography.titleSmall, color = HarajBlue)
                                Text(
                                    text = HarajConstants.formatRelativeTimeArabic(reply.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajTextSecondary
                                )
                            }
                            if (reply.bidAmount > 0L) {
                                Spacer(Modifier.height(4.dp))
                                Surface(shape = RoundedCornerShape(6.dp), color = HarajPriceGreenSoft) {
                                    Text(
                                        text = "سوم: ${HarajConstants.formatPriceSar(reply.bidAmount)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HarajPriceGreen,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(reply.text, style = MaterialTheme.typography.bodyMedium, color = HarajTextPrimary)
                        }
                    }
                }
            }
        }

        // Fixed Quick Contact Bottom Bar (Call, WhatsApp, Chat)
        Surface(
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                        runCatching { context.startActivity(intent) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("call_seller_button")
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("اتصال", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = {
                        val msg = Uri.encode("السلام عليكم، بخصوص إعلانك في حراج الأحساء: ${listing.title}")
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waPhone?text=$msg"))
                        runCatching { context.startActivity(intent) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HarajWhatsApp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("whatsapp_seller_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("واتساب", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onStartChat,
                    colors = ButtonDefaults.buttonColors(containerColor = HarajPriceGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("chat_seller_button")
                ) {
                    Icon(Icons.Filled.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("محادثة", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
