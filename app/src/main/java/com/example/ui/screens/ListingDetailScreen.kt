package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.core.AdMobConfig
import com.example.core.ChatMediaHelper
import com.example.core.ListingMediaStore
import com.example.data.DEFAULT_COMMISSION_RATE
import com.example.data.HarajAdminConfig
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.Reply
import com.example.data.formatCommissionPercent
import com.example.ui.components.AhsaMapCard
import com.example.ui.components.HarajBannerAd
import com.example.ui.components.HarajPriceWithRiyal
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
import com.example.ui.theme.HarajVerifiedBlue
import com.example.ui.theme.HarajWhatsApp

@Composable
fun ListingDetailScreen(
    listing: Listing,
    currentUserId: String,
    commissionRate: Double = DEFAULT_COMMISSION_RATE,
    isGuest: Boolean = false,
    isVerifiedSellerOverride: Boolean? = null,
    isFavorite: Boolean,
    replies: List<Reply>,
    isBusy: Boolean,
    bidAdviceText: String,
    bidAdviceBusy: Boolean,
    bidAdviceError: String?,
    adConfig: AdMobConfig = AdMobConfig(),
    onBack: () -> Unit,
    onRequireAuth: (String) -> Unit = {},
    onViewed: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onStartChat: () -> Unit,
    onPostReply: (text: String, bidAmount: Long, onDone: () -> Unit) -> Unit,
    onReportListing: (reason: String, details: String, onDone: () -> Unit) -> Unit = { _, _, _ -> },
    onRequestBidAdvice: () -> Unit,
    onToggleSold: () -> Unit,
    onDeleteListing: () -> Unit,
    onOpenSellerProfile: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val isOwner = !isGuest && listing.userId == currentUserId

    var replyText by remember { mutableStateOf("") }
    var bidText by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var showVideoDialog by remember { mutableStateOf(false) }
    var selectedReason by remember { mutableStateOf(HarajConstants.REPORT_REASONS.first()) }
    var reportDetails by remember { mutableStateOf("") }

    LaunchedEffect(listing.id, isGuest) {
        if (!isGuest) {
            onViewed()
        }
    }

    val attachedMedia = remember(listing.id) { ListingMediaStore.getMedia(context, listing.id) }
    val decodedBitmap = remember(listing.imageData) {
        if (listing.imageData.isNotBlank()) ChatMediaHelper.decodeBase64Bitmap(listing.imageData) else null
    }
    val galleryModels: List<Any> = remember(listing.imageKey, attachedMedia.photoUris, decodedBitmap, listing.imageUrl) {
        if (attachedMedia.photoUris.isNotEmpty()) {
            attachedMedia.photoUris
        } else if (decodedBitmap != null) {
            listOf(decodedBitmap, HarajConstants.drawableForKey("img_ahsa_dates"))
        } else if (listing.imageUrl.isNotBlank() && HarajAdminConfig.isSafeHttpUrl(listing.imageUrl)) {
            listOf(listing.imageUrl, HarajConstants.drawableForKey("img_ahsa_dates"))
        } else {
            val main = HarajConstants.drawableForKey(listing.imageKey)
            listOf(main, HarajConstants.drawableForKey("img_ahsa_dates"))
        }
    }
    val fallbackDrawable = HarajConstants.drawableForKey(listing.imageKey)
    val pagerState = rememberPagerState(pageCount = { galleryModels.size })

    if (showVideoDialog && attachedMedia.videoUri != null) {
        val videoUri = attachedMedia.videoUri
        AlertDialog(
            onDismissRequest = { showVideoDialog = false },
            title = { Text("فيديو العرض", fontWeight = FontWeight.Bold) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(videoUri)
                                setOnPreparedListener { mp ->
                                    mp.isLooping = false
                                    start()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showVideoDialog = false }) {
                    Text("إغلاق", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val cleanPhone = listing.contactPhone.trim()
    val hasPhone = cleanPhone.isNotBlank()
    val isDemoOrNoPhone = listing.isDemoListing() || !hasPhone
    val waPhone = cleanPhone.replaceFirst(Regex("^0"), "966").replace("+", "")
    val shareFormattedText = remember(listing) { HarajConstants.formatShareText(listing) }
    var showDemoContactDialog by remember { mutableStateOf(false) }

    if (showDemoContactDialog) {
        AlertDialog(
            onDismissRequest = { showDemoContactDialog = false },
            containerColor = Color.White,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Message,
                    contentDescription = null,
                    tint = HarajBlue,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = "إعلان تجريبي",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HarajTextPrimary
                )
            },
            text = {
                Text(
                    text = "هذا العرض تجريبي، يمكنك مراسلة المعلن عبر المحادثة داخل التطبيق 💬",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HarajTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDemoContactDialog = false
                        if (isGuest) onRequireAuth("سجّل دخولك لبدء محادثة مباشرة مع البائع.")
                        else onStartChat()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HarajBlue)
                ) {
                    Text("مراسلة داخل التطبيق", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDemoContactDialog = false }) {
                    Text("حسناً")
                }
            }
        )
    }

    val shareViaWhatsApp: () -> Unit = {
        val encoded = Uri.encode(shareFormattedText)
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded"))
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareFormattedText)
        }
        runCatching { context.startActivity(waIntent) }
            .onFailure {
                runCatching { context.startActivity(Intent.createChooser(fallback, "مشاركة الإعلان")) }
            }
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = "الإبلاغ عن إعلان مخالف",
                    style = MaterialTheme.typography.titleLarge,
                    color = HarajTextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "إعلان #${listing.effectiveSerialNumber()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = HarajTextSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    HarajConstants.REPORT_REASONS.forEach { reason ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedReason = reason }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.error)
                            )
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HarajTextPrimary
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = reportDetails,
                        onValueChange = { reportDetails = it.take(500) },
                        label = { Text("تفاصيل إضافية (اختياري)") },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HarajBlue,
                            unfocusedBorderColor = HarajDivider
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_details_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportListing(selectedReason, reportDetails.trim()) {
                            reportDetails = ""
                            showReportDialog = false
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_report_button")
                ) {
                    Text("إرسال البلاغ", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("إلغاء", color = HarajTextSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
    ) {
        // Royal Navy Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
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
            IconButton(onClick = shareViaWhatsApp, modifier = Modifier.testTag("detail_share_button")) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = "مشاركة الإعلان عبر واتساب",
                    tint = Color.White
                )
            }
            IconButton(
                onClick = {
                    if (isGuest) onRequireAuth("سجّل دخولك لحفظ الإعلان في المفضلة.")
                    else onToggleFavorite()
                },
                modifier = Modifier.testTag("detail_favorite_button")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                    tint = if (isFavorite) Color(0xFFFFD166) else Color.White
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .imePadding(),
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
                        val model = galleryModels[page]
                        val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackDrawable) else null
                        AsyncImage(
                            model = model,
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
                        repeat(galleryModels.size) { index ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (pagerState.currentPage == index) Color.White else Color.White.copy(alpha = 0.45f))
                            )
                        }
                    }

                    if (attachedMedia.videoUri != null) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .clickable { showVideoDialog = true }
                                .testTag("detail_play_video_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.PlayCircle, contentDescription = "تشغيل فيديو العرض", tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("تشغيل الفيديو", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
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
                        // Official Haraj meta strip: Serial Number & Views Counter
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HarajBackground
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.Tag, null, tint = HarajBlue, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "رقم الإعلان: ${listing.effectiveSerialNumber()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HarajTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("listing_serial_number")
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HarajBlueSoft.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.Visibility, null, tint = HarajBlue, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(listing.effectiveViewsCount())} مشاهدة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HarajBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("listing_views_count")
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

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
                            HarajPriceWithRiyal(
                                amount = listing.price,
                                style = MaterialTheme.typography.displaySmall,
                                color = HarajPriceGreen,
                                badgeSize = 18.dp,
                                iconSize = 18.dp
                            )
                            if (listing.highestBid > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = HarajBlueSoft
                                ) {
                                    HarajPriceWithRiyal(
                                        amount = listing.highestBid,
                                        prefix = "أعلى سوم:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HarajBlue,
                                        fontWeight = FontWeight.Bold,
                                        badgeSize = 18.dp,
                                        iconSize = 18.dp,
                                        showZeroAsSom = false,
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

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = HarajBackground,
                                border = BorderStroke(0.8.dp, HarajDivider),
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .heightIn(min = 48.dp)
                                    .clickable(onClick = onOpenSellerProfile)
                                    .testTag("seller_profile_link")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.Person, null, tint = HarajBlue, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = listing.sellerName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = HarajBlue,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    val showSellerVerified = isVerifiedSellerOverride ?: listing.verifiedSeller
                                    if (showSellerVerified) {
                                        Spacer(Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "تاجر موثق",
                                            tint = HarajPriceGreen,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "عرض ملف المعلن",
                                        tint = HarajBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            if (listing.commissionPledged) {
                                Surface(shape = RoundedCornerShape(6.dp), color = HarajPriceGreenSoft) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Filled.VerifiedUser, null, tint = HarajPriceGreen, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("متعهد بالعمولة ${formatCommissionPercent(commissionRate)}", style = MaterialTheme.typography.labelSmall, color = HarajPriceGreen)
                                    }
                                }
                            }
                        }

                        // WhatsApp Share & Report Action Row
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = shareViaWhatsApp,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HarajWhatsApp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = HarajWhatsApp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_whatsapp_button")
                            ) {
                                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("مشاركة واتساب", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (isGuest) onRequireAuth("سجّل دخولك للإبلاغ عن الإعلان المخالف.")
                                    else showReportDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("report_listing_button")
                            ) {
                                Icon(Icons.Filled.Flag, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("إبلاغ عن مخالفة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (isOwner) {
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = onToggleSold,
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("toggle_sold_button")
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
                                    modifier = Modifier.height(48.dp).testTag("delete_listing_button")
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
                                modifier = Modifier.height(48.dp).testTag("ai_bid_advice_button")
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
                                placeholder = { Text(if (isGuest) "سجّل دخولك لإضافة رد أو سوم..." else "اكتب ردك أو سومتك هنا...") },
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
                                        if (isGuest) {
                                            onRequireAuth("سجّل دخولك لإرسال ردك أو سومتك على الإعلان.")
                                        } else {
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
                                        }
                                    },
                                    enabled = !isBusy && (isGuest || replyText.isNotBlank() || bidText.isNotBlank()),
                                    colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(52.dp).testTag("submit_reply_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال الرد", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isGuest) "دخول" else "إرسال")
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
                        text = if (isGuest) "سجّل دخولك لعرض والمشاركة في الردود والسومات المباشرة." else "لا توجد ردود أو سومات بعد، كن أول من يبادر!",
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
                                    HarajPriceWithRiyal(
                                        amount = reply.bidAmount,
                                        prefix = "سوم:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HarajPriceGreen,
                                        fontWeight = FontWeight.Bold,
                                        badgeSize = 18.dp,
                                        iconSize = 18.dp,
                                        showZeroAsSom = false,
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

        // Google AdMob Banner & Fixed Quick Contact Bottom Bar (hidden while typing so keyboard never covers reply fields)
        if (!isImeVisible) {
            if (adConfig.adsEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HarajBackground)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    HarajBannerAd(
                        adUnitId = adConfig.effectiveBannerId(),
                        adsEnabled = adConfig.adsEnabled,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                            if (isDemoOrNoPhone) {
                                showDemoContactDialog = true
                            } else {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.weight(0.78f).height(48.dp).testTag("call_seller_button")
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اتصال", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = {
                            if (isDemoOrNoPhone) {
                                showDemoContactDialog = true
                            } else {
                                val msg = Uri.encode("السلام عليكم، بخصوص إعلانك رقم #${listing.effectiveSerialNumber()} في حراج الأحساء: ${listing.title}")
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waPhone?text=$msg"))
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HarajWhatsApp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.weight(0.84f).height(48.dp).testTag("whatsapp_seller_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("واتساب", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = {
                            when {
                                isGuest -> onRequireAuth("سجّل دخولك لبدء محادثة مباشرة مع البائع.")
                                isOwner -> Toast.makeText(context, "هذا إعلانك الشخصي، لا يمكنك مراسلة نفسك.", Toast.LENGTH_SHORT).show()
                                else -> onStartChat()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HarajBlueDark),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1.48f).height(48.dp).testTag("chat_seller_button")
                    ) {
                        Icon(Icons.Filled.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "مراسلة عبر التطبيق 💬",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
