package com.stoicdaily.app.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stoicdaily.app.MainViewModel
import com.stoicdaily.app.data.ContentKind
import com.stoicdaily.app.data.ContentMode
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.data.QuoteCategories
import com.stoicdaily.app.navigation.NavCallback
import com.stoicdaily.app.navigation.Screen
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Browsable offline library for quotes and hadiths with live mode and
 * category filters, preview, and quick actions.
 */
@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    initialMode: ContentMode,
    onOpenDrawer: () -> Unit,
    onNavigate: NavCallback,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val quoteCount by viewModel.quoteCount.collectAsStateWithLifecycle()
    val hadithCount by viewModel.hadithCount.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var reflections by remember { mutableStateOf<List<Quote>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selectedQuote by remember { mutableStateOf<Quote?>(null) }

    val selectedCategories = settings.selectedCategories
    val categories = QuoteCategories.forMode(mode)

    LaunchedEffect(mode) {
        if (settings.contentMode != mode) {
            viewModel.setContentMode(mode)
        }
    }

    LaunchedEffect(mode, selectedCategories) {
        loading = true
        reflections = viewModel.library(mode, selectedCategories)
        loading = false
    }

    val title = when (mode) {
        ContentMode.QUOTES -> "QUOTES LIBRARY"
        ContentMode.HADITHS -> "HADITHS LIBRARY"
        ContentMode.BOTH -> "LIBRARY"
    }
    val totalCount = when (mode) {
        ContentMode.QUOTES -> quoteCount
        ContentMode.HADITHS -> hadithCount
        ContentMode.BOTH -> quoteCount + hadithCount
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(StoicSurfaces.base),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = StoicTokens.space20, end = StoicTokens.space20, top = StoicTokens.space10, bottom = StoicTokens.space36),
            verticalArrangement = Arrangement.spacedBy(StoicTokens.space14),
        ) {
            item {
                LibraryHeader(title = title, onOpenDrawer = onOpenDrawer)
            }

            item {
                ModeSelector(
                    mode = mode,
                    onSelect = { next ->
                        mode = next
                    },
                )
            }

            item {
                SearchPill(onClick = { onNavigate(Screen.SEARCH, null) })
            }

            item {
                CategoryFilter(
                    categories = categories,
                    selected = selectedCategories,
                    onSelectAll = {
                        viewModel.selectAllCategories()
                    },
                    onToggle = { cat ->
                        viewModel.toggleCategory(cat)
                    },
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (loading) {
                            "Loading reflections…"
                        } else {
                            "${String.format(Locale.US, "%,d", reflections.size)} of " +
                                "${String.format(Locale.US, "%,d", totalCount)} reflections"
                        },
                        fontSize = StoicTokens.labelMediumSize,
                        color = StoicSurfaces.onSurfaceVariant,
                        letterSpacing = 0.3.sp,
                    )
                }
            }

            if (!loading && reflections.isEmpty()) {
                item { EmptyLibrary() }
            }

            items(reflections, key = { it.id }) { quote ->
                LibraryCard(
                    quote = quote,
                    isFavorite = quote.id in favoriteIds,
                    onClick = { selectedQuote = quote },
                    onToggleFavorite = {
                        val saved = viewModel.toggleFavorite(quote.id)
                        Toast.makeText(
                            context,
                            if (saved) "Saved to your collection" else "Removed from saved",
                            Toast.LENGTH_SHORT,
                        ).show()
                        scope.launch { /* keep state reactive via flow */ }
                    },
                )
            }

            item {
                Text(
                    text = "Version 1.2.0  ·  Offline Library",
                    fontSize = StoicTokens.overlineSize,
                    letterSpacing = 1.2.sp,
                    color = StoicSurfaces.onSurfaceVariant.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    selectedQuote?.let { quote ->
        QuotePreviewDialog(
            quote = quote,
            isFavorite = quote.id in favoriteIds,
            onDismiss = { selectedQuote = null },
            onReadOnHome = {
                viewModel.showQuote(quote)
                selectedQuote = null
                onNavigate(Screen.HOME, null)
            },
            onWallpaper = {
                selectedQuote = null
                onNavigate(Screen.WALLPAPER_STUDIO, quote)
            },
            onToggleFavorite = {
                val saved = viewModel.toggleFavorite(quote.id)
                Toast.makeText(
                    context,
                    if (saved) "Saved to your collection" else "Removed from saved",
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onCopy = {
                copyQuote(context, quote)
                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            },
            onShare = { shareQuote(context, quote) },
        )
    }
}

@Composable
private fun LibraryHeader(
    title: String,
    onOpenDrawer: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StoicIconButton(
            onClick = onOpenDrawer,
            icon = Icons.Filled.Menu,
            contentDescription = "Open menu",
            tint = StoicSurfaces.primary,
            size = StoicTokens.space42,
        )
        Spacer(modifier = Modifier.width(StoicTokens.space12))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = StoicTokens.labelLargeSize,
                letterSpacing = 2.4.sp,
                color = StoicSurfaces.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Reflection for a believing heart",
                fontSize = StoicTokens.labelMediumSize,
                color = StoicSurfaces.onSurfaceVariant,
                letterSpacing = 0.3.sp,
            )
        }
    }
}

