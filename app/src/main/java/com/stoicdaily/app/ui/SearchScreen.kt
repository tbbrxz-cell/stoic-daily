package com.stoicdaily.app.ui

import android.widget.Toast
import com.stoicdaily.app.navigation.NavCallback
import com.stoicdaily.app.navigation.Screen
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stoicdaily.app.MainViewModel
import com.stoicdaily.app.data.ContentKind
import com.stoicdaily.app.data.ContentMode
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.data.QuoteCategories
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.GoldLight
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import kotlinx.coroutines.delay

/**
 * Search across the bundled quote and hadith library plus the reader's own
 * journal. Everything is in memory, so results appear as you type without a
 * network call.
 */
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onOpenDrawer: () -> Unit,
    onNavigate: (Screen, Quote?) -> Unit,
    onBack: () -> Unit = {},
    onOpenQuote: (Quote) -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    var query by rememberSaveable { mutableStateOf("") }
    var modeId by rememberSaveable { mutableStateOf(settings.contentMode.id) }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<Quote>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    val mode = remember(modeId) { ContentMode.fromId(modeId) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(mode) {
        val allowed = QuoteCategories.forMode(mode)
        if (selectedCategory != null && selectedCategory !in allowed) {
            selectedCategory = null
        }
    }

    LaunchedEffect(query, mode, selectedCategory, journalEntries, settings.journalInRotation) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(160)
        results = viewModel.search(
            query = needle,
            mode = mode,
            categories = selectedCategory?.let { setOf(it) } ?: emptySet(),
        )
        searching = false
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
            verticalArrangement = Arrangement.spacedBy(StoicTokens.space12),
        ) {
            item {
                SearchHeader(onBack = onOpenDrawer)
                Spacer(modifier = Modifier.height(StoicTokens.space10))
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(MAX_QUERY_LENGTH) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 15.sp, color = Ivory),
                    placeholder = {
                        Text(
                            text = "Search quotes, hadiths, authors…",
                            fontSize = 13.sp,
                            color = Muted.copy(alpha = 0.8f),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = Gold.copy(alpha = 0.85f),
                            modifier = Modifier.size(StoicTokens.space18),
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = Muted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(StoicTokens.space18),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold.copy(alpha = 0.65f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                        cursorColor = Gold,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { focusManager.clearFocus() },
                    ),
                )
                Spacer(modifier = Modifier.height(StoicTokens.space10))
                Row(horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8)) {
                    SearchMode.values().forEach { option ->
                        StoicChip(
                            selected = mode == option.mode,
                            onClick = { modeId = option.mode.id },
                            label = option.label,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(StoicTokens.space8))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(StoicTokens.space6),
                ) {
                    StoicChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = "ALL TOPICS",
                    )
                    QuoteCategories.forMode(mode).forEach { cat ->
                        StoicChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat) null else cat
                            },
                            label = QuoteCategories.shortName(cat).uppercase(),
                        )
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when {
                            query.isBlank() -> "READY WHEN YOU ARE"
                            searching -> "SEARCHING…"
                            else -> "${results.size} RESULT${if (results.size == 1) "" else "S"}"
                        },
                        fontSize = 9.sp,
                        letterSpacing = 1.5.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (searching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(StoicTokens.space12),
                            strokeWidth = 1.5.dp,
                            color = Gold,
                        )
                    } else if (results.size >= MAX_RESULTS) {
                        Text(
                            text = "FIRST $MAX_RESULTS",
                            fontSize = 9.sp,
                            letterSpacing = 1.0.sp,
                            color = Gold.copy(alpha = 0.8f),
                        )
                    }
                }
            }

            when {
                query.isBlank() -> item { SearchHint() }
                searching && results.isEmpty() -> item { SearchSkeleton() }
                results.isEmpty() -> item { NoResults(query = query.trim()) }
                else -> items(results, key = { it.id }) { quote ->
                    SearchResultCard(
                        quote = quote,
                        isSaved = quote.id in favoriteIds,
                        onOpen = {
                            focusManager.clearFocus()
                            onOpenQuote(quote)
                        },
                        onToggleSave = {
                            val saved = viewModel.toggleFavorite(quote.id)
                            Toast.makeText(
                                context,
                                if (saved) "Saved to your reflections" else "Removed from saved",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        onCopy = { copyQuote(context, quote) },
                        onShare = { shareQuote(context, quote) },
                    )
                }
            }
        }
    }
}

private enum class SearchMode(val mode: ContentMode, val label: String) {
    ALL(ContentMode.BOTH, "All"),
    QUOTES(ContentMode.QUOTES, "Quotes"),
    HADITHS(ContentMode.HADITHS, "Hadiths"),
}

@Composable
private fun SearchHeader(onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StoicIconButton(
            onClick = onBack,
            icon = Icons.Filled.Menu,
            contentDescription = "Open menu",
            tint = Gold.copy(alpha = 0.8f),
            size = 42.dp,
        )
        Spacer(modifier = Modifier.width(StoicTokens.space12))
        Column(Modifier.weight(1f)) {
            Text(
                text = "SEARCH",
                fontSize = 13.sp,
                letterSpacing = 2.4.sp,
                color = Gold,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "4,507 reflections, offline",
                fontSize = 11.sp,
                color = Muted,
            )
        }
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = Gold.copy(alpha = 0.65f),
            modifier = Modifier.size(StoicTokens.space19),
        )
    }
}

