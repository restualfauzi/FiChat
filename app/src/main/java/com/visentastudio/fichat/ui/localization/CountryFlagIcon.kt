package com.visentastudio.fichat.ui.localization

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders crisp, offline-safe vector country flag icons inside a circular frame.
 * Avoids Unicode flag emoji font/tofu issues across Android versions and emulators.
 */
@Composable
fun CountryFlagIcon(
    languageCode: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    borderColor: Color = FiBorder,
    borderWidth: Dp = 0.75.dp,
    contentDescriptionText: String? = null
) {
    val normalized = LanguageManager.normalizeCode(languageCode)
    val semanticsModifier = if (contentDescriptionText != null) {
        modifier.semantics { contentDescription = contentDescriptionText }
    } else {
        modifier
    }

    Box(
        modifier = semanticsModifier
            .size(size)
            .clip(CircleShape)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (normalized == "system") {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = null,
                tint = IosSystemBlue,
                modifier = Modifier.size(size * 0.62f)
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (normalized) {
                    "id" -> drawIndonesiaFlag()
                    "ms" -> drawMalaysiaFlag()
                    "en" -> drawUsFlag()
                    "es" -> drawSpainFlag()
                    "pt" -> drawPortugalFlag()
                    "fr" -> drawVerticalTricolor(Color(0xFF002654), Color.White, Color(0xFFED2939))
                    "de" -> drawHorizontalTricolor(Color(0xFF1A1A1A), Color(0xFFDD0000), Color(0xFFFFCE00))
                    "ru" -> drawHorizontalTricolor(Color.White, Color(0xFF0039A6), Color(0xFFD52B1E))
                    "tr" -> drawTurkeyFlag()
                    "zh" -> drawChinaFlag()
                    "ja" -> drawJapanFlag()
                    "ko" -> drawSouthKoreaFlag()
                    "th" -> drawThailandFlag()
                    "vi" -> drawVietnamFlag()
                    "hi" -> drawIndiaFlag()
                    "ar" -> drawSaudiArabiaFlag()
                    else -> drawHorizontalTricolor(Color(0xFF2563EB), Color.White, Color(0xFF1D4ED8))
                }
            }
        }
    }
}

private fun DrawScope.drawHorizontalTricolor(top: Color, middle: Color, bottom: Color) {
    val h = size.height / 3f
    drawRect(color = top, topLeft = Offset.Zero, size = Size(size.width, h + 1f))
    drawRect(color = middle, topLeft = Offset(0f, h), size = Size(size.width, h + 1f))
    drawRect(color = bottom, topLeft = Offset(0f, h * 2f), size = Size(size.width, h + 1f))
}

private fun DrawScope.drawVerticalTricolor(left: Color, center: Color, right: Color) {
    val w = size.width / 3f
    drawRect(color = left, topLeft = Offset.Zero, size = Size(w + 1f, size.height))
    drawRect(color = center, topLeft = Offset(w, 0f), size = Size(w + 1f, size.height))
    drawRect(color = right, topLeft = Offset(w * 2f, 0f), size = Size(w + 1f, size.height))
}

private fun DrawScope.drawIndonesiaFlag() {
    val halfH = size.height / 2f
    drawRect(color = Color(0xFFCE1126), topLeft = Offset.Zero, size = Size(size.width, halfH + 1f))
    drawRect(color = Color.White, topLeft = Offset(0f, halfH), size = Size(size.width, halfH + 1f))
}

private fun DrawScope.drawMalaysiaFlag() {
    val red = Color(0xFFCC0001)
    val navy = Color(0xFF010066)
    val yellow = Color(0xFFFFCC00)
    val stripeCount = 14
    val stripeH = size.height / stripeCount
    for (i in 0 until stripeCount) {
        drawRect(
            color = if (i % 2 == 0) red else Color.White,
            topLeft = Offset(0f, i * stripeH),
            size = Size(size.width, stripeH + 1f)
        )
    }
    val cantonW = size.width * 0.52f
    val cantonH = stripeH * 8f
    drawRect(color = navy, topLeft = Offset.Zero, size = Size(cantonW, cantonH))

    val crescentCx = cantonW * 0.44f
    val crescentCy = cantonH * 0.56f
    val outerR = cantonH * 0.28f
    drawCircle(color = yellow, radius = outerR, center = Offset(crescentCx, crescentCy))
    drawCircle(
        color = navy,
        radius = outerR * 0.84f,
        center = Offset(crescentCx + outerR * 0.28f, crescentCy)
    )
    drawStar(
        center = Offset(crescentCx + outerR * 0.82f, crescentCy),
        outerRadius = outerR * 0.42f,
        innerRadius = outerR * 0.19f,
        points = 8,
        color = yellow
    )
}

