package com.stoicdaily.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.expandVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import com.stoicdaily.app.ui.theme.Charcoal
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.GoldLight
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import com.stoicdaily.app.ui.theme.SurfaceDark

/** ------------------------------------------------------------
 *  DESIGN TOKENS — the single source of truth for the app's look.
 * ------------------------------------------------------------ */

object StoicTokens {
    // --- Spacing (8dp base grid) ---
    val space1 = 1.dp
    val space2 = 2.dp
    val space3 = 3.dp
    val space4 = 4.dp
    val space5 = 5.dp
    val space6 = 6.dp
    val space7 = 7.dp
    val space8 = 8.dp
    val space9 = 9.dp
    val space10 = 10.dp
    val space11 = 11.dp
    val space12 = 12.dp
    val space13 = 13.dp
    val space14 = 14.dp
    val space15 = 15.dp
    val space16 = 16.dp
    val space18 = 18.dp
    val space19 = 19.dp
    val space20 = 20.dp
    val space22 = 22.dp
    val space24 = 24.dp
    val space26 = 26.dp
    val space28 = 28.dp
    val space30 = 30.dp
    val space32 = 32.dp
    val space34 = 34.dp
    val space36 = 36.dp
    val space38 = 38.dp
    val space40 = 40.dp
    val space42 = 42.dp
    val space44 = 44.dp
    val space46 = 46.dp
    val space48 = 48.dp
    val space50 = 50.dp
    val space52 = 52.dp
    val space54 = 54.dp
    val space56 = 56.dp
    val space58 = 58.dp
    val space60 = 60.dp
    val space62 = 62.dp
    val space64 = 64.dp
    val space66 = 66.dp
    val space68 = 68.dp
    val space70 = 70.dp
    val space72 = 72.dp
    val space84 = 84.dp
    val space96 = 96.dp
    val space120 = 120.dp

    // --- Shapes ---
    val shapeSmall = RoundedCornerShape(8.dp)
    val shapeMedium = RoundedCornerShape(14.dp)
    val shapeLarge = RoundedCornerShape(20.dp)
    val shapeXLarge = RoundedCornerShape(28.dp)
    val shapeFull = CircleShape

    // --- Typography ---
    val fontSerif = FontFamily.Serif
    val fontSans = FontFamily.Default

    val displayLargeSize = 32.sp
    val displayLargeWeight = FontWeight.Light

    val titleLargeSize = 20.sp
    val titleLargeWeight = FontWeight.SemiBold

    val titleMediumSize = 16.sp
    val titleMediumWeight = FontWeight.Medium

    val bodyLargeSize = 16.sp
    val bodyLargeWeight = FontWeight.Normal

    val bodyMediumSize = 14.sp
    val bodyMediumWeight = FontWeight.Normal

    val labelLargeSize = 13.sp
    val labelLargeWeight = FontWeight.Medium

    val labelMediumSize = 11.sp
    val labelMediumWeight = FontWeight.Medium

    val captionSize = 10.sp
    val captionWeight = FontWeight.Normal

    val overlineSize = 9.sp
    val overlineWeight = FontWeight.Medium
    val overlineLetterSpacing = 1.6.sp

    // --- Motion ---
    val durationFast = 150
    val durationNormal = 220
    val durationSlow = 350
    val easingSlow = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1f)
    val easingExpressive = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1f)
}

/** Surface colors — single source of truth, aligned with Theme.kt. */
object StoicSurfaces {
    val base = Ink
    val surface = Charcoal
    val surfaceRaised = SurfaceDark
    val onSurface = Ivory
    val onSurfaceVariant = Muted
    val onSurfaceEmphasis = Color(0xFFE7DFCF)
    val border = Color.White.copy(alpha = 0.06f)
    val borderStrong = Color.White.copy(alpha = 0.12f)
    val primary = Gold
    val primaryLight = GoldLight
    val onPrimary = Ink
}

