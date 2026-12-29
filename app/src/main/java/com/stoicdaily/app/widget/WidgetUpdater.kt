package com.stoicdaily.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.text.LineBreaker
import android.os.Build
import android.os.Bundle
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.stoicdaily.app.MainActivity
import com.stoicdaily.app.R
import com.stoicdaily.app.data.AppSettings
import com.stoicdaily.app.data.ContentKind
import com.stoicdaily.app.data.CurrentQuoteStore
import com.stoicdaily.app.data.FavoritesRepository
import com.stoicdaily.app.data.HijriDate
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.data.QuoteCategories
import com.stoicdaily.app.data.SettingsRepository
import com.stoicdaily.app.data.StreakStore
import com.stoicdaily.app.receiver.QuoteActionReceiver
import java.io.File
import kotlin.math.roundToInt

/**
 * Renders the home-screen widget with the current reflection, selected palette,
 * adjustable type size and an optional custom photo background.
 *
 * RemoteViews has no measurement pass, so the app measures the text with the
 * same serif typeface and line spacing before updating. The widget gets a size
 * that is guaranteed to fit the reported cell height; decorative pieces are
 * dropped on short cards before the type is shrunk below a readable size.
 */
object WidgetUpdater {

    private val fallbackQuote = Quote(
        id = "fallback",
        text = "The best of you are those who have the best manners and character.",
        author = "Prophet Muhammad ﷺ",
        categories = listOf(QuoteCategories.KINDNESS),
        source = "Sahih al-Bukhari",
        kind = ContentKind.HADITH,
    )

    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val ids = manager.getAppWidgetIds(
            ComponentName(appContext, QuoteWidgetProvider::class.java),
        )
        ids.forEach { id -> update(appContext, id) }
    }

    fun update(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val settings = SettingsRepository.getInstance(appContext).settings.value
        val quote = CurrentQuoteStore(appContext).load() ?: fallbackQuote
        val options = runCatching { manager.getAppWidgetOptions(appWidgetId) }.getOrNull()
        manager.updateAppWidget(
            appWidgetId,
            buildViews(appContext, quote, settings, resolveMetrics(options)),
        )
    }

    private data class WidgetMetrics(val widthDp: Int, val heightDp: Int)

    private fun resolveMetrics(options: Bundle?): WidgetMetrics {
        val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val maxWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0) ?: 0
        val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val maxHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
        // The minimum is the size we can guarantee. Using it keeps the card
        // complete after a resize instead of clipping the last line.
        val width = when {
            minWidth > 0 -> minWidth
            maxWidth > 0 -> maxWidth
            else -> 250
        }
        val height = when {
            minHeight > 0 -> minHeight
            maxHeight > 0 -> maxHeight
            else -> 160
        }
        return WidgetMetrics(width.coerceAtLeast(180), height.coerceAtLeast(110))
    }

    private fun buildViews(
        context: Context,
        quote: Quote,
        settings: AppSettings,
        metrics: WidgetMetrics,
    ): RemoteViews {
        val theme = settings.widgetTheme
        val layout = settings.widgetLayout
        val font = WidgetFont.fromId(settings.widgetFontId)
        val views = RemoteViews(context.packageName, font.layoutRes)
        val customBackground = loadCustomBackground(settings.widgetBackgroundPath)
        val density = context.resources.displayMetrics.density
        val compact = metrics.heightDp < 200 || metrics.widthDp < 300

        fun dp(value: Float): Int = (value * density).roundToInt()
        fun sp(value: Float): Int =
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, context.resources.displayMetrics)
                .roundToInt()

        views.setInt(R.id.widget_root, "setBackgroundResource", theme.backgroundRes)
        if (customBackground != null) {
            views.setViewVisibility(R.id.widget_background_image, View.VISIBLE)
            views.setImageViewBitmap(R.id.widget_background_image, customBackground)
            views.setViewVisibility(R.id.widget_scrim, View.VISIBLE)
            views.setFloat(
                R.id.widget_scrim,
                "setAlpha",
                (settings.widgetOverlayAlpha / 80f).coerceIn(0f, 1f),
            )
        } else {
            views.setViewVisibility(R.id.widget_background_image, View.GONE)
            views.setViewVisibility(R.id.widget_scrim, View.GONE)
        }

        val padding = if (compact) 12 else 18
        views.setViewPadding(
            R.id.widget_content,
            dp(padding.toFloat()),
            dp(padding.toFloat()),
            dp(padding.toFloat()),
            dp(padding.toFloat()),
        )

        val isHadith = quote.kind == ContentKind.HADITH
        val isPersonal = quote.personal
        var showAuthor = settings.showAuthorOnWidget
        var showCategory = settings.showCategoryOnWidget && layout != WidgetLayout.MINIMAL
        var showHijri = settings.showHijriOnWidget && layout != WidgetLayout.MINIMAL
        var showMark = settings.showMarkOnWidget && layout != WidgetLayout.MINIMAL
        var showRule = settings.showRuleOnWidget && layout == WidgetLayout.CLASSIC
        val showLabel = settings.showLabelOnWidget && layout != WidgetLayout.MINIMAL

        // Short cards lose ornament before they lose words. Long narrations
        // also give up attribution space so the whole text can stay readable.
        if (metrics.heightDp < 180) {
            showMark = false
            showRule = false
            showCategory = false
            showHijri = false
        }
        if (quote.text.length > 240 && metrics.heightDp < 235) {
            showMark = false
            showRule = false
            showCategory = false
            showHijri = false
            if (metrics.heightDp < 195) showAuthor = false
        }
        if (metrics.heightDp < 150) {
            showAuthor = false
        }

        val label = buildString {
            append(
                when {
                    isPersonal -> "MY JOURNAL"
                    isHadith -> "HADITH"
                    else -> "STOIC DAILY"
                },
            )
            val streak = StreakStore(context).current()
            if (streak > 0) append(" · DAY $streak")
        }

        views.setTextViewText(R.id.widget_label, label)
        views.setTextViewText(R.id.widget_quote, quote.text)
        views.setTextViewText(R.id.widget_author, "— ${quote.author}")
        views.setTextViewText(
            R.id.widget_category,
            if (isPersonal) {
                "PERSONAL JOURNAL"
            } else {
                buildString {
                    if (isHadith) append("HADITH · ")
                    append(QuoteCategories.displayName(quote.primaryCategory).uppercase())
                }
            },
        )
        val hijri = HijriDate.today()
        views.setTextViewText(R.id.widget_hijri, hijri)

        val favorites = FavoritesRepository.getInstance(context)
        val saved = favorites.isSaved(quote.id)
        views.setTextViewText(
            R.id.widget_save,
            context.getString(
                if (saved) R.string.widget_save_filled else R.string.widget_save_empty,
            ),
        )

        views.setViewVisibility(R.id.widget_label, if (showLabel) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_mark, if (showMark) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_rule, if (showRule) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_author, if (showAuthor) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_category, if (showCategory) View.VISIBLE else View.GONE)
        views.setViewVisibility(
            R.id.widget_hijri,
            if (showHijri && hijri.isNotBlank()) View.VISIBLE else View.GONE,
        )

        val center = layout == WidgetLayout.EDITORIAL
        val quoteGravity = if (center) Gravity.CENTER else Gravity.CENTER_VERTICAL or Gravity.START
        val metaGravity = if (center) Gravity.CENTER else Gravity.START
        views.setInt(R.id.widget_quote, "setGravity", quoteGravity)
        views.setInt(R.id.widget_mark, "setGravity", if (center) Gravity.CENTER else Gravity.START)
        views.setInt(R.id.widget_author, "setGravity", metaGravity)
        views.setInt(R.id.widget_category, "setGravity", metaGravity)
        views.setInt(R.id.widget_hijri, "setGravity", metaGravity)

        val headerHeight = if (compact) 30 else 34
        val markHeight = if (showMark) (if (compact) 30 else 34) else 0
        val metaHeight = (if (showRule) 8 else 0) +
            (if (showAuthor) 22 else 0) +
            (if (showCategory) 16 else 0) +
            (if (showHijri && hijri.isNotBlank()) 16 else 0) + 4
        val quoteWidthDp = (metrics.widthDp - padding * 2).coerceAtLeast(96)
        val quoteHeightDp = (
            metrics.heightDp - padding * 2 - headerHeight - markHeight - metaHeight - 8
            ).coerceAtLeast(22)

        val fittedSize = fitTextSize(
            context = context,
            text = quote.text,
            widthPx = dp(quoteWidthDp.toFloat()),
            heightPx = dp(quoteHeightDp.toFloat()),
            maxSizeSp = settings.widgetTextSize.toFloat(),
            minSizeSp = if (compact) 7.5f else 8.5f,
            typeface = Typeface.create(font.family, font.style),
        )
        views.setTextViewTextSize(R.id.widget_quote, TypedValue.COMPLEX_UNIT_SP, fittedSize)
        views.setTextViewTextSize(
            R.id.widget_mark,
            TypedValue.COMPLEX_UNIT_SP,
            if (compact) 24f else 28f,
        )

        val secondarySize = (fittedSize - 5f).coerceIn(8.5f, 13f)
        views.setTextViewTextSize(R.id.widget_author, TypedValue.COMPLEX_UNIT_SP, secondarySize)
        views.setTextViewTextSize(
            R.id.widget_category,
            TypedValue.COMPLEX_UNIT_SP,
            (secondarySize - 1.5f).coerceIn(7.5f, 11f),
        )
        views.setTextViewTextSize(
            R.id.widget_hijri,
            TypedValue.COMPLEX_UNIT_SP,
            (secondarySize - 1.5f).coerceIn(7.5f, 11f),
        )
        views.setTextViewTextSize(
            R.id.widget_label,
            TypedValue.COMPLEX_UNIT_SP,
            if (compact) 7.5f else 8.5f,
        )
        views.setTextViewTextSize(R.id.widget_edit, TypedValue.COMPLEX_UNIT_SP, if (compact) 7f else 8f)
        views.setTextViewTextSize(R.id.widget_refresh, TypedValue.COMPLEX_UNIT_SP, if (compact) 7f else 8f)
        views.setTextViewTextSize(R.id.widget_save, TypedValue.COMPLEX_UNIT_SP, if (compact) 11f else 13f)

        val custom = customBackground != null
        val quoteColor = if (custom) R.color.widget_custom_quote else theme.quoteColorRes
        val authorColor = if (custom) R.color.widget_custom_author else theme.authorColorRes
        val labelColor = if (custom) R.color.widget_custom_label else theme.labelColorRes
        val categoryColor = if (custom) R.color.widget_custom_category else theme.categoryColorRes
        val buttonBackground = if (custom) {
            R.drawable.widget_button_bg_dark
        } else {
            theme.buttonBackgroundRes
        }

        views.setTextColor(R.id.widget_label, ContextCompat.getColor(context, labelColor))
        views.setTextColor(R.id.widget_mark, ContextCompat.getColor(context, authorColor))
        views.setTextColor(R.id.widget_quote, ContextCompat.getColor(context, quoteColor))
        views.setTextColor(R.id.widget_author, ContextCompat.getColor(context, authorColor))
        views.setTextColor(R.id.widget_category, ContextCompat.getColor(context, categoryColor))
        views.setTextColor(R.id.widget_hijri, ContextCompat.getColor(context, categoryColor))
        views.setTextColor(R.id.widget_refresh, ContextCompat.getColor(context, authorColor))
        views.setTextColor(R.id.widget_edit, ContextCompat.getColor(context, authorColor))
        views.setTextColor(R.id.widget_save, ContextCompat.getColor(context, authorColor))
        views.setInt(R.id.widget_refresh, "setBackgroundResource", buttonBackground)
        views.setInt(R.id.widget_edit, "setBackgroundResource", buttonBackground)
        views.setInt(R.id.widget_save, "setBackgroundResource", buttonBackground)

        val openIntent = PendingIntent.getActivity(
            context,
            1001,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, openIntent)

        val refreshIntent = PendingIntent.getBroadcast(
            context,
            1002,
            Intent(context, QuoteActionReceiver::class.java).apply {
                action = QuoteActionReceiver.ACTION_NEXT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshIntent)

        val saveIntent = PendingIntent.getBroadcast(
            context,
            1004,
            Intent(context, QuoteActionReceiver::class.java).apply {
                action = QuoteActionReceiver.ACTION_SAVE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_save, saveIntent)

        val editIntent = PendingIntent.getActivity(
            context,
            1003,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_WIDGET_STUDIO, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_edit, editIntent)

        return views
    }

    /**
     * Finds the largest type size that keeps every line inside the measured
     * quote area. It measures with the exact Typeface the layout will draw with
     * (family + style), the same 2dp extra leading and no font padding, so the
     * calculation matches the rendered card. A binary search keeps this cheap
     * even for long narrations, and the size is quantised to 0.25sp so the
     * result is stable across updates.
     */
    private fun fitTextSize(
        context: Context,
        text: String,
        widthPx: Int,
        heightPx: Int,
        maxSizeSp: Float,
        minSizeSp: Float,
        typeface: Typeface,
    ): Float {
        if (widthPx <= 0 || heightPx <= 0 || text.isBlank()) return maxSizeSp
        val metrics = context.resources.displayMetrics
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
        }
        val extraLeading = 2f * metrics.density
        val safeHeight = (heightPx - 4f * metrics.density).toInt().coerceAtLeast(1)
        val floorSize = minOf(minSizeSp, 7f).coerceAtLeast(5f)

        fun layoutHeightAt(sizeSp: Float): Int {
            paint.textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                sizeSp,
                metrics,
            )
            val builder = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, widthPx)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(extraLeading, 1f)
                .setIncludePad(false)
                .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setBreakStrategy(LineBreaker.BREAK_STRATEGY_HIGH_QUALITY)
            }
            return builder.build().height
        }

        // If even the largest size fits, keep it. Otherwise binary-search the
        // largest size that still fits, in 0.25sp steps.
        if (layoutHeightAt(maxSizeSp) <= safeHeight) return maxSizeSp

        var low = floorSize
        var high = maxSizeSp
        var best = floorSize
        repeat(18) {
            val mid = (low + high) / 2f
            if (layoutHeightAt(mid) <= safeHeight) {
                best = mid
                low = mid
            } else {
                high = mid
            }
        }
        return (best * 4f).roundToInt() / 4f
    }

    private data class BackgroundCache(
        val path: String,
        val stamp: Long,
        val bitmap: Bitmap,
    )

    private val backgroundLock = Any()
    private var backgroundCache: BackgroundCache? = null

    private fun loadCustomBackground(path: String): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        val stamp = file.lastModified()

        synchronized(backgroundLock) {
            backgroundCache?.let { cached ->
                if (cached.path == path && cached.stamp == stamp) return cached.bitmap
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1200) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val source = BitmapFactory.decodeFile(path, options) ?: return null

        // RemoteViews bitmaps cross a Binder transaction. Keep the photo
        // comfortably under the 1 MB limit so widget updates cannot fail.
        val width = 480
        val height = 360
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val radius = height * 0.09f
        val clip = Path().apply {
            addRoundRect(
                RectF(0f, 0f, width.toFloat(), height.toFloat()),
                radius,
                radius,
                Path.Direction.CW,
            )
        }
        canvas.clipPath(clip)

        val scale = maxOf(width / source.width.toFloat(), height / source.height.toFloat())
        val drawWidth = source.width * scale
        val drawHeight = source.height * scale
        val left = (width - drawWidth) / 2f
        val top = (height - drawHeight) / 2f
        canvas.drawBitmap(
            source,
            null,
            RectF(left, top, left + drawWidth, top + drawHeight),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
        )
        source.recycle()

        synchronized(backgroundLock) {
            backgroundCache = BackgroundCache(path, stamp, output)
        }
        return output
    }
}
