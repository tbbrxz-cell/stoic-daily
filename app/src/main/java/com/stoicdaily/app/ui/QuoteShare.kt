package com.stoicdaily.app.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.poster.PosterFormat
import com.stoicdaily.app.poster.PosterPalette
import com.stoicdaily.app.poster.PosterStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The same text is used for copy and share so a saved reflection travels with
 * its attribution and source.
 */
internal fun Quote.shareText(): String = buildString {
    append("\u201C${text}\u201D")
    append("\n\n— $author")
    if (source.isNotBlank()) append("\n$source")
    append("\n\nFrom Stoic Daily")
}

internal fun copyQuote(context: Context, quote: Quote) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Stoic Daily", quote.shareText()))
    Toast.makeText(context, "Reflection copied", Toast.LENGTH_SHORT).show()
}

internal fun shareQuote(context: Context, quote: Quote) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, quote.shareText())
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share reflection"))
}

/**
 * Renders a 4:5 poster and hands it to the Android share sheet. Apps such as
 * WhatsApp and Instagram receive a real PNG plus a caption, so the reflection
 * arrives as an image rather than plain text.
 */
internal suspend fun shareQuoteImage(
    context: Context,
    quote: Quote,
    palette: PosterPalette = PosterPalette.MIDNIGHT,
    format: PosterFormat = PosterFormat.POST,
): Boolean {
    val uri = PosterStorage.createShareUri(context, quote, palette, format) ?: return false
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, quote.shareText())
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, "Share reflection").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    withContext(Dispatchers.Main) {
        context.startActivity(chooser)
    }
    return true
}

/** Shares an already-rendered poster from the wallpaper studio. */
internal suspend fun sharePoster(
    context: Context,
    bitmap: Bitmap,
    caption: String? = null,
): Boolean {
    val uri = withContext(Dispatchers.IO) {
        runCatching { PosterStorage.shareFile(context, bitmap) }.getOrNull()
    } ?: return false
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        if (!caption.isNullOrBlank()) putExtra(Intent.EXTRA_TEXT, caption)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, "Share reflection").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    withContext(Dispatchers.Main) {
        context.startActivity(chooser)
    }
    return true
}
