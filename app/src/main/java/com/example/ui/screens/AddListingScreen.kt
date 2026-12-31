package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AiListingDraft
import com.example.data.HarajConstants
import com.example.data.PIN_COST_POINTS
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
    BackHandler(onBack = onBack)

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

    // Android zero-permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
        }
    }

    val canAffordPin = walletPoints >= PIN_COST_POINTS
    val parsedPrice = priceText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val isFormValid = title.trim().length >= 3 &&
        description.trim().length >= 5 &&
        commissionPledged &&
        (!pinListing || canAffordPin)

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
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("add_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = Color.White
                )
            }
            Text(
                text = "إضافة إعلان جديد",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo Picker + Preset Gallery Card
            SectionCard(title = "صورة الإعلان") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(HarajBackground)
                            .border(1.dp, HarajDivider, RoundedCornerShape(12.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (pickedPhotoUri != null) {
                            AsyncImage(
                                model = pickedPhotoUri,
                                contentDescription = "الصورة المختارة",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = HarajConstants.drawableForKey(selectedImageKey),
                                contentDescription = "صورة الغلاف",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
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
                                .testTag("pick_photo_button")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("اختر من المعرض", color = HarajBlue, style = MaterialTheme.typography.labelMedium)
                        }
                        Text(
                            text = "أو اختر غلافاً جاهزاً حسب التصنيف:",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajTextSecondary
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
                                    color = if (isSel) HarajBlue else HarajDivider,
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
                                    .size(width = 64.dp, height = 46.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Text(label, style = MaterialTheme.typography.labelSmall, color = HarajTextPrimary)
                        }
                    }
                }
            }

            // Basic Details + AI Draft Helper
            SectionCard(title = "تفاصيل الإعلان") {
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HarajBlue,
                    unfocusedBorderColor = HarajDivider
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الإعلان") },
                    placeholder = { Text("مثال: كامري 2023 نظيفة جداً في الهفوف") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_title_input")
                )

                Spacer(Modifier.height(10.dp))

                Text("التصنيف", style = MaterialTheme.typography.labelMedium, color = HarajTextSecondary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HarajConstants.PUBLISH_CATEGORIES) { cat ->
                        val sel = cat == selectedCategory
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) HarajBlue else HarajBackground,
                            modifier = Modifier.clickable {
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
                                color = if (sel) Color.White else HarajTextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // AI Auto-Write & Price Estimator Button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = HarajBlueSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isDraftBusy) {
                            onGenerateAiDraft(title, selectedCategory, selectedDistrict) { draft ->
                                title = draft.title
                                description = draft.description
                                if (draft.suggestedPriceSar > 0L) {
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
                            text = if (isDraftBusy) "جاري صياغة الوصف واقتراح السعر..." else "صياغة الوصف واقتراح السعر بالذكاء الاصطناعي",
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
                            text = "نصيحة الذكاء الاصطناعي: $aiTip",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajPriceGreen,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("السعر بالريال (اتركه فارغاً أو 0 ليكون على السوم)") },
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

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف الإعلان") },
                    placeholder = { Text("اذكر الحالة والمواصفات ومكان المعاينة...") },
                    minLines = 3,
                    maxLines = 6,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_description_input")
                )
            }

            // Location Picker on Google Maps
            SectionCard(title = "تحديد الموقع على خرائط جوجل (الأحساء)") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HarajConstants.DISTRICTS) { dist ->
                        val sel = dist.name == selectedDistrict
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (sel) HarajBlueSoft else HarajBackground,
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (sel) HarajBlue else HarajDivider,
                                    RoundedCornerShape(20.dp)
                                )
                                .clickable {
                                    selectedDistrict = dist.name
                                    latitude = dist.latitude
                                    longitude = dist.longitude
                                }
                        ) {
                            Text(
                                text = dist.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sel) HarajBlue else HarajTextSecondary,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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

            // Pin Listing Option (-15 wallet points)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (pinListing) HarajPinnedSoft else Color.White,
                border = BorderStroke(
                    1.dp,
                    if (pinListing) HarajPinnedAmber else HarajDivider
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
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = HarajPinnedAmber,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تثبيت الإعلان في المقدمة (15 نقطة)",
                            style = MaterialTheme.typography.titleSmall,
                            color = HarajTextPrimary
                        )
                        Text(
                            text = if (canAffordPin) "يظهر إعلانك أعلى القائمة بشارة مثبّت (رصيدك: $walletPoints نقطة)"
                            else "رصيدك الحالي ($walletPoints نقطة) غير كافٍ — اشحن محفظتك من حسابي",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (canAffordPin) HarajTextSecondary else MaterialTheme.colorScheme.error
                        )
                    }
                    Switch(
                        checked = pinListing,
                        onCheckedChange = { checked ->
                            if (canAffordPin) pinListing = checked
                        },
                        enabled = canAffordPin,
                        colors = SwitchDefaults.colors(checkedTrackColor = HarajPinnedAmber),
                        modifier = Modifier.testTag("pin_listing_switch")
                    )
                }
            }

            // Mandatory 5% Commission Pledge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (commissionPledged) HarajPriceGreenSoft else Color.White,
                border = BorderStroke(
                    width = if (commissionPledged) 1.5.dp else 1.dp,
                    color = if (commissionPledged) HarajPriceGreen else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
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
                                color = HarajTextPrimary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "أتعهد وأقسم بالله أنا المعلن أن أدفع عمولة تطبيق حراج الأحساء البالغة 5% من قيمة البيع خلال 7 أيام من إتمام الصفقة، وأبرئ ذمتي أمام الله.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajTextSecondary
                        )
                    }
                }
            }

            Button(
                onClick = {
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
                },
                enabled = isFormValid && !isBusy,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HarajBlue,
                    contentColor = Color.White,
                    disabledContainerColor = HarajBlue.copy(alpha = 0.45f),
                    disabledContentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_listing_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = if (pinListing) "نشر وتثبيت الإعلان (-15 نقطة)" else "نشر الإعلان الآن",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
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
        color = Color.White,
        border = BorderStroke(0.8.dp, HarajDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = HarajBlue,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
