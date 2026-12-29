package com.stoicdaily.app.ui

import android.widget.Toast
import com.stoicdaily.app.navigation.NavCallback
import com.stoicdaily.app.navigation.Screen
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stoicdaily.app.MainViewModel
import com.stoicdaily.app.data.ContentKind
import com.stoicdaily.app.data.FavoritesRepository
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.data.QuoteCategories
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.GoldLight
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import kotlinx.coroutines.launch

/**
 * Offline saved reflections, grouped into the reader's own collections. The
 * library itself is bundled, so only ids and collection names are persisted.
 */
@Composable
fun SavedScreen(
    viewModel: MainViewModel,
    onOpenDrawer: () -> Unit,
    onNavigate: (Screen, Quote?) -> Unit,
    onBack: () -> Unit = {},
) {
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val assignments by viewModel.favoriteAssignments.collectAsStateWithLifecycle()
    val customCollections by viewModel.customCollections.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val quoteCount by viewModel.quoteCount.collectAsStateWithLifecycle()
    val hadithCount by viewModel.hadithCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCollection by rememberSaveable { mutableStateOf<String?>(null) }
    var pickerQuoteId by rememberSaveable { mutableStateOf<String?>(null) }
    var showManage by rememberSaveable { mutableStateOf(false) }

    val saved = remember(favoriteIds, quoteCount, hadithCount, journalEntries) {
        viewModel.savedQuotes()
    }
    val counts = remember(assignments, saved) {
        val savedIds = saved.mapTo(HashSet()) { it.id }
        assignments.filterKeys { it in savedIds }
            .values
            .groupingBy { it }
            .eachCount()
    }
    val visible = remember(saved, assignments, selectedCollection) {
        val filter = selectedCollection
        if (filter == null) {
            saved
        } else {
            saved.filter { assignments[it.id].orEmpty() == filter }
        }
    }

    LaunchedEffect(customCollections) {
        val filter = selectedCollection
        if (filter != null && filter.isNotEmpty() && filter !in customCollections) {
            selectedCollection = null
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SavedHeader(
                    count = saved.size,
                    onBack = onOpenDrawer,
                    onManageCollections = { showManage = true },
                )
                Spacer(Modifier.height(6.dp))
            }

            if (saved.isNotEmpty()) {
                item {
                    CollectionFilter(
                        collections = customCollections,
                        counts = counts,
                        total = saved.size,
                        uncategorized = counts[""] ?: 0,
                        selected = selectedCollection,
                        onSelect = { selectedCollection = it },
                        onManage = { showManage = true },
                    )
                }
            }

            if (saved.isEmpty()) {
                item { EmptySaved(onBack = onBack) }
            } else if (visible.isEmpty()) {
                item {
                    EmptyCollection(onShowAll = { selectedCollection = null })
                }
            } else {
                items(visible, key = { it.id }) { quote ->
                    SavedCard(
                        quote = quote,
                        collection = assignments[quote.id].orEmpty(),
                        onRemove = { viewModel.removeFavorite(quote.id) },
                        onCopy = { copyQuote(context, quote) },
                        onShare = { shareQuote(context, quote) },
                        onShareImage = {
                            scope.launch {
                                val shared = shareQuoteImage(context, quote)
                                if (!shared) {
                                    Toast.makeText(
                                        context,
                                        "Could not prepare the image",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                        onMove = { pickerQuoteId = quote.id },
                    )
                }
            }
        }
    }

    pickerQuoteId?.let { id ->
        val quote = saved.firstOrNull { it.id == id }
        if (quote != null) {
            CollectionPickerDialog(
                quote = quote,
                current = assignments[id].orEmpty(),
                collections = customCollections,
                onAssign = { collection ->
                    viewModel.assignFavorite(id, collection)
                    pickerQuoteId = null
                },
                onCreateAndAssign = { name ->
                    if (viewModel.createCollection(name)) {
                        viewModel.assignFavorite(id, name)
                        pickerQuoteId = null
                        true
                    } else {
                        false
                    }
                },
                onDismiss = { pickerQuoteId = null },
            )
        } else {
            pickerQuoteId = null
        }
    }

    if (showManage) {
        ManageCollectionsDialog(
            collections = customCollections,
            counts = counts,
            onCreate = viewModel::createCollection,
            onRename = viewModel::renameCollection,
            onDelete = viewModel::deleteCollection,
            onDismiss = { showManage = false },
        )
    }
}

@Composable
private fun SavedHeader(
    count: Int,
    onBack: () -> Unit,
    onManageCollections: () -> Unit,
) {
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
                imageVector = Icons.Filled.Menu,
                contentDescription = "Open menu",
                tint = Gold,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "SAVED",
                fontSize = 13.sp,
                letterSpacing = 2.4.sp,
                color = Gold,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (count == 0) "Keep what speaks to you" else "$count kept offline",
                fontSize = 11.sp,
                color = Muted,
            )
        }
        IconButton(
            onClick = onManageCollections,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
        ) {
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = "Manage collections",
                tint = Gold,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Outlined.FavoriteBorder,
            contentDescription = null,
            tint = Gold.copy(alpha = 0.7f),
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun CollectionFilter(
    collections: List<String>,
    counts: Map<String, Int>,
    total: Int,
    uncategorized: Int,
    selected: String?,
    onSelect: (String?) -> Unit,
    onManage: () -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "COLLECTIONS",
                fontSize = 9.sp,
                letterSpacing = 1.6.sp,
                color = Muted,
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onManage) {
                Text(
                    text = "MANAGE",
                    fontSize = 9.sp,
                    letterSpacing = 1.0.sp,
                    color = Gold,
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollectionChip(
                label = "All",
                count = total,
                selected = selected == null,
                onClick = { onSelect(null) },
            )
            collections.forEach { collection ->
                CollectionChip(
                    label = collection,
                    count = counts[collection] ?: 0,
                    selected = selected == collection,
                    onClick = { onSelect(collection) },
                )
            }
            if (uncategorized > 0) {
                CollectionChip(
                    label = FavoritesRepository.UNCATEGORIZED,
                    count = uncategorized,
                    selected = selected == "",
                    onClick = { onSelect("") },
                )
            }
        }
    }
}

@Composable
private fun CollectionChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = if (selected) Gold else Color.Transparent,
        contentColor = if (selected) Ink else Muted,
        border = BorderStroke(
            1.dp,
            if (selected) Gold else Color.White.copy(alpha = 0.12f),
        ),
    ) {
        Text(
            text = "$label · $count",
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptySaved(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(Gold.copy(alpha = 0.07f))
                .border(1.dp, Gold.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = Gold,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Nothing saved yet",
            fontFamily = FontFamily.Serif,
            fontSize = 24.sp,
            color = Ivory,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Tap the heart on any quote or hadith to keep it here. " +
                "Saved reflections stay on this device and work offline.",
            modifier = Modifier.padding(horizontal = 18.dp),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = Muted,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onBack,
            shape = RoundedCornerShape(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Gold,
                contentColor = Ink,
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 11.dp),
        ) {
            Text(
                text = "BACK TO READING",
                fontSize = 10.sp,
                letterSpacing = 1.1.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun EmptyCollection(onShowAll: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 38.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Folder,
            contentDescription = null,
            tint = Gold.copy(alpha = 0.7f),
            modifier = Modifier.size(30.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "This collection is empty",
            fontFamily = FontFamily.Serif,
            fontSize = 21.sp,
            color = Ivory,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Move a saved reflection here with the folder button on its card.",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = Muted,
        )
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onShowAll) {
            Text(text = "SHOW ALL SAVED", fontSize = 10.sp, letterSpacing = 1.0.sp, color = Gold)
        }
    }
}

@Composable
private fun SavedCard(
    quote: Quote,
    collection: String,
    onRemove: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onShareImage: () -> Unit,
    onMove: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Charcoal.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.16f)),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = buildString {
                        if (quote.personal) append("JOURNAL · ")
                        else if (quote.kind == ContentKind.HADITH) append("HADITH · ")
                        append(QuoteCategories.displayName(quote.primaryCategory).uppercase())
                    },
                    fontSize = 9.sp,
                    letterSpacing = 1.3.sp,
                    color = Gold.copy(alpha = 0.88f),
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Gold.copy(alpha = 0.12f)),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Remove from saved",
                        tint = Gold,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = quote.text,
                fontFamily = FontFamily.Serif,
                fontSize = 17.sp,
                lineHeight = 25.sp,
                color = Ivory,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "— ${quote.author}",
                fontSize = 11.sp,
                color = GoldLight,
                fontWeight = FontWeight.Medium,
            )
            if (quote.source.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = quote.source,
                    fontSize = 9.sp,
                    lineHeight = 13.sp,
                    color = Muted,
                )
            }
            if (collection.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = Gold.copy(alpha = 0.75f),
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = collection,
                        fontSize = 9.sp,
                        color = Gold.copy(alpha = 0.85f),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SavedAction(
                    icon = Icons.Outlined.ContentCopy,
                    description = "Copy reflection",
                    onClick = onCopy,
                )
                SavedAction(
                    icon = Icons.Outlined.Share,
                    description = "Share reflection as text",
                    onClick = onShare,
                )
                SavedAction(
                    icon = Icons.Outlined.Image,
                    description = "Share reflection as image",
                    onClick = onShareImage,
                )
                SavedAction(
                    icon = Icons.Outlined.Folder,
                    description = "Move to collection",
                    onClick = onMove,
                    active = collection.isNotBlank(),
                )
            }
        }
    }
}

