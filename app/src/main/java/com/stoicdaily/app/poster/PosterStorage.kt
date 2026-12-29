package com.stoicdaily.app.poster

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.stoicdaily.app.data.Quote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Saves, shares and applies the rendered poster. Modern Android writes through
 * MediaStore so no storage permission is needed; Android 8–9 uses the public
 * Pictures directory after the caller obtains the legacy permission.
 */
object PosterStorage {

    private const val FOLDER = "Stoic Daily"
    private const val SHARE_FOLDER = "share"

    suspend fun createShareUri(
        context: Context,
        quote: Quote,
        palette: PosterPalette = PosterPalette.MIDNIGHT,
        format: PosterFormat = PosterFormat.POST,
    ): Uri? {
        val bitmap = withContext(Dispatchers.Default) {
            QuotePoster.render(quote, palette, format)
        }
        return withContext(Dispatchers.IO) {
            runCatching { shareFile(context, bitmap) }
                .getOrNull()
                .also { bitmap.recycle() }
        }
    }

    fun saveToGallery(context: Context, bitmap: Bitmap): Boolean {
        val fileName = "StoicDaily_${System.currentTimeMillis()}.png"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveWithMediaStore(context, bitmap, fileName)
        } else {
            saveLegacy(context, bitmap, fileName)
        }
    }

    private fun saveWithMediaStore(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
    ): Boolean = runCatching {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/$FOLDER",
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values,
        ) ?: return false
        try {
            val output = resolver.openOutputStream(uri)
            if (output == null) {
                runCatching { resolver.delete(uri, null, null) }
                return false
            }
            output.use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
    }.getOrDefault(false)

    @Suppress("DEPRECATION")
    private fun saveLegacy(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
    ): Boolean = runCatching {
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            FOLDER,
        ).apply { mkdirs() }
        val file = File(directory, fileName)
        FileOutputStream(file).use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        MediaScannerConnection.scanFile(
            context,
            arrayOf(file.absolutePath),
            arrayOf("image/png"),
            null,
        )
        true
    }.getOrDefault(false)

    fun shareFile(context: Context, bitmap: Bitmap): Uri {
        val directory = File(context.cacheDir, SHARE_FOLDER).apply { mkdirs() }
        val file = File(directory, "stoic_daily_reflection.png")
        FileOutputStream(file).use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    fun supportsWallpaper(context: Context): Boolean {
        val manager = WallpaperManager.getInstance(context)
        return runCatching {
            manager.isWallpaperSupported && manager.isSetWallpaperAllowed
        }.getOrDefault(true)
    }

    fun setWallpaper(context: Context, bitmap: Bitmap, lockScreen: Boolean = false): Boolean {
        val manager = WallpaperManager.getInstance(context)
        return runCatching {
            val which = if (lockScreen) WallpaperManager.FLAG_LOCK else WallpaperManager.FLAG_SYSTEM
            manager.setBitmap(bitmap, null, true, which)
            true
        }.getOrDefault(false)
    }
}
