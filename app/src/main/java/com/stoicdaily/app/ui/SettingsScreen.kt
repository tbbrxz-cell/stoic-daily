package com.stoicdaily.app.ui

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stoicdaily.app.MainViewModel
import com.stoicdaily.app.data.BackupManager
import com.stoicdaily.app.data.ContentMode
import com.stoicdaily.app.data.QuoteCategories
import com.stoicdaily.app.scheduler.NotificationScheduler
import com.stoicdaily.app.scheduler.QuoteScheduler
import com.stoicdaily.app.widget.QuoteWidgetProvider
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import com.stoicdaily.app.widget.WidgetLayout
import com.stoicdaily.app.widget.WidgetTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    onOpenWidgetStudio: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val quote by viewModel.quote.collectAsStateWithLifecycle()
    val quoteCount by viewModel.quoteCount.collectAsStateWithLifecycle()
    val hadithCount by viewModel.hadithCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var exactAllowed by remember { mutableStateOf(QuoteScheduler.canScheduleExactAlarms(context)) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val allowed = QuoteScheduler.canScheduleExactAlarms(context)
        if (allowed != exactAllowed) {
            exactAllowed = allowed
            QuoteScheduler.schedule(context)
            com.stoicdaily.app.scheduler.NotificationScheduler.ensureScheduled(context)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.setNotificationsEnabled(true)
    }

    val scope = rememberCoroutineScope()
    var backupBusy by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupManager.MIME_TYPE),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        backupBusy = true
        backupStatus = null
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val json = BackupManager.export(context)
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("The selected file could not be opened")
                }
            }
            backupBusy = false
            backupStatus = outcome.fold(
                onSuccess = { "Backup saved. Keep the file somewhere safe." },
                onFailure = { "Could not save the backup: ${it.message ?: "unknown error"}" },
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        backupBusy = true
        backupStatus = null
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val json = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: error("The selected file could not be opened")
                    BackupManager.restore(context, json)
                }
            }
            backupBusy = false
            backupStatus = outcome.fold(
                onSuccess = { summary ->
                    viewModel.refreshWidget()
                    when {
                        summary.totalAdded == 0 && summary.collectionsAdded == 0 ->
                            "Nothing new to restore. Your data is already up to date."
                        else -> buildString {
                            append("Restored ")
                            append(summary.journalAdded)
                            append(if (summary.journalAdded == 1) " journal entry" else " journal entries")
                            append(" and ")
                            append(summary.favoritesAdded)
                            append(if (summary.favoritesAdded == 1) " saved reflection" else " saved reflections")
                            if (summary.collectionsAdded > 0) {
                                append(", plus ")
                                append(summary.collectionsAdded)
                                append(if (summary.collectionsAdded == 1) " collection" else " collections")
                            }
                            append(".")
                        }
                    }
                },
                onFailure = { "Could not restore that file: ${it.message ?: "unknown error"}" },
            )
            if (outcome.isSuccess) {
                Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show()
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(StoicTokens.space22),
        ) {
            item { SettingsHeader(onOpenDrawer) }

            item {
                StoicSection(
                    title = "Reading",
                    subtitle = "Show quotations, hadiths, or both in the app and widget.",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8)) {
                        ContentMode.values().forEach { mode ->
                            StoicChip(
                                selected = settings.contentMode == mode,
                                onClick = { viewModel.setContentMode(mode) },
                                label = when (mode) {
                                    ContentMode.BOTH -> "Both"
                                    ContentMode.QUOTES -> "Quotes"
                                    ContentMode.HADITHS -> "Hadiths"
                                },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(StoicTokens.space8))
                    Text(
                        text = "Hadiths are English translations from Sahih al-Bukhari, " +
                            "Sahih Muslim, Riyad as-Salihin, Sunan Abu Dawud, Jami at-Tirmidhi, " +
                            "Sunan an-Nasa'i, Sunan Ibn Majah and Muwatta Malik. Only Sahih " +
                            "or Hasan narrations are included from the Sunan collections.",
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space14))
                    Text(
                        text = "READING TEXT SIZE",
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space8))
                    Row(horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8)) {
                        listOf(0 to "Small", 1 to "Default", 2 to "Large").forEach { (scale, label) ->
                            StoicChip(
                                selected = settings.readingTextScale == scale,
                                onClick = { viewModel.setReadingTextScale(scale) },
                                label = label,
                            )
                        }
                    }
                }
            }

            item {
                StoicSection(
                    title = "Appearance",
                    subtitle = "Choose the mood of your home-screen widget, or design " +
                        "your own card in the studio.",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    WidgetPreview(
                        settings = settings,
                        quote = quote,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space12))
                    StoicCard(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = true) {
                            onOpenWidgetStudio()
                        },
                        shape = StoicTokens.shapeMedium,
                        color = Color.White.copy(alpha = 0.05f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = StoicTokens.space18, vertical = StoicTokens.space14),
                        ) {
                            Spacer(modifier = Modifier.height(StoicTokens.space4))
                            Text(
                                text = "Open Widget Studio",
                                fontSize = 13.sp,
                                color = Ivory,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(modifier = Modifier.height(StoicTokens.space4))
                            Text(
                                text = "Design your own home-screen card",
                                fontSize = 10.5f.sp,
                                color = Muted.copy(alpha = 0.8f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(StoicTokens.space16))
                    Text(
                        text = "PALETTE",
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space8))
                    ThemeSelector(
                        selected = settings.widgetTheme,
                        onSelect = viewModel::setWidgetTheme,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space14))
                    Text(
                        text = "WIDGET LAYOUT",
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space8))
                    Row(horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8)) {
                        WidgetLayout.values().forEach { layout ->
                            StoicChip(
                                selected = settings.widgetLayout == layout,
                                onClick = { viewModel.setWidgetLayout(layout) },
                                label = layout.displayName,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(StoicTokens.space10))
                    Text(
                        text = "Photo background, shade, typeface and type size live in the " +
                            "studio. Tap EDIT on the widget to jump straight there.",
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        color = Muted,
                    )
                }
            }

            item {
                StoicSection(
                    title = "Rotation",
                    subtitle = "Ten minutes by default. Change the rhythm when you need to.",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingToggleRow(
                        title = "Auto-rotate quotes",
                        subtitle = "Rotate while the app is open and through the widget alarm.",
                        checked = settings.autoRotate,
                        onCheckedChange = viewModel::setAutoRotate,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space14))
                    Text(
                        text = "UPDATE EVERY",
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space8))
                    Row(horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8)) {
                        listOf(5, 10, 15, 30, 60).forEach { minutes ->
                            StoicChip(
                                selected = settings.updateIntervalMinutes == minutes,
                                onClick = { viewModel.setUpdateInterval(minutes) },
                                label = "${minutes}m",
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(StoicTokens.space14))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f), thickness = StoicTokens.space1)
                    Spacer(modifier = Modifier.height(StoicTokens.space12))
                    ExactAlarmRow(
                        allowed = exactAllowed,
                        onAllow = { openExactAlarmSettings(context) },
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space8))
                    Text(
                        text = "Android may delay background alarms to save battery. " +
                            "The quote still rotates exactly while this app is open.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Muted,
                    )
                }
            }

            item {
                StoicSection(
                    title = "Categories",
                    subtitle = "Choose the voices you want to hear.",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8),
                        verticalArrangement = Arrangement.spacedBy(StoicTokens.space8),
                    ) {
                        QuoteCategories.forMode(settings.contentMode).forEach { category ->
                            StoicChip(
                                selected = category in settings.selectedCategories,
                                onClick = { viewModel.toggleCategory(category) },
                                label = QuoteCategories.shortName(category),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(StoicTokens.space10))
                    Text(
                        text = if (settings.contentMode == ContentMode.HADITHS) {
                            "The Stoic category returns when quotes are enabled."
                        } else {
                            "At least one category stays selected."
                        },
                        fontSize = 10.sp,
                        color = Muted,
                    )
                }
            }

            item {
                StoicSection(
                    title = "Widget",
                    subtitle = "A quiet quote on your home screen.",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingToggleRow(
                        title = "Background widget updates",
                        subtitle = "Let the widget change on its own through the day.",
                        checked = settings.widgetEnabled,
                        onCheckedChange = viewModel::setWidgetEnabled,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space12))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f), thickness = StoicTokens.space1)
                    Spacer(modifier = Modifier.height(StoicTokens.space10))
                    SettingToggleRow(
                        title = "Show author",
                        subtitle = null,
                        checked = settings.showAuthorOnWidget,
                        onCheckedChange = viewModel::setShowAuthorOnWidget,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space6))
                    SettingToggleRow(
                        title = "Show category",
                        subtitle = null,
                        checked = settings.showCategoryOnWidget,
                        onCheckedChange = viewModel::setShowCategoryOnWidget,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space6))
                    SettingToggleRow(
                        title = "Show Hijri date",
                        subtitle = null,
                        checked = settings.showHijriOnWidget,
                        onCheckedChange = viewModel::setShowHijriOnWidget,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space12))
                    StoicCard(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = true) {
                            viewModel.refreshWidget()
                        },
                        shape = StoicTokens.shapeMedium,
                        color = Color.White.copy(alpha = 0.05f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = StoicTokens.space16, vertical = StoicTokens.space9),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = Gold.copy(alpha = 0.8f),
                                modifier = Modifier.size(StoicTokens.space15),
                            )
                            Spacer(modifier = Modifier.width(StoicTokens.space7))
                            Text(
                                text = "Refresh Widget Now",
                                fontSize = 11.sp,
                                color = Ivory,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(StoicTokens.space10))
                    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }
                    if (appWidgetManager.isRequestPinAppWidgetSupported()) {
                        StoicCard(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = true) {
                                appWidgetManager.requestPinAppWidget(
                                    ComponentName(context, QuoteWidgetProvider::class.java),
                                    null,
                                    null,
                                )
                            },
                            shape = StoicTokens.shapeMedium,
                            color = Color.White.copy(alpha = 0.05f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = StoicTokens.space16, vertical = StoicTokens.space11),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = Gold.copy(alpha = 0.8f),
                                    modifier = Modifier.size(StoicTokens.space16),
                                )
                                Spacer(modifier = Modifier.width(StoicTokens.space7))
                                Text(
                                    text = "Add Widget to Home Screen",
                                    fontSize = 12.5f.sp,
                                    color = Ivory,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(StoicTokens.space10))
                    }
                    Text(
                        text = "Long-press your home screen → Widgets → Stoic Daily. " +
                            "Resize the widget to fit your layout.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Muted,
                    )
                }
            }

            item {
                StoicSection(
                    title = "Notifications",
                    subtitle = "Quiet reminders at the times you choose. Off by default.",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingToggleRow(
                        title = "Daily reflections",
                        subtitle = "Deliver the current reflection at each chosen time.",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { checked ->
                            val needsPermission = checked &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) != PackageManager.PERMISSION_GRANTED
                            if (needsPermission) {
                                notificationPermissionLauncher.launch(
                                    Manifest.permission.POST_NOTIFICATIONS,
                                )
                            } else {
                                viewModel.setNotificationsEnabled(checked)
                            }
                        },
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space14))
                    Text(
                        text = "DELIVERY TIMES",
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space4))
                    Text(
                        text = "Up to eight times a day. Each one re-arms for tomorrow.",
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space10))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8),
                        verticalArrangement = Arrangement.spacedBy(StoicTokens.space8),
                    ) {
                        settings.notificationTimes.forEach { time ->
                            NotificationTimeChip(
                                time = time,
                                onRemove = {
                                    viewModel.setNotificationTimes(
                                        settings.notificationTimes - time,
                                    )
                                },
                            )
                        }
                        if (settings.notificationTimes.size < NotificationScheduler.MAX_TIMES) {
                            StoicCard(
                                modifier = Modifier.fillMaxWidth().clickable(enabled = true) {
                                    val seed = settings.notificationTimes
                                        .lastOrNull()
                                        ?.let { NotificationScheduler.parseTime(it) }
                                    openTimePicker(
                                        context = context,
                                        initialHour = seed?.hour ?: 9,
                                        initialMinute = seed?.minute ?: 0,
                                    ) { picked ->
                                        viewModel.setNotificationTimes(
                                            settings.notificationTimes + picked,
                                        )
                                    }
                                },
                                shape = StoicTokens.shapeMedium,
                                color = Color.White.copy(alpha = 0.05f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = StoicTokens.space12, vertical = StoicTokens.space7),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(StoicTokens.space13),
                                    )
                                    Spacer(modifier = Modifier.width(StoicTokens.space5))
                                    Text(
                                        text = "ADD TIME",
                                        fontSize = 9.sp,
                                        letterSpacing = 0.9.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                    if (settings.notificationTimes.isEmpty()) {
                        Spacer(modifier = Modifier.height(StoicTokens.space8))
                        Text(
                            text = "No time selected yet. Add at least one to receive a reminder.",
                            fontSize = 10.sp,
                            lineHeight = 15.sp,
                            color = Color(0xFFFFB74D),
                        )
                    }
                    Spacer(modifier = Modifier.height(StoicTokens.space14))
                    StoicCard(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = settings.notificationsEnabled) {
                            viewModel.sendTestNotification()
                        },
                        shape = StoicTokens.shapeMedium,
                        color = Color.White.copy(alpha = 0.05f),
                    ) {
                        Text(
                            text = "Send a test",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = StoicTokens.space14, vertical = StoicTokens.space9),
                        )
                    }
                }
            }

            item {
                StoicSection(
                    title = "Journal",
                    subtitle = "Your own reflections join the rotation when you want them to.",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingToggleRow(
                        title = "Include journal in rotation",
                        subtitle = "Mix your entries into the reading screen, widget and reminders.",
                        checked = settings.journalInRotation,
                        onCheckedChange = viewModel::setJournalInRotation,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space8))
                    Text(
                        text = "Journal entries stay on this device. Open My Journal from " +
                            "the reading screen to write, edit or delete them.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Muted,
                    )
                }
            }

            item {
                StoicSection(
                    title = "Backup",
                    subtitle = "Export your journal and saved collections, or merge them " +
                        "back from a file. The bundled library is already on every install.",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(StoicTokens.space8)) {
                        StoicCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = !backupBusy) {
                                    exportLauncher.launch(
                                        "stoic-daily-backup-${LocalDate.now()}.json",
                                    )
                                },
                            shape = StoicTokens.shapeMedium,
                            color = Color.White.copy(alpha = 0.05f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = StoicTokens.space14, vertical = StoicTokens.space9),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FileDownload,
                                    contentDescription = null,
                                    tint = Gold.copy(alpha = 0.8f),
                                    modifier = Modifier.size(StoicTokens.space15),
                                )
                                Spacer(modifier = Modifier.width(StoicTokens.space7))
                                Text(
                                    text = "Export",
                                    fontSize = 11.sp,
                                    color = Ivory,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        StoicCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = !backupBusy) {
                                    importLauncher.launch(
                                        arrayOf(
                                            "application/json",
                                            "text/plain",
                                            "application/octet-stream",
                                        ),
                                    )
                                },
                            shape = StoicTokens.shapeMedium,
                            color = Color.White.copy(alpha = 0.05f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = StoicTokens.space14, vertical = StoicTokens.space9),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FileUpload,
                                    contentDescription = null,
                                    tint = Gold.copy(alpha = 0.8f),
                                    modifier = Modifier.size(StoicTokens.space15),
                                )
                                Spacer(modifier = Modifier.width(StoicTokens.space7))
                                Text(
                                    text = "Restore",
                                    fontSize = 11.sp,
                                    color = Ivory,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        if (backupBusy) {
                            Spacer(modifier = Modifier.width(StoicTokens.space4))
                            CircularProgressIndicator(
                                modifier = Modifier.size(StoicTokens.space18),
                                strokeWidth = 1.6.dp,
                                color = Gold,
                            )
                        }
                    }
                    backupStatus?.let { message ->
                        Spacer(modifier = Modifier.height(StoicTokens.space10))
                        Text(
                            text = message,
                            fontSize = 10.sp,
                            lineHeight = 15.sp,
                            color = if (message.startsWith("Could not")) {
                                Color(0xFFFFB74D)
                            } else {
                                Gold
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(StoicTokens.space10))
                    Text(
                        text = "Restoring merges by id: existing entries win, so an older " +
                            "backup never overwrites newer writing. The file is plain JSON " +
                            "and never leaves the device unless you share it.",
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        color = Muted,
                    )
                }
            }

            item {
                StoicSection(
                    title = "About",
                    subtitle = null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Stoic Daily",
                        fontFamily = FontFamily.Serif,
                        fontSize = 22.sp,
                        color = Ivory,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space4))
                    Text(
                        text = if (quoteCount > 0 || hadithCount > 0) {
                            "$quoteCount quotes · $hadithCount hadiths, stored offline."
                        } else {
                            "Quotes and hadiths, stored offline."
                        },
                        fontSize = 12.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space12))
                    Text(
                        text = "Quotes: Kaggle Quotes Dataset (CC0), Awesome Stoicism, " +
                            "English Historical Quotes (MIT), quotable.io, dwyl, " +
                            "hand-checked additions, and curated excerpts from Viktor E. Frankl, " +
                            "Pierre Hadot, Laozi (James Legge translation), Robert Greene, " +
                            "Don Miguel Ruiz, Marcus Aurelius (George Long translation), " +
                            "Niccolò Machiavelli (W. K. Marriott translation), " +
                            "Sun Tzu (Lionel Giles translation), Friedrich Nietzsche " +
                            "(Helen Zimmern & Thomas Common translations), Seneca " +
                            "(Richard Mott Gummere translation), Albert Camus (Matthew Ward " +
                            "translation), and Osamu Dazai (Donald Keene translation). " +
                            "Hadiths: Sahih al-Bukhari, Sahih Muslim, " +
                            "Riyad as-Salihin, Sunan Abu Dawud, Jami at-Tirmidhi, " +
                            "Sunan an-Nasa'i, Sunan Ibn Majah and Muwatta Malik English " +
                            "translations. Verify religious rulings with a qualified scholar.",
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        color = Muted,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space12))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f), thickness = StoicTokens.space1)
                    Spacer(modifier = Modifier.height(StoicTokens.space8))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { confirmReset = true }) {
                            Text(
                                text = "RESET SETTINGS",
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                                color = Gold,
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "v1.2.0",
                            fontSize = 10.sp,
                            color = Muted,
                        )
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Charcoal,
            title = {
                Text(
                    text = "Reset every setting?",
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    color = Ivory,
                )
            },
            text = {
                Text(
                    text = "Palette, layout, rotation, notifications and the widget " +
                        "photo return to their defaults. Your journal and saved " +
                        "reflections are kept.",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = Muted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        viewModel.resetSettings()
                        backupStatus = null
                        Toast.makeText(context, "Settings reset", Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Text(text = "RESET", color = Gold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(text = "CANCEL", color = Muted, fontSize = 11.sp)
                }
            },
        )
    }
}

