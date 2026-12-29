package com.stoicdaily.app.ui

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.stoicdaily.app.MainViewModel
import com.stoicdaily.app.data.AppSettings
import com.stoicdaily.app.data.ContentKind
import com.stoicdaily.app.data.ContentMode
import com.stoicdaily.app.data.StreakStore
import com.stoicdaily.app.data.HijriDate
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.data.QuoteCategories
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.GoldLight
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenWallpaper: (Quote) -> Unit,
) {
    val quote by viewModel.quote.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val quoteCount by viewModel.quoteCount.collectAsStateWithLifecycle()
    val hadithCount by viewModel.hadithCount.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val streak by viewModel.streak.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var shareTarget by remember { mutableStateOf<Quote?>(null) }
    var showStreak by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshFromStore()
    }

    LaunchedEffect(settings.autoRotate, settings.updateIntervalMinutes, lifecycleOwner) {
        if (!settings.autoRotate) return@LaunchedEffect
        val intervalMs = settings.updateIntervalMinutes.coerceIn(5, 60) * 60_000L
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(intervalMs)
                viewModel.nextQuote()
            }
        }
    }

    val isSaved = quote?.let { it.id in favoriteIds } == true

    Box(Modifier.fillMaxSize()) {
        StoicBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = StoicTokens.space20),
        ) {
            Spacer(modifier = Modifier.height(StoicTokens.space16))
            HomeHeader(
                onOpenDrawer = onOpenDrawer,
                onOpenSettings = onOpenSettings,
                onOpenSaved = onOpenSaved,
                savedCount = favoriteIds.size,
            )
            Spacer(modifier = Modifier.height(StoicTokens.space24))
            DateLine(streak = streak, onStreakClick = { showStreak = true })
            Spacer(modifier = Modifier.height(StoicTokens.space20))
            SearchPill(onClick = onOpenSearch)
            Spacer(modifier = Modifier.height(StoicTokens.space24))
            QuoteCard(
                quote = quote,
                loading = loading,
                readingScale = settings.readingTextScale,
                isSaved = isSaved,
                onNext = { viewModel.nextQuote() },
                onToggleSave = {
                    quote?.let { current ->
                        val saved = viewModel.toggleFavorite(current.id)
                        Toast.makeText(
                            context,
                            if (saved) "Saved to your reflections" else "Removed from saved",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onCopy = { quote?.let { copyQuote(context, it) } },
                onShare = { quote?.let { shareTarget = it } },
            )
            Spacer(modifier = Modifier.height(StoicTokens.space24))
            HomeQuickActions(
                journalCount = journalEntries.size,
                wallpaperEnabled = quote != null,
                onOpenJournal = onOpenJournal,
                onOpenWallpaper = { quote?.let(onOpenWallpaper) },
            )
            Spacer(modifier = Modifier.height(StoicTokens.space28))
            CategoryFilter(
                selected = settings.selectedCategories,
                mode = settings.contentMode,
                onSelectAll = viewModel::selectAllCategories,
                onSelectCategory = { viewModel.setCategories(setOf(it)) },
            )
            Spacer(modifier = Modifier.height(StoicTokens.space32))
            HomeFooter(
                quoteCount = quoteCount,
                hadithCount = hadithCount,
                settings = settings,
            )
            Spacer(modifier = Modifier.height(StoicTokens.space24))
        }
    }

    shareTarget?.let { target ->
        ShareReflectionDialog(
            quote = target,
            onDismiss = { shareTarget = null },
            onShareImage = {
                shareTarget = null
                scope.launch {
                    val shared = shareQuoteImage(context, target)
                    if (!shared) {
                        Toast.makeText(context, "Could not prepare the image", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onShareText = {
                shareTarget = null
                shareQuote(context, target)
            },
            onCopy = {
                shareTarget = null
                copyQuote(context, target)
            },
            onMakeWallpaper = {
                shareTarget = null
                onOpenWallpaper(target)
            },
        )
    }

    if (showStreak) {
        StreakDialog(
            info = viewModel.streakInfo,
            onDismiss = { showStreak = false },
        )
    }
}

@Composable
private fun StoicBackground() {
    Box(
        Modifier
            .fillMaxSize()
            .background(StoicSurfaces.base),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = Gold.copy(alpha = 0.04f),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.82f, size.height * 0.06f),
            )
        }
    }
}

@Composable
private fun HomeHeader(
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSaved: () -> Unit,
    savedCount: Int,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StoicIconButton(
            onClick = onOpenDrawer,
            icon = Icons.Filled.Menu,
            contentDescription = "Open menu",
            tint = Gold,
            size = StoicTokens.space44,
        )
        Spacer(modifier = Modifier.width(StoicTokens.space12))
        Column(Modifier.weight(1f)) {
            Text(
                text = "STOIC DAILY",
                fontSize = StoicTokens.overlineSize,
                letterSpacing = StoicTokens.overlineLetterSpacing,
                color = Gold,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Default,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Reflection for a believing heart",
                fontSize = StoicTokens.captionSize,
                color = Muted.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        StoicIconButton(
            onClick = onOpenSaved,
            icon = Icons.Outlined.FavoriteBorder,
            contentDescription = if (savedCount > 0) "$savedCount saved reflections" else "Saved reflections",
            tint = if (savedCount > 0) Gold else Muted.copy(alpha = 0.6f),
            size = StoicTokens.space44,
        )
        Spacer(modifier = Modifier.width(StoicTokens.space8))
        StoicIconButton(
            onClick = onOpenSettings,
            icon = Icons.Outlined.Settings,
            contentDescription = "Settings",
            tint = Muted.copy(alpha = 0.6f),
            size = StoicTokens.space44,
        )
    }
}

@Composable
private fun DateLine(streak: Int, onStreakClick: () -> Unit) {
    val date = remember {
        LocalDate.now()
            .format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))
            .uppercase(Locale.getDefault())
    }
    val hijri = remember { HijriDate.today() }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = date,
                fontSize = StoicTokens.captionSize,
                letterSpacing = 1.4.sp,
                color = Muted.copy(alpha = 0.85f),
                fontFamily = FontFamily.Default,
            )
            if (streak > 0) {
                Spacer(modifier = Modifier.width(StoicTokens.space10))
                StoicChip(
                    selected = true,
                    onClick = onStreakClick,
                    label = "DAY $streak",
                )
            }
        }
        if (hijri.isNotBlank()) {
            Spacer(modifier = Modifier.height(StoicTokens.space8))
            Text(
                text = hijri.uppercase(Locale.getDefault()),
                fontSize = StoicTokens.captionSize,
                letterSpacing = 1.2.sp,
                color = Gold.copy(alpha = 0.72f),
                fontFamily = FontFamily.Default,
            )
        }
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    StoicCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(StoicTokens.space52)
            .clickable(enabled = true) { onClick() },
        shape = StoicTokens.shapeXLarge,
        color = Color.White.copy(alpha = 0.04f),
        borderColor = Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StoicTokens.space16, vertical = StoicTokens.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = Muted.copy(alpha = 0.8f),
                modifier = Modifier.size(StoicTokens.space18),
            )
            Spacer(modifier = Modifier.width(StoicTokens.space12))
            Text(
                text = "Search quotes, hadiths and your journal",
                modifier = Modifier.weight(1f),
                fontSize = StoicTokens.labelLargeSize,
                color = Muted.copy(alpha = 0.9f),
                maxLines = 1,
            )
            Text(
                text = "Search",
                fontSize = StoicTokens.captionSize,
                letterSpacing = 0.9.sp,
                color = Gold.copy(alpha = 0.75f),
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun QuoteCard(
    quote: Quote?,
    loading: Boolean,
    readingScale: Int,
    isSaved: Boolean,
    onNext: () -> Unit,
    onToggleSave: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    StoicCard(
        modifier = Modifier.fillMaxWidth(),
        shape = StoicTokens.shapeXLarge,
        color = Charcoal,
        borderColor = Color.Transparent,
    ) {
        Column(
            modifier = Modifier.padding(StoicTokens.space24),
        ) {
            Crossfade(
                targetState = quote,
                animationSpec = tween(durationMillis = 500),
                label = "quote",
            ) { current ->
                if (current == null) {
                    QuoteSkeleton()
                } else {
                    QuoteContent(current, readingScale)
                }
            }
            if (loading) {
                Spacer(modifier = Modifier.height(StoicTokens.space10))
                Text(
                    text = "Opening the library…",
                    fontSize = StoicTokens.captionSize,
                    color = Muted.copy(alpha = 0.8f),
                    letterSpacing = 0.6.sp,
                )
            }
            Spacer(modifier = Modifier.height(StoicTokens.space24))
            StoicDivider(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White.copy(alpha = 0.06f),
                thickness = StoicTokens.space1,
            )
            Spacer(modifier = Modifier.height(StoicTokens.space16))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StoicTextButton(
                    onClick = onNext,
                    label = if (quote?.kind == ContentKind.HADITH) "New hadith" else "New quote",
                    enabled = quote != null,
                )
                Spacer(modifier = Modifier.width(StoicTokens.space8))
                CardAction(
                    icon = if (isSaved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    description = if (isSaved) "Remove from saved" else "Save reflection",
                    active = isSaved,
                    enabled = quote != null,
                    onClick = onToggleSave,
                )
                Spacer(modifier = Modifier.width(StoicTokens.space6))
                CardAction(
                    icon = Icons.Outlined.ContentCopy,
                    description = "Copy reflection",
                    enabled = quote != null,
                    onClick = onCopy,
                )
                Spacer(modifier = Modifier.width(StoicTokens.space6))
                CardAction(
                    icon = Icons.Outlined.Share,
                    description = "Share reflection",
                    enabled = quote != null,
                    onClick = onShare,
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CardAction(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    StoicIconButton(
        onClick = onClick,
        icon = icon,
        contentDescription = description,
        tint = when {
            !enabled -> Muted.copy(alpha = 0.45f)
            active -> Gold
            else -> Ivory.copy(alpha = 0.7f)
        },
        size = StoicTokens.space42,
        enabled = enabled,
    )
}

@Composable
private fun QuoteContent(quote: Quote, readingScale: Int) {
    val scale = when (readingScale.coerceIn(0, 2)) {
        0 -> 0.90f
        2 -> 1.14f
        else -> 1f
    }
    Column {
        Row(
            modifier = Modifier
                .clip(StoicTokens.shapeMedium)
                .background(Gold.copy(alpha = 0.10f))
                .padding(horizontal = StoicTokens.space10, vertical = StoicTokens.space5),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(StoicTokens.space5)
                    .background(Gold, CircleShape),
            )
            Spacer(modifier = Modifier.width(StoicTokens.space7))
            Text(
                text = buildString {
                    if (quote.kind == ContentKind.HADITH) append("HADITH · ")
                    append(QuoteCategories.displayName(quote.primaryCategory).uppercase())
                },
                fontSize = StoicTokens.captionSize,
                letterSpacing = 1.4.sp,
                color = Gold,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(modifier = Modifier.height(StoicTokens.space16))
        Text(
            text = "\u201C",
            fontFamily = FontFamily.Serif,
            fontSize = 56.sp,
            lineHeight = 44.sp,
            color = Gold.copy(alpha = 0.30f),
        )
        Text(
            text = quote.text,
            fontFamily = FontFamily.Serif,
            fontSize = (quoteFontSize(quote.text).value * scale).sp,
            lineHeight = (quoteLineHeight(quote.text).value * scale).sp,
            color = Ivory,
            fontWeight = FontWeight.Normal,
        )
        Spacer(modifier = Modifier.height(StoicTokens.space20))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(StoicTokens.space24)
                    .height(StoicTokens.space1)
                    .background(Gold.copy(alpha = 0.65f)),
            )
            Spacer(modifier = Modifier.width(StoicTokens.space10))
            Text(
                text = "— ${quote.author}",
                fontSize = StoicTokens.labelLargeSize,
                letterSpacing = 0.6.sp,
                color = GoldLight,
                fontWeight = FontWeight.Medium,
            )
        }
        if (quote.source.isNotBlank()) {
            Spacer(modifier = Modifier.height(StoicTokens.space8))
            Text(
                text = quote.source,
                fontSize = StoicTokens.captionSize,
                lineHeight = 15.sp,
                color = Muted.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun QuoteSkeleton() {
    Column {
        Box(
            Modifier
                .width(StoicTokens.space84)
                .height(StoicTokens.space22)
                .background(Color.White.copy(alpha = 0.06f), CircleShape),
        )
        Spacer(modifier = Modifier.height(StoicTokens.space24))
        repeat(3) { index ->
            Box(
                Modifier
                    .fillMaxWidth(if (index == 2) 0.62f else 1f)
                    .height(StoicTokens.space18)
                    .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(StoicTokens.space6)),
            )
            Spacer(modifier = Modifier.height(StoicTokens.space10))
        }
        Spacer(modifier = Modifier.height(StoicTokens.space10))
        Box(
            Modifier
                .width(StoicTokens.space120)
                .height(StoicTokens.space14)
                .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(StoicTokens.space6)),
        )
    }
}

private fun quoteFontSize(text: String) = when {
    text.length > 190 -> 19.sp
    text.length > 140 -> 22.sp
    text.length > 90 -> 25.sp
    else -> 28.sp
}

private fun quoteLineHeight(text: String) = when {
    text.length > 190 -> 27.sp
    text.length > 140 -> 31.sp
    text.length > 90 -> 34.sp
    else -> 38.sp
}

@Composable
private fun CategoryFilter(
    selected: Set<String>,
    mode: ContentMode,
    onSelectAll: () -> Unit,
    onSelectCategory: (String) -> Unit,
) {
    val categories = QuoteCategories.forMode(mode)
    val allSelected = categories.all { it in selected }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "READING",
                fontSize = StoicTokens.captionSize,
                letterSpacing = 1.6.sp,
                color = Muted.copy(alpha = 0.8f),
                fontFamily = FontFamily.Default,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (allSelected) {
                    "ALL CATEGORIES"
                } else {
                    "${selected.count { it in categories }} SELECTED"
                },
                fontSize = StoicTokens.captionSize,
                letterSpacing = 1.sp,
                color = Gold.copy(alpha = 0.8f),
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(modifier = Modifier.height(StoicTokens.space12))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8),
        ) {
            StoicChip(
                selected = allSelected,
                onClick = onSelectAll,
                label = "All",
            )
            categories.forEach { category ->
                StoicChip(
                    selected = category in selected,
                    onClick = { onSelectCategory(category) },
                    label = QuoteCategories.shortName(category),
                )
            }
        }
    }
}

@Composable
private fun HomeQuickActions(
    journalCount: Int,
    wallpaperEnabled: Boolean,
    onOpenJournal: () -> Unit,
    onOpenWallpaper: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(StoicTokens.space10)) {
        QuickAction(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.Edit,
            title = "Journal",
            subtitle = if (journalCount == 0) "Your own words" else "$journalCount kept",
            enabled = true,
            onClick = onOpenJournal,
        )
        QuickAction(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.Image,
            title = "Wallpaper",
            subtitle = "Save, share, apply",
            enabled = wallpaperEnabled,
            onClick = onOpenWallpaper,
        )
    }
}

@Composable
private fun QuickAction(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    StoicCard(
        modifier = modifier
            .height(StoicTokens.space96)
            .clickable(enabled = enabled) { onClick() },
        shape = StoicTokens.shapeLarge,
        color = Color.White.copy(alpha = 0.04f),
        borderColor = Color.White.copy(alpha = 0.07f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StoicTokens.space12, vertical = StoicTokens.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(StoicTokens.space32)
                    .clip(CircleShape)
                    .background(Gold.copy(alpha = 0.10f))
                    .border(StoicTokens.space1, Gold.copy(alpha = 0.24f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Gold else Muted.copy(alpha = 0.6f),
                    modifier = Modifier.size(StoicTokens.space16),
                )
            }
            Spacer(modifier = Modifier.width(StoicTokens.space10))
            Column {
                Text(
                    text = title,
                    fontSize = StoicTokens.captionSize,
                    letterSpacing = 1.2.sp,
                    color = if (enabled) Gold else Muted.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = subtitle,
                    fontSize = 9.5f.sp,
                    color = Muted.copy(alpha = 0.8f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ShareReflectionDialog(
    quote: Quote,
    onDismiss: () -> Unit,
    onShareImage: () -> Unit,
    onShareText: () -> Unit,
    onCopy: () -> Unit,
    onMakeWallpaper: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = StoicTokens.shapeXLarge,
            color = Charcoal,
            border = BorderStroke(StoicTokens.space4, Gold.copy(alpha = 0.22f)),
        ) {
            Column(Modifier.padding(StoicTokens.space24)) {
                Text(
                    text = "SHARE REFLECTION",
                    fontSize = StoicTokens.captionSize,
                    letterSpacing = 1.6.sp,
                    color = Gold,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(StoicTokens.space12))
                Text(
                    text = quote.text,
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = Ivory,
                    maxLines = 5,
                )
                Spacer(modifier = Modifier.height(StoicTokens.space8))
                Text(
                    text = "— ${quote.author}",
                    fontSize = StoicTokens.captionSize,
                    color = GoldLight,
                )
                Spacer(modifier = Modifier.height(StoicTokens.space20))
                ShareOption(
                    icon = Icons.Outlined.Image,
                    title = "Share as image",
                    subtitle = "A 1080 px poster for WhatsApp, Instagram or X",
                    onClick = onShareImage,
                )
                ShareOption(
                    icon = Icons.Outlined.Share,
                    title = "Share as text",
                    subtitle = "Plain text with the source",
                    onClick = onShareText,
                )
                ShareOption(
                    icon = Icons.Outlined.ContentCopy,
                    title = "Copy",
                    subtitle = "Copy the reflection to the clipboard",
                    onClick = onCopy,
                )
                ShareOption(
                    icon = Icons.Outlined.Image,
                    title = "Open wallpaper studio",
                    subtitle = "Choose a palette, format and date line",
                    onClick = onMakeWallpaper,
                )
                Spacer(modifier = Modifier.height(StoicTokens.space12))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = "CLOSE",
                        fontSize = StoicTokens.captionSize,
                        letterSpacing = 1.sp,
                        color = Muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = StoicTokens.space4),
        shape = StoicTokens.shapeLarge,
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StoicTokens.space4, vertical = StoicTokens.space10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(StoicTokens.space34)
                    .clip(CircleShape)
                    .background(Gold.copy(alpha = 0.10f))
                    .border(StoicTokens.space1, Gold.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(StoicTokens.space16),
                )
            }
            Spacer(modifier = Modifier.width(StoicTokens.space12))
            Column {
                Text(text = title, fontSize = 13.5f.sp, color = Ivory)
                Text(text = subtitle, fontSize = 10.5f.sp, color = Muted.copy(alpha = 0.8f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun HomeFooter(quoteCount: Int, hadithCount: Int, settings: AppSettings) {
    val total = quoteCount + hadithCount
    val libraryLabel = when (settings.contentMode) {
        ContentMode.QUOTES ->
            "${if (quoteCount > 0) String.format(Locale.US, "%,d", quoteCount) else "4,397"} QUOTES"
        ContentMode.HADITHS ->
            "${if (hadithCount > 0) String.format(Locale.US, "%,d", hadithCount) else "110"} HADITHS"
        ContentMode.BOTH ->
            "${if (total > 0) String.format(Locale.US, "%,d", total) else "4,507"} TEXTS"
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$libraryLabel · OFFLINE",
            fontSize = StoicTokens.captionSize,
            letterSpacing = 1.2.sp,
            color = Muted.copy(alpha = 0.8f),
            fontFamily = FontFamily.Default,
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = if (!settings.autoRotate) {
                "AUTO-ROTATE OFF"
            } else {
                "EVERY ${settings.updateIntervalMinutes} MIN"
            },
            fontSize = StoicTokens.captionSize,
            letterSpacing = 1.1.sp,
            color = Gold.copy(alpha = 0.85f),
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun StreakDialog(
    info: StreakStore.StreakInfo,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = StoicTokens.shapeXLarge,
            color = Charcoal,
            border = BorderStroke(StoicTokens.space4, Gold.copy(alpha = 0.22f)),
        ) {
            Column(Modifier.padding(StoicTokens.space24)) {
                Text(
                    text = "READING STREAK",
                    fontSize = StoicTokens.captionSize,
                    letterSpacing = 1.6.sp,
                    color = Gold,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(StoicTokens.space14))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${info.current}",
                        fontFamily = FontFamily.Serif,
                        fontSize = 52.sp,
                        lineHeight = 54.sp,
                        color = Gold,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.width(StoicTokens.space10))
                    Text(
                        text = if (info.current == 1) "day" else "days",
                        fontSize = 13.sp,
                        color = Muted,
                        modifier = Modifier.padding(bottom = StoicTokens.space10),
                    )
                }
                Text(
                    text = when {
                        info.current >= 30 -> "A month of steady reflection. Masha'Allah."
                        info.current >= 7 -> "A full week of showing up. Keep the rhythm gentle."
                        else -> "One day at a time. Small steps build a lasting habit."
                    },
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = Ivory.copy(alpha = 0.85f),
                )
                Spacer(modifier = Modifier.height(StoicTokens.space20))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StoicTokens.space10),
                ) {
                    StreakStat(label = "BEST", value = "${info.best}", modifier = Modifier.weight(1f))
                    StreakStat(label = "TOTAL DAYS", value = "${info.totalDays}", modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(StoicTokens.space20))
                Text(
                    text = "LAST 14 DAYS",
                    fontSize = StoicTokens.captionSize,
                    letterSpacing = 1.4.sp,
                    color = Gold.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(StoicTokens.space12))
                val today = remember { LocalDate.now().toEpochDay() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    for (offset in 13 downTo 0) {
                        val day = today - offset
                        val active = day in info.recentDays
                        Box(
                            modifier = Modifier
                                .size(StoicTokens.space15)
                                .clip(CircleShape)
                                .background(if (active) Gold else Color.White.copy(alpha = 0.05f))
                                .border(
                                    StoicTokens.space1,
                                    if (active) Gold else Color.White.copy(alpha = 0.10f),
                                    CircleShape,
                                ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(StoicTokens.space16))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = "CLOSE",
                        fontSize = StoicTokens.captionSize,
                        letterSpacing = 1.sp,
                        color = Muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(StoicTokens.shapeLarge)
            .background(Color.White.copy(alpha = 0.04f))
            .border(StoicTokens.space1, Color.White.copy(alpha = 0.07f), StoicTokens.shapeLarge)
            .padding(vertical = StoicTokens.space14),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            fontFamily = FontFamily.Serif,
            fontSize = 22.sp,
            color = Gold,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(StoicTokens.space3))
        Text(
            text = label,
            fontSize = 8.5f.sp,
            letterSpacing = 1.2.sp,
            color = Muted,
            fontWeight = FontWeight.Medium,
        )
    }
}