package com.stoicdaily.app.poster

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.stoicdaily.app.data.ContentKind
import com.stoicdaily.app.data.HijriDate
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.data.QuoteCategories
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Renders a reflection as a high-resolution poster. The same drawing code
 * powers the wallpaper studio, image sharing and the wallpaper itself, so the
 * preview is a true representation of the exported file.
 */
enum class PosterFormat(
    val width: Int,
    val height: Int,
    val displayName: String,
    val description: String,
) {
    STORY(1080, 1920, "Story", "9:16 wallpaper"),
    POST(1080, 1350, "Post", "4:5 feed"),
    SQUARE(1080, 1080, "Square", "1:1 post"),
}

enum class PosterPalette(
    val id: String,
    val displayName: String,
    val topColor: Int,
    val bottomColor: Int,
    val accentColor: Int,
    val quoteColor: Int,
    val secondaryColor: Int,
    val isLight: Boolean,
) {
    MIDNIGHT(
        "midnight", "Midnight",
        0xFF141319.toInt(), 0xFF050506.toInt(),
        0xFFD4AF37.toInt(), 0xFFF4EBDD.toInt(), 0xFFA9A39A.toInt(), false,
    ),
    IVORY(
        "ivory", "Ivory",
        0xFFFCF7EE.toInt(), 0xFFEDE0C8.toInt(),
        0xFF8A6D2F.toInt(), 0xFF2B2418.toInt(), 0xFF6B6254.toInt(), true,
    ),
    FOREST(
        "forest", "Forest",
        0xFF15281C.toInt(), 0xFF07110B.toInt(),
        0xFFC9A227.toInt(), 0xFFE8F0E4.toInt(), 0xFF8FA58F.toInt(), false,
    ),
    OCEAN(
        "ocean", "Ocean",
        0xFF0A2A39.toInt(), 0xFF041016.toInt(),
        0xFF7DD3C7.toInt(), 0xFFE8F7F4.toInt(), 0xFF6E9FA3.toInt(), false,
    ),
    DESERT(
        "desert", "Desert",
        0xFF2E2018.toInt(), 0xFF150C08.toInt(),
        0xFFE3AE73.toInt(), 0xFFF8E9D4.toInt(), 0xFFB08A6A.toInt(), false,
    ),
    ROSE(
        "rose", "Rose",
        0xFF2D161F.toInt(), 0xFF12070B.toInt(),
        0xFFF1A9C0.toInt(), 0xFFFCEAF0.toInt(), 0xFFB47E90.toInt(), false,
    ),
    SLATE(
        "slate", "Slate",
        0xFF243447.toInt(), 0xFF0A121B.toInt(),
        0xFF94A3B8.toInt(), 0xFFE2E8F0.toInt(), 0xFF64748B.toInt(), false,
    ),
    AURORA(
        "aurora", "Aurora",
        0xFF1C1633.toInt(), 0xFF090712.toInt(),
        0xFFC4B5FD.toInt(), 0xFFF2ECFF.toInt(), 0xFF8D7EAE.toInt(), false,
    );

    companion object {
        fun fromId(id: String?): PosterPalette =
            values().firstOrNull { it.id == id } ?: MIDNIGHT
    }
}

object QuotePoster {

