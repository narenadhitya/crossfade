package com.musiccc.player.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * User-selectable accent themes. Add more entries here to expose additional options in Settings.
 */
enum class AccentTheme(
    val id: String,
    val label: String,
    val primary: Color,
    val primaryDark: Color,
    val ink: Color,
) {
    GREEN(
        id = "green",
        label = "Green",
        primary = SpotifyGreen,
        primaryDark = SpotifyGreenDark,
        ink = SpotifyAccentInk,
    ),
    DIAMOND(
        id = "diamond",
        label = "Diamond",
        primary = DiamondPrism.Accent,
        primaryDark = DiamondPrism.AccentPressed,
        ink = Color(0xFF0A0C10),
    );

    companion object {
        fun fromId(id: String?): AccentTheme =
            entries.firstOrNull { it.id == id } ?: GREEN
    }
}

val LocalAccentTheme = compositionLocalOf { AccentTheme.GREEN }

/**
 * Convenience accessor for the active solid accent color.
 */
@Composable
fun activeAccentColor(): Color = LocalAccentTheme.current.primary

/**
 * Convenience accessor for the active ink color drawn on top of filled accent controls.
 */
@Composable
fun activeAccentInk(): Color = LocalAccentTheme.current.ink

/**
 * Diamond Prism tokens tuned to: color = 32%, glow = 22%, dispersion = 100%.
 */
object DiamondPrism {
    val Core = Color(0xFFF8FAFF)
    val TextCore = Color(0xFFF2F7FF)
    val Accent = Color(0xFFE8F8FF)
    val AccentPressed = Color(0xFFC5E0EF)

    val CyanEdge = Color(0xFF9AE4F7)
    val RoseEdge = Color(0xFFECB1E3)
    val VioletHalo = Color(0xFFCCBEF6)

    val FaceStops: List<Color> = listOf(
        Color(0xFFF8FAFF),
        Color(0xFFC5E0EF),
        Color(0xFFD2D7EE),
        Color(0xFFF9F1FC),
    )

    val BarStops: List<Color> = listOf(
        Color(0xFFF8FAFF),
        Color(0xFFC2E0EF),
        Color(0xFFD2D5EF),
        Color(0xFFDAD3EA),
        Color(0xFFF9F6F4),
    )

    fun faceBrush(): Brush = Brush.linearGradient(colors = FaceStops)

    fun barBrush(): Brush = Brush.horizontalGradient(colors = BarStops)

    val BaseOffset: Dp = 3.0.dp
    const val TightEdgeAlpha: Float = 0.58f
    const val SoftHaloAlpha: Float = 0.24f
    const val MidVioletAlpha: Float = 0.11f
    val TextFringeOffset: Dp = 1.25.dp
    const val TextFringeAlpha: Float = 0.42f
}

fun Modifier.diamondChromaticGlow(
    isCircle: Boolean = false,
    cornerRadius: Dp = 999.dp,
    scale: Float = 1f,
    glowScale: Float = 1f,
): Modifier = drawBehind {
    val offPx = DiamondPrism.BaseOffset.toPx() * scale
    val rPx = cornerRadius.toPx()
    val w = size.width
    val h = size.height

    fun drawShapeAt(dx: Float, dy: Float, spread: Float, color: Color) {
        val left = dx - spread
        val top = dy - spread
        val drawW = w + spread * 2f
        val drawH = h + spread * 2f
        if (isCircle) {
            drawOval(
                color = color,
                topLeft = Offset(left, top),
                size = Size(drawW, drawH),
            )
        } else {
            val cr = (rPx + spread).coerceAtMost(drawH / 2f)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(drawW, drawH),
                cornerRadius = CornerRadius(cr, cr),
            )
        }
    }

    val violetAlpha = DiamondPrism.MidVioletAlpha * glowScale
    if (violetAlpha > 0.01f) {
        drawShapeAt(0f, 0f, 4.dp.toPx() * scale * glowScale, DiamondPrism.VioletHalo.copy(alpha = violetAlpha * 0.45f))
        drawShapeAt(0f, 0f, 2.dp.toPx() * scale * glowScale, DiamondPrism.VioletHalo.copy(alpha = violetAlpha * 0.65f))
    }

    val haloAlpha = DiamondPrism.SoftHaloAlpha * glowScale
    if (haloAlpha > 0.01f) {
        val spreadOuter = 2.6.dp.toPx() * scale * glowScale
        drawShapeAt(-offPx * 1.15f, -0.15.dp.toPx(), spreadOuter, DiamondPrism.CyanEdge.copy(alpha = haloAlpha * 0.42f))
        drawShapeAt(offPx * 1.15f, 0.15.dp.toPx(), spreadOuter, DiamondPrism.RoseEdge.copy(alpha = haloAlpha * 0.42f))
    }

    val edgeAlpha = DiamondPrism.TightEdgeAlpha
    drawShapeAt(-offPx, 0f, 0.8.dp.toPx() * scale, DiamondPrism.CyanEdge.copy(alpha = edgeAlpha * 0.42f))
    drawShapeAt(offPx, 0f, 0.8.dp.toPx() * scale, DiamondPrism.RoseEdge.copy(alpha = edgeAlpha * 0.42f))
    drawShapeAt(-offPx * 0.72f, 0f, 0.1.dp.toPx(), DiamondPrism.CyanEdge.copy(alpha = edgeAlpha))
    drawShapeAt(offPx * 0.72f, 0f, 0.1.dp.toPx(), DiamondPrism.RoseEdge.copy(alpha = edgeAlpha))
}