private fun DrawScope.drawUsFlag() {
    val red = Color(0xFFB22234)
    val navy = Color(0xFF3C3B6E)
    val stripeCount = 13
    val stripeH = size.height / stripeCount
    for (i in 0 until stripeCount) {
        drawRect(
            color = if (i % 2 == 0) red else Color.White,
            topLeft = Offset(0f, i * stripeH),
            size = Size(size.width, stripeH + 1f)
        )
    }
    val cantonW = size.width * 0.52f
    val cantonH = stripeH * 7f
    drawRect(color = navy, topLeft = Offset.Zero, size = Size(cantonW, cantonH))

    val dotR = size.minDimension * 0.025f
    val rows = 4
    val cols = 4
    val startX = cantonW * 0.22f
    val endX = cantonW * 0.86f
    val startY = cantonH * 0.26f
    val endY = cantonH * 0.82f
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val offsetX = if (r % 2 == 1) (endX - startX) / (cols * 2f) else 0f
            val x = startX + c * (endX - startX) / (cols - 1).coerceAtLeast(1) + offsetX
            val y = startY + r * (endY - startY) / (rows - 1).coerceAtLeast(1)
            if (x < cantonW - dotR) {
                drawCircle(color = Color.White, radius = dotR, center = Offset(x, y))
            }
        }
    }
}

private fun DrawScope.drawSpainFlag() {
    val red = Color(0xFFAA151B)
    val yellow = Color(0xFFF1BF00)
    val q = size.height / 4f
    drawRect(color = red, topLeft = Offset.Zero, size = Size(size.width, q + 1f))
    drawRect(color = yellow, topLeft = Offset(0f, q), size = Size(size.width, q * 2f + 1f))
    drawRect(color = red, topLeft = Offset(0f, q * 3f), size = Size(size.width, q + 1f))

    // Minimalist crest emblem
    val emblemW = size.width * 0.14f
    val emblemH = size.height * 0.22f
    val ex = size.width * 0.24f
    val ey = (size.height - emblemH) / 2f
    drawRoundRect(
        color = Color(0xFFAD1519),
        topLeft = Offset(ex, ey),
        size = Size(emblemW, emblemH),
        cornerRadius = CornerRadius(emblemW * 0.3f, emblemW * 0.3f)
    )
    drawRect(
        color = yellow,
        topLeft = Offset(ex + emblemW * 0.22f, ey + emblemH * 0.22f),
        size = Size(emblemW * 0.56f, emblemH * 0.45f)
    )
}

private fun DrawScope.drawPortugalFlag() {
    val green = Color(0xFF046A38)
    val red = Color(0xFFDA291C)
    val yellow = Color(0xFFFFE900)
    val splitX = size.width * 0.42f
    drawRect(color = green, topLeft = Offset.Zero, size = Size(splitX + 1f, size.height))
    drawRect(color = red, topLeft = Offset(splitX, 0f), size = Size(size.width - splitX, size.height))

    val center = Offset(splitX, size.height / 2f)
    val r = size.minDimension * 0.18f
    drawCircle(color = yellow, radius = r, center = center, style = Stroke(width = size.minDimension * 0.045f))
    drawCircle(color = red, radius = r * 0.52f, center = center)
    drawCircle(color = Color.White, radius = r * 0.28f, center = center)
}

private fun DrawScope.drawTurkeyFlag() {
    val red = Color(0xFFE30A17)
    drawRect(color = red)
    val cx = size.width * 0.42f
    val cy = size.height * 0.5f
    val outerR = size.minDimension * 0.24f
    drawCircle(color = Color.White, radius = outerR, center = Offset(cx, cy))
    drawCircle(color = red, radius = outerR * 0.80f, center = Offset(cx + outerR * 0.24f, cy))
    drawStar(
        center = Offset(cx + outerR * 0.92f, cy),
        outerRadius = outerR * 0.42f,
        innerRadius = outerR * 0.17f,
        points = 5,
        color = Color.White
    )
}

private fun DrawScope.drawChinaFlag() {
    val red = Color(0xFFDE2910)
    val yellow = Color(0xFFFFDE00)
    drawRect(color = red)
    drawStar(
        center = Offset(size.width * 0.30f, size.height * 0.36f),
        outerRadius = size.minDimension * 0.17f,
        innerRadius = size.minDimension * 0.068f,
        points = 5,
        color = yellow
    )
    val smallR = size.minDimension * 0.055f
    val smallInner = smallR * 0.4f
    val dots = listOf(
        Offset(size.width * 0.50f, size.height * 0.20f),
        Offset(size.width * 0.57f, size.height * 0.30f),
        Offset(size.width * 0.57f, size.height * 0.43f),
        Offset(size.width * 0.50f, size.height * 0.53f)
    )
    dots.forEach { pt ->
        drawStar(center = pt, outerRadius = smallR, innerRadius = smallInner, points = 5, color = yellow)
    }
}

private fun DrawScope.drawJapanFlag() {
    drawRect(color = Color.White)
    drawCircle(
        color = Color(0xFFBC002D),
        radius = size.minDimension * 0.29f,
        center = Offset(size.width / 2f, size.height / 2f)
    )
}