    private val dateFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)

    fun render(
        quote: Quote,
        palette: PosterPalette,
        format: PosterFormat,
        showDate: Boolean = true,
    ): Bitmap {
        val width = format.width
        val height = format.height
        val scale = width / 1080f
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawBackground(canvas, width, height, palette)
        drawHeader(canvas, width, height, scale, palette, quote)

        val contentLeft = width * 0.115f
        val contentRight = width - contentLeft
        val contentWidth = contentRight - contentLeft
        val centerX = width / 2f
        val top = height * 0.085f
        val pillTop = top + 82f * scale
        val pillHeight = 44f * scale
        val markBaseline = pillTop + pillHeight + 34f * scale + 104f * scale
        val quoteTop = markBaseline + 20f * scale
        val footerTop = height * 0.735f
        val quoteHeight = (footerTop - quoteTop - 22f * scale).coerceAtLeast(80f * scale)

        drawQuoteMark(canvas, centerX, markBaseline, scale, palette)
        drawQuote(
            canvas = canvas,
            quote = quote,
            left = contentLeft,
            top = quoteTop,
            width = contentWidth,
            height = quoteHeight,
            scale = scale,
            palette = palette,
        )
        drawFooter(
            canvas = canvas,
            height = height,
            width = width,
            scale = scale,
            palette = palette,
            quote = quote,
            showDate = showDate,
            footerTop = footerTop,
            contentLeft = contentLeft,
            contentRight = contentRight,
            contentWidth = contentWidth,
            centerX = centerX,
        )
        return bitmap
    }

    private fun drawBackground(
        canvas: Canvas,
        width: Int,
        height: Int,
        palette: PosterPalette,
    ) {
        val scale = width / 1080f
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                palette.topColor, palette.bottomColor,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), background)

        drawGlow(
            canvas, width * 0.94f, height * 0.06f, width * 0.78f,
            withAlpha(palette.accentColor, 0.20f),
        )
        drawGlow(
            canvas, width * 0.04f, height * 0.94f, width * 0.52f,
            withAlpha(palette.accentColor, 0.10f),
        )

        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * scale
            color = withAlpha(palette.accentColor, 0.13f)
        }
        canvas.drawCircle(width * 1.03f, height * 0.055f, width * 0.50f, ring)
        val innerRing = Paint(ring).apply {
            color = withAlpha(palette.accentColor, 0.08f)
            strokeWidth = 1.4f * scale
        }
        canvas.drawCircle(width * 1.03f, height * 0.055f, width * 0.37f, innerRing)

        val grain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * scale
            color = withAlpha(palette.accentColor, 0.20f)
        }
        val margin = width * 0.055f
        val arm = 44f * scale
        canvas.drawLine(margin, margin, margin + arm, margin, grain)
        canvas.drawLine(margin, margin, margin, margin + arm, grain)
        canvas.drawLine(width - margin, height - margin, width - margin - arm, height - margin, grain)
        canvas.drawLine(width - margin, height - margin, width - margin, height - margin - arm, grain)
    }

    private fun drawGlow(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        color: Int,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                centerX, centerY, radius,
                intArrayOf(color, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(centerX, centerY, radius, paint)
    }

    private fun drawHeader(
        canvas: Canvas,
        width: Int,
        height: Int,
        scale: Float,
        palette: PosterPalette,
        quote: Quote,
    ) {
        val left = width * 0.115f
        val right = width - left
        val top = height * 0.085f
        val brand = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = 23f * scale
            color = palette.accentColor
        }
        brand.textAlign = Paint.Align.LEFT
        canvas.drawText("STOIC DAILY", left, top + 24f * scale, brand)

        val meta = TextPaint(brand).apply {
            textSize = 16f * scale
            color = withAlpha(palette.secondaryColor, 0.90f)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("OFFLINE REFLECTIONS", right, top + 23f * scale, meta)

        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(palette.accentColor, 0.25f)
            strokeWidth = 1.2f * scale
        }
        canvas.drawLine(left, top + 52f * scale, right, top + 52f * scale, line)

        val category = when {
            quote.personal -> "PERSONAL JOURNAL"
            quote.kind == ContentKind.HADITH ->
                "HADITH · ${QuoteCategories.displayName(quote.primaryCategory).uppercase()}"
            else -> QuoteCategories.displayName(quote.primaryCategory).uppercase()
        }
        drawPill(
            canvas = canvas,
            text = category,
            centerX = width / 2f,
            top = top + 82f * scale,
            scale = scale,
            palette = palette,
        )
    }

    private fun drawPill(
        canvas: Canvas,
        text: String,
        centerX: Float,
        top: Float,
        scale: Float,
        palette: PosterPalette,
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = 19f * scale
            color = palette.accentColor
            textAlign = Paint.Align.CENTER
        }
        val maxWidth = 1080f * scale * 0.72f
        val label = TextUtils.ellipsize(
            text,
            paint,
            maxWidth,
            TextUtils.TruncateAt.END,
        ).toString()
        val padH = 26f * scale
        val height = 44f * scale
        val width = (paint.measureText(label) + padH * 2).coerceAtMost(maxWidth)
        val rect = RectF(centerX - width / 2f, top, centerX + width / 2f, top + height)
        canvas.drawRoundRect(
            rect,
            height / 2f,
            height / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(palette.accentColor, if (palette.isLight) 0.10f else 0.13f)
            },
        )
        canvas.drawRoundRect(
            rect,
            height / 2f,
            height / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.2f * scale
                color = withAlpha(palette.accentColor, 0.48f)
            },
        )
        canvas.drawText(label, centerX, top + height / 2f + 7f * scale, paint)
    }

    private fun drawQuoteMark(
        canvas: Canvas,
        centerX: Float,
        baseline: Float,
        scale: Float,
        palette: PosterPalette,
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("serif", Typeface.NORMAL)
            textSize = 150f * scale
            textAlign = Paint.Align.CENTER
            color = withAlpha(palette.accentColor, 0.42f)
        }
        canvas.drawText("\u201C", centerX, baseline, paint)
    }

    private fun drawQuote(
        canvas: Canvas,
        quote: Quote,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        scale: Float,
        palette: PosterPalette,
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("serif", Typeface.NORMAL)
            color = palette.quoteColor
        }
        var size = 68f * scale
        val floor = 28f * scale
        var layout = buildLayout(quote.text, paint, size, width)
        while (size > floor && layout.height > height) {
            size -= 1f
            layout = buildLayout(quote.text, paint, size, width)
        }
        val y = top + ((height - layout.height) / 2f).coerceAtLeast(0f)
        canvas.save()
        canvas.translate(left, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        size: Float,
        width: Float,
    ): StaticLayout {
        paint.textSize = size
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(size * 0.26f, 1f)
            .setIncludePad(false)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .build()
    }

    private fun drawFooter(
        canvas: Canvas,
        height: Int,
        width: Int,
        scale: Float,
        palette: PosterPalette,
        quote: Quote,
        showDate: Boolean,
        footerTop: Float,
        contentLeft: Float,
        contentRight: Float,
        contentWidth: Float,
        centerX: Float,
    ) {
        val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(palette.accentColor, 0.55f)
            strokeWidth = 1.4f * scale
        }
        canvas.drawLine(contentLeft, footerTop, contentRight, footerTop, rule)

        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            color = palette.accentColor
            textAlign = Paint.Align.CENTER
        }
        drawFittedCenteredText(
            canvas = canvas,
            text = "\u2014 ${quote.author}",
            centerX = centerX,
            baseline = footerTop + 55f * scale,
            maxWidth = contentWidth,
            paint = authorPaint,
            maxSize = 29f * scale,
            minSize = 19f * scale,
        )

        if (quote.source.isNotBlank()) {
            val sourcePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                color = withAlpha(palette.secondaryColor, 0.92f)
                textAlign = Paint.Align.CENTER
            }
            drawFittedCenteredText(
                canvas = canvas,
                text = quote.source,
                centerX = centerX,
                baseline = footerTop + 90f * scale,
                maxWidth = contentWidth,
                paint = sourcePaint,
                maxSize = 21f * scale,
                minSize = 15f * scale,
            )
        }

        val brandBaseline = if (showDate) height - 72f * scale else height - 42f * scale
        val brand = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = 17f * scale
            color = withAlpha(palette.accentColor, 0.78f)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("STOIC DAILY  ·  OFFLINE", centerX, brandBaseline, brand)

        if (showDate) {
            val date = runCatching {
                LocalDate.now().format(dateFormatter)
            }.getOrDefault("")
            val hijri = HijriDate.today()
            val dateText = buildString {
                append(date)
                if (hijri.isNotBlank()) append("  ·  ").append(hijri)
            }
            val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                color = withAlpha(palette.secondaryColor, 0.85f)
                textAlign = Paint.Align.CENTER
            }
            drawFittedCenteredText(
                canvas = canvas,
                text = dateText,
                centerX = centerX,
                baseline = height - 38f * scale,
                maxWidth = width * 0.80f,
                paint = datePaint,
                maxSize = 18f * scale,
                minSize = 12f * scale,
            )
        }
    }

    private fun drawFittedCenteredText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        baseline: Float,
        maxWidth: Float,
        paint: TextPaint,
        maxSize: Float,
        minSize: Float,
    ) {
        var size = maxSize
        while (size > minSize) {
            paint.textSize = size
            if (paint.measureText(text) <= maxWidth) break
            size -= 1f
        }
        paint.textSize = size.coerceAtLeast(minSize)
        val fitted = TextUtils.ellipsize(
            text,
            paint,
            maxWidth,
            TextUtils.TruncateAt.END,
        ).toString()
        canvas.drawText(fitted, centerX, baseline, paint)
    }

    private fun withAlpha(color: Int, alpha: Float): Int {
        val resolved = (Color.alpha(color) * alpha.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return Color.argb(resolved, Color.red(color), Color.green(color), Color.blue(color))
    }
}