@Composable
private fun SettingsHeader(onOpenDrawer: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StoicIconButton(
            onClick = onOpenDrawer,
            icon = Icons.Filled.Menu,
            contentDescription = "Open menu",
            tint = Gold,
            size = 42.dp,
        )
        Spacer(modifier = Modifier.width(StoicTokens.space12))
        Column(Modifier.weight(1f)) {
            Text(
                text = "SETTINGS",
                fontSize = 13.sp,
                letterSpacing = 2.4.sp,
                color = Gold,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Make the practice yours",
                fontSize = 11.sp,
                color = Muted,
            )
        }
    }
}

@Composable
private fun ThemeSelector(
    selected: WidgetTheme,
    onSelect: (WidgetTheme) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(StoicTokens.space12)) {
        WidgetTheme.values().toList().chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(StoicTokens.space9)) {
                row.forEach { theme ->
                    val isSelected = theme == selected
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(StoicTokens.space54)
                                .clip(RoundedCornerShape(StoicTokens.space14))
                                .background(colorResource(theme.surfaceColorRes))
                                .border(
                                    width = if (isSelected) StoicTokens.space2 else StoicTokens.space1,
                                    color = if (isSelected) Gold else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(StoicTokens.space14),
                                )
                                .clickable { onSelect(theme) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Aa",
                                fontFamily = FontFamily.Serif,
                                fontSize = 17.sp,
                                color = colorResource(theme.quoteColorRes),
                            )
                        }
                        Spacer(modifier = Modifier.height(StoicTokens.space5))
                        Text(
                            text = theme.displayName,
                            fontSize = 9.sp,
                            color = if (isSelected) Gold else Muted,
                            maxLines = 1,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                color = Ivory,
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(StoicTokens.space2))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = Muted,
                )
            }
        }
        Spacer(modifier = Modifier.width(StoicTokens.space12))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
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
private fun ExactAlarmRow(
    allowed: Boolean,
    onAllow: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (allowed) Icons.Outlined.Check else Icons.Outlined.Warning,
            contentDescription = null,
            tint = if (allowed) Gold else Color(0xFFFFB74D),
            modifier = Modifier.size(StoicTokens.space16),
        )
        Spacer(modifier = Modifier.width(StoicTokens.space8))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (allowed) "Precise timing allowed" else "Precise timing not allowed",
                fontSize = 12.sp,
                color = Ivory,
            )
            Text(
                text = if (allowed) {
                    "Background updates can fire on schedule."
                } else {
                    "Android may batch or delay widget updates."
                },
                fontSize = 10.sp,
                color = Muted,
            )
        }
        if (!allowed) {
            StoicCard(
                modifier = Modifier.clickable(enabled = true) {
                    onAllow()
                },
                shape = RoundedCornerShape(StoicTokens.space50),
                color = Color.White.copy(alpha = 0.05f),
            ) {
                Text(
                    text = "ALLOW",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = StoicTokens.space12, vertical = StoicTokens.space6),
                )
            }
        }
    }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val packageUri = Uri.parse("package:${context.packageName}")
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
    }
}

