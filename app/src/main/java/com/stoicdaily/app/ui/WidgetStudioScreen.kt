package com.stoicdaily.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stoicdaily.app.MainViewModel
import com.stoicdaily.app.data.AppSettings
import com.stoicdaily.app.data.ContentKind
import com.stoicdaily.app.data.HijriDate
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.data.QuoteCategories
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.GoldLight
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import com.stoicdaily.app.widget.WidgetFont
import com.stoicdaily.app.widget.WidgetLayout
import com.stoicdaily.app.widget.WidgetTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * A full-screen studio for the home-screen widget. Everything is live: the
 * preview uses the same settings the RemoteViews card consumes.
 */
@Composable
fun WidgetStudioScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onDone: (() -> Unit)? = null,
    onOpenDrawer: () -> Unit = {},
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val quote by viewModel.quote.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) pendingUri = uri
    }

    LaunchedEffect(pendingUri) {
        val uri = pendingUri ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) { loadGalleryBitmap(context, uri) }
        pendingUri = null
        if (loaded == null) {
            Toast.makeText(context, "Could not open that photo", Toast.LENGTH_SHORT).show()
        } else {
            cropBitmap = loaded
        }
    }

    val activeCrop = cropBitmap
    if (activeCrop != null) {
        CropWallpaperScreen(
            source = activeCrop,
            onCancel = {
                cropBitmap = null
            },            onApply = { cropped ->
                scope.launch {
                    val previous = settings.widgetBackgroundPath
                    val path = withContext(Dispatchers.IO) {
                        saveWidgetWallpaper(context, cropped)
                    }
                    cropBitmap = null
                    if (path == null) {
                        Toast.makeText(context, "Could not save the photo", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.setWidgetBackgroundPath(path)
                        if (previous.isNotBlank() && previous != path) {
                            withContext(Dispatchers.IO) { runCatching { File(previous).delete() } }
                        }
                    }
                }
            },
        )
        return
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
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = 36.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item {
                StudioHeader(onBack = onBack, onDone = onDone ?: onBack)
            }

            item {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "LIVE PREVIEW",
                            fontSize = 10.sp,
                            letterSpacing = 1.8.sp,
                            color = Gold.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "4 × 3 widget",
                            fontSize = 10.sp,
                            color = Muted,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    WidgetPreview(
                        settings = settings,
                        quote = quote,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "A real preview. The home screen card uses the same " +
                            "palette, photo, shade and type size.",
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        color = Muted,
                    )
                }
            }

            item {
                StudioSection(
                    title = "Background",
                    subtitle = "Use a palette or your own photograph. Photos are cropped " +
                        "to the widget and never leave this device.",
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                picker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                                    ),
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold,
                                contentColor = Ink,
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 14.dp,
                                vertical = 10.dp,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = if (settings.widgetBackgroundPath.isBlank()) {
                                    "CHOOSE PHOTO"
                                } else {
                                    "CHANGE PHOTO"
                                },
                                fontSize = 10.sp,
                                letterSpacing = 0.9.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (settings.widgetBackgroundPath.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val previous = settings.widgetBackgroundPath
                                    viewModel.setWidgetBackgroundPath("")
                                    if (previous.isNotBlank()) {
                                        runCatching { File(previous).delete() }
                                    }
                                },
                                shape = RoundedCornerShape(50.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    Gold.copy(alpha = 0.40f),
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 14.dp,
                                    vertical = 10.dp,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "REMOVE",
                                    fontSize = 10.sp,
                                    letterSpacing = 0.9.sp,
                                )
                            }
                        }
                    }

                    if (settings.widgetBackgroundPath.isNotBlank()) {
                        Spacer(Modifier.height(16.dp))
                        SliderRow(
                            title = "PHOTO SHADE",
                            valueLabel = "${settings.widgetOverlayAlpha}%",
                            value = settings.widgetOverlayAlpha.toFloat(),
                            valueRange = 0f..80f,
                            steps = 15,
                            onChange = { viewModel.setWidgetOverlayAlpha(it.toInt()) },
                        )
                        Text(
                            text = "Darker shade keeps ivory text readable over bright skies.",
                            fontSize = 10.sp,
                            lineHeight = 15.sp,
                            color = Muted,
                        )
                    } else {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Tip: choose a calm landscape with space in the middle. " +
                                "You can pinch to zoom and drag to reposition after picking. " +
                                "REMOVE returns the card to its palette.",
                            fontSize = 10.sp,
                            lineHeight = 15.sp,
                            color = Muted,
                        )
                    }
                }
            }

            item {
                StudioSection(
                    title = "Palette",
                    subtitle = "Eight hand-tuned nature and abstract moods.",
                ) {
                    ThemeGrid(
                        selected = settings.widgetTheme,
                        onSelect = viewModel::setWidgetTheme,
                    )
                    if (settings.widgetBackgroundPath.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Palette colours return when the custom photo is removed.",
                            fontSize = 10.sp,
                            color = Muted,
                        )
                    }
                }
            }

            item {
                StudioSection(
                    title = "Layout",
                    subtitle = "Choose how much of the card the words should own. " +
                        "Short or narrow widgets automatically drop ornament before text.",
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetLayout.values().forEach { layout ->
                            LayoutOption(
                                layout = layout,
                                selected = settings.widgetLayout == layout,
                                onClick = { viewModel.setWidgetLayout(layout) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item {
                StudioSection(
                    title = "Typeface",
                    subtitle = "52 system-safe fonts that render the same on every " +
                        "device. Tap a card to preview it live.",
                ) {
                    FontPicker(
                        selected = WidgetFont.fromId(settings.widgetFontId),
                        onSelect = viewModel::setWidgetFont,
                    )
                }
            }

            item {
                StudioSection(
                    title = "Typography",
                    subtitle = "Make the card comfortable from across the room.",
                ) {
                    SliderRow(
                        title = "TEXT SIZE",
                        valueLabel = "${settings.widgetTextSize} sp",
                        value = settings.widgetTextSize.toFloat(),
                        valueRange = 13f..26f,
                        steps = 12,
                        onChange = { viewModel.setWidgetTextSize(it.toInt()) },
                    )
                    val sampleFont = WidgetFont.fromId(settings.widgetFontId)
                    val sampleFamily = sampleFont.composeFamily()
                    val sampleWeight = sampleFont.composeWeight()
                    val sampleStyle = sampleFont.composeStyle()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Text(
                            text = "Aa",
                            fontFamily = sampleFamily,
                            fontWeight = sampleWeight,
                            fontStyle = sampleStyle,
                            fontSize = 13.sp,
                            color = Muted,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "Aa",
                            fontFamily = sampleFamily,
                            fontWeight = sampleWeight,
                            fontStyle = sampleStyle,
                            fontSize = 22.sp,
                            color = Ivory,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "Aa",
                            fontFamily = sampleFamily,
                            fontWeight = sampleWeight,
                            fontStyle = sampleStyle,
                            fontSize = 30.sp,
                            color = GoldLight,
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    Spacer(Modifier.height(14.dp))
                    StudioToggle(
                        title = "Show author",
                        checked = settings.showAuthorOnWidget,
                        onChange = viewModel::setShowAuthorOnWidget,
                    )
                    Spacer(Modifier.height(8.dp))
                    StudioToggle(
                        title = "Show category",
                        checked = settings.showCategoryOnWidget,
                        onChange = viewModel::setShowCategoryOnWidget,
                    )
                    Spacer(Modifier.height(8.dp))
                    StudioToggle(
                        title = "Show Hijri date",
                        checked = settings.showHijriOnWidget,
                        onChange = viewModel::setShowHijriOnWidget,
                    )
                    Spacer(Modifier.height(8.dp))
                    StudioToggle(
                        title = "Show quote mark",
                        checked = settings.showMarkOnWidget,
                        onChange = viewModel::setShowMarkOnWidget,
                    )
                    Spacer(Modifier.height(8.dp))
                    StudioToggle(
                        title = "Show divider rule",
                        checked = settings.showRuleOnWidget,
                        onChange = viewModel::setShowRuleOnWidget,
                    )
                    Spacer(Modifier.height(8.dp))
                    StudioToggle(
                        title = "Show header label",
                        checked = settings.showLabelOnWidget,
                        onChange = viewModel::setShowLabelOnWidget,
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.035f),
                ) {
                    Text(
                        text = "On Samsung One UI you can also long-press the widget, tap " +
                            "Edit, and return to this studio. The NEW button on the " +
                            "widget changes the reflection without opening the app.",
                        modifier = Modifier.padding(14.dp),
                        fontSize = 10.sp,
                        lineHeight = 16.sp,
                        color = Muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioHeader(onBack: () -> Unit, onDone: () -> Unit) {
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
                text = "WIDGET STUDIO",
                fontSize = 13.sp,
                letterSpacing = 2.2.sp,
                color = Gold,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Designed for your home screen",
                fontSize = 11.sp,
                color = Muted,
            )
        }
        TextButton(onClick = onDone) {
            Text(
                text = "DONE",
                fontSize = 11.sp,
                letterSpacing = 1.1.sp,
                color = Gold,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun StudioSection(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit,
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
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp,
                color = Muted,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = valueLabel,
                fontSize = 11.sp,
                color = Gold,
                fontWeight = FontWeight.Medium,
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Gold,
                activeTrackColor = Gold,
                inactiveTrackColor = Color.White.copy(alpha = 0.12f),
            ),
        )
    }
}

@Composable
private fun StudioToggle(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            fontSize = 13.sp,
            color = Ivory,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Ink,
                checkedTrackColor = Gold,
                uncheckedThumbColor = Muted,
                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
            ),
        )
    }
}

@Composable
private fun LayoutOption(
    layout: WidgetLayout,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) Gold.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.035f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) Gold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.07f),
        ),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
            Text(
                text = layout.displayName.uppercase(),
                fontSize = 9.sp,
                letterSpacing = 1.0.sp,
                color = if (selected) Gold else Ivory,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = layout.description,
                fontSize = 9.sp,
                lineHeight = 13.sp,
                color = Muted,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun ThemeGrid(
    selected: WidgetTheme,
    onSelect: (WidgetTheme) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WidgetTheme.values().toList().chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { theme ->
                    val isSelected = theme == selected
                    val surface = colorResource(theme.surfaceColorRes)
                    val accent = colorResource(theme.quoteColorRes)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(surface, accent.copy(alpha = 0.30f)),
                                    ),
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Gold else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { onSelect(theme) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Aa",
                                fontFamily = FontFamily.Serif,
                                fontSize = 17.sp,
                                color = accent,
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = theme.displayName,
                            fontSize = 9.sp,
                            color = if (isSelected) Gold else Muted,
                            maxLines = 1,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Faithful widget preview shared by Settings and the studio.
 *
 * RemoteViews has no measure pass, so the real widget fits its type with
 * StaticLayout. The preview does the same with Compose's TextMeasurer: the
 * largest size that keeps every line inside the quote area is used, never an
 * ellipsis. The ornament rules mirror WidgetUpdater.
 */
@Composable
fun WidgetPreview(
    settings: AppSettings,
    quote: Quote?,
    modifier: Modifier = Modifier,
) {
    val theme = settings.widgetTheme
    val layout = settings.widgetLayout
    val font = WidgetFont.fromId(settings.widgetFontId)
    val quoteFamily = font.composeFamily()
    val quoteWeight = font.composeWeight()
    val quoteStyle = font.composeStyle()
    val background = rememberWallpaperBitmap(settings.widgetBackgroundPath)
    val surface = colorResource(theme.surfaceColorRes)
    val accent = colorResource(theme.quoteColorRes)
    val hasPhoto = background != null
    val quoteColor = if (hasPhoto) Color(0xFFFFF8EC) else accent
    val authorColor = if (hasPhoto) Color(0xFFF1D18A) else colorResource(theme.authorColorRes)
    val labelColor = if (hasPhoto) Color(0xFFE8D9B8) else colorResource(theme.labelColorRes)
    val categoryColor = if (hasPhoto) Color(0xFFF1D18A) else colorResource(theme.categoryColorRes)
    val shape = RoundedCornerShape(22.dp)
    val sample = quote ?: Quote(
        id = "preview",
        text = "The best of you are those who have the best manners and character.",
        author = "Prophet Muhammad ﷺ",
        categories = listOf(QuoteCategories.KINDNESS),
        source = "Sahih al-Bukhari",
        kind = ContentKind.HADITH,
    )

    val showAuthor = settings.showAuthorOnWidget
    val showCategory = settings.showCategoryOnWidget && layout != WidgetLayout.MINIMAL
    val showHijri = settings.showHijriOnWidget && layout != WidgetLayout.MINIMAL
    val showMark = settings.showMarkOnWidget && layout != WidgetLayout.MINIMAL
    val showRule = settings.showRuleOnWidget && layout == WidgetLayout.CLASSIC
    val showLabel = settings.showLabelOnWidget && layout != WidgetLayout.MINIMAL
    val centered = layout == WidgetLayout.EDITORIAL
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(4f / 3f)
            .clip(shape)
            .background(surface)
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape),
    ) {
        if (background != null) {
            Image(
                bitmap = background,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            val scrim = (settings.widgetOverlayAlpha / 80f).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.35f * scrim),
                            0.5f to Color.Black.copy(alpha = 0.50f * scrim),
                            1f to Color.Black.copy(alpha = 0.80f * scrim),
                        ),
                    ),
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithGlow(accent),
            )
        }

        val horizontalPadding = 16.dp
        val headerHeight = 24.dp
        val markHeight = if (showMark) 30.dp else 0.dp
        val metaHeight =
            (if (showRule) 9.dp else 0.dp) +
                (if (showAuthor) 18.dp else 0.dp) +
                (if (showCategory) 12.dp else 0.dp) +
                (if (showHijri) 12.dp else 0.dp)
        val quoteWidth = (maxWidth - horizontalPadding * 2).coerceAtLeast(80.dp)
        val quoteHeight = (
            maxHeight - 32.dp - headerHeight - markHeight - metaHeight - 6.dp
            ).coerceAtLeast(20.dp)
        val fittedSize = remember(
            sample.text,
            settings.widgetTextSize,
            settings.widgetFontId,
            layout,
            showAuthor,
            showCategory,
            showHijri,
            quoteWidth,
            quoteHeight,
        ) {
            fitPreviewTextSize(
                measurer = measurer,
                text = sample.text,
                width = quoteWidth,
                height = quoteHeight,
                maxSp = settings.widgetTextSize.toFloat(),
                minSp = 7.5f,
                density = density,
                family = quoteFamily,
                weight = quoteWeight,
                style = quoteStyle,
            )
        }
        val quoteAlign = if (centered) TextAlign.Center else TextAlign.Start

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontalPadding),
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showLabel) {
                    Text(
                        text = when {
                            sample.personal -> "MY JOURNAL"
                            sample.kind == ContentKind.HADITH -> "STOIC DAILY · HADITH"
                            else -> "STOIC DAILY"
                        },
                        modifier = Modifier.weight(1f),
                        fontSize = 8.sp,
                        letterSpacing = 1.3.sp,
                        color = labelColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                PreviewChip(
                    text = "EDIT",
                    textColor = authorColor,
                    isLight = theme.isLight && !hasPhoto,
                )
                Spacer(Modifier.width(5.dp))
                PreviewChip(
                    text = "NEW",
                    textColor = authorColor,
                    isLight = theme.isLight && !hasPhoto,
                )
                Spacer(Modifier.width(5.dp))
                PreviewChip(
                    text = "♡",
                    textColor = authorColor,
                    isLight = theme.isLight && !hasPhoto,
                )
            }
            if (showMark) {
                Text(
                    text = "“",
                    fontFamily = quoteFamily,
                    fontWeight = quoteWeight,
                    fontStyle = quoteStyle,
                    fontSize = 30.sp,
                    lineHeight = 30.sp,
                    color = authorColor,
                    modifier = if (centered) Modifier.align(Alignment.CenterHorizontally) else Modifier,
                )
            }
            Text(
                text = sample.text,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                fontFamily = quoteFamily,
                fontWeight = quoteWeight,
                fontStyle = quoteStyle,
                fontSize = fittedSize.sp,
                lineHeight = (fittedSize + 5f).sp,
                color = quoteColor,
                textAlign = quoteAlign,
                maxLines = 60,
            )
            if (showRule) {
                Box(
                    Modifier
                        .padding(top = 8.dp)
                        .width(26.dp)
                        .height(1.dp)
                        .background(Gold.copy(alpha = 0.55f))
                        .align(if (centered) Alignment.CenterHorizontally else Alignment.Start),
                )
            }
            if (showAuthor) {
                Text(
                    text = "— ${sample.author}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    fontSize = 10.sp,
                    color = authorColor,
                    fontWeight = FontWeight.Medium,
                    textAlign = quoteAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showCategory) {
                Text(
                    text = if (sample.personal) {
                        "PERSONAL JOURNAL"
                    } else {
                        buildString {
                            if (sample.kind == ContentKind.HADITH) append("HADITH · ")
                            append(QuoteCategories.displayName(sample.primaryCategory).uppercase())
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    fontSize = 8.sp,
                    letterSpacing = 1.1.sp,
                    color = categoryColor,
                    textAlign = quoteAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showHijri) {
                Text(
                    text = HijriDate.today().uppercase(Locale.getDefault()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 12.dp),
                    fontSize = 8.sp,
                    letterSpacing = 0.8.sp,
                    color = categoryColor.copy(alpha = 0.8f),
                    textAlign = quoteAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Largest preview type size that keeps the whole narration inside the quote
 * area. Uses the same serif face and 5sp extra leading as the rendered Text.
 */
private fun fitPreviewTextSize(
    measurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    width: Dp,
    height: Dp,
    maxSp: Float,
    minSp: Float,
    density: Density,
    family: FontFamily,
    weight: FontWeight,
    style: FontStyle,
): Float {
    val widthPx = with(density) { width.roundToPx() }
    val heightPx = with(density) { height.roundToPx() }
    if (widthPx <= 0 || heightPx <= 0 || text.isBlank()) return maxSp
    var size = maxSp
    while (size > minSp) {
        val result = measurer.measure(
            text = AnnotatedString(text),
            style = TextStyle(
                fontFamily = family,
                fontWeight = weight,
                fontStyle = style,
                fontSize = size.sp,
                lineHeight = (size + 5f).sp,
            ),
            constraints = Constraints(maxWidth = widthPx),
            maxLines = 60,
        )
        if (result.size.height <= heightPx) return size
        size -= 0.5f
    }
    return minSp
}

@Composable
private fun FontPicker(
    selected: WidgetFont,
    onSelect: (WidgetFont) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WidgetFont.categories.forEach { category ->
            val fonts = WidgetFont.byCategory(category)
            if (fonts.isEmpty()) return@forEach
            Text(
                text = category.label.uppercase(),
                fontSize = 9.sp,
                letterSpacing = 1.4.sp,
                color = Muted.copy(alpha = 0.85f),
                fontWeight = FontWeight.Medium,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(fonts, key = { it.id }) { font ->
                    FontChip(
                        font = font,
                        selected = font.id == selected.id,
                        onClick = { onSelect(font) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FontChip(
    font: WidgetFont,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.width(106.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Gold.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.035f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) Gold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.07f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Aa",
                fontFamily = font.composeFamily(),
                fontWeight = font.composeWeight(),
                fontStyle = font.composeStyle(),
                fontSize = 24.sp,
                color = if (selected) Gold else Ivory,
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = font.displayName,
                fontSize = 9.sp,
                color = if (selected) Gold else Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun WidgetFont.composeFamily(): FontFamily = when {
    family.startsWith("serif") -> FontFamily.Serif
    family.startsWith("monospace") -> FontFamily.Monospace
    family == "cursive" || family == "casual" -> FontFamily.Cursive
    else -> FontFamily.SansSerif
}

private fun WidgetFont.composeWeight(): FontWeight = when (style) {
    android.graphics.Typeface.BOLD, android.graphics.Typeface.BOLD_ITALIC -> FontWeight.Bold
    else -> FontWeight.Normal
}

private fun WidgetFont.composeStyle(): FontStyle = when (style) {
    android.graphics.Typeface.ITALIC, android.graphics.Typeface.BOLD_ITALIC -> FontStyle.Italic
    else -> FontStyle.Normal
}

@Composable
private fun PreviewChip(
    text: String,
    textColor: Color,
    isLight: Boolean,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(
                if (isLight) Color.Black.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.10f),
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            fontSize = 7.sp,
            letterSpacing = 0.9.sp,
            color = textColor,
            fontWeight = FontWeight.Medium,
        )
    }
}

private fun Modifier.drawWithGlow(accent: Color): Modifier = this.then(
    Modifier.drawBehind {
        val radius = size.width * 0.72f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.88f, 0f),
                radius = radius,
            ),
            radius = radius,
            center = androidx.compose.ui.geometry.Offset(size.width * 0.88f, 0f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.10f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(0f, size.height),
                radius = size.width * 0.42f,
            ),
            radius = size.width * 0.42f,
            center = androidx.compose.ui.geometry.Offset(0f, size.height),
        )
    },
)

@Composable
private fun rememberWallpaperBitmap(path: String): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            if (path.isBlank()) return@withContext null
            runCatching {
                BitmapFactory.decodeFile(
                    path,
                    BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    },
                )?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmap
}

private fun loadGalleryBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            var sample = 1
            val longest = maxOf(info.size.width, info.size.height)
            while (longest / sample > 2048) sample *= 2
            decoder.setTargetSampleSize(sample)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / sample > 2048) sample *= 2
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            )
        }
    }
}.getOrNull()

private fun saveWidgetWallpaper(context: Context, bitmap: Bitmap): String? = runCatching {
    val directory = File(context.filesDir, "widget").apply { mkdirs() }
    val file = File(directory, "background_${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { output ->
        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
    }
    // Keep exactly one crop around; interrupted sessions should not slowly
    // fill the app's private storage.
    directory.listFiles()
        ?.filter { it.isFile && it.name.startsWith("background_") && it != file }
        ?.forEach { runCatching { it.delete() } }
    file.absolutePath
}.getOrNull()

