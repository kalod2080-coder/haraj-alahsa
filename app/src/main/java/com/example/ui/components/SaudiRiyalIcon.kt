package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajPriceGreen
import java.text.NumberFormat
import java.util.Locale

/** Default sleek dark slate color option (#4A4D52). */
val SaudiRiyalBadgeSlate = Color(0xFF4A4D52)

/**
 * Official SAMA Saudi Riyal symbol rendered directly from the verified SVG vector paths
 * (ic_saudi_riyal.xml) with ContentScale.Fit so proportions and curves match 100%.
 */
@Composable
fun SaudiRiyalIcon(
    tint: Color = Color.White,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.ic_saudi_riyal),
        contentDescription = "ريال سعودي",
        colorFilter = ColorFilter.tint(tint),
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Sleek circular badge (18.dp royal dark green #0B4F32 with 3.5.dp inner padding)
 * wrapping the pure white official SAMA Saudi Riyal SVG vector symbol.
 */
@Composable
fun SaudiRiyalBadge(
    iconTint: Color = Color.White,
    circleColor: Color = HarajBlue,
    badgeSize: Dp = 18.dp,
    iconSize: Dp = badgeSize,
    innerPadding: Dp = 3.5.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(circleColor)
            .padding(innerPadding)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_saudi_riyal),
            contentDescription = "ريال سعودي",
            colorFilter = ColorFilter.tint(iconTint),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Displays a numeric SAR price paired with the official SAMA Saudi Riyal symbol
 * inside a crisp 18.dp circular badge (#0B4F32 with 3.5.dp padding and pure white symbol).
 */
@Composable
fun HarajPriceWithRiyal(
    amount: Long,
    color: Color = HarajPriceGreen,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    iconSize: Dp = 14.dp,
    style: TextStyle? = null,
    prefix: String = "",
    showZeroAsSom: Boolean = true,
    useBadge: Boolean = true,
    badgeSize: Dp = 18.dp,
    badgeColor: Color = HarajBlue,
    badgeIconTint: Color = Color.White,
    badgePadding: Dp = 3.5.dp,
    modifier: Modifier = Modifier
) {
    if (amount <= 0L && showZeroAsSom) {
        val text = if (prefix.isNotBlank()) "$prefix على السوم" else "على السوم"
        if (style != null) {
            Text(text = text, style = style, color = color, fontWeight = fontWeight, modifier = modifier)
        } else {
            Text(text = text, fontSize = fontSize, color = color, fontWeight = fontWeight, modifier = modifier)
        }
        return
    }
    val formatted = remember(amount) { NumberFormat.getNumberInstance(Locale.US).format(amount) }
    val valueText = if (prefix.isNotBlank()) "$prefix $formatted" else formatted
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        if (style != null) {
            Text(text = valueText, style = style, color = color, fontWeight = fontWeight)
        } else {
            Text(text = valueText, fontSize = fontSize, color = color, fontWeight = fontWeight)
        }
        Spacer(Modifier.width(4.dp))
        if (useBadge) {
            SaudiRiyalBadge(
                iconTint = badgeIconTint,
                circleColor = badgeColor,
                badgeSize = badgeSize,
                innerPadding = badgePadding
            )
        } else {
            SaudiRiyalIcon(tint = color, size = iconSize)
        }
    }
}
