package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HarajPriceGreen
import java.text.NumberFormat
import java.util.Locale

/**
 * Crisp Compose Canvas implementation of the official new Saudi Riyal symbol:
 * two vertical crossing stems, two slanted horizontal bars, and the bottom-right stroke.
 */
@Composable
fun SaudiRiyalIcon(
    tint: Color = HarajPriceGreen,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "ريال سعودي" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.115f).coerceAtLeast(1.4.dp.toPx())
        val cap = StrokeCap.Round

        // Left vertical stem
        drawLine(
            color = tint,
            start = Offset(w * 0.36f, h * 0.13f),
            end = Offset(w * 0.36f, h * 0.78f),
            strokeWidth = stroke,
            cap = cap
        )
        // Right vertical stem
        drawLine(
            color = tint,
            start = Offset(w * 0.63f, h * 0.08f),
            end = Offset(w * 0.63f, h * 0.70f),
            strokeWidth = stroke,
            cap = cap
        )
        // Upper slanted cross bar
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * 0.50f),
            end = Offset(w * 0.86f, h * 0.35f),
            strokeWidth = stroke,
            cap = cap
        )
        // Lower slanted cross bar
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * 0.73f),
            end = Offset(w * 0.86f, h * 0.58f),
            strokeWidth = stroke,
            cap = cap
        )
        // Bottom-right tail stroke
        drawLine(
            color = tint,
            start = Offset(w * 0.60f, h * 0.88f),
            end = Offset(w * 0.88f, h * 0.81f),
            strokeWidth = stroke,
            cap = cap
        )
    }
}

/**
 * Optional sleek circular badge wrapping the official new Saudi Riyal symbol.
 */
@Composable
fun SaudiRiyalBadge(
    iconTint: Color = HarajPriceGreen,
    circleColor: Color = HarajPriceGreen.copy(alpha = 0.12f),
    badgeSize: Dp = 20.dp,
    iconSize: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(circleColor)
    ) {
        SaudiRiyalIcon(tint = iconTint, size = iconSize)
    }
}

/**
 * Displays a numeric SAR price with the official new Saudi Riyal symbol instead of "ر.س" / "ريال".
 */
@Composable
fun HarajPriceWithRiyal(
    amount: Long,
    color: Color = HarajPriceGreen,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    iconSize: Dp = 15.dp,
    style: TextStyle? = null,
    prefix: String = "",
    showZeroAsSom: Boolean = true,
    useBadge: Boolean = false,
    badgeColor: Color = color.copy(alpha = 0.12f),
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
                iconTint = color,
                circleColor = badgeColor,
                badgeSize = iconSize + 7.dp,
                iconSize = iconSize
            )
        } else {
            SaudiRiyalIcon(tint = color, size = iconSize)
        }
    }
}