@Composable
private fun SavedAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (active) Gold.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f),
            )
            .border(
                1.dp,
                if (active) Gold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.07f),
                CircleShape,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = GoldLight.copy(alpha = 0.9f),
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun CollectionPickerDialog(
    quote: Quote,
    current: String,
    collections: List<String>,
    onAssign: (String) -> Unit,
    onCreateAndAssign: (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun create() {
        val name = newName.trim()
        if (name.isEmpty()) return
        if (!onCreateAndAssign(name)) {
            error = "That name is already used, or you have reached the limit."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Charcoal,
        title = {
            Text(
                text = "Move to collection",
                fontFamily = FontFamily.Serif,
                fontSize = 21.sp,
                color = Ivory,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = quote.text,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = Muted,
                    maxLines = 3,
                )
                Spacer(Modifier.height(12.dp))
                CollectionRow(
                    label = FavoritesRepository.UNCATEGORIZED,
                    selected = current.isEmpty(),
                    onClick = { onAssign("") },
                )
                collections.forEach { collection ->
                    CollectionRow(
                        label = collection,
                        selected = current == collection,
                        onClick = { onAssign(collection) },
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "NEW COLLECTION",
                    fontSize = 9.sp,
                    letterSpacing = 1.3.sp,
                    color = Gold.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(7.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = {
                        newName = it.take(FavoritesRepository.MAX_NAME_LENGTH)
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 14.sp, color = Ivory),
                    placeholder = {
                        Text(
                            text = "e.g. Morning reflection",
                            fontSize = 12.sp,
                            color = Muted.copy(alpha = 0.7f),
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                )
                if (error != null) {
                    Spacer(Modifier.height(5.dp))
                    Text(text = error!!, fontSize = 10.sp, color = Color(0xFFFFB74D))
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = ::create,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold,
                        contentColor = Ink,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = "CREATE & MOVE",
                        fontSize = 9.sp,
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "DONE", color = Gold, fontSize = 11.sp)
            }
        },
    )
}

@Composable
private fun CollectionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Gold.copy(alpha = 0.12f) else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = null,
                tint = if (selected) Gold else Muted,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                fontSize = 13.sp,
                color = if (selected) Gold else Ivory,
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun ManageCollectionsDialog(
    collections: List<String>,
    counts: Map<String, Int>,
    onCreate: (String) -> Boolean,
    onRename: (String, String) -> Boolean,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Charcoal,
            title = {
                Text(
                    text = "Delete “$deleteTarget”?",
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    color = Ivory,
                )
            },
            text = {
                Text(
                    text = "Saved reflections stay saved; they return to Uncategorized.",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = Muted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget?.let(onDelete)
                        deleteTarget = null
                    },
                ) {
                    Text(text = "DELETE", color = Gold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(text = "CANCEL", color = Muted, fontSize = 11.sp)
                }
            },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = Charcoal,
            title = {
                Text(
                    text = if (renameTarget == null) "Collections" else "Rename collection",
                    fontFamily = FontFamily.Serif,
                    fontSize = 21.sp,
                    color = Ivory,
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (renameTarget == null) {
                        if (collections.isEmpty()) {
                            Text(
                                text = "Create a collection to group saved reflections by mood, " +
                                    "practice or season.",
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = Muted,
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                        collections.forEach { collection ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Folder,
                                    contentDescription = null,
                                    tint = Gold.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = collection,
                                        fontSize = 13.sp,
                                        color = Ivory,
                                    )
                                    Text(
                                        text = "${counts[collection] ?: 0} saved",
                                        fontSize = 9.sp,
                                        color = Muted,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        renameTarget = collection
                                        renameText = collection
                                        error = null
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Rename $collection",
                                        tint = Gold,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { deleteTarget = collection },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete $collection",
                                        tint = Muted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "NEW COLLECTION",
                            fontSize = 9.sp,
                            letterSpacing = 1.3.sp,
                            color = Gold.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(7.dp))
                        OutlinedTextField(
                            value = newName,
                            onValueChange = {
                                newName = it.take(FavoritesRepository.MAX_NAME_LENGTH)
                                error = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, color = Ivory),
                            placeholder = {
                                Text(
                                    text = "Collection name",
                                    fontSize = 12.sp,
                                    color = Muted.copy(alpha = 0.7f),
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                        )
                        if (error != null) {
                            Spacer(Modifier.height(5.dp))
                            Text(text = error!!, fontSize = 10.sp, color = Color(0xFFFFB74D))
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val name = newName.trim()
                                if (name.isEmpty()) return@Button
                                if (onCreate(name)) {
                                    newName = ""
                                    error = null
                                } else {
                                    error = "That name is already used, or you have reached the limit."
                                }
                            },
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold,
                                contentColor = Ink,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = "CREATE",
                                fontSize = 9.sp,
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else {
                        Text(
                            text = "Rename “$renameTarget”. Reflections in this collection move with it.",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = Muted,
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = renameText,
                            onValueChange = {
                                renameText = it.take(FavoritesRepository.MAX_NAME_LENGTH)
                                error = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, color = Ivory),
                            shape = RoundedCornerShape(14.dp),
                        )
                        if (error != null) {
                            Spacer(Modifier.height(5.dp))
                            Text(text = error!!, fontSize = 10.sp, color = Color(0xFFFFB74D))
                        }
                    }
                }
            },
            confirmButton = {
                val target = renameTarget
                if (target == null) {
                    TextButton(onClick = onDismiss) {
                        Text(text = "DONE", color = Gold, fontSize = 11.sp)
                    }
                } else {
                    TextButton(
                        onClick = {
                            val clean = renameText.trim()
                            if (clean.isEmpty()) {
                                error = "Give the collection a name."
                            } else if (onRename(target, clean)) {
                                renameTarget = null
                                error = null
                            } else {
                                error = "That name is already used."
                            }
                        },
                    ) {
                        Text(text = "RENAME", color = Gold, fontSize = 11.sp)
                    }
                }
            },
            dismissButton = {
                if (renameTarget != null) {
                    TextButton(
                        onClick = {
                            renameTarget = null
                            error = null
                        },
                    ) {
                        Text(text = "CANCEL", color = Muted, fontSize = 11.sp)
                    }
                }
            },
        )
    }
}
