package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SubscriptionTier
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import kotlinx.coroutines.delay
import java.util.Locale

data class CountdownParts(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val isExpired: Boolean
)

fun computeCountdownParts(expiresAtMillis: Long, nowMillis: Long): CountdownParts {
    val remaining = (expiresAtMillis - nowMillis).coerceAtLeast(0L)
    if (expiresAtMillis <= 0L || remaining <= 0L) {
        return CountdownParts(0L, 0L, 0L, 0L, isExpired = true)
    }
    val totalSeconds = remaining / 1000L
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return CountdownParts(days, hours, minutes, seconds, isExpired = false)
}

fun formatCountdownArabic(parts: CountdownParts): String {
    if (parts.isExpired) return "منتهي الصلاحية"
    return String.format(
        Locale.US,
        "%02d يوم : %02d ساعة : %02d دقيقة : %02d ثانية",
        parts.days,
        parts.hours,
        parts.minutes,
        parts.seconds
    )
}

/**
 * Full-width live VIP subscription countdown card updating every second:
 * (أيام : ساعات : دقائق : ثوانٍ) with automatic expiration callback.
 */
@Composable
fun SubscriptionCountdownBanner(
    tier: SubscriptionTier,
    expiresAtMillis: Long,
    modifier: Modifier = Modifier,
    onExpired: () -> Unit = {}
) {
    if (tier == SubscriptionTier.NONE || expiresAtMillis <= 0L) return

    var nowMs by remember(expiresAtMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    val latestOnExpired by rememberUpdatedState(onExpired)

    LaunchedEffect(expiresAtMillis) {
        var expiredDispatched = false
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            if (current >= expiresAtMillis) {
                if (!expiredDispatched) {
                    expiredDispatched = true
                    latestOnExpired()
                }
                break
            }
            delay(1000L)
        }
    }

    val parts = computeCountdownParts(expiresAtMillis, nowMs)
    if (parts.isExpired) return

    val darkGreen = Color(0xFF0B4F32)
    val midGreen = Color(0xFF15803D)
    val goldAccent = Color(0xFFD4AF37)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = darkGreen,
        border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.85f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(darkGreen, midGreen)))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "اشتراك موثق",
                        tint = Color(0xFF86EFAC),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${tier.titleAr} • شارة التوثيق الخضراء مفعّلة",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CountdownUnitTile(value = parts.days, unit = "أيام", modifier = Modifier.weight(1f))
                CountdownUnitTile(value = parts.hours, unit = "ساعات", modifier = Modifier.weight(1f))
                CountdownUnitTile(value = parts.minutes, unit = "دقائق", modifier = Modifier.weight(1f))
                CountdownUnitTile(value = parts.seconds, unit = "ثوانٍ", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CountdownUnitTile(
    value: Long,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, Color(0xFFD4AF37).copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = String.format(Locale.US, "%02d", value),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = unit,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF5DC7A),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Compact single-line live countdown pill for Owner Panel customer cards.
 */
@Composable
fun SubscriptionCountdownCompact(
    tier: SubscriptionTier,
    expiresAtMillis: Long,
    modifier: Modifier = Modifier
) {
    if (tier == SubscriptionTier.NONE || expiresAtMillis <= 0L) return

    var nowMs by remember(expiresAtMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(expiresAtMillis) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            if (current >= expiresAtMillis) break
            delay(1000L)
        }
    }

    val parts = computeCountdownParts(expiresAtMillis, nowMs)
    if (parts.isExpired) return

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = HarajPriceGreenSoft,
        border = BorderStroke(0.8.dp, HarajPriceGreen.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = null,
                tint = HarajPriceGreen,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "${tier.titleAr} • متبقي: ${formatCountdownArabic(parts)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0B4F32)
            )
        }
    }
}