@Composable
fun DiamondText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    fringeOffset: Dp = DiamondPrism.TextFringeOffset,
    fringeAlpha: Float = DiamondPrism.TextFringeAlpha,
) {
    Box(modifier = modifier) {
        Text(
            text = text,
            style = style,
            color = DiamondPrism.CyanEdge.copy(alpha = fringeAlpha),
            maxLines = maxLines,
            overflow = overflow,
            modifier = Modifier.offset(x = -fringeOffset),
        )
        Text(
            text = text,
            style = style,
            color = DiamondPrism.RoseEdge.copy(alpha = fringeAlpha),
            maxLines = maxLines,
            overflow = overflow,
            modifier = Modifier.offset(x = fringeOffset),
        )
        Text(
            text = text,
            style = style,
            color = DiamondPrism.TextCore,
            maxLines = maxLines,
            overflow = overflow,
        )
    }
}

@Composable
fun DiamondIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    tint: Color = DiamondPrism.Accent,
    fringeOffset: Dp = 1.5.dp,
    fringeAlpha: Float = 0.50f,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = DiamondPrism.CyanEdge.copy(alpha = fringeAlpha),
            modifier = iconModifier.offset(x = -fringeOffset),
        )
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = DiamondPrism.RoseEdge.copy(alpha = fringeAlpha),
            modifier = iconModifier.offset(x = fringeOffset),
        )
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = iconModifier,
        )
    }
}

@Composable
fun DiamondGemIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    glowScale: Float = 0.55f,
) {
    Box(
        modifier = modifier
            .size(size)
            .rotate(45f)
            .diamondChromaticGlow(isCircle = false, cornerRadius = 1.dp, scale = glowScale, glowScale = glowScale)
            .background(DiamondPrism.faceBrush())
            .border(0.5.dp, Color.White.copy(alpha = 0.85f)),
    )
}

@Composable
fun DiamondPlayButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 54.dp,
    iconSize: Dp = 30.dp,
    shape: Shape = CircleShape,
) {
    val isDiamond = LocalAccentTheme.current == AccentTheme.DIAMOND
    val boxMod = if (isDiamond) {
        modifier
            .size(size)
            .diamondChromaticGlow(isCircle = true, scale = 1f, glowScale = 1f)
            .clip(shape)
            .background(DiamondPrism.faceBrush())
            .border(1.dp, Color.White.copy(alpha = 0.78f), shape)
            .clickable(enabled = enabled, onClick = onClick)
    } else {
        modifier
            .size(size)
            .clip(shape)
            .background(LocalAccentTheme.current.primary)
            .clickable(enabled = enabled, onClick = onClick)
    }
    Box(
        modifier = boxMod,
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = LocalAccentTheme.current.ink,
            modifier = Modifier.size(iconSize),
        )
    }
}