@Composable
private fun ModeSelector(
    mode: ContentMode,
    onSelect: (ContentMode) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8),
    ) {
        ModeChip(
            label = "QUOTES",
            selected = mode == ContentMode.QUOTES,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(ContentMode.QUOTES) },
        )
        ModeChip(
            label = "HADITHS",
            selected = mode == ContentMode.HADITHS,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(ContentMode.HADITHS) },
        )
        ModeChip(
            label = "BOTH",
            selected = mode == ContentMode.BOTH,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(ContentMode.BOTH) },
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    StoicChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
    )
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    StoicCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(StoicTokens.space46),
        shape = StoicTokens.shapeXLarge,
        color = Color.White.copy(alpha = 0.04f),
        borderWidth = StoicTokens.space1,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StoicTokens.space16, vertical = StoicTokens.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = StoicSurfaces.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(StoicTokens.space19),
            )
            Spacer(modifier = Modifier.width(StoicTokens.space12))
            Text(
                text = "Search quotes and hadiths…",
                fontSize = StoicTokens.labelLargeSize,
                color = StoicSurfaces.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Search",
                fontSize = StoicTokens.captionSize,
                letterSpacing = 1.sp,
                color = StoicSurfaces.primary.copy(alpha = 0.8f),
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun CategoryFilter(
    categories: List<String>,
    selected: Set<String>,
    onSelectAll: () -> Unit,
    onToggle: (String) -> Unit,
) {
    val allSelected = categories.isNotEmpty() && categories.all { it in selected }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8),
        ) {
            StoicChip(
                selected = allSelected,
                onClick = onSelectAll,
                label = "ALL",
            )
            Text(
                text = "${selected.count { it in categories }} / ${categories.size} selected",
                fontSize = StoicTokens.captionSize,
                color = StoicSurfaces.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }

        Spacer(modifier = Modifier.height(StoicTokens.space10))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(end = StoicTokens.space8),
            horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8),
        ) {
            categories.forEach { cat ->
                StoicChip(
                    selected = cat in selected,
                    onClick = { onToggle(cat) },
                    label = QuoteCategories.shortName(cat).uppercase(Locale.US),
                )
            }
        }
    }
}

@Composable
private fun LibraryCard(
    quote: Quote,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    StoicCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = true) {
                onClick()
            },
        shape = StoicTokens.shapeMedium,
        color = StoicSurfaces.surface.copy(alpha = 0.55f),
        borderColor = Color.White.copy(alpha = 0.06f),
    ) {
        Column(modifier = Modifier.padding(start = StoicTokens.space16, end = StoicTokens.space8, top = StoicTokens.space14, bottom = StoicTokens.space14)) {
            Text(
                text = "\u201C${quote.text}\u201D",
                fontFamily = FontFamily.Serif,
                fontSize = 16.sp,
                lineHeight = 25.sp,
                color = StoicSurfaces.onSurface,
                modifier = Modifier.padding(end = StoicTokens.space8),
            )
            Spacer(modifier = Modifier.height(StoicTokens.space10))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (quote.kind == ContentKind.HADITH) quote.source.ifBlank { "Hadith" } else quote.author,
                        fontSize = StoicTokens.labelMediumSize,
                        color = StoicSurfaces.primary,
                        fontWeight = FontWeight.Medium,
                    )
                    if (quote.kind == ContentKind.HADITH && quote.author.isNotBlank()) {
                        Text(
                            text = quote.author,
                            fontSize = StoicTokens.overlineSize,
                            color = StoicSurfaces.onSurfaceVariant,
                            letterSpacing = 0.3.sp,
                        )
                    } else if (quote.kind == ContentKind.QUOTE && quote.source.isNotBlank()) {
                        Text(
                            text = quote.source,
                            fontSize = StoicTokens.overlineSize,
                            color = StoicSurfaces.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                        )
                    }
                }
                StoicIconButton(
                    onClick = onToggleFavorite,
                    icon = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from saved" else "Save reflection",
                    tint = if (isFavorite) StoicSurfaces.primary else StoicSurfaces.onSurfaceVariant.copy(alpha = 0.7f),
                    size = StoicTokens.space36,
                )
            }
        }
    }
}

