package com.stoicdaily.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stoicdaily.app.ui.theme.Gold
import com.stoicdaily.app.ui.theme.Ink
import com.stoicdaily.app.ui.theme.Ivory
import com.stoicdaily.app.ui.theme.Muted
import androidx.compose.foundation.gestures.detectTransformGestures

/**
 * Pinch-and-drag crop screen. The crop frame is exactly the widget aspect
 * ratio, and the exported bitmap keeps transparent rounded corners so the
 * widget's border stays clean over any launcher wallpaper.
 */
@Composable
fun CropWallpaperScreen(
    source: Bitmap,
    onCancel: () -> Unit,
    onApply: (Bitmap) -> Unit,
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var frameSize by remember { mutableStateOf(IntSize.Zero) }

    BackHandler(onBack = onCancel)

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF121214), Ink, Color(0xFF08080A)),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Cancel",
                        tint = Gold,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "ADJUST PHOTO",
                        fontSize = 13.sp,
                        letterSpacing = 2.2.sp,
                        color = Gold,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Pinch to zoom · drag to reposition",
                        fontSize = 11.sp,
                        color = Muted,
                    )
                }
                TextButton(onClick = onCancel) {
                    Text(
                        text = "CANCEL",
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp,
                        color = Muted,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black)
                        .border(
                            1.dp,
                            Gold.copy(alpha = 0.55f),
                            RoundedCornerShape(22.dp),
                        )
                        .onSizeChanged { frameSize = it }
                        .pointerInput(source) {
                            detectTransformGestures { centroid, pan, gestureZoom, _ ->
                                val oldZoom = zoom
                                val newZoom = (oldZoom * gestureZoom).coerceIn(1f, 5f)
                                val focus = centroid - Offset(size.width / 2f, size.height / 2f)
                                val factor = newZoom / oldZoom
                                val next = focus - (focus - offset) * factor + pan
                                zoom = newZoom
                                offset = clampOffset(next, size, newZoom)
                            }
                        },
                ) {
                    Image(
                        bitmap = source.asImageBitmap(),
                        contentDescription = "Selected photo",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = offset.x
                                translationY = offset.y
                            },
                        contentScale = ContentScale.Crop,
                    )

                    // Rule-of-thirds guides for a composed crop.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.16f), Color.Transparent),
                                ),
                            ),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 1.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        repeat(2) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(Color.White.copy(alpha = 0.16f)),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 1.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        repeat(2) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.16f)),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "4 : 3 WIDGET CROP",
                            fontSize = 8.sp,
                            letterSpacing = 1.4.sp,
                            color = Color.White.copy(alpha = 0.86f),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ZOOM",
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        color = Muted,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${(zoom * 100).toInt()}%",
                        fontSize = 11.sp,
                        color = Gold,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            zoom = 1f
                            offset = Offset.Zero
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CenterFocusStrong,
                            contentDescription = "Reset crop",
                            tint = Muted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Slider(
                    value = zoom,
                    onValueChange = {
                        zoom = it
                        offset = clampOffset(offset, frameSize, it)
                    },
                    valueRange = 1f..5f,
                    colors = SliderDefaults.colors(
                        thumbColor = Gold,
                        activeTrackColor = Gold,
                        inactiveTrackColor = Color.White.copy(alpha = 0.12f),
                    ),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "The widget uses the centre of this frame. " +
                        "Bright photos look best with a higher shade in the studio.",
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    color = Muted,
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (frameSize.width > 0 && frameSize.height > 0) {
                            onApply(renderCrop(source, zoom, offset, frameSize))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold,
                        contentColor = Ink,
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp),
                ) {
                    Text(
                        text = "USE THIS CROP",
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private fun clampOffset(candidate: Offset, frame: IntSize, zoom: Float): Offset {
    if (frame.width <= 0 || frame.height <= 0) return Offset.Zero
    val maxX = frame.width * (zoom - 1f) / 2f
    val maxY = frame.height * (zoom - 1f) / 2f
    return Offset(
        candidate.x.coerceIn(-maxX, maxX),
        candidate.y.coerceIn(-maxY, maxY),
    )
}

private fun renderCrop(
    source: Bitmap,
    zoom: Float,
    offset: Offset,
    frame: IntSize,
): Bitmap {
    val outWidth = 1080
    val outHeight = 810
    val output = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val radius = outHeight * 0.09f
    val clip = Path().apply {
        addRoundRect(
            RectF(0f, 0f, outWidth.toFloat(), outHeight.toFloat()),
            radius,
            radius,
            Path.Direction.CW,
        )
    }
    canvas.clipPath(clip)

    val base = maxOf(
        outWidth / source.width.toFloat(),
        outHeight / source.height.toFloat(),
    )
    val scale = base * zoom
    val drawWidth = source.width * scale
    val drawHeight = source.height * scale
    val ratioX = outWidth / frame.width.toFloat()
    val ratioY = outHeight / frame.height.toFloat()
    val left = (outWidth - drawWidth) / 2f + offset.x * ratioX
    val top = (outHeight - drawHeight) / 2f + offset.y * ratioY

    canvas.drawBitmap(
        source,
        null,
        RectF(left, top, left + drawWidth, top + drawHeight),
        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
    )
    return output
}

