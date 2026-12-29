package com.stoicdaily.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stoicdaily.app.data.ContentMode
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.navigation.NavCallback
import com.stoicdaily.app.navigation.Screen
import com.stoicdaily.app.ui.AboutScreen
import com.stoicdaily.app.ui.BrandMark
import com.stoicdaily.app.ui.HomeScreen
import com.stoicdaily.app.ui.JournalScreen
import com.stoicdaily.app.ui.LibraryScreen
import com.stoicdaily.app.ui.SavedScreen
import com.stoicdaily.app.ui.SearchScreen
import com.stoicdaily.app.ui.SettingsScreen
import com.stoicdaily.app.ui.StoicDivider
import com.stoicdaily.app.ui.StoicListItem
import com.stoicdaily.app.ui.StoicSurfaces
import com.stoicdaily.app.ui.StoicTokens
import com.stoicdaily.app.ui.WallpaperScreen
import com.stoicdaily.app.ui.WidgetStudioScreen
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.GoldLight
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import com.stoicdaily.app.ui.theme.StoicDailyTheme
import com.stoicdaily.app.ui.theme.SurfaceDark
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val routeRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        routeRequest.value = consumeRoute(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            StoicDailyTheme {
                val viewModel: MainViewModel = viewModel()
                var showWallpaper by rememberSaveable { mutableStateOf(false) }
                var wallpaperQuote by remember { mutableStateOf<Quote?>(null) }
                var selectedScreen by rememberSaveable { mutableStateOf<Screen>(Screen.HOME) }
                var drawerOpen by remember { mutableStateOf(false) }
                val drawerProgress = animateFloatAsState(targetValue = if (drawerOpen) 1f else 0f, animationSpec = spring(dampingRatio = 0.75f))

                fun navigate(screen: Screen, quote: Quote? = null) {
                    selectedScreen = screen
                    showWallpaper = false
                    drawerOpen = false
                    if (screen == Screen.WALLPAPER_STUDIO) {
                        wallpaperQuote = quote
                        showWallpaper = true
                    }
                }

                val navigateCallback: NavCallback = { screen, quote ->
                    navigate(screen, quote)
                }

                LaunchedEffect(routeRequest.value) {
                    val route = routeRequest.value ?: return@LaunchedEffect
                    routeRequest.value = null
                    when (route) {
                        ROUTE_STUDIO -> navigate(Screen.WIDGET_STUDIO)
                        ROUTE_JOURNAL -> navigate(Screen.JOURNAL)
                        ROUTE_WALLPAPER -> navigate(Screen.WALLPAPER_STUDIO)
                        ROUTE_SAVED -> navigate(Screen.SAVED)
                        ROUTE_SEARCH -> navigate(Screen.SEARCH)
                    }
                }

                BackHandler(enabled = showWallpaper) {
                    showWallpaper = false
                    wallpaperQuote = null
                    selectedScreen = Screen.HOME
                }
                BackHandler(enabled = drawerOpen) {
                    drawerOpen = false
                }
                BackHandler(
                    enabled = !showWallpaper && !drawerOpen && selectedScreen != Screen.HOME,
                ) {
                    selectedScreen = Screen.HOME
                }

                val scope = rememberCoroutineScope()
                val haptics = LocalHapticFeedback.current

                val onDrawerItemClick: (Screen) -> Unit = { screen ->
                    scope.launch {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        navigate(screen)
                    }
                }

                Box(Modifier.fillMaxSize()) {
                    // Content layer — drawn first so the drawer sits on top.
                    when {
                        showWallpaper -> WallpaperScreen(
                            viewModel = viewModel,
                            initialQuote = wallpaperQuote,
                            onBack = {
                                showWallpaper = false
                                wallpaperQuote = null
                                selectedScreen = Screen.HOME
                            },
                        )
                        else -> Crossfade(
                            targetState = selectedScreen,
                            animationSpec = tween(durationMillis = 220),
                            label = "screen",
                        ) { screen ->
                            ScreenContent(
                                screen = screen,
                                viewModel = viewModel,
                                onOpenDrawer = { drawerOpen = true },
                                onNavigate = navigateCallback,
                            )
                        }
                    }

                    // Drawer layer — drawn on top of the content.
                    if (drawerOpen) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Ink.copy(alpha = 0.6f * drawerProgress.value))
                                .clickable(
                                    onClick = { drawerOpen = false },
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                ),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            NavigationDrawer(
                                selectedScreen = selectedScreen,
                                onItemClick = onDrawerItemClick,
                                onDrawerClose = { drawerOpen = false },
                                viewModel = viewModel,
                                progress = drawerProgress.value,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeRoute(intent)?.let { routeRequest.value = it }
    }

    private fun consumeRoute(intent: Intent?): String? {
        if (intent == null) return null
        val route = when {
            intent.hasFlag(EXTRA_OPEN_WIDGET_STUDIO) -> ROUTE_STUDIO
            intent.hasFlag(EXTRA_OPEN_JOURNAL) -> ROUTE_JOURNAL
            intent.hasFlag(EXTRA_OPEN_WALLPAPER) -> ROUTE_WALLPAPER
            intent.hasFlag(EXTRA_OPEN_SAVED) -> ROUTE_SAVED
            intent.hasFlag(EXTRA_OPEN_SEARCH) -> ROUTE_SEARCH
            else -> null
        }
        if (route != null) {
            intent.removeExtra(EXTRA_OPEN_WIDGET_STUDIO)
            intent.removeExtra(EXTRA_OPEN_JOURNAL)
            intent.removeExtra(EXTRA_OPEN_WALLPAPER)
            intent.removeExtra(EXTRA_OPEN_SAVED)
            intent.removeExtra(EXTRA_OPEN_SEARCH)
        }
        return route
    }

    private fun Intent.hasFlag(name: String): Boolean =
        getBooleanExtra(name, false) || getStringExtra(name) == "true"

    companion object {
        const val EXTRA_OPEN_WIDGET_STUDIO = "com.stoicdaily.app.OPEN_WIDGET_STUDIO"
        const val EXTRA_OPEN_JOURNAL = "com.stoicdaily.app.OPEN_JOURNAL"
        const val EXTRA_OPEN_WALLPAPER = "com.stoicdaily.app.OPEN_WALLPAPER"
        const val EXTRA_OPEN_SAVED = "com.stoicdaily.app.OPEN_SAVED"
        const val EXTRA_OPEN_SEARCH = "com.stoicdaily.app.OPEN_SEARCH"

        private const val ROUTE_STUDIO = "studio"
        private const val ROUTE_JOURNAL = "journal"
        private const val ROUTE_WALLPAPER = "wallpaper"
        private const val ROUTE_SAVED = "saved"
        private const val ROUTE_SEARCH = "search"
    }
}

@Composable
private fun NavigationDrawer(
    selectedScreen: Screen,
    onItemClick: (Screen) -> Unit,
    onDrawerClose: () -> Unit,
    viewModel: MainViewModel,
    progress: Float,
) {
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()

    val drawerWidth = 300.dp

    Box(
        modifier = Modifier
            .width(drawerWidth)
            .fillMaxHeight()
            .background(Charcoal.copy(alpha = 0.98f))
            .border(BorderStroke(StoicTokens.space1, Color.White.copy(alpha = 0.06f)), shape = StoicTokens.shapeXLarge)
            .graphicsLayer {
                translationX = -drawerWidth.toPx() * (1 - progress)
            },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(StoicTokens.space16)
                    .height(140.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    BrandMark(size = 32.dp)
                    Spacer(Modifier.width(StoicTokens.space14))
                    Column {
                        Text(
                            text = "STOIC DAILY",
                            fontSize = StoicTokens.titleMediumSize,
                            letterSpacing = 2.5.sp,
                            color = Gold,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Reflection for a believing heart",
                            fontSize = 10.sp,
                            color = Muted,
                            letterSpacing = 0.2.sp,
                        )
                        Spacer(modifier = Modifier.height(StoicTokens.space8))
                        Text(
                            text = "${favoriteIds.size} saved  •  ${journalEntries.size} journal",
                            fontSize = StoicTokens.captionSize,
                            color = Muted.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            StoicDivider(
                modifier = Modifier.padding(horizontal = StoicTokens.space12),
                color = Color.White.copy(alpha = 0.08f),
                thickness = StoicTokens.space1,
            )

            Column(modifier = Modifier.padding(vertical = StoicTokens.space8)) {
                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.HOME) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "Home",
                    onClick = { onItemClick(Screen.HOME); onDrawerClose() },
                    enabled = true,
                )

                DrawerSectionHeader("Library")

                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Outlined.Article,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.LIBRARY_QUOTES) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "Quotes",
                    onClick = { onItemClick(Screen.LIBRARY_QUOTES); onDrawerClose() },
                    enabled = true,
                )

                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Outlined.Book,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.LIBRARY_HADITHS) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "Hadiths",
                    onClick = { onItemClick(Screen.LIBRARY_HADITHS); onDrawerClose() },
                    enabled = true,
                )

                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.SAVED) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "Saved",
                    trailing = {
                        if (favoriteIds.size > 0) {
                            Text(
                                text = favoriteIds.size.toString(),
                                fontSize = StoicTokens.captionSize,
                                color = Ink,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = StoicTokens.space6, vertical = StoicTokens.space2)
                                    .background(Gold, shape = StoicTokens.shapeFull),
                            )
                        }
                    },
                    onClick = { onItemClick(Screen.SAVED); onDrawerClose() },
                    enabled = true,
                )

                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.JOURNAL) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "Journal",
                    trailing = {
                        if (journalEntries.size > 0) {
                            Text(
                                text = journalEntries.size.toString(),
                                fontSize = StoicTokens.captionSize,
                                color = Ink,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = StoicTokens.space6, vertical = StoicTokens.space2)
                                    .background(GoldLight, shape = StoicTokens.shapeFull),
                            )
                        }
                    },
                    onClick = { onItemClick(Screen.JOURNAL); onDrawerClose() },
                    enabled = true,
                )

                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.SEARCH) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "Search",
                    onClick = { onItemClick(Screen.SEARCH); onDrawerClose() },
                    enabled = true,
                )

                DrawerSectionHeader("Studio")

                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.WALLPAPER_STUDIO) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "Wallpaper Studio",
                    onClick = { onItemClick(Screen.WALLPAPER_STUDIO); onDrawerClose() },
                    enabled = true,
                )

                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.WIDGET_STUDIO) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "Widget Studio",
                    onClick = { onItemClick(Screen.WIDGET_STUDIO); onDrawerClose() },
                    enabled = true,
                )

                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.SETTINGS) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "Settings",
                    onClick = { onItemClick(Screen.SETTINGS); onDrawerClose() },
                    enabled = true,
                )

                StoicListItem(
                    leading = {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = if (selectedScreen == Screen.ABOUT) Gold else Ivory,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    title = "About",
                    onClick = { onItemClick(Screen.ABOUT); onDrawerClose() },
                    enabled = true,
                )
            }
        }
    }
}

