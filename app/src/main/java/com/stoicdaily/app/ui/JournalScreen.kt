package com.stoicdaily.app.ui

import android.widget.Toast
import com.stoicdaily.app.navigation.NavCallback
import com.stoicdaily.app.navigation.Screen
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.stoicdaily.app.data.JournalEntry
import com.stoicdaily.app.data.JournalRepository
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.GoldLight
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The reader's own reflection library. Entries are stored offline, can be sent
 * straight to the widget, and join the rotation when the switch is on.
 */
@Composable
fun JournalScreen(
    viewModel: MainViewModel,
    onOpenDrawer: () -> Unit,
    onNavigate: (Screen, Quote?) -> Unit,
    onBack: () -> Unit = {},
) {
    val entries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var text by rememberSaveable { mutableStateOf("") }
    var author by rememberSaveable { mutableStateOf("") }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDelete by rememberSaveable { mutableStateOf<String?>(null) }

    fun clearComposer() {
        text = ""
        author = ""
        editingId = null
    }

    fun submit() {
        val clean = text.trim()
        if (clean.isEmpty()) {
            Toast.makeText(context, "Write a reflection first", Toast.LENGTH_SHORT).show()
            return
        }
        val editing = editingId
        if (editing != null) {
            if (viewModel.updateJournalEntry(editing, clean, author)) {
                Toast.makeText(context, "Reflection updated", Toast.LENGTH_SHORT).show()
                clearComposer()
            }
        } else {
            if (viewModel.addJournalEntry(clean, author)) {
                Toast.makeText(context, "Added to your journal", Toast.LENGTH_SHORT).show()
                clearComposer()
            }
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
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                JournalHeader(count = entries.size, onBack = onOpenDrawer)
                Spacer(Modifier.height(4.dp))
            }

            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Charcoal.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, Gold.copy(alpha = 0.18f)),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (editingId == null) "WRITE A REFLECTION" else "EDIT REFLECTION",
                                fontSize = 10.sp,
                                letterSpacing = 1.5.sp,
                                color = Gold,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${text.length}/${JournalRepository.MAX_TEXT_LENGTH}",
                                fontSize = 9.sp,
                                color = if (text.length > JournalRepository.MAX_TEXT_LENGTH - 20) {
                                    Color(0xFFFFB74D)
                                } else {
                                    Muted
                                },
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = text,
                            onValueChange = {
                                text = it.take(JournalRepository.MAX_TEXT_LENGTH)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 7,
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Serif,
                                fontSize = 18.sp,
                                lineHeight = 26.sp,
                                color = Ivory,
                            ),
                            placeholder = {
                                Text(
                                    text = "A line of gratitude, a promise to keep, something you learned…",
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 16.sp,
                                    lineHeight = 24.sp,
                                    color = Muted.copy(alpha = 0.75f),
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = author,
                            onValueChange = {
                                author = it.take(JournalRepository.MAX_AUTHOR_LENGTH)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, color = Ivory),
                            placeholder = {
                                Text(
                                    text = "Your name (optional)",
                                    fontSize = 13.sp,
                                    color = Muted.copy(alpha = 0.75f),
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (editingId != null) {
                                TextButton(onClick = ::clearComposer) {
                                    Text(
                                        text = "CANCEL",
                                        fontSize = 10.sp,
                                        letterSpacing = 1.0.sp,
                                        color = Muted,
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            Button(
                                onClick = ::submit,
                                shape = RoundedCornerShape(50.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Gold,
                                    contentColor = Ink,
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = if (editingId == null) "ADD TO JOURNAL" else "SAVE CHANGES",
                                    fontSize = 10.sp,
                                    letterSpacing = 1.0.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.035f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Include my words in rotation",
                                fontSize = 13.sp,
                                color = Ivory,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Journal entries join the reading screen, widget and notifications.",
                                fontSize = 10.sp,
                                lineHeight = 15.sp,
                                color = Muted,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = settings.journalInRotation,
                            onCheckedChange = viewModel::setJournalInRotation,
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "YOUR ENTRIES",
                        fontSize = 10.sp,
                        letterSpacing = 1.8.sp,
                        color = Gold.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (entries.isEmpty()) "NONE YET" else "${entries.size} KEPT",
                        fontSize = 9.sp,
                        letterSpacing = 1.0.sp,
                        color = Muted,
                    )
                }
            }

            if (entries.isEmpty()) {
                item {
                    EmptyJournal()
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    JournalCard(
                        entry = entry,
                        onShow = {
                            if (viewModel.showJournalNow(entry.id)) {
                                Toast.makeText(
                                    context,
                                    "Reflection is now on the widget",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        onEdit = {
                            text = entry.text
                            author = entry.author
                            editingId = entry.id
                            scope.launch { listState.animateScrollToItem(0) }
                        },
                        onDelete = { pendingDelete = entry.id },
                        onCopy = { copyQuote(context, entry.toQuote()) },
                        onShare = { shareQuote(context, entry.toQuote()) },
                    )
                }
            }
        }
    }

    val deleteEntry = pendingDelete?.let { id -> entries.firstOrNull { it.id == id } }
    if (deleteEntry != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Charcoal,
            title = {
                Text(
                    text = "Delete this reflection?",
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    color = Ivory,
                )
            },
            text = {
                Text(
                    text = deleteEntry.text,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = Muted,
                    maxLines = 6,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteJournalEntry(deleteEntry.id)
                        if (editingId == deleteEntry.id) clearComposer()
                        pendingDelete = null
                    },
                ) {
                    Text(text = "DELETE", color = Gold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(text = "KEEP", color = Muted, fontSize = 11.sp)
                }
            },
        )
    }
}

@Composable
private fun JournalHeader(count: Int, onBack: () -> Unit) {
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
                text = "MY JOURNAL",
                fontSize = 13.sp,
                letterSpacing = 2.4.sp,
                color = Gold,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (count == 0) "Your own words, kept offline" else "$count reflections of your own",
                fontSize = 11.sp,
                color = Muted,
            )
        }
        Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = null,
            tint = Gold.copy(alpha = 0.65f),
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun EmptyJournal() {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Charcoal.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Gold.copy(alpha = 0.08f))
                    .border(1.dp, Gold.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(25.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "The page is yours",
                fontFamily = FontFamily.Serif,
                fontSize = 22.sp,
                color = Ivory,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Write a line you want to remember. Then show it on the widget, " +
                    "share it, or let it return in the rotation.",
                modifier = Modifier.padding(horizontal = 8.dp),
                fontSize = 11.sp,
                lineHeight = 17.sp,
                color = Muted,
            )
        }
    }
}

@Composable
private fun JournalCard(
    entry: JournalEntry,
    onShow: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val date = rememberDate(entry.createdAt)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Charcoal.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.14f)),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "PERSONAL JOURNAL",
                    fontSize = 9.sp,
                    letterSpacing = 1.3.sp,
                    color = Gold.copy(alpha = 0.88f),
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = date.uppercase(Locale.getDefault()),
                    fontSize = 8.sp,
                    letterSpacing = 0.9.sp,
                    color = Muted,
                )
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = entry.text,
                fontFamily = FontFamily.Serif,
                fontSize = 18.sp,
                lineHeight = 27.sp,
                color = Ivory,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "— ${entry.author.ifBlank { "Your journal" }}",
                fontSize = 11.sp,
                color = GoldLight,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onShow,
                    shape = RoundedCornerShape(50.dp),
                    border = BorderStroke(1.dp, Gold.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Widgets,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "SHOW ON WIDGET",
                        fontSize = 8.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.weight(1f))
                JournalAction(
                    icon = Icons.Outlined.ContentCopy,
                    description = "Copy reflection",
                    onClick = onCopy,
                )
                Spacer(Modifier.width(4.dp))
                JournalAction(
                    icon = Icons.Outlined.Share,
                    description = "Share reflection",
                    onClick = onShare,
                )
                Spacer(Modifier.width(4.dp))
                JournalAction(
                    icon = Icons.Outlined.Edit,
                    description = "Edit reflection",
                    onClick = onEdit,
                )
                Spacer(Modifier.width(4.dp))
                JournalAction(
                    icon = Icons.Outlined.DeleteOutline,
                    description = "Delete reflection",
                    onClick = onDelete,
                )
            }
        }
    }
}

@Composable
private fun JournalAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), CircleShape),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = GoldLight.copy(alpha = 0.9f),
            modifier = Modifier.size(14.dp),
        )
    }
}

private fun rememberDate(epochMillis: Long): String = runCatching {
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
}.getOrDefault("")
