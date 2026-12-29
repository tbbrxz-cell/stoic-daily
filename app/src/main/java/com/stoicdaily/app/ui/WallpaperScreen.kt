package com.stoicdaily.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stoicdaily.app.MainViewModel
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.poster.PosterFormat
import com.stoicdaily.app.poster.PosterPalette
import com.stoicdaily.app.poster.PosterStorage
import com.stoicdaily.app.poster.QuotePoster
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.GoldLight
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Turns the selected reflection into a 1080-pixel poster, saves it to Photos,
 * shares it as a PNG, or applies it to the home or lock screen. Every export
 * uses the same renderer as the live preview.
 */
@Composable
fun WallpaperScreen(
    viewModel: MainViewModel,
    initialQuote: Quote?,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit = {},
) {
    val currentQuote by viewModel.quote.collectAsStateWithLifecycle()
    val quote = initialQuote ?: currentQuote
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var paletteId by rememberSaveable { mutableStateOf(PosterPalette.MIDNIGHT.id) }
    var formatId by rememberSaveable { mutableStateOf(PosterFormat.STORY.name) }
    var showDate by rememberSaveable { mutableStateOf(true) }
    var pendingSave by remember { mutableStateOf(false) }

    val palette = remember(paletteId) { PosterPalette.fromId(paletteId) }
    val format = remember(formatId) {
        PosterFormat.values().firstOrNull { it.name == formatId } ?: PosterFormat.STORY
    }

    val preview by produceState<Bitmap?>(
        initialValue = null,
        quote?.id,
        paletteId,
        formatId,
        showDate,
    ) {
        value = withContext(Dispatchers.Default) {
            quote?.let {
                runCatching { QuotePoster.render(it, palette, format, showDate) }.getOrNull()
            }
        }
    }

    fun savePoster() {
        val bitmap = preview ?: return
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                PosterStorage.saveToGallery(context, bitmap)
            }
            Toast.makeText(
                context,
                if (saved) "Saved to Pictures/Stoic Daily" else "Could not save the poster",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    val storagePermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && pendingSave) savePoster()
        else if (!granted) {
            Toast.makeText(context, "Storage permission is needed on Android 9 and older", Toast.LENGTH_LONG).show()
        }
        pendingSave = false
    }

    fun requestSave() {
        val needsLegacyPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyPermission) {
            pendingSave = true
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            savePoster()
        }
    }

    fun sharePosterNow() {
        val bitmap = preview ?: return
        scope.launch {
            val shared = sharePoster(context, bitmap, quote?.shareText())
            if (!shared) Toast.makeText(context, "Could not prepare the image", Toast.LENGTH_SHORT).show()
        }
    }

    fun applyWallpaper(lockScreen: Boolean) {
        val bitmap = preview ?: return
        scope.launch {
            val applied = withContext(Dispatchers.IO) {
                PosterStorage.setWallpaper(context, bitmap, lockScreen)
            }
            Toast.makeText(
                context,
                if (applied) {
                    if (lockScreen) "Lock screen wallpaper updated" else "Home screen wallpaper updated"
                } else {
                    "This device did not accept the wallpaper"
                },
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF121214), Ink, Color(0xFF08080A)),
                ),
            ),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item { WallpaperHeader(onBack = onBack) }

            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .aspectRatio(format.width.toFloat() / format.height.toFloat())
                            .shadow(26.dp, RoundedCornerShape(26.dp))
                            .clip(RoundedCornerShape(26.dp))
                            .background(Charcoal)
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(26.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bitmap = preview
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Poster preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                            )
                        } else {
                            Text(
                                text = "Rendering your poster…",
                                fontSize = 11.sp,
                                color = Muted,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "1080 px · exported on this device",
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = Muted,
                    )
                }
            }

            item {
                StudioBlock(
                    title = "Format",
                    subtitle = "Stories and wallpapers use 9:16; feed posts use 4:5 or 1:1.",
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PosterFormat.values().forEach { option ->
                            FilterChip(
                                selected = format == option,
                                onClick = { formatId = option.name },
                                label = {
                                    Text(
                                        text = option.displayName,
                                        fontSize = 11.sp,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.Transparent,
                                    labelColor = Muted,
                                    selectedContainerColor = Gold,
                                    selectedLabelColor = Ink,
                                ),
                            )
                        }
                    }
                }
            }

            item {
                StudioBlock(
                    title = "Palette",
                    subtitle = "Eight moods tuned to the gold-and-ivory reading room.",
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PosterPalette.values().forEach { option ->
                            PaletteSwatch(
                                palette = option,
                                selected = option == palette,
                                onClick = { paletteId = option.id },
                            )
                        }
                    }
                }
            }

            item {
                StudioBlock(
                    title = "Details",
                    subtitle = "The date line pairs the Gregorian and Hijri calendars.",
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Show date",
                                fontSize = 14.sp,
                                color = Ivory,
                            )
                            Text(
                                text = "Adds the Gregorian and Hijri date above the brand.",
                                fontSize = 10.sp,
                                lineHeight = 15.sp,
                                color = Muted,
                            )
                        }
                        Switch(
                            checked = showDate,
                            onCheckedChange = { showDate = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Ink,
                                checkedTrackColor = Gold,
                                uncheckedThumbColor = Muted,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                            ),
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = ::requestSave,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold,
                            contentColor = Ink,
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "SAVE TO PHOTOS",
                            fontSize = 11.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    OutlinedButton(
                        onClick = ::sharePosterNow,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, Gold.copy(alpha = 0.40f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "SHARE AS IMAGE",
                            fontSize = 10.sp,
                            letterSpacing = 1.0.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { applyWallpaper(lockScreen = false) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Ivory),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = "HOME", fontSize = 9.sp, letterSpacing = 0.9.sp)
                        }
                        OutlinedButton(
                            onClick = { applyWallpaper(lockScreen = true) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Ivory),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = "LOCK", fontSize = 9.sp, letterSpacing = 0.9.sp)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Saves go to Pictures/Stoic Daily. Nothing is uploaded, and " +
                            "the reflection is rendered locally at full resolution.",
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        color = Muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun WallpaperHeader(onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = Gold,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "WALLPAPER STUDIO",
                fontSize = 13.sp,
                letterSpacing = 2.2.sp,
                color = Gold,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Turn a reflection into art",
                fontSize = 11.sp,
                color = Muted,
            )
        }
        Icon(
            imageVector = Icons.Outlined.Download,
            contentDescription = null,
            tint = Gold.copy(alpha = 0.65f),
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun StudioBlock(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Column {
        Text(
            text = title.uppercase(),
            fontSize = 10.sp,
            letterSpacing = 1.8.sp,
            color = Gold.copy(alpha = 0.85f),
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = Muted,
        )
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Charcoal.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        ) {
            Box(Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun PaletteSwatch(
    palette: PosterPalette,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(palette.topColor), Color(palette.bottomColor)),
                    ),
                )
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) Gold else Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(17.dp),
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Aa",
                fontFamily = FontFamily.Serif,
                fontSize = 18.sp,
                color = Color(palette.quoteColor),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = palette.displayName,
            fontSize = 9.sp,
            color = if (selected) Gold else Muted,
        )
    }
}