@Composable
private fun EmptyLibrary() {
    StoicEmptyState(
        icon = Icons.Outlined.Search,
        title = "Nothing here yet",
        subtitle = "Try selecting more categories or switching mode.",
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = StoicTokens.space36),
    )
}

@Composable
private fun QuotePreviewDialog(
    quote: Quote,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onReadOnHome: () -> Unit,
    onWallpaper: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StoicSurfaces.surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (quote.kind == ContentKind.HADITH) "HADITH" else "REFLECTION",
                fontSize = StoicTokens.captionSize,
                letterSpacing = 2.sp,
                color = StoicSurfaces.primary,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column {
                Text(
                    text = quote.text,
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    lineHeight = 27.sp,
                    color = StoicSurfaces.onSurface,
                )
                Spacer(modifier = Modifier.height(StoicTokens.space12))
                Text(
                    text = when {
                        quote.kind == ContentKind.HADITH && quote.source.isNotBlank() -> quote.source
                        quote.author.isNotBlank() -> quote.author
                        else -> ""
                    },
                    fontSize = 12.sp,
                    color = StoicSurfaces.primaryLight,
                    fontWeight = FontWeight.Medium,
                )
                if (quote.kind == ContentKind.HADITH && quote.author.isNotBlank()) {
                    Text(
                        text = quote.author,
                        fontSize = StoicTokens.captionSize,
                        color = StoicSurfaces.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(StoicTokens.space10))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(StoicTokens.space6),
                ) {
                    quote.categories.forEach { cat ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(StoicSurfaces.surfaceRaised)
                                .padding(horizontal = StoicTokens.space8, vertical = StoicTokens.space4),
                        ) {
                            Text(
                                text = QuoteCategories.shortName(cat).uppercase(Locale.US),
                                fontSize = 8.sp,
                                letterSpacing = 0.6.sp,
                                color = StoicSurfaces.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(StoicTokens.space16))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8),
                ) {
                    DialogAction(
                        label = if (isFavorite) "Saved" else "Save",
                        accent = isFavorite,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleFavorite,
                    )
                    DialogAction(
                        label = "Copy",
                        modifier = Modifier.weight(1f),
                        onClick = onCopy,
                    )
                    DialogAction(
                        label = "Share",
                        modifier = Modifier.weight(1f),
                        onClick = onShare,
                    )
                }
                Spacer(modifier = Modifier.height(StoicTokens.space8))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8),
                ) {
                    DialogAction(
                        label = "Read on Home",
                        accent = true,
                        modifier = Modifier.weight(1f),
                        onClick = onReadOnHome,
                    )
                    DialogAction(
                        label = "Wallpaper",
                        modifier = Modifier.weight(1f),
                        onClick = onWallpaper,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "CLOSE",
                    fontSize = StoicTokens.captionSize,
                    letterSpacing = 1.2.sp,
                    color = StoicSurfaces.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}

@Composable
private fun DialogAction(
    label: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val container = if (accent) StoicSurfaces.primary else StoicSurfaces.surfaceRaised
    val content = if (accent) StoicSurfaces.base else StoicSurfaces.onSurface
    Box(
        modifier = modifier
            .height(StoicTokens.space38)
            .clip(RoundedCornerShape(12.dp))
            .background(container)
            .border(BorderStroke(StoicTokens.space1, if (accent) StoicSurfaces.primary else Color.White.copy(alpha = 0.08f)), shape = RoundedCornerShape(12.dp))
            .clickable(enabled = true) {
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = StoicTokens.labelMediumSize,
            fontWeight = FontWeight.Medium,
            color = content,
        )
    }
}
