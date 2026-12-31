package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AiListingDraft
import com.example.data.HarajConstants
import com.example.data.PIN_COST_POINTS
import com.example.ui.components.AhsaMapCard
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft

private val IMAGE_PRESETS = listOf(
    "img_ahsa_car" to "سيارة",
    "img_ahsa_villa" to "عقار",
    "img_ahsa_dates" to "تمور ونوادر",
    "img_ahsa_electronics" to "أجهزة"
)

@Composable
fun AddListingScreen(
    walletPoints: Long,
    isBusy: Boolean,
    isDraftBusy: Boolean,
    onBack: () -> Unit,
    onGenerateAiDraft: (String, String, String, (AiListingDraft) -> Unit) -> Unit,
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
        commissionPledged: Boolean
    ) -> Unit
) {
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
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val initialDist = remember { HarajConstants.districtByName("الهفوف") }
    var latitude by remember { mutableDoubleStateOf(initialDist.latitude) }
    var longitude by remember { mutableDoubleStateOf(initialDist.longitude) }

    var commissionPledged by remember { mutableStateOf(false) }
    var pinListing by remember { mutableStateOf(false) }
    var aiTip by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
        }
    }

    var stepValidationError by remember { mutableStateOf<String?>(null) }
    val canAffordPin = walletPoints >= PIN_COST_POINTS
    val parsedPrice = priceText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val isStep1Valid = title.trim().length >= 3
    val isFormValid = isStep1Valid &&
        description.trim().length >= 5 &&
        commissionPledged &&
        (!pinListing || canAffordPin)

    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    val footerBottomPadding = if (imeBottomPx > 0) 10.dp else 90.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Blue Top Bar with step badge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HarajBlue)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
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
                    Text(
                        text = if (currentStep == 1) "الخطوة 1 من 2: الصورة والموقع والعنوان"
                        else "الخطوة 2 من 2: السعر والوصف والتعهد",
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
                        text = "رصيدك: $walletPoints ن",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { if (currentStep == 1) 0.5f else 1f },
                color = Color(0xFF4ADE80),
                trackColor = Color.White.copy(alpha = 0.25f),
                strokeCap = StrokeCap.Butt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )
        }

        // Two-Step Animated Content
        AnimatedContent(
            targetState = currentStep,
            label = "add_listing_step",
            modifier = Modifier.weight(1f)
        ) { step ->
            if (step == 1) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Photo Upload Card
                    SectionCard(title = "صورة العرض") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(94.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = pickedPhotoUri ?: HarajConstants.drawableForKey(selectedImageKey),
                                    contentDescription = "صورة العرض",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, HarajBlue),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("pick_photo_button")
                                ) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("رفع صورة من الجوال", color = HarajBlue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "أو اختر غلافاً جاهزاً حسب القسم:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(IMAGE_PRESETS) { (key, label) ->
                                val isSel = pickedPhotoUri == null && selectedImageKey == key
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (isSel) 2.dp else 1.dp,
                                            color = if (isSel) HarajBlue else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            pickedPhotoUri = null
                                            selectedImageKey = key
                                        }
                                        .padding(4.dp)
                                ) {
                                    AsyncImage(
                                        model = HarajConstants.drawableForKey(key),
                                        contentDescription = label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 66.dp, height = 48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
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

                        Spacer(Modifier.height(12.dp))
                        Text("اختر القسم المناسب", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(HarajConstants.PUBLISH_CATEGORIES) { cat ->
                                val sel = cat == selectedCategory
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) HarajBlue else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clickable {
                                            selectedCategory = cat
                                            selectedImageKey = when (cat) {
                                                "سيارات" -> "img_ahsa_car"
                                                "عقارات الأحساء" -> "img_ahsa_villa"
                                                "أجهزة" -> "img_ahsa_electronics"
                                                else -> "img_ahsa_dates"
                                            }
                                        }
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Al-Ahsa Location Card
                    SectionCard(title = "تحديد موقع السلعة في الأحساء") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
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

                    Spacer(Modifier.height(24.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Summary chip of Step 1
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "$title • $selectedCategory • $selectedDistrict",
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

                        Spacer(Modifier.height(10.dp))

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

                        Spacer(Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isDraftBusy) {
                                    onGenerateAiDraft(title, selectedCategory, selectedDistrict) { draft ->
                                        title = draft.title
                                        description = draft.description
                                        if (draft.suggestedPriceSar > 0L && priceText.isBlank()) {
                                            priceText = draft.suggestedPriceSar.toString()
                                        }
                                        aiTip = draft.tip.takeIf { it.isNotBlank() }
                                    }
                                }
                                .testTag("ai_draft_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isDraftBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = HarajBlue)
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isDraftBusy) "جاري صياغة الوصف..." else "صياغة الوصف تلقائياً بالذكاء المحلي",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HarajBlue
                                )
                            }
                        }

                        if (aiTip != null) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HarajPriceGreenSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "نصيحة: $aiTip",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HarajPriceGreen,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it.take(2500) },
                            label = { Text("وصف العرض") },
                            placeholder = { Text("اذكر الحالة والمواصفات ومكان المعاينة في الأحساء...") },
                            minLines = 4,
                            maxLines = 8,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_description_input")
                        )
                    }

                    // Pin Offer Toggle (-15 points)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (pinListing) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (pinListing) HarajPinnedAmber else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canAffordPin) { pinListing = !pinListing }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, tint = HarajPinnedAmber, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تثبيت العرض في المقدمة (15 نقطة)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (canAffordPin) "يظهر عرضك أول القائمة بشارة مثبّت (رصيدك: $walletPoints ن)"
                                    else "رصيدك ($walletPoints ن) غير كافٍ — اشحن من المحفظة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (canAffordPin) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                )
                            }
                            Switch(
                                checked = pinListing,
                                onCheckedChange = { if (canAffordPin) pinListing = it },
                                enabled = canAffordPin,
                                colors = SwitchDefaults.colors(checkedTrackColor = HarajPinnedAmber),
                                modifier = Modifier.testTag("pin_listing_switch")
                            )
                        }
                    }

                    // Mandatory Sharia Commission Pledge (5%)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (commissionPledged) HarajPriceGreenSoft.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (commissionPledged) 1.5.dp else 1.dp,
                            color = if (commissionPledged) HarajPriceGreen else MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { commissionPledged = !commissionPledged }
                            .testTag("commission_pledge_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(
                                checked = commissionPledged,
                                onCheckedChange = { commissionPledged = it },
                                colors = CheckboxDefaults.colors(checkedColor = HarajPriceGreen),
                                modifier = Modifier.testTag("commission_pledge_checkbox")
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (commissionPledged) HarajPriceGreen else HarajBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "تعهد دفع عمولة 5% (إلزامي قبل النشر)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "أتعهد وأقسم بالله أنا المعلن أن أدفع عمولة تطبيق حراج الأحساء البالغة 5% من قيمة البيع خلال 7 أيام من إتمام الصفقة، وأبرئ ذمتي أمام الله.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        // Fixed Bottom Progress Bar & Action Controls (always visible above bottom bar zone)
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
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = footerBottomPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (currentStep == 1) "الخطوة 1 من 2: البيانات الأساسية والموقع"
                        else "الخطوة 2 من 2: السعر والوصف والتعهد",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (currentStep == 1) "50%" else "100%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HarajPriceGreen
                    )
                }
                LinearProgressIndicator(
                    progress = { if (currentStep == 1) 0.5f else 1f },
                    color = HarajBlue,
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

                if (currentStep == 1) {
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
                } else {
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
                                .weight(0.36f)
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
                                        stepValidationError = "يرجى كتابة وصف للعرض (5 أحرف على الأقل)."
                                    }
                                    pinListing && !canAffordPin -> {
                                        stepValidationError = "رصيدك غير كافٍ لتثبيت الإعلان (المطلوب 15 نقطة)."
                                    }
                                    !commissionPledged -> {
                                        stepValidationError = "يجب الموافقة على تعهد دفع عمولة 5% قبل النشر."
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
                                            pinListing,
                                            commissionPledged
                                        )
                                    }
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajBlue,
                                contentColor = Color.White,
                                disabledContainerColor = HarajBlue.copy(alpha = 0.7f),
                                disabledContentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(0.64f)
                                .height(54.dp)
                                .testTag("publish_listing_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = if (pinListing) "نشر وتثبيت (-15 ن)" else "نشر العرض",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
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

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