/** Reusable premium building blocks. */
@Composable
fun StoicCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = StoicTokens.shapeLarge,
    color: Color = StoicSurfaces.surface,
    borderColor: Color = StoicSurfaces.border,
    borderWidth: Dp = StoicTokens.space4,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .background(color, shape = shape)
            .let { mod ->
                if (borderWidth.value > 0f) mod.border(BorderStroke(borderWidth, borderColor), shape = shape)
                else mod
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun StoicDivider(
    modifier: Modifier = Modifier,
    color: Color = StoicSurfaces.border,
    thickness: Dp = StoicTokens.space4,
) {
    HorizontalDivider(
        modifier = modifier,
        color = color,
        thickness = thickness,
    )
}

@Composable
fun StoicSection(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier) {
        Text(
            text = title.uppercase(),
            fontSize = StoicTokens.overlineSize,
            fontWeight = StoicTokens.overlineWeight,
            letterSpacing = StoicTokens.overlineLetterSpacing,
            color = StoicSurfaces.onSurfaceVariant.copy(alpha = 0.8f),
            fontFamily = StoicTokens.fontSans,
            modifier = Modifier.fillMaxWidth(),
        )
        subtitle?.let {
            Spacer(modifier = Modifier.height(StoicTokens.space6))
            Text(
                text = it,
                fontSize = StoicTokens.bodyMediumSize,
                fontWeight = StoicTokens.captionWeight,
                color = StoicSurfaces.onSurfaceVariant.copy(alpha = 0.75f),
                lineHeight = 20.sp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(StoicTokens.space12))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopStart,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = StoicTokens.shapeLarge,
                color = StoicSurfaces.surfaceRaised,
            ) {
                Column(
                    modifier = Modifier.padding(StoicTokens.space20),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun StoicListItem(
    leading: @Composable (() -> Unit)? = null,
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val isInteractive = onClick != null
    Box(
        modifier = modifier
            .fillMaxWidth()
            .requiredHeight(56.dp)
            .let { if (isInteractive) it.clickable(enabled = enabled) { onClick?.invoke() } else it }
            .background(
                if (!enabled) Color.Transparent
                else Color.White.copy(alpha = 0.02f),
                shape = StoicTokens.shapeLarge,
            )
            .semantics {
                contentDescription = title
                if (subtitle != null) contentDescription = "$title. $subtitle"
                if (isInteractive) {
                    role = androidx.compose.ui.semantics.Role.Button
                    stateDescription = if (enabled) "Press to open $title" else "$title, disabled"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = StoicTokens.space16, vertical = StoicTokens.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Spacer(modifier = Modifier.width(StoicTokens.space12))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = StoicTokens.bodyLargeSize,
                    fontWeight = StoicTokens.bodyLargeWeight,
                    color = if (enabled) StoicSurfaces.onSurface else StoicSurfaces.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 1,
                )
                subtitle?.let {
                    Spacer(modifier = Modifier.height(StoicTokens.space4))
                    Text(
                        text = it,
                        fontSize = StoicTokens.captionSize,
                        fontWeight = StoicTokens.captionWeight,
                        color = StoicSurfaces.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.width(StoicTokens.space8))
            trailing?.invoke()
        }
    }
}

@Composable
fun StoicIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String? = null,
    tint: Color = StoicSurfaces.onSurfaceVariant,
    size: Dp = StoicTokens.space24,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clickable(enabled = enabled) {
                onClick()
            }
            .background(
                if (enabled) Color.White.copy(alpha = 0.03f) else Color.Transparent,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size.minus(6.dp)),
        )
    }
}

@Composable
fun StoicPrimaryButton(
    onClick: () -> Unit,
    label: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) {
                onClick()
            }
            .background(
                if (enabled) StoicSurfaces.primary else StoicSurfaces.borderStrong.copy(alpha = 0.25f),
                shape = StoicTokens.shapeLarge,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StoicTokens.space20, vertical = StoicTokens.space14),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = StoicSurfaces.onSurface,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(StoicTokens.space8))
            }
            Text(
                text = label,
                fontSize = StoicTokens.labelLargeSize,
                fontWeight = StoicTokens.labelLargeWeight,
                color = StoicSurfaces.onSurface,
                letterSpacing = 0.4.sp,
                fontFamily = StoicTokens.fontSans,
            )
        }
    }
}

@Composable
fun StoicOutlinedButton(
    onClick: () -> Unit,
    label: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) {
                onClick()
            }
            .border(
                border = BorderStroke(
                    StoicTokens.space4,
                    if (enabled) StoicSurfaces.primary else StoicSurfaces.border.copy(alpha = 0.5f),
                ),
                shape = StoicTokens.shapeLarge,
            )
            .background(
                Color.Transparent,
                shape = StoicTokens.shapeLarge,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StoicTokens.space20, vertical = StoicTokens.space12),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = if (enabled) StoicSurfaces.primary else StoicSurfaces.border.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(StoicTokens.space8))
            }
            Text(
                text = label,
                fontSize = StoicTokens.labelLargeSize,
                fontWeight = StoicTokens.labelLargeWeight,
                color = if (enabled) StoicSurfaces.primary else StoicSurfaces.border.copy(alpha = 0.5f),
                letterSpacing = 0.4.sp,
                fontFamily = StoicTokens.fontSans,
            )
        }
    }
}

