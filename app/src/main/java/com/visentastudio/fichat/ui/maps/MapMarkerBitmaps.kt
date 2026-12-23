package com.visentastudio.fichat.ui.maps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import com.visentastudio.fichat.ui.localization.MapExtraStrings
import kotlin.math.abs

val deviceMarkerColors = listOf(
    android.graphics.Color.rgb(0, 122, 255),    // iOS Blue (You)
    android.graphics.Color.rgb(16, 185, 129),   // Vivid Green
    android.graphics.Color.rgb(245, 158, 11),   // Amber
    android.graphics.Color.rgb(168, 85, 247),   // Purple
    android.graphics.Color.rgb(236, 72, 153),   // Pink
    android.graphics.Color.rgb(59, 130, 246),   // Sky Blue
    android.graphics.Color.rgb(20, 184, 166),   // Teal
    android.graphics.Color.rgb(249, 115, 22)    // Orange
)

fun getDeviceMarkerColor(deviceId: String): Int {
    val index = (abs(deviceId.hashCode()) % (deviceMarkerColors.size - 1)) + 1
    return deviceMarkerColors[index]
}

fun waypointCategoryColor(category: WaypointCategory): Int = when (category) {
    WaypointCategory.CAMP -> android.graphics.Color.rgb(16, 185, 129)     // Green
    WaypointCategory.WATER -> android.graphics.Color.rgb(14, 165, 233)    // Sky
    WaypointCategory.MEETING -> android.graphics.Color.rgb(0, 122, 255)   // Blue
    WaypointCategory.POST -> android.graphics.Color.rgb(139, 92, 246)     // Violet
    WaypointCategory.DANGER -> android.graphics.Color.rgb(239, 68, 68)    // Red
}

fun waypointCategoryLabel(category: WaypointCategory, ms: MapExtraStrings): String = when (category) {
    WaypointCategory.CAMP -> ms.catCamp
    WaypointCategory.WATER -> ms.catWater
    WaypointCategory.MEETING -> ms.catMeeting
    WaypointCategory.POST -> ms.catPost
    WaypointCategory.DANGER -> ms.catDanger
}

fun waypointCategoryGlyph(category: WaypointCategory): String = when (category) {
    WaypointCategory.CAMP -> "▲"
    WaypointCategory.WATER -> "●"
    WaypointCategory.MEETING -> "◆"
    WaypointCategory.POST -> "■"
    WaypointCategory.DANGER -> "!"
}

fun getCardinalDirection(bearingDeg: Double, ms: MapExtraStrings): String {
    val normalized = (bearingDeg % 360 + 360) % 360
    return when {
        normalized >= 337.5 || normalized < 22.5 -> ms.dirN
        normalized < 67.5 -> ms.dirNE
        normalized < 112.5 -> ms.dirE
        normalized < 157.5 -> ms.dirSE
        normalized < 202.5 -> ms.dirS
        normalized < 247.5 -> ms.dirSW
        normalized < 292.5 -> ms.dirW
        else -> ms.dirNW
    }
}

fun formatDistanceText(distanceKm: Double): String {
    return if (distanceKm < 1.0) {
        "${(distanceKm * 1000).toInt()} m"
    } else {
        "${String.format(java.util.Locale.US, "%.1f", distanceKm)} km"
    }
}