@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title.uppercase(java.util.Locale.getDefault()),
        fontSize = StoicTokens.overlineSize,
        letterSpacing = StoicTokens.overlineLetterSpacing,
        color = Gold.copy(alpha = 0.6f),
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = StoicTokens.space20, vertical = StoicTokens.space4),
    )
}

@Composable
private fun ScreenContent(
    screen: Screen,
    viewModel: MainViewModel,
    onOpenDrawer: () -> Unit,
    onNavigate: NavCallback,
) {
    when (screen) {
        Screen.HOME -> HomeScreen(
            viewModel = viewModel,
            onOpenDrawer = onOpenDrawer,
            onOpenSettings = { onNavigate(Screen.SETTINGS, null) },
            onOpenSaved = { onNavigate(Screen.SAVED, null) },
            onOpenJournal = { onNavigate(Screen.JOURNAL, null) },
            onOpenSearch = { onNavigate(Screen.SEARCH, null) },
            onOpenWallpaper = { quote -> onNavigate(Screen.WALLPAPER_STUDIO, quote) },
        )
        Screen.LIBRARY_QUOTES -> LibraryScreen(
            viewModel = viewModel,
            initialMode = ContentMode.QUOTES,
            onOpenDrawer = onOpenDrawer,
            onNavigate = onNavigate,
        )
        Screen.LIBRARY_HADITHS -> LibraryScreen(
            viewModel = viewModel,
            initialMode = ContentMode.HADITHS,
            onOpenDrawer = onOpenDrawer,
            onNavigate = onNavigate,
        )
        Screen.SAVED -> SavedScreen(
            viewModel = viewModel,
            onOpenDrawer = onOpenDrawer,
            onNavigate = onNavigate,
            onBack = { onNavigate(Screen.HOME, null) },
        )
        Screen.JOURNAL -> JournalScreen(
            viewModel = viewModel,
            onOpenDrawer = onOpenDrawer,
            onNavigate = onNavigate,
            onBack = { onNavigate(Screen.HOME, null) },
        )
        Screen.SEARCH -> SearchScreen(
            viewModel = viewModel,
            onOpenDrawer = onOpenDrawer,
            onNavigate = onNavigate,
            onBack = { onNavigate(Screen.HOME, null) },
            onOpenQuote = { quote ->
                viewModel.showQuote(quote)
                onNavigate(Screen.HOME, null)
            },
        )
        Screen.WALLPAPER_STUDIO -> WallpaperScreen(
            viewModel = viewModel,
            initialQuote = null,
            onBack = { onNavigate(Screen.HOME, null) },
            onOpenDrawer = onOpenDrawer,
        )
        Screen.WIDGET_STUDIO -> WidgetStudioScreen(
            viewModel = viewModel,
            onBack = { onNavigate(Screen.HOME, null) },
            onOpenDrawer = onOpenDrawer,
        )
        Screen.SETTINGS -> SettingsScreen(
            viewModel = viewModel,
            onBack = { onNavigate(Screen.HOME, null) },
            onOpenWidgetStudio = { onNavigate(Screen.WIDGET_STUDIO, null) },
            onOpenDrawer = onOpenDrawer,
        )
        Screen.ABOUT -> AboutScreen(
            viewModel = viewModel,
            onBack = { onNavigate(Screen.HOME, null) },
            onOpenDrawer = onOpenDrawer,
        )
    }
}