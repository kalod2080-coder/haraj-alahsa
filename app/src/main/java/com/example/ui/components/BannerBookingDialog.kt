package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BANNER_COST_POINTS
import com.example.data.BANNER_PRICE_SAR
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary

private val BANNER_IMAGE_PRESETS = listOf(
    "img_ahsa_villa" to "عقار",
    "img_ahsa_car" to "سيارة",
    "img_ahsa_dates" to "تمور ونوادر",
    "img_ahsa_electronics" to "أجهزة"
)

private val BANNER_THEMES = listOf(
    Triple("green", "أخضر ملكي", Color(0xFF0B4F32)),
    Triple("navy", "كحلي", Color(0xFF1E3A8A)),
    Triple("amber", "ذهبي داكن", Color(0xFF92400E)),
    Triple("blue", "أزرق", Color(0xFF0066CC))
)

@Composable
fun BannerBookingDialog(
    walletPoints: Long,
    isBusy: Boolean,
    isGuest: Boolean,
    onRequireAuth: (String) -> Unit,
    onDismiss: () -> Unit,
    onBookWithPoints: (
        title: String,
        subtitle: String,
        imageKey: String,
        imageUrl: String,
        targetUrl: String,
        themeKey: String
    ) -> Unit,
    onBookWithPlayBilling: (
        title: String,
        subtitle: String,
        imageKey: String,
        imageUrl: String,
        targetUrl: String,
        themeKey: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var targetUrl by remember { mutableStateOf("") }
    var selectedImageKey by remember { mutableStateOf("img_ahsa_villa") }
    var selectedThemeKey by remember { mutableStateOf("green") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val canAffordPoints = !isGuest && walletPoints >= BANNER_COST_POINTS
    val isFormValid = title.trim().length >= 3 && subtitle.trim().length >= 3

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = HarajBlue,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(HarajBlue.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = null,
                        tint = HarajBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "احجز بنرك الإعلاني في الرئيسية 📢",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HarajTextPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "$BANNER_COST_POINTS عملة ذهبية أو $BANNER_PRICE_SAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = HarajTextSecondary
                        )
                        SaudiRiyalIcon(tint = HarajTextSecondary, size = 12.dp)
                        Text(
                            text = "مباشرة",
                            style = MaterialTheme.typography.labelSmall,
                            color = HarajTextSecondary
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, HarajPinnedAmber.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isGuest) {
                            "سجّل دخولك لحجز بنر متجرك في الشريط العلوي للرئيسية."
                        } else {
                            "رصيدك الحالي: 🪙 $walletPoints عملة ذهبية — يظهر بنرك فوراً أعلى الصفحة الرئيسية."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF92400E),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(100)
                        validationError = null
                    },
                    label = { Text("عنوان البنر الإعلاني *") },
                    placeholder = { Text("مثال: عروض معرض الأحساء للسيارات") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_booking_title_input")
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = {
                        subtitle = it.take(200)
                        validationError = null
                    },
                    label = { Text("وصف قصير *") },
                    placeholder = { Text("مثال: خصومات تصل إلى 20% طوال الأسبوع") },
                    minLines = 2,
                    maxLines = 3,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_booking_subtitle_input")
                )

                Text(
                    text = "اختر صورة جاهزة:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = HarajTextPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BANNER_IMAGE_PRESETS.forEach { (key, label) ->
                        val selected = selectedImageKey == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) HarajBlue else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (selected) HarajBlue else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { selectedImageKey = key }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else HarajTextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "لون خلفية البنر:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = HarajTextPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BANNER_THEMES.forEach { (key, label, color) ->
                        val selected = selectedThemeKey == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = color,
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) HarajPinnedAmber else Color.Transparent
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { selectedThemeKey = key }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = if (selected) "✓ $label" else label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it.take(500) },
                    label = { Text("رابط صورة مخصصة (اختياري)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it.take(500) },
                    label = { Text("رابط توجيه عند الضغط (اختياري)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(2.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            when {
                                isGuest -> {
                                    onDismiss()
                                    onRequireAuth("سجّل دخولك أولاً لحجز بنرك الإعلاني في الصفحة الرئيسية.")
                                }
                                !isFormValid -> {
                                    validationError = "يرجى إدخال عنوان البنر والوصف القصير (3 أحرف على الأقل لكل منهما)."
                                }
                                !canAffordPoints -> {
                                    validationError = "رصيدك ($walletPoints عملة) غير كافٍ — المطلوب $BANNER_COST_POINTS عملة ذهبية أو الدفع بالبطاقة."
                                }
                                else -> {
                                    onBookWithPoints(
                                        title.trim(),
                                        subtitle.trim(),
                                        selectedImageKey,
                                        imageUrl.trim(),
                                        targetUrl.trim(),
                                        selectedThemeKey
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HarajBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("banner_book_points_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            tint = Color(0xFFF5DC7A),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "خصم $BANNER_COST_POINTS عملة ذهبية 🪙",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            when {
                                isGuest -> {
                                    onDismiss()
                                    onRequireAuth("سجّل دخولك أولاً لحجز بنرك الإعلاني عبر Google Play.")
                                }
                                !isFormValid -> {
                                    validationError = "يرجى إدخال عنوان البنر والوصف القصير (3 أحرف على الأقل لكل منهما)."
                                }
                                else -> {
                                    onBookWithPlayBilling(
                                        title.trim(),
                                        subtitle.trim(),
                                        selectedImageKey,
                                        imageUrl.trim(),
                                        targetUrl.trim(),
                                        selectedThemeKey
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0066CC),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("banner_book_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CreditCard,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "دفع مباشر بالبطاقة ($BANNER_PRICE_SAR",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            SaudiRiyalIcon(tint = Color.White, size = 13.dp)
                            Text(
                                text = ") 💳",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = HarajTextSecondary)
            }
        }
    )
}