fun createCustomMapMarkerBitmap(
    context: Context,
    name: String,
    distanceText: String,
    primaryColor: Int,
    badgeGlyph: String? = null
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    fun dpToPx(dp: Float) = dp * density

    val dotOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor
        alpha = 60
        style = Paint.Style.FILL
    }
    val dotInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor
        style = Paint.Style.FILL
    }
    val dotCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }

    val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(dpToPx(3f), 0f, dpToPx(1.5f), android.graphics.Color.argb(45, 0, 0, 0))
    }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(229, 229, 234)
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(0.8f)
    }

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(28, 28, 30)
        textSize = dpToPx(12.2f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(110, 110, 115)
        textSize = dpToPx(10.2f)
        typeface = Typeface.DEFAULT
    }

    val safeName = if (name.length > 20) name.take(19) + "…" else name
    val nameWidth = titlePaint.measureText(safeName)
    val distWidth = subtitlePaint.measureText(distanceText)
    val maxTextWidth = maxOf(nameWidth, distWidth)

    val cardPaddingX = dpToPx(11f)
    val cardPaddingY = dpToPx(5f)
    val cardWidth = maxTextWidth + (cardPaddingX * 2) + dpToPx(4f)
    val cardHeight = dpToPx(34f)

    val dotRadiusOuter = dpToPx(12f)
    val dotRadiusInner = dpToPx(8.5f)
    val dotRadiusCore = dpToPx(3.5f)

    val paddingShadow = dpToPx(6f)
    val totalWidth = (dotRadiusOuter * 2) + cardWidth + (paddingShadow * 2)
    val totalHeight = maxOf(dotRadiusOuter * 2, cardHeight) + (paddingShadow * 2)

    val bitmap = Bitmap.createBitmap(totalWidth.toInt(), totalHeight.toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val dotCenterX = paddingShadow + dotRadiusOuter
    val dotCenterY = totalHeight / 2f

    val cardLeft = dotCenterX + dpToPx(3f)
    val cardTop = dotCenterY - (cardHeight / 2f)
    val cardRight = cardLeft + cardWidth
    val cardBottom = cardTop + cardHeight
    val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
    val cornerRadius = dpToPx(11f)

    canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, cardBgPaint)
    canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, cardBorderPaint)

    canvas.drawCircle(dotCenterX, dotCenterY, dotRadiusOuter, dotOuterPaint)
    canvas.drawCircle(dotCenterX, dotCenterY, dotRadiusInner, dotInnerPaint)
    if (badgeGlyph != null) {
        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = dpToPx(9.5f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val textY = dotCenterY - ((glyphPaint.descent() + glyphPaint.ascent()) / 2f)
        canvas.drawText(badgeGlyph, dotCenterX, textY, glyphPaint)
    } else {
        canvas.drawCircle(dotCenterX, dotCenterY, dotRadiusCore, dotCorePaint)
    }

    val textX = cardLeft + cardPaddingX + dpToPx(2f)
    val nameY = cardTop + cardPaddingY + dpToPx(10f)
    val distY = nameY + dpToPx(12f)

    canvas.drawText(safeName, textX, nameY, titlePaint)
    canvas.drawText(distanceText, textX, distY, subtitlePaint)

    return BitmapDrawable(context.resources, bitmap)
}

fun createSosMarkerBitmap(
    context: Context,
    senderName: String,
    subtitle: String
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    fun dpToPx(dp: Float) = dp * density

    val red = android.graphics.Color.rgb(220, 38, 38)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = red
        style = Paint.Style.FILL
        setShadowLayer(dpToPx(4f), 0f, dpToPx(2f), android.graphics.Color.argb(90, 220, 38, 38))
    }
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(2f)
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = dpToPx(12f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(235, 255, 255, 255)
        textSize = dpToPx(10f)
    }

    val label = "SOS • ${if (senderName.length > 14) senderName.take(13) + "…" else senderName}"
    val maxText = maxOf(titlePaint.measureText(label), subPaint.measureText(subtitle))
    val padX = dpToPx(10f)
    val pillW = maxText + padX * 2 + dpToPx(22f)
    val pillH = dpToPx(36f)
    val pad = dpToPx(6f)
    val bmp = Bitmap.createBitmap((pillW + pad * 2).toInt(), (pillH + pad * 2).toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val rect = RectF(pad, pad, pad + pillW, pad + pillH)
    canvas.drawRoundRect(rect, dpToPx(18f), dpToPx(18f), bgPaint)
    canvas.drawRoundRect(rect, dpToPx(18f), dpToPx(18f), ringPaint)

    val badgeCx = pad + dpToPx(16f)
    val badgeCy = pad + pillH / 2f
    val whiteCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(badgeCx, badgeCy, dpToPx(9f), whiteCircle)
    val bangPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = red
        textSize = dpToPx(12f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("!", badgeCx, badgeCy - ((bangPaint.descent() + bangPaint.ascent()) / 2f), bangPaint)

    val textX = pad + dpToPx(30f)
    canvas.drawText(label, textX, pad + dpToPx(15f), titlePaint)
    canvas.drawText(subtitle, textX, pad + dpToPx(28f), subPaint)

    return BitmapDrawable(context.resources, bmp)
}