@Composable
fun StoicTextButton(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .clickable(enabled = enabled) {
                onClick()
            }
            .background(
                Color.Transparent,
                shape = StoicTokens.shapeMedium,
            ),
    ) {
        Text(
            text = label,
            fontSize = StoicTokens.labelMediumSize,
            fontWeight = StoicTokens.labelMediumWeight,
            color = if (enabled) StoicSurfaces.primary else StoicSurfaces.border.copy(alpha = 0.5f),
            letterSpacing = 0.6.sp,
            fontFamily = StoicTokens.fontSans,
            modifier = Modifier.padding(horizontal = StoicTokens.space8, vertical = StoicTokens.space6),
        )
    }
}

@Composable
fun StoicChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clickable {
                onClick()
            }
            .background(
                if (selected) StoicSurfaces.primary else Color.Transparent,
                shape = StoicTokens.shapeFull,
            )
            .let { mod ->
                if (selected) mod else mod.border(BorderStroke(StoicTokens.space4, StoicSurfaces.border), shape = StoicTokens.shapeFull)
            },
    ) {
        Text(
            text = label,
            fontSize = StoicTokens.labelMediumSize,
            fontWeight = StoicTokens.labelMediumWeight,
            color = if (selected) StoicSurfaces.onSurface else StoicSurfaces.onSurfaceVariant,
            letterSpacing = 0.4.sp,
            fontFamily = StoicTokens.fontSans,
            modifier = Modifier.padding(horizontal = StoicTokens.space14, vertical = StoicTokens.space8),
        )
    }
}

@Composable
fun StoicEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = StoicTokens.space40),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(StoicTokens.shapeFull)
                .background(StoicSurfaces.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = StoicSurfaces.primary,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(modifier = Modifier.height(StoicTokens.space24))
        Text(
            text = title,
            fontSize = StoicTokens.titleLargeSize,
            fontWeight = StoicTokens.titleLargeWeight,
            color = StoicSurfaces.onSurface,
            textAlign = TextAlign.Center,
        )
        subtitle?.let {
            Spacer(modifier = Modifier.height(StoicTokens.space12))
            Text(
                text = it,
                fontSize = StoicTokens.bodyMediumSize,
                fontWeight = StoicTokens.captionWeight,
                color = StoicSurfaces.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
            )
        }
    }
}

/** Brand mark: the Stoic Daily arch (column + arch) with a focus dot beneath. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val boxPx = with(LocalDensity.current) { size.toPx() }
    Canvas(modifier = modifier.size(size)) {
        val s = boxPx / 108f
        val path = Path().apply {
            moveTo(32f * s, 72f * s)
            lineTo(32f * s, 38f * s)
            cubicTo(30f * s, 30f * s, 40f * s, 22f * s, 48f * s, 22f * s)
            lineTo(60f * s, 22f * s)
            cubicTo(68f * s, 22f * s, 76f * s, 30f * s, 76f * s, 38f * s)
            lineTo(76f * s, 72f * s)
        }
        drawPath(
            path = path,
            color = StoicSurfaces.primary,
            style = Stroke(
                width = 4f * s,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
        drawCircle(
            color = StoicSurfaces.primary,
            radius = 6f * s,
            center = Offset(54f * s, 82f * s),
        )
    }
}

/** Pressed state wrapper: subtle scale-down on touch for tactile feedback. */
@Composable
fun StoicPressed(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 60),
    )

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(enabled = enabled) {
                if (enabled) {
                    isPressed = true
                    onClick()
                    isPressed = false
                }
            },
    ) {
        content()
    }
}

/** Entrance animation: fades content in with a slight upward drift. */
@Composable
fun StoicFadeIn(
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    content: @Composable () -> Unit,
) {
    val fadeAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(
            durationMillis = StoicTokens.durationNormal,
            delayMillis = delayMillis,
            easing = StoicTokens.easingSlow,
        ),
    )
    val slideOffset by animateFloatAsState(
        targetValue = 0f,
        animationSpec = tween(
            durationMillis = StoicTokens.durationNormal,
            delayMillis = delayMillis,
            easing = StoicTokens.easingSlow,
        ),
    )

    Box(
        modifier = modifier
            .graphicsLayer { translationY = slideOffset; alpha = fadeAlpha },
    ) {
        content()
    }
}

/** Staggered list item animation helper. Returns per-index delay. */
fun StoicStaggerDelay(index: Int, baseDelay: Int = 0): Int {
    return baseDelay + (index * 40)
}
