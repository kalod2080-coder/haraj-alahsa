package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ListingMediaStore
import com.example.data.UserProfile
import com.example.ui.components.LocationPickerDialog
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

fun decodeBase64Bitmap(raw: String): Bitmap? {
    if (raw.isBlank()) return null
    return runCatching {
        val bytes = Base64.decode(raw, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

private fun encodeImageUriToBase64(
    context: Context,
    uri: Uri,
    maxDimPx: Int,
    jpegQuality: Int
): String? = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val w = bounds.outWidth
    val h = bounds.outHeight
    if (w <= 0 || h <= 0) return null
    var sample = 1
    while (max(w / sample, h / sample) > maxDimPx * 2) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        ?: return null
    val scale = (maxDimPx.toFloat() / max(original.width, original.height).toFloat()).coerceAtMost(1f)
    val scaled = if (scale < 0.99f) {
        Bitmap.createScaledBitmap(
            original,
            (original.width * scale).roundToInt().coerceAtLeast(1),
            (original.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
    } else original
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
    if (scaled !== original) original.recycle()
    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}.getOrNull()

@Composable
fun EditProfileScreen(
    profile: UserProfile?,
    fallbackEmail: String?,
    isBusy: Boolean,
    onSave: (
        displayName: String,
        bio: String,
        email: String,
        phone: String,
        defaultDistrict: String,
        avatarData: String,
        coverData: String,
        onDone: () -> Unit
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var displayName by remember(profile?.id) {
        mutableStateOf(profile?.displayName?.ifBlank { profile.name }.orEmpty())
    }
    var bio by remember(profile?.id) { mutableStateOf(profile?.bio.orEmpty()) }
    var email by remember(profile?.id) {
        mutableStateOf(profile?.email?.ifBlank { fallbackEmail.orEmpty() } ?: fallbackEmail.orEmpty())
    }
    var phone by remember(profile?.id) { mutableStateOf(profile?.phone.orEmpty()) }
    var defaultDistrict by remember(profile?.id) {
        mutableStateOf(profile?.defaultDistrict?.ifBlank { "الهفوف" } ?: "الهفوف")
    }
    var avatarData by remember(profile?.id) { mutableStateOf(profile?.avatarData.orEmpty()) }
    var coverData by remember(profile?.id) { mutableStateOf(profile?.coverData.orEmpty()) }

    val avatarBitmap = remember(avatarData) { decodeBase64Bitmap(avatarData) }
    val coverBitmap = remember(coverData) { decodeBase64Bitmap(coverData) }

    var showLocationPicker by remember { mutableStateOf(false) }
    var imagePickerTarget by remember { mutableStateOf<String?>(null) } // "avatar" | "cover"
    var pendingCameraTarget by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }

    fun handleSelectedImage(uri: Uri, target: String) {
        isProcessingImage = true
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                if (target == "avatar") {
                    encodeImageUriToBase64(context, uri, maxDimPx = 256, jpegQuality = 68)
                } else {
                    encodeImageUriToBase64(context, uri, maxDimPx = 640, jpegQuality = 62)
                }
            }
            if (encoded != null) {
                if (target == "avatar") avatarData = encoded else coverData = encoded
            } else {
                Toast.makeText(context, "تعذر قراءة الصورة المختارة.", Toast.LENGTH_SHORT).show()
            }
            isProcessingImage = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingCameraTarget ?: "avatar"
        if (uri != null) {
            handleSelectedImage(uri, target)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val target = pendingCameraTarget ?: "avatar"
        if (success && uri != null) {
            handleSelectedImage(uri, target)
        }
        pendingCameraUri = null
    }

    // Live 100% completion calculation (5 items x 20% each)
    val hasAvatar = avatarData.isNotBlank()
    val hasCover = coverData.isNotBlank()
    val hasBio = bio.trim().length >= 3
    val hasName = displayName.trim().length >= 3
    val hasPhone = phone.trim().length >= 9
    val completionPercent = listOf(hasAvatar, hasCover, hasBio, hasName, hasPhone).count { it } * 20

    if (imagePickerTarget != null) {
        val target = imagePickerTarget!!
        AlertDialog(
            onDismissRequest = { imagePickerTarget = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = if (target == "avatar") "تغيير الصورة الشخصية" else "تغيير صورة الحائط",
                    fontWeight = FontWeight.Bold,
                    color = HarajTextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            imagePickerTarget = null
                            pendingCameraTarget = target
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HarajBlue),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = HarajBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("اختيار من الاستوديو", color = HarajBlue, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            imagePickerTarget = null
                            pendingCameraTarget = target
                            val uri = ListingMediaStore.createTempImageUri(context)
                            pendingCameraUri = uri
                            runCatching { cameraLauncher.launch(uri) }
                                .onFailure {
                                    Toast.makeText(context, "تعذر فتح الكاميرا.", Toast.LENGTH_SHORT).show()
                                }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HarajPriceGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = HarajPriceGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("التقاط بالكاميرا", color = HarajPriceGreen, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { imagePickerTarget = null }) {
                    Text("إلغاء", color = HarajTextSecondary)
                }
            }
        )
    }

    if (showLocationPicker) {
        LocationPickerDialog(
            selectedLocation = defaultDistrict,
            includeAllOption = false,
            title = "اختر المدينة أو الحي أو القرية",
            onSelect = { defaultDistrict = it },
            onDismiss = { showLocationPicker = false }
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = HarajBlue,
        unfocusedBorderColor = HarajDivider
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("edit_profile_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تعديل الملف الشخصي",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "أكمل بياناتك للوصول إلى 100% ورفع ثقة المشترين",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cover photo + overlapping Avatar picker
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                        .clickable { imagePickerTarget = "cover" }
                        .testTag("edit_cover_photo_box"),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverBitmap != null) {
                        Image(
                            bitmap = coverBitmap.asImageBitmap(),
                            contentDescription = "صورة الحائط",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.22f))
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.48f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Text(
                                text = if (coverBitmap != null) "تغيير الغلاف" else "إضافة صورة الحائط",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Overlapping circular Avatar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(3.dp, Color.White, CircleShape)
                        .clickable { imagePickerTarget = "avatar" }
                        .testTag("edit_avatar_photo_box"),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap.asImageBitmap(),
                            contentDescription = "الصورة الشخصية",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(HarajBlueSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(48.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-2).dp, y = (-2).dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(HarajBlue)
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "تغيير الصورة", tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            }

            if (isProcessingImage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = HarajBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("جاري تجهيز الصورة...", style = MaterialTheme.typography.labelMedium, color = HarajTextSecondary)
                }
            }

            // Live 100% completion card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (completionPercent == 100) HarajPriceGreenSoft else Color.White,
                border = BorderStroke(
                    1.dp,
                    if (completionPercent == 100) HarajPriceGreen else HarajDivider
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (completionPercent == 100) "ملفك الشخصي مكتمل بالكامل! 🎉" else "نسبة اكتمال الملف الشخصي",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (completionPercent == 100) Color(0xFF0B4F32) else HarajTextPrimary
                        )
                        Text(
                            text = "$completionPercent%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (completionPercent == 100) HarajPriceGreen else HarajBlue
                        )
                    }
                    LinearProgressIndicator(
                        progress = { completionPercent / 100f },
                        color = if (completionPercent == 100) HarajPriceGreen else HarajPinnedAmber,
                        trackColor = Color(0xFFE2E8F0),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompletionCheckTag("الصورة", hasAvatar)
                        CompletionCheckTag("الغلاف", hasCover)
                        CompletionCheckTag("النبذة", hasBio)
                        CompletionCheckTag("الاسم", hasName)
                        CompletionCheckTag("الجوال", hasPhone)
                    }
                }
            }

            // Form Fields Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(0.8.dp, HarajDivider),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(80) },
                        label = { Text("الاسم الكامل *") },
                        leadingIcon = { Icon(Icons.Filled.Person, null, tint = HarajBlue) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_name_input")
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(300) },
                        label = { Text("النبذة التعريفية") },
                        placeholder = { Text("اكتب نبذة مختصرة عن نشاطك أو عروضك...") },
                        minLines = 3,
                        maxLines = 5,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_bio_input")
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.take(160) },
                        label = { Text("البريد الإلكتروني") },
                        leadingIcon = { Icon(Icons.Filled.Email, null, tint = HarajBlue) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_email_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                        label = { Text("رقم الجوال السعودي") },
                        placeholder = { Text("05XXXXXXXX") },
                        leadingIcon = { Icon(Icons.Filled.Phone, null, tint = HarajPriceGreen) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_phone_input")
                    )

                    OutlinedButton(
                        onClick = { showLocationPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HarajDivider),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("edit_profile_location_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationOn, null, tint = HarajBlue, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "الموقع الافتراضي: $defaultDistrict",
                                    color = HarajTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text("تغيير", color = HarajBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (displayName.trim().length < 2) {
                                Toast.makeText(context, "يرجى إدخال الاسم الكامل.", Toast.LENGTH_SHORT).show()
                            } else {
                                onSave(
                                    displayName.trim(),
                                    bio.trim(),
                                    email.trim(),
                                    phone.trim(),
                                    defaultDistrict,
                                    avatarData,
                                    coverData,
                                    onBack
                                )
                            }
                        },
                        enabled = !isBusy && !isProcessingImage,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HarajBlue, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_profile_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("حفظ التعديلات في الملف الشخصي", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionCheckTag(label: String, done: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (done) HarajPriceGreen else Color(0xFFCBD5E1),
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
            color = if (done) Color(0xFF0B4F32) else HarajTextSecondary
        )
    }
}
