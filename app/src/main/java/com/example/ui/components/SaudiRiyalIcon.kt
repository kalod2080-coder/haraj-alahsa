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
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajPriceGreen
import java.text.NumberFormat
import java.util.Locale

/** Default sleek dark slate color option (#4A4D52). */
val SaudiRiyalBadgeSlate = Color(0xFF4A4D52)

/**
 * Exact Compose Canvas implementation of the official Saudi Riyal symbol on a 24x24 grid
 * with thick white strokes (2.2dp at 24dp size, scaling proportionally for smaller sizes).
 */
@Composable
fun SaudiRiyalIcon(
    tint: Color = Color.White,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "ريال سعودي" }
    ) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        val stroke = (2.2f / 24f) * minOf(this.size.width, this.size.height)
        val cap = StrokeCap.Round

        // Left vertical stem: (10.5, 4.5) -> (10.5, 17.5)
        drawLine(
            color = tint,
            start = Offset(10.5f * sx, 4.5f * sy),
            end = Offset(10.5f * sx, 17.5f * sy),
            strokeWidth = stroke,
            cap = cap
        )
        // Right vertical stem: (14.0, 5.5) -> (14.0, 15.0)
        drawLine(
            color = tint,
            start = Offset(14.0f * sx, 5.5f * sy),
            end = Offset(14.0f * sx, 15.0f * sy),
            strokeWidth = stroke,
            cap = cap
        )
        // Bottom-left slanted stroke: (6.5, 16.5) -> (11.0, 15.0)
        drawLine(
            color = tint,
            start = Offset(6.5f * sx, 16.5f * sy),
            end = Offset(11.0f * sx, 15.0f * sy),
            strokeWidth = stroke,
            cap = cap
        )
        // Upper crossing bar (right): (9.5, 12.8) -> (18.5, 10.2)
        drawLine(
            color = tint,
            start = Offset(9.5f * sx, 12.8f * sy),
            end = Offset(18.5f * sx, 10.2f * sy),
            strokeWidth = stroke,
            cap = cap
        )
        // Middle bar (right): (13.5, 15.0) -> (18.5, 13.5)
        drawLine(
            color = tint,
            start = Offset(13.5f * sx, 15.0f * sy),
            end = Offset(18.5f * sx, 13.5f * sy),
            strokeWidth = stroke,
            cap = cap
        )
        // Separate bottom-right slanted stroke: (12.5, 18.8) -> (18.0, 17.2)
        drawLine(
            color = tint,
            start = Offset(12.5f * sx, 18.8f * sy),
            end = Offset(18.0f * sx, 17.2f * sy),
            strokeWidth = stroke,
            cap = cap
        )
    }
}

/**
 * Sleek circular badge (default 24.dp royal dark green #0B4F32) wrapping the thick white
 * official Saudi Riyal symbol drawn at 1:1 24x24 geometry.
 */
@Composable
fun SaudiRiyalBadge(
    iconTint: Color = Color.White,
    circleColor: Color = HarajBlue,
    badgeSize: Dp = 24.dp,
    iconSize: Dp = badgeSize,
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
 * Displays a numeric SAR price paired with the official Saudi Riyal symbol
 * inside a crisp 24.dp circular badge (#0B4F32 with thick white symbol) by default.
 */
@Composable
fun HarajPriceWithRiyal(
    amount: Long,
    color: Color = HarajPriceGreen,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    iconSize: Dp = 24.dp,
    style: TextStyle? = null,
    prefix: String = "",
    showZeroAsSom: Boolean = true,
    useBadge: Boolean = true,
    badgeSize: Dp = 24.dp,
    badgeColor: Color = HarajBlue,
    badgeIconTint: Color = Color.White,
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
        Spacer(Modifier.width(5.dp))
        if (useBadge) {
            SaudiRiyalBadge(
                iconTint = badgeIconTint,
                circleColor = badgeColor,
                badgeSize = badgeSize,
                iconSize = iconSize
            )
        } else {
            SaudiRiyalIcon(tint = color, size = iconSize)
        }
    }
}
