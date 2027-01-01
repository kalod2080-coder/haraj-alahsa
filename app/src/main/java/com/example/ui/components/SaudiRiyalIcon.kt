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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * Clean 4-path Compose Canvas rendering of the official SAMA Saudi Riyal symbol on a 24x24 grid
 * (StrokeWidth = 2.0dp at 24dp size, scaling proportionally when smaller).
 */
@Composable
fun SaudiRiyalIcon(
    tint: Color = Color.White,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val path = remember { Path() }
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "ريال سعودي" }
    ) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        val strokeWidth = (2.0f / 24f) * minOf(this.size.width, this.size.height)
        val strokeStyle = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Path 1: Left stem and left arm -> (10.5, 5.0) -> (10.5, 14.2) -> (6.2, 15.5)
        path.reset()
        path.moveTo(10.5f * sx, 5.0f * sy)
        path.lineTo(10.5f * sx, 14.2f * sy)
        path.lineTo(6.2f * sx, 15.5f * sy)
        drawPath(path = path, color = tint, style = strokeStyle)

        // Path 2: Right stem and right arm -> (13.8, 5.5) -> (13.8, 15.8) -> (18.2, 14.5)
        path.reset()
        path.moveTo(13.8f * sx, 5.5f * sy)
        path.lineTo(13.8f * sx, 15.8f * sy)
        path.lineTo(18.2f * sx, 14.5f * sy)
        drawPath(path = path, color = tint, style = strokeStyle)

        // Path 3: Upper crossing slanted bar -> (7.0, 12.8) -> (18.2, 9.8)
        drawLine(
            color = tint,
            start = Offset(7.0f * sx, 12.8f * sy),
            end = Offset(18.2f * sx, 9.8f * sy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        // Path 4: Separate bottom-right slanted stroke -> (13.2, 18.5) -> (18.0, 17.2)
        drawLine(
            color = tint,
            start = Offset(13.2f * sx, 18.5f * sy),
            end = Offset(18.0f * sx, 17.2f * sy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Sleek circular badge (default 24.dp royal dark green #0B4F32) wrapping the pure white
 * official 4-path Saudi Riyal symbol.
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
 * inside a crisp 24.dp circular badge (#0B4F32 with pure white symbol) by default.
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
