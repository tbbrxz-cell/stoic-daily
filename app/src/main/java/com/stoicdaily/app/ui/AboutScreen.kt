package com.stoicdaily.app.ui

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stoicdaily.app.MainViewModel
import com.stoicdaily.app.navigation.NavCallback
import com.stoicdaily.app.navigation.Screen
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.GoldLight
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted

@Composable
fun AboutScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
) {
    val context = LocalContext.current
    val quoteCount by viewModel.quoteCount.collectAsStateWithLifecycle()
    val hadithCount by viewModel.hadithCount.collectAsStateWithLifecycle()

    val versionName = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: PackageManager.NameNotFoundException) {
            "1.2.0"
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(StoicSurfaces.base),
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = StoicTokens.space20),
        ) {
            Spacer(modifier = Modifier.height(StoicTokens.space12))

            // Header with drawer button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StoicIconButton(
                    onClick = onOpenDrawer,
                    icon = Icons.Filled.Menu,
                    contentDescription = "Open menu",
                    tint = Gold,
                    size = 44.dp,
                )
                Spacer(modifier = Modifier.width(StoicTokens.space12))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "ABOUT",
                        fontSize = 13.sp,
                        letterSpacing = 2.5.sp,
                        color = Gold,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Reflection for a believing heart",
                        fontSize = 11.sp,
                        color = Muted,
                        letterSpacing = 0.3.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(StoicTokens.space28))

            // App icon and name
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(StoicTokens.shapeMedium)
                        .background(Charcoal.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    BrandMark(size = 36.dp)
                }

                Spacer(modifier = Modifier.height(StoicTokens.space16))

                Text(
                    text = "STOIC DAILY",
                    fontSize = StoicTokens.titleLargeSize,
                    letterSpacing = 1.4.sp,
                    color = Gold,
                    fontWeight = FontWeight.Medium,
                )

                Spacer(modifier = Modifier.height(StoicTokens.space4))

                Text(
                    text = "Version $versionName",
                    fontSize = 11.sp,
                    color = Muted,
                )

                Spacer(modifier = Modifier.height(StoicTokens.space8))

                Text(
                    text = "Reflection for a believing heart",
                    fontSize = 10.5f.sp,
                    color = Muted.copy(alpha = 0.7f),
                )
            }

            Spacer(modifier = Modifier.height(StoicTokens.space32))

            // Stats card
            StoicCard(
                modifier = Modifier.fillMaxWidth(),
                shape = StoicTokens.shapeMedium,
                color = Charcoal.copy(alpha = 0.5f),
            ) {
                Column(
                    modifier = Modifier.padding(StoicTokens.space20),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "LIBRARY",
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = Gold.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(modifier = Modifier.height(StoicTokens.space16))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
                    ) {
                        StatItem(label = "QUOTES", value = String.format(java.util.Locale.US, "%,d", quoteCount))
                        StatItem(label = "HADITHS", value = String.format(java.util.Locale.US, "%,d", hadithCount))
                        StatItem(label = "TOTAL", value = String.format(java.util.Locale.US, "%,d", quoteCount + hadithCount))
                    }
                }
            }

            Spacer(modifier = Modifier.height(StoicTokens.space24))

            // Brand note sections
            StoicSection(
                title = "ABOUT",
                subtitle = "Stoic Daily is a quiet, offline space for daily reflection. It pairs a curated library of Stoic wisdom and authentic hadiths with a customizable home-screen widget, saved collections, a personal journal, and gentle daily reminders. No feeds, no ads, no tracking — everything stays on your device.",
                modifier = Modifier.fillMaxWidth(),
            ) {}

            Spacer(modifier = Modifier.height(StoicTokens.space12))

            StoicSection(
                title = "LIBRARY",
                subtitle = "$quoteCount quotes · $hadithCount hadiths · 15 categories · 8 widget themes · All entries rewritten in plain language.",
                modifier = Modifier.fillMaxWidth(),
            ) {}

            Spacer(modifier = Modifier.height(StoicTokens.space12))

            StoicSection(
                title = "PRIVACY",
                subtitle = "No network calls. No analytics. No accounts. All data is stored locally on your device. The app only requests permissions for exact alarms (rotation), notifications (reminders), and media access (wallpaper/gallery save).",
                modifier = Modifier.fillMaxWidth(),
            ) {}

            Spacer(modifier = Modifier.height(StoicTokens.space24))

            // Version footer
            Text(
                text = "v$versionName",
                fontSize = 9.sp,
                color = Muted.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(StoicTokens.space18))
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(
        modifier = Modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            fontSize = 28.sp,
            fontFamily = FontFamily.Serif,
            color = Gold,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(StoicTokens.space4))
        Text(
            text = label,
            fontSize = 9.sp,
            letterSpacing = 1.2.sp,
            color = Muted,
        )
    }
}

@Composable
private fun VStack(
    modifier: Modifier = Modifier,
    spacing: androidx.compose.ui.unit.Dp = 0.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(spacing),
        content = content,
    )
}