@Composable
private fun SearchHint() {
    StoicCard(
        modifier = Modifier.fillMaxWidth(),
        shape = StoicTokens.shapeXLarge,
        color = Charcoal.copy(alpha = 0.9f),
    ) {
        Column(Modifier.padding(StoicTokens.space20)) {
            Text(
                text = "Find the words you need",
                fontFamily = FontFamily.Serif,
                fontSize = StoicTokens.titleLargeSize,
                color = Ivory,
            )
            Spacer(modifier = Modifier.height(StoicTokens.space8))
            Text(
                text = "Search by a phrase, an author such as “Marcus Aurelius”, or a " +
                    "collection such as “Bukhari”. Your journal entries are included " +
                    "when journal rotation is on.",
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = Muted.copy(alpha = 0.85f),
            )
            Spacer(modifier = Modifier.height(StoicTokens.space16))
            Text(
                text = "Try: patience · tawakkul · gratitude · hope",
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
                color = Gold.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun SearchSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(StoicTokens.space10)) {
        repeat(3) { index ->
            StoicCard(
                modifier = Modifier.fillMaxWidth(),
                shape = StoicTokens.shapeXLarge,
                color = Charcoal.copy(alpha = 0.85f),
            ) {
                Column(Modifier.padding(StoicTokens.space16)) {
                    Box(
                        Modifier
                            .width(StoicTokens.space70)
                            .height(StoicTokens.space10)
                            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(StoicTokens.space4)),
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space12))
                    repeat(2) {
                        Box(
                            Modifier
                                .fillMaxWidth(if (index == 2) 0.7f else 1f)
                                .height(StoicTokens.space13)
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(StoicTokens.space4)),
                        )
                        Spacer(modifier = Modifier.height(StoicTokens.space7))
                    }
                }
            }
        }
    }
}

@Composable
private fun NoResults(query: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = StoicTokens.space34),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = Gold.copy(alpha = 0.6f),
            modifier = Modifier.size(StoicTokens.space28),
        )
        Spacer(modifier = Modifier.height(StoicTokens.space12))
        Text(
            text = "Nothing found for “$query”",
            fontFamily = FontFamily.Serif,
            fontSize = StoicTokens.titleLargeSize,
            color = Ivory,
        )
        Spacer(modifier = Modifier.height(StoicTokens.space6))
        Text(
            text = "Try a shorter phrase, a different spelling, or switch the filter.",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = Muted,
        )
    }
}

@Composable
private fun SearchResultCard(
    quote: Quote,
    isSaved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    StoicCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = true) {
                onOpen()
            },
        shape = StoicTokens.shapeXLarge,
        color = Charcoal.copy(alpha = 0.96f),
    ) {
        Column(Modifier.padding(StoicTokens.space16)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = buildString {
                        if (quote.personal) append("JOURNAL · ")
                        else if (quote.kind == ContentKind.HADITH) append("HADITH · ")
                        append(QuoteCategories.displayName(quote.primaryCategory).uppercase())
                    },
                    fontSize = 8.sp,
                    letterSpacing = 1.2.sp,
                    color = Gold.copy(alpha = 0.88f),
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.weight(1f))
                StoicIconButton(
                    onClick = onToggleSave,
                    icon = if (isSaved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isSaved) "Remove from saved" else "Save reflection",
                    tint = if (isSaved) Gold else GoldLight.copy(alpha = 0.9f),
                    size = 30.dp,
                )
            }
            Spacer(modifier = Modifier.height(StoicTokens.space7))
            Text(
                text = quote.text,
                fontFamily = FontFamily.Serif,
                fontSize = 16.sp,
                lineHeight = 23.sp,
                color = Ivory,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(StoicTokens.space9))
            Text(
                text = "— ${quote.author}",
                fontSize = 10.sp,
                color = GoldLight,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (quote.source.isNotBlank()) {
                Spacer(modifier = Modifier.height(StoicTokens.space3))
                Text(
                    text = quote.source,
                    fontSize = 8.sp,
                    lineHeight = 12.sp,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(StoicTokens.space9))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SearchAction(
                    icon = Icons.Outlined.ContentCopy,
                    description = "Copy reflection",
                    onClick = onCopy,
                )
                Spacer(modifier = Modifier.width(StoicTokens.space6))
                SearchAction(
                    icon = Icons.Outlined.Share,
                    description = "Share reflection",
                    onClick = onShare,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "OPEN",
                    fontSize = 8.sp,
                    letterSpacing = 1.2.sp,
                    color = Gold.copy(alpha = 0.8f),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun SearchAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    StoicIconButton(
        onClick = onClick,
        icon = icon,
        contentDescription = description,
        tint = GoldLight.copy(alpha = 0.9f),
        size = 30.dp,
    )
}

private const val MAX_QUERY_LENGTH = 80
private const val MAX_RESULTS = 120
