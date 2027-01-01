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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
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

/** Default sleek dark slate color matching the official badge option (#4A4D52). */
val SaudiRiyalBadgeSlate = Color(0xFF4A4D52)

/**
 * Exact Compose Canvas rendering of the official SAMA new Saudi Riyal symbol on a 24x24 grid:
 * - Two parallel vertical stems in the center (left slightly taller, beveled slanted tops)
 * - ONE slanted horizontal bar crossing both vertical stems (tilted upward left-to-right)
 * - One short slanted horizontal bar at bottom-left ONLY (does not cross stems)
 * - Two short parallel slanted horizontal bars at bottom-right ONLY (do not cross stems)
 */
@Composable
fun SaudiRiyalIcon(
    tint: Color = Color.White,
    size: Dp = 14.dp,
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

        // 1. Left vertical stem (taller, slanted beveled top)
        drawQuad(path, tint, sx, sy, 8.1f, 4.0f, 10.3f, 2.7f, 10.3f, 18.3f, 8.1f, 18.9f)
        // 2. Right vertical stem (slightly shorter, slanted beveled top)
        drawQuad(path, tint, sx, sy, 12.7f, 5.4f, 14.9f, 4.1f, 14.9f, 17.2f, 12.7f, 17.8f)
        // 3. Single full-width slanted crossing bar (tilted upward left-to-right)
        drawQuad(path, tint, sx, sy, 2.8f, 12.98f, 21.2f, 9.02f, 21.2f, 11.07f, 2.8f, 15.03f)
        // 4. Bottom-left short slanted stroke (left side only, does not cross stems)
        drawQuad(path, tint, sx, sy, 2.8f, 16.38f, 7.2f, 15.43f, 7.2f, 17.38f, 2.8f, 18.33f)
        // 5. Bottom-right upper short slanted stroke (right side only)
        drawQuad(path, tint, sx, sy, 15.8f, 13.58f, 21.2f, 12.42f, 21.2f, 14.37f, 15.8f, 15.53f)
        // 6. Bottom-right lower short slanted stroke (right side only, parallel)
        drawQuad(path, tint, sx, sy, 15.8f, 16.98f, 21.2f, 15.82f, 21.2f, 17.77f, 15.8f, 18.93f)
    }
}

private fun DrawScope.drawQuad(
    path: Path,
    color: Color,
    sx: Float,
    sy: Float,
    x1: Float, y1: Float,
    x2: Float, y2: Float,
    x3: Float, y3: Float,
    x4: Float, y4: Float
) {
    path.reset()
    path.moveTo(x1 * sx, y1 * sy)
    path.lineTo(x2 * sx, y2 * sy)
    path.lineTo(x3 * sx, y3 * sy)
    path.lineTo(x4 * sx, y4 * sy)
    path.close()
    drawPath(path = path, color = color)
}

/**
 * Sleek circular badge (default 20.dp royal dark green #0B4F32) wrapping the white
 * official SAMA Saudi Riyal symbol.
 */
@Composable
fun SaudiRiyalBadge(
    iconTint: Color = Color.White,
    circleColor: Color = HarajBlue,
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
 * Displays a numeric SAR price paired with the official SAMA Saudi Riyal symbol
 * inside a crisp 20.dp circular badge (#0B4F32 with white symbol) by default.
 */
@Composable
fun HarajPriceWithRiyal(
    amount: Long,
    color: Color = HarajPriceGreen,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    iconSize: Dp = 13.dp,
    style: TextStyle? = null,
    prefix: String = "",
    showZeroAsSom: Boolean = true,
    useBadge: Boolean = true,
    badgeSize: Dp = 20.dp,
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