private fun DrawScope.drawSouthKoreaFlag() {
    drawRect(color = Color.White)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.23f

    // Taegeuk circle
    drawArc(
        color = Color(0xFFCD2E3A),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f)
    )
    drawArc(
        color = Color(0xFF0047A0),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f)
    )
    drawCircle(color = Color(0xFFCD2E3A), radius = r / 2f, center = Offset(cx - r / 2f, cy))
    drawCircle(color = Color(0xFF0047A0), radius = r / 2f, center = Offset(cx + r / 2f, cy))

    // Four simplified corner trigrams
    val strokeW = size.minDimension * 0.032f
    val barHalf = size.minDimension * 0.09f
    val dist = r * 1.48f
    val angles = listOf(-45f, 45f, 135f, -135f)
    angles.forEach { angle ->
        rotate(degrees = angle, pivot = Offset(cx, cy)) {
            drawLine(
                color = Color(0xFF1A1A1A),
                start = Offset(cx - barHalf, cy - dist),
                end = Offset(cx + barHalf, cy - dist),
                strokeWidth = strokeW,
                cap = StrokeCap.Butt
            )
            drawLine(
                color = Color(0xFF1A1A1A),
                start = Offset(cx - barHalf, cy - dist - strokeW * 1.7f),
                end = Offset(cx + barHalf, cy - dist - strokeW * 1.7f),
                strokeWidth = strokeW,
                cap = StrokeCap.Butt
            )
        }
    }
}

private fun DrawScope.drawThailandFlag() {
    val red = Color(0xFFA51931)
    val blue = Color(0xFF2D2A4A)
    val unit = size.height / 6f
    drawRect(color = red, topLeft = Offset.Zero, size = Size(size.width, unit + 1f))
    drawRect(color = Color.White, topLeft = Offset(0f, unit), size = Size(size.width, unit + 1f))
    drawRect(color = blue, topLeft = Offset(0f, unit * 2f), size = Size(size.width, unit * 2f + 1f))
    drawRect(color = Color.White, topLeft = Offset(0f, unit * 4f), size = Size(size.width, unit + 1f))
    drawRect(color = red, topLeft = Offset(0f, unit * 5f), size = Size(size.width, unit + 1f))
}

private fun DrawScope.drawVietnamFlag() {
    drawRect(color = Color(0xFFDA251D))
    drawStar(
        center = Offset(size.width / 2f, size.height / 2f),
        outerRadius = size.minDimension * 0.28f,
        innerRadius = size.minDimension * 0.11f,
        points = 5,
        color = Color(0xFFFFFF00)
    )
}

private fun DrawScope.drawIndiaFlag() {
    drawHorizontalTricolor(Color(0xFFFF9933), Color.White, Color(0xFF138808))
    val center = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension * 0.125f
    val navy = Color(0xFF000080)
    drawCircle(color = navy, radius = r, center = center, style = Stroke(width = size.minDimension * 0.028f))
    drawCircle(color = navy, radius = r * 0.24f, center = center)
    for (i in 0 until 12) {
        val rad = i * (2.0 * PI / 12.0)
        drawLine(
            color = navy,
            start = center,
            end = Offset(center.x + (r * cos(rad)).toFloat(), center.y + (r * sin(rad)).toFloat()),
            strokeWidth = size.minDimension * 0.015f
        )
    }
}

private fun DrawScope.drawSaudiArabiaFlag() {
    drawRect(color = Color(0xFF006C35))
    val strokeW = size.minDimension * 0.055f
    val yText = size.height * 0.42f
    // Stylized white calligraphy stroke
    drawLine(
        color = Color.White,
        start = Offset(size.width * 0.24f, yText),
        end = Offset(size.width * 0.76f, yText),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White,
        start = Offset(size.width * 0.34f, yText - size.height * 0.10f),
        end = Offset(size.width * 0.34f, yText + size.height * 0.05f),
        strokeWidth = strokeW * 0.85f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White,
        start = Offset(size.width * 0.56f, yText - size.height * 0.10f),
        end = Offset(size.width * 0.56f, yText + size.height * 0.04f),
        strokeWidth = strokeW * 0.85f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White,
        start = Offset(size.width * 0.68f, yText - size.height * 0.08f),
        end = Offset(size.width * 0.68f, yText + size.height * 0.04f),
        strokeWidth = strokeW * 0.85f,
        cap = StrokeCap.Round
    )
    // Stylized white sword underneath
    val ySword = size.height * 0.64f
    drawLine(
        color = Color.White,
        start = Offset(size.width * 0.26f, ySword),
        end = Offset(size.width * 0.74f, ySword),
        strokeWidth = size.minDimension * 0.045f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White,
        start = Offset(size.width * 0.66f, ySword - size.height * 0.06f),
        end = Offset(size.width * 0.66f, ySword + size.height * 0.06f),
        strokeWidth = size.minDimension * 0.04f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    points: Int,
    color: Color
) {
    val path = Path()
    val angleStep = PI / points
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = i * angleStep - PI / 2.0
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}