@Composable
private fun NotificationTimeChip(
    time: String,
    onRemove: () -> Unit,
) {
    StoicCard(
        modifier = Modifier.clickable(enabled = true) {},
        shape = RoundedCornerShape(StoicTokens.space12),
        color = Gold.copy(alpha = 0.10f),
    ) {
        Row(
            modifier = Modifier.padding(start = StoicTokens.space12, end = StoicTokens.space4, top = StoicTokens.space4, bottom = StoicTokens.space4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatDisplayTime(time),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.width(StoicTokens.space2))
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(StoicTokens.space24),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Remove $time",
                    tint = Gold.copy(alpha = 0.85f),
                    modifier = Modifier.size(StoicTokens.space12),
                )
            }
        }
    }
}

private fun formatDisplayTime(raw: String): String {
    val time = NotificationScheduler.parseTime(raw) ?: return raw
    val hour = time.hour
    val suffix = if (hour < 12) "AM" else "PM"
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(java.util.Locale.US, "%d:%02d %s", displayHour, time.minute, suffix)
}

private fun openTimePicker(
    context: Context,
    initialHour: Int,
    initialMinute: Int,
    onPicked: (String) -> Unit,
) {
    val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
    val dialog = TimePickerDialog(
        context,
        { _, hour, minute ->
            onPicked(NotificationScheduler.formatTime(java.time.LocalTime.of(hour, minute)))
        },
        initialHour,
        initialMinute,
        is24Hour,
    )
    dialog.show()
}
