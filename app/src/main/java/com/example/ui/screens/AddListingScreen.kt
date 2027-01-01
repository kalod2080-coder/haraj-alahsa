package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.core.ListingMediaStore
import com.example.data.AiListingDraft
import com.example.data.DEFAULT_COMMISSION_RATE
import com.example.data.HarajConstants
import com.example.data.PIN_COST_POINTS
import com.example.data.PIN_PRICE_SAR
import com.example.data.calculateCommissionSar
import com.example.data.formatCommissionPercent
import com.example.ui.components.AhsaMapCard
import com.example.ui.components.LocationPickerDialog
import com.example.ui.components.SaudiRiyalIcon
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

private val IMAGE_PRESETS = listOf(
    "img_ahsa_car" to "سيارة",
    "img_ahsa_villa" to "عقار",
    "img_ahsa_dates" to "تمور ونوادر",
    "img_ahsa_electronics" to "أجهزة"
)

@Composable
fun AddListingScreen(
    walletPoints: Long,
    commissionRate: Double = DEFAULT_COMMISSION_RATE,
    isBusy: Boolean,
    isDraftBusy: Boolean,
    onBack: () -> Unit,
    onGenerateAiDraft: (String, String, String, (AiListingDraft) -> Unit) -> Unit,
    onPayDirectPinWithCard: (title: String, onPaid: () -> Unit) -> Unit = { _, _ -> },
    onPublish: (
        title: String,
        description: String,
        price: Long,
        category: String,
        district: String,
        imageKey: String,
        contactPhone: String,
        latitude: Double,
        longitude: Double,
        pinListing: Boolean,
        pinPaidViaCard: Boolean,
        commissionPledged: Boolean,
        photoUris: List<Uri>,
        videoUri: Uri?
    ) -> Unit
) {
    val context = LocalContext.current
    var currentStep by remember { mutableIntStateOf(1) }
    BackHandler {
        if (currentStep > 1) currentStep -= 1 else onBack()
    }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("سيارات") }
    var selectedDistrict by remember { mutableStateOf("الهفوف") }
    var selectedImageKey by remember { mutableStateOf("img_ahsa_car") }

    val pickedPhotoUris = remember { mutableStateListOf<Uri>() }
    var pickedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoThumbnail by remember { mutableStateOf<Bitmap?>(null) }
    var videoDurationLabel by remember { mutableStateOf("فيديو قصير") }
    var showVideoSourceDialog by remember { mutableStateOf(false) }
    var showVideoPlayerDialog by remember { mutableStateOf(false) }

    var pendingCameraImageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraVideoUri by remember { mutableStateOf<Uri?>(null) }

    val initialDist = remember { HarajConstants.districtByName("الهفوف") }
    var latitude by remember { mutableDoubleStateOf(initialDist.latitude) }
    var longitude by remember { mutableDoubleStateOf(initialDist.longitude) }

    var commissionPledged by remember { mutableStateOf(false) }
    var pinListing by remember { mutableStateOf(false) }
    var directPinPaid by remember { mutableStateOf(false) }
    var aiTip by remember { mutableStateOf<String?>(null) }
    var stepValidationError by remember { mutableStateOf<String?>(null) }
    var showLocationPicker by remember { mutableStateOf(false) }

    if (showLocationPicker) {
        LocationPickerDialog(
            selectedLocation = selectedDistrict,
            includeAllOption = false,
            title = "حدد المدينة أو الحي أو القرية",
            onSelect = { name ->
                val dist = HarajConstants.districtByName(name)
                selectedDistrict = dist.name
                latitude = dist.latitude
                longitude = dist.longitude
            },
            onDismiss = { showLocationPicker = false }
        )
    }

    // Extract instant video thumbnail & duration whenever video URI changes
    LaunchedEffect(pickedVideoUri) {
        val uri = pickedVideoUri
        if (uri == null) {
            videoThumbnail = null
            videoDurationLabel = "فيديو قصير"
        } else {
            val (bmp, dur) = withContext(Dispatchers.IO) {
                ListingMediaStore.loadVideoPreview(context, uri)
            }
            videoThumbnail = bmp
            videoDurationLabel = dur
        }
    }

    // Zero-permission Photo Picker for up to 8 images
    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = ListingMediaStore.MAX_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remaining = ListingMediaStore.MAX_PHOTOS - pickedPhotoUris.size
            if (remaining <= 0) {
                Toast.makeText(context, "الحد الأقصى للصور هو 8 صور للإعلان.", Toast.LENGTH_SHORT).show()
            } else {
                uris.take(remaining).forEach { uri ->
                    ListingMediaStore.tryTakePersistableRead(context, uri)
                    if (!pickedPhotoUris.contains(uri)) {
                        pickedPhotoUris.add(uri)
                    }
                }
            }
        }
    }

    // Zero-permission Camera Photo Capture via FileProvider
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraImageUri
        if (success && uri != null) {
            if (pickedPhotoUris.size < ListingMediaStore.MAX_PHOTOS) {
                pickedPhotoUris.add(uri)
            } else {
                Toast.makeText(context, "وصلت للحد الأقصى (8 صور).", Toast.LENGTH_SHORT).show()
            }
        }
        pendingCameraImageUri = null
    }

    // Zero-permission Photo Picker for short Video
    val videoGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            ListingMediaStore.tryTakePersistableRead(context, uri)
            pickedVideoUri = uri
        }
    }

    // Zero-permission Camera Video Capture via FileProvider
    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val uri = pendingCameraVideoUri
        if (success && uri != null) {
            pickedVideoUri = uri
        }
        pendingCameraVideoUri = null
    }

    val launchCameraPhoto: () -> Unit = {
        if (pickedPhotoUris.size >= ListingMediaStore.MAX_PHOTOS) {
            Toast.makeText(context, "يمكنك إرفاق 8 صور كحد أقصى.", Toast.LENGTH_SHORT).show()
        } else {
            runCatching {
                val tempUri = ListingMediaStore.createTempImageUri(context)
                pendingCameraImageUri = tempUri
                takePictureLauncher.launch(tempUri)
            }.onFailure {
                pendingCameraImageUri = null
                Toast.makeText(context, "تعذر فتح الكاميرا على هذا الجهاز.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val launchCameraVideo: () -> Unit = {
        runCatching {
            val tempUri = ListingMediaStore.createTempVideoUri(context)
            pendingCameraVideoUri = tempUri
            captureVideoLauncher.launch(tempUri)
        }.onFailure {
            pendingCameraVideoUri = null
            Toast.makeText(context, "تعذر فتح كاميرا الفيديو على هذا الجهاز.", Toast.LENGTH_SHORT).show()
        }
    }

    if (showVideoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showVideoSourceDialog = false },
            title = { Text("إضافة فيديو قصير للإعلان", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اختر مصدر مقطع الفيديو القصير لتوضيح حالة السلعة للمشترين:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showVideoSourceDialog = false
                            videoGalleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HarajBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pick_video_gallery_button")
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("اختيار فيديو من الاستوديو", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            showVideoSourceDialog = false
                            launchCameraVideo()
                        },
                        border = BorderStroke(1.2.dp, HarajBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("record_video_camera_button")
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("تصوير فيديو قصير بالكاميرا", fontWeight = FontWeight.Bold, color = HarajBlue)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showVideoSourceDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showVideoPlayerDialog && pickedVideoUri != null) {
        val videoUri = pickedVideoUri!!
        AlertDialog(
            onDismissRequest = { showVideoPlayerDialog = false },
            title = { Text("معاينة فيديو الإعلان", fontWeight = FontWeight.Bold) },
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
                TextButton(onClick = { showVideoPlayerDialog = false }) {
                    Text("إغلاق المعاينة", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val canAffordPin = walletPoints >= PIN_COST_POINTS
    val parsedPrice = priceText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val isStep1Valid = title.trim().length >= 3

    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    val footerBottomPadding = if (currentStep == 3 || imeBottomPx > 0) 16.dp else 100.dp
    val rateLabel = remember(commissionRate) { formatCommissionPercent(commissionRate) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Royal Navy Top Bar with step badge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (currentStep > 1) currentStep -= 1 else onBack() },
                    modifier = Modifier.testTag("add_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "إضافة عرض جديد",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    val stepSubtitle = when (currentStep) {
                        1 -> "الخطوة 1 من 3: الصور والفيديو والعنوان والموقع"
                        2 -> "الخطوة 2 من 3: السعر والوصف وخيار التثبيت"
                        else -> "الخطوة 3 من 3: معاهدة وميثاق العمولة ($rateLabel)"
                    }
                    Text(
                        text = stepSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = "رصيدك: 🪙 $walletPoints عملة",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFE082),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = {
                    when (currentStep) {
                        1 -> 0.33f
                        2 -> 0.67f
                        else -> 1f
                    }
                },
                color = Color(0xFF4ADE80),
                trackColor = Color.White.copy(alpha = 0.25f),
                strokeCap = StrokeCap.Butt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )
        }

        // Three-Step Animated Content
        AnimatedContent(
            targetState = currentStep,
            label = "add_listing_step",
            modifier = Modifier.weight(1f)
        ) { step ->
            when (step) {
                1 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Media Upload Card: up to 8 Photos + 1 Short Video (Gallery or Camera)
                    SectionCard(title = "صور وفيديو العرض (حتى 8 صور + فيديو قصير)") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HarajBlueSoft
                            ) {
                                Text(
                                    text = "الصور: ${pickedPhotoUris.size} / ${ListingMediaStore.MAX_PHOTOS}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (pickedVideoUri != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = HarajPriceGreenSoft
                                ) {
                                    Text(
                                        text = "فيديو مرفق ✓ ($videoDurationLabel)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HarajPriceGreen,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Gallery + Camera Photo Buttons (52dp height)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    multiPhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HarajBlue, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("pick_photo_button")
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("صور الاستوديو", fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = launchCameraPhoto,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, HarajBlue),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("capture_photo_button")
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("الكاميرا", color = HarajBlue, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 13.sp)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Short Video Button (52dp height)
                        OutlinedButton(
                            onClick = { showVideoSourceDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, if (pickedVideoUri != null) HarajPriceGreen else HarajPinnedAmber),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (pickedVideoUri != null) HarajPriceGreenSoft.copy(alpha = 0.5f) else Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("add_video_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Videocam,
                                contentDescription = null,
                                tint = if (pickedVideoUri != null) HarajPriceGreen else HarajPinnedAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (pickedVideoUri != null) "تغيير الفيديو القصير ($videoDurationLabel)" else "إضافة فيديو قصير (استوديو / كاميرا)",
                                color = if (pickedVideoUri != null) HarajPriceGreen else HarajPinnedAmber,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                fontSize = 13.sp
                            )
                        }

                        // Instant Photos Preview Strip
                        if (pickedPhotoUris.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "معاينة الصور المرفوعة (أول صورة هي الغلاف الرئيسي):",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(pickedPhotoUris) { index, uri ->
                                    Box(
                                        modifier = Modifier
                                            .size(92.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (index == 0) 2.dp else 1.dp,
                                                color = if (index == 0) HarajBlue else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                    ) {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = "صورة الإعلان ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (index == 0) {
                                            Surface(
                                                shape = RoundedCornerShape(bottomEnd = 8.dp),
                                                color = HarajBlue,
                                                modifier = Modifier.align(Alignment.TopStart)
                                            ) {
                                                Text(
                                                    text = "غلاف",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .minimumInteractiveComponentSize()
                                                .clickable { pickedPhotoUris.removeAt(index) }
                                                .padding(4.dp)
                                                .testTag("remove_photo_$index"),
                                            contentAlignment = Alignment.TopEnd
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.65f),
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "حذف الصورة",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Instant Video Preview Card
                        if (pickedVideoUri != null) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, HarajPriceGreen.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showVideoPlayerDialog = true }
                                    .testTag("video_preview_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 96.dp, height = 64.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val bmp = videoThumbnail
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "معاينة الفيديو",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.PlayCircle,
                                            contentDescription = "تشغيل الفيديو",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "فيديو العرض جاهز للمعاينة",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "المدة: $videoDurationLabel • اضغط للتشغيل",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = HarajPriceGreen
                                        )
                                    }
                                    IconButton(
                                        onClick = { pickedVideoUri = null },
                                        modifier = Modifier.testTag("remove_video_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "إزالة الفيديو",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }

                        // Preset Covers Fallback
                        if (pickedPhotoUris.isEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "أو اختر غلافاً جاهزاً حسب القسم:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(IMAGE_PRESETS) { (key, label) ->
                                    val isSel = selectedImageKey == key
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = if (isSel) 2.dp else 1.dp,
                                                color = if (isSel) HarajBlue else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedImageKey = key }
                                            .padding(4.dp)
                                    ) {
                                        AsyncImage(
                                            model = HarajConstants.drawableForKey(key),
                                            contentDescription = label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(width = 72.dp, height = 50.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    // Title & Category Card
                    SectionCard(title = "عنوان العرض والقسم") {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it.take(120)
                                if (it.trim().length >= 3) stepValidationError = null
                            },
                            label = { Text("عنوان العرض *") },
                            placeholder = { Text("مثال: كامري 2023 نظيفة جداً في الهفوف") },
                            singleLine = true,
                            isError = stepValidationError != null && title.trim().length < 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HarajBlue,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_title_input")
                        )

                        Spacer(Modifier.height(14.dp))
                        Text("اختر القسم المناسب", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(HarajConstants.PUBLISH_CATEGORIES) { cat ->
                                val sel = cat == selectedCategory
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) HarajBlue else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clickable {
                                            selectedCategory = cat
                                            selectedImageKey = when (cat) {
                                                "سيارات", "معدات ثقيلة" -> "img_ahsa_car"
                                                "عقارات", "أثاث ومفروشات" -> "img_ahsa_villa"
                                                "أجهزة وإلكترونيات" -> "img_ahsa_electronics"
                                                else -> "img_ahsa_dates"
                                            }
                                        }
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Eastern Province & Al-Ahsa Full Location Card
                    SectionCard(title = "تحديد موقع السلعة (مدن الشرقية والأحساء والقرى)") {
                        OutlinedButton(
                            onClick = { showLocationPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HarajBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_listing_open_location_picker")
                        ) {
                            Text(
                                text = "الموقع المختار: $selectedDistrict — البحث في كل المواقع (60) ▾",
                                style = MaterialTheme.typography.labelLarge,
                                color = HarajBlue,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(HarajConstants.DISTRICTS) { dist ->
                                val sel = dist.name == selectedDistrict
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (sel) HarajBlue else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.clickable {
                                        selectedDistrict = dist.name
                                        latitude = dist.latitude
                                        longitude = dist.longitude
                                    }
                                ) {
                                    Text(
                                        text = dist.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (sel) HarajBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AhsaMapCard(
                            latitude = latitude,
                            longitude = longitude,
                            selectedDistrict = selectedDistrict,
                            interactivePicker = true,
                            onLocationSelected = { dist ->
                                selectedDistrict = dist.name
                                latitude = dist.latitude
                                longitude = dist.longitude
                            },
                            onMapClick = { lat, lng ->
                                latitude = lat
                                longitude = lng
                            }
                        )
                    }

                    Spacer(Modifier.height(28.dp))
                }
                }
                2 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Summary chip of Step 1
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            val mediaSummary = buildString {
                                if (pickedPhotoUris.isNotEmpty()) append(" • ${pickedPhotoUris.size} صور")
                                if (pickedVideoUri != null) append(" • فيديو")
                            }
                            Text(
                                text = "$title • $selectedCategory • $selectedDistrict$mediaSummary",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    // Price, Phone & Description with local AI Draft
                    SectionCard(title = "السعر والتواصل والوصف") {
                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HarajBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )

                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("السعر بالريال (0 أو فارغ ليكون على السوم)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_price_input")
                        )

                        Spacer(Modifier.height(14.dp))

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' } },
                            label = { Text("رقم الجوال / واتساب (اختياري)") },
                            placeholder = { Text("05XXXXXXXX") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_phone_input")
                        )

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = {
                                onGenerateAiDraft(title, selectedCategory, selectedDistrict) { draft ->
                                    title = draft.title
                                    description = draft.description
                                    if (draft.suggestedPriceSar > 0L && priceText.isBlank()) {
                                        priceText = draft.suggestedPriceSar.toString()
                                    }
                                    aiTip = draft.tip.takeIf { it.isNotBlank() }
                                }
                            },
                            enabled = !isDraftBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajBlueSoft,
                                contentColor = HarajBlue
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("ai_draft_button")
                        ) {
                            if (isDraftBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = HarajBlue)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isDraftBusy) "جاري صياغة الوصف..." else "صياغة الوصف تلقائياً بالذكاء المحلي",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = HarajBlue
                            )
                        }

                        if (aiTip != null) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = HarajPriceGreenSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "نصيحة: $aiTip",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HarajPriceGreen,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it.take(2500) },
                            label = { Text("وصف العرض *") },
                            placeholder = { Text("اذكر الحالة والمواصفات ومكان المعاينة في الأحساء...") },
                            minLines = 4,
                            maxLines = 8,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_description_input")
                        )
                    }

                    // Pin Offer Dual Options: 15 Gold Coins OR 5 SAR Direct Google Play Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (pinListing || directPinPaid) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.2.dp,
                            if (pinListing || directPinPaid) HarajPinnedAmber else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.PushPin, contentDescription = null, tint = HarajPinnedAmber, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "تثبيت العرض في مقدمة الرئيسية 👑",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = when {
                                            directPinPaid -> "تم الدفع بنجاح عبر Google Play — سيُنشر إعلانك مثبّتاً بإطار ذهبي ✓"
                                            pinListing -> "سيُخصم $PIN_COST_POINTS عملة ذهبية عند النشر (رصيدك: 🪙 $walletPoints)"
                                            else -> "اختر طريقة التثبيت لإبراز إعلانك بإطار ذهبي أعلى القائمة"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (directPinPaid || pinListing) HarajBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (!directPinPaid) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (canAffordPin) {
                                                pinListing = !pinListing
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "رصيدك ($walletPoints عملة) غير كافٍ، المطلوب $PIN_COST_POINTS عملة ذهبية.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (pinListing) HarajPinnedAmber else HarajBlue,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("pin_listing_switch")
                                    ) {
                                        Text(
                                            text = if (pinListing) "✓ مُفعّل (-15 عملة 🪙)" else "تثبيت بـ $PIN_COST_POINTS عملة ذهبية 🪙",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            onPayDirectPinWithCard(title.ifBlank { "إعلان جديد" }) {
                                                directPinPaid = true
                                                pinListing = false
                                            }
                                        },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0066CC),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("pin_listing_card_button")
                                    ) {
                                        Icon(Icons.Filled.CreditCard, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "تثبيت مباشر ($PIN_PRICE_SAR",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            SaudiRiyalIcon(tint = Color.White, size = 12.dp)
                                            Text(
                                                text = ") 💳",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))
                }
                }
                else -> {
                    // Step 3: Compact Single-Screen Commission Pledge
                    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Compact 1-Line Summary Bar
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = HarajBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                val priceSummary = if (parsedPrice > 0L) "${numFormat.format(parsedPrice)} ر.س" else "على السوم"
                                val pinSummary = when {
                                    directPinPaid -> " • مثبّت (مدفوع بالبطاقة 👑)"
                                    pinListing -> " • مثبّت (-15 عملة 🪙)"
                                    else -> ""
                                }
                                Text(
                                    text = "$title • $selectedDistrict • $priceSummary$pinSummary",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Official Haraj Commission Pledge Card (Royal Dark Green #0B4F32 & Gold)
                        val pledgeDarkGreenTop = Color(0xFF0B4F32)
                        val pledgeDarkGreenBottom = Color(0xFF083D27)
                        val pledgeGold = Color(0xFFD4AF37)
                        val pledgeGoldSoft = Color(0xFFF5DC7A)
                        val pledgeRed = Color(0xFF8E1C1C)
                        val pledgeRedBorder = Color(0xFFFCA5A5)

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = pledgeDarkGreenTop,
                            border = BorderStroke(
                                width = if (commissionPledged) 2.dp else 1.5.dp,
                                color = pledgeGold
                            ),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commission_pledge_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(pledgeDarkGreenTop, pledgeDarkGreenBottom)
                                        )
                                    )
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                // Bismillah Heading + Handshake Icon inline for compact single-screen fit
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, pledgeGold.copy(alpha = 0.7f)),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Handshake,
                                                contentDescription = "معاهدة العمولة",
                                                tint = pledgeGoldSoft,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "بسم الله الرحمن الرحيم",
                                        fontSize = 18.sp,
                                        lineHeight = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                // Quranic Verses Box
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.10f),
                                    border = BorderStroke(0.9.dp, pledgeGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "﴿ وَأَوْفُوا بِعَهْدِ اللَّهِ إِذَا عَاهَدتُّمْ وَلَا تَنقُضُوا الْأَيْمَانَ بَعْدَ تَوْكِيدِهَا وَقَدْ جَعَلْتُمُ اللَّهَ عَلَيْكُمْ كَفِيلًا ﴾",
                                            fontSize = 12.5.sp,
                                            lineHeight = 19.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            textAlign = TextAlign.Center
                                        )
                                        HorizontalDivider(color = pledgeGold.copy(alpha = 0.35f))
                                        Text(
                                            text = "﴿ يَا أَيُّهَا الَّذِينَ آمَنُوا أَوْفُوا بِالْعُقُودِ ﴾",
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = pledgeGoldSoft,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                // Official Haraj Pledge Body Text
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Black.copy(alpha = 0.18f),
                                    border = BorderStroke(0.8.dp, pledgeGold.copy(alpha = 0.32f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(11.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "معاهدة العمولة ($rateLabel)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = pledgeGoldSoft
                                        )
                                        Text(
                                            text = "أتعهد وأقسم بالله أنا المعلن أن أدفع عمولة التطبيق وقدرها $rateLabel من قيمة البيع سواءً تم البيع عبر التطبيق أو بسببه.",
                                            fontSize = 13.5.sp,
                                            lineHeight = 20.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        if (parsedPrice > 0L) {
                                            val estCommission = calculateCommissionSar(parsedPrice, commissionRate)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = "العمولة المقدّرة ($rateLabel) لهذا العرض: ${numFormat.format(estCommission)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = pledgeGoldSoft
                                                )
                                                SaudiRiyalIcon(tint = pledgeGoldSoft, size = 12.dp)
                                            }
                                        }
                                    }
                                }

                                // Mandatory Pledge Checkbox (Royal Red #8E1C1C & Light Red Border #FCA5A5)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = pledgeRed,
                                    border = BorderStroke(
                                        width = 1.6.dp,
                                        color = pledgeRedBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            commissionPledged = !commissionPledged
                                            if (commissionPledged) stepValidationError = null
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = commissionPledged,
                                            onCheckedChange = {
                                                commissionPledged = it
                                                if (it) stepValidationError = null
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = Color.White,
                                                checkmarkColor = pledgeRed,
                                                uncheckedColor = Color.White.copy(alpha = 0.85f)
                                            ),
                                            modifier = Modifier.testTag("commission_pledge_checkbox")
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "أتعهد أن ألتزم بذلك",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                }

                                if (!commissionPledged) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = pledgeGoldSoft,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "حدّد مربع التعهد لتفعيل زر «نشر الإعلان الآن».",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = pledgeGoldSoft
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fixed Bottom Progress Bar & Action Controls (100dp bottom clearance above Bottom Nav)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = footerBottomPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val footerStepLabel = when (currentStep) {
                        1 -> "الخطوة 1 من 3: الصور والموقع والعنوان"
                        2 -> "الخطوة 2 من 3: السعر والوصف والتثبيت"
                        else -> "الخطوة 3 من 3: معاهدة وميثاق العمولة"
                    }
                    val footerPercent = when (currentStep) {
                        1 -> "33%"
                        2 -> "67%"
                        else -> "100%"
                    }
                    Text(
                        text = footerStepLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = footerPercent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HarajPriceGreen
                    )
                }
                LinearProgressIndicator(
                    progress = {
                        when (currentStep) {
                            1 -> 0.33f
                            2 -> 0.67f
                            else -> 1f
                        }
                    },
                    color = if (currentStep == 3 && commissionPledged) HarajPriceGreen else HarajBlue,
                    trackColor = MaterialTheme.colorScheme.primaryContainer,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                if (stepValidationError != null) {
                    Text(
                        text = stepValidationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                when (currentStep) {
                    1 -> {
                        Button(
                            onClick = {
                                if (isStep1Valid) {
                                    stepValidationError = null
                                    currentStep = 2
                                } else {
                                    stepValidationError = "يرجى إدخال عنوان العرض (3 أحرف على الأقل) للمتابعة."
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("add_step_next_button")
                        ) {
                            Text(
                                text = "التالي ←",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    2 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    stepValidationError = null
                                    currentStep = 1
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, HarajBlue),
                                modifier = Modifier
                                    .height(54.dp)
                                    .weight(0.32f)
                                    .testTag("add_step_prev_button")
                            ) {
                                Text("السابق", color = HarajBlue, fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    when {
                                        !isStep1Valid -> {
                                            stepValidationError = "يرجى إدخال عنوان العرض (3 أحرف على الأقل)."
                                            currentStep = 1
                                        }
                                        description.trim().length < 5 -> {
                                            stepValidationError = "يرجى كتابة وصف للعرض (5 أحرف على الأقل) قبل الانتقال للمعاهدة."
                                        }
                                        pinListing && !directPinPaid && !canAffordPin -> {
                                            stepValidationError = "رصيدك غير كافٍ لتثبيت الإعلان (المطلوب 15 عملة ذهبية)."
                                        }
                                        else -> {
                                            stepValidationError = null
                                            currentStep = 3
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HarajBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(0.68f)
                                    .height(54.dp)
                                    .testTag("add_step2_next_button")
                            ) {
                                Text(
                                    text = "التالي للمعاهدة ←",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    stepValidationError = null
                                    currentStep = 2
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, HarajBlue),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .weight(0.28f)
                                    .testTag("add_step3_prev_button")
                            ) {
                                Text("السابق", color = HarajBlue, fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    when {
                                        !isStep1Valid -> {
                                            stepValidationError = "يرجى إدخال عنوان العرض (3 أحرف على الأقل)."
                                            currentStep = 1
                                        }
                                        description.trim().length < 5 -> {
                                            stepValidationError = "يرجى كتابة وصف للعرض (5 أحرف على الأقل)."
                                            currentStep = 2
                                        }
                                        pinListing && !directPinPaid && !canAffordPin -> {
                                            stepValidationError = "رصيدك غير كافٍ لتثبيت الإعلان (المطلوب 15 عملة ذهبية)."
                                            currentStep = 2
                                        }
                                        else -> {
                                            stepValidationError = null
                                            onPublish(
                                                title,
                                                description,
                                                parsedPrice,
                                                selectedCategory,
                                                selectedDistrict,
                                                selectedImageKey,
                                                phone,
                                                latitude,
                                                longitude,
                                                pinListing && !directPinPaid,
                                                directPinPaid,
                                                commissionPledged,
                                                pickedPhotoUris.toList(),
                                                pickedVideoUri
                                            )
                                        }
                                    }
                                },
                                enabled = !isBusy && commissionPledged,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HarajPriceGreen,
                                    contentColor = Color.White,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .weight(0.72f)
                                    .height(54.dp)
                                    .testTag("publish_listing_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text(
                                        text = when {
                                            !commissionPledged -> "تعهّد بالعمولة للنشر"
                                            directPinPaid -> "نشر الإعلان مثبّتاً 👑"
                                            pinListing -> "نشر وتثبيت (-15 عملة 🪙)"
                                            else -> "نشر الإعلان الآن"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
