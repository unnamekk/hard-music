package com.example.hardemusic.gui

import androidx.compose.animation.Crossfade
import android.graphics.Bitmap
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hardemusic.data.AppText
import com.example.hardemusic.ui.theme.Colors
import com.example.hardemusic.ui.theme.MusicDesign as M
import com.example.hardemusic.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

@Composable
internal fun WaitForContent(ready: Boolean, back: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        if (ready) Text(AppText.unavailable) else CircularProgressIndicator()
        TextButton(back) { Text(AppText.backLabel) }
    }
}

@Composable
internal fun FollowArtwork(model: MainViewModel) {
    if (!M.look.dynamic) return
    val image by model.artwork.collectAsState()
    DisposableEffect(Unit) { onDispose { M.sampled = null } }
    LaunchedEffect(image) {
        val cover = image?.image
        M.sampled = if (cover == null) null else withContext(Dispatchers.Default) {
            Colors.fromArt(cover.pixels(40))
        }
    }
}

private fun Bitmap.pixels(side: Int) = IntArray(side * side).also {
    Bitmap.createScaledBitmap(this, side, side, true).getPixels(it, 0, side, 0, 0, side, side)
}

// Small separable box blur, including devices without RenderEffect.
private fun backdrop(cover: Bitmap): ImageBitmap {
    val side = 48
    var src = cover.pixels(side)
    var dst = IntArray(src.size)
    repeat(4) { pass ->
        for (y in 0 until side) for (x in 0 until side) {
            var r = 0
            var g = 0
            var b = 0
            for (k in -3..3) {
                val i = if (pass % 2 == 0) y * side + (x + k).coerceIn(0, side - 1)
                    else (y + k).coerceIn(0, side - 1) * side + x
                val c = src[i]
                r += c shr 16 and 255
                g += c shr 8 and 255
                b += c and 255
            }
            dst[y * side + x] = android.graphics.Color.rgb(r / 7, g / 7, b / 7)
        }
        val temp = src
        src = dst
        dst = temp
    }
    return Bitmap.createBitmap(src, side, side, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
internal fun BoxScope.PlayerBackdrop(cover: Bitmap?) {
    val tone by androidx.compose.animation.animateColorAsState(M.Accent,
        tween(if (M.look.transitions) 420 else 0), label = "player glow")
    if (!M.look.blur) {
        if (M.look.dynamic) Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            listOf(tone.copy(alpha = .14f), Color.Transparent))))
        return
    }
    val image by produceState<ImageBitmap?>(null, cover) {
        value = cover?.let { withContext(Dispatchers.Default) { backdrop(it) } }
    }
    Crossfade(image, Modifier.matchParentSize(), animationSpec = tween(if (M.look.transitions) 420 else 0),
        label = "artwork background") { bitmap ->
        if (bitmap != null) {
            Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                listOf(M.Black.copy(alpha = .78f), M.Black.copy(alpha = .48f), M.Black.copy(alpha = .96f)))))
        }
    }
}

@Composable
internal fun cycle(enabled: Boolean, millis: Int): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "playback").animateFloat(0f, 1f,
        infiniteRepeatable(tween(millis, easing = LinearEasing)), label = "phase")
}

@Composable
internal fun PlayerCover(cover: MainViewModel.Cover?, playing: Boolean, maxHeight: androidx.compose.ui.unit.Dp) {
    val style = M.look.player
    val vinyl = style == 2 || (style != 3 && M.look.art == 3)
    val spin = cycle(playing && vinyl && M.look.rotation, 16000)
    val side = when (style) {
        1 -> (maxHeight * .24f).coerceIn(92.dp, 190.dp)
        3 -> 510.dp
        else -> (maxHeight * .46f).coerceIn(154.dp, 440.dp)
    }
    val shape = when {
        vinyl -> Modifier.clip(CircleShape)
        style == 3 -> Modifier.clipToBounds()
        else -> Modifier.artwork(22.dp)
    }
    Box(Modifier.fillMaxWidth().padding(vertical = if (style == 1) 20.dp else 8.dp),
        contentAlignment = if (style == 1) Alignment.CenterStart else Alignment.Center) {
        Box(Modifier.widthIn(max = side).fillMaxWidth().aspectRatio(1f)
            .graphicsLayer { rotationZ = spin.value * 360f }.then(shape), contentAlignment = Alignment.Center) {
            if (vinyl) Vinyl(Modifier.fillMaxSize())
            val frame = if (vinyl) Modifier.fillMaxSize(.54f).clip(CircleShape) else Modifier.fillMaxSize()
            Crossfade(cover, frame, animationSpec = tween(if (M.look.transitions) 300 else 0),
                label = "cover") { frameArt ->
                if (frameArt != null) CoverTile(frameArt.image, frameArt.title, Modifier.fillMaxSize(), large = !vinyl)
            }
            if (vinyl) Box(Modifier.size(10.dp).background(Color.Black, CircleShape).border(1.dp, Color.White, CircleShape))
        }
    }
}

private fun time(ms: Int): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return (seconds / 60).toString() + ":" + (seconds % 60).toString().padStart(2, '0')
}

@Composable
internal fun SongProgress(model: MainViewModel) {
    val position by model.currentPosition.collectAsState()
    val duration by model.currentDuration.collectAsState()
    val song by model.currentSong.collectAsState()
    var dragging by remember(song?.uri) { mutableStateOf<Float?>(null) }
    val range = duration.coerceAtLeast(1).toFloat()
    val value = dragging ?: position.toFloat().coerceIn(0f, range)
    val style = M.look.progress
    val accent = M.Accent
    val inactive = M.Line
    val track = if (style == 0) accent else Color.Transparent
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (style != 0) Canvas(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(36.dp)) {
            val end = size.width * value / range
            if (style == 2) {
                drawLine(inactive, Offset(0f, center.y), Offset(size.width, center.y), 2.dp.toPx())
                drawLine(accent, Offset(0f, center.y), Offset(end, center.y), 2.dp.toPx())
            } else {
                val count = (size.width / 4.dp.toPx()).toInt().coerceAtLeast(1)
                repeat(count) { i ->
                    val x = (i + .5f) * size.width / count
                    val h = center.y * (.18f + .75f * abs(sin(i * .43f) * cos(i * .118f)))
                    drawLine(if (x <= end) accent else inactive, Offset(x, center.y - h),
                        Offset(x, center.y + h), 2.dp.toPx(), StrokeCap.Round)
                }
            }
            drawCircle(accent, 5.dp.toPx(), Offset(end, center.y))
        }
        Slider(value, { dragging = it }, Modifier.fillMaxWidth(), enabled = duration > 0,
            valueRange = 0f..range, onValueChangeFinished = {
                dragging?.let { model.seekTo(it.toInt()) }
                dragging = null
            }, colors = SliderDefaults.colors(thumbColor = track, activeTrackColor = track,
                inactiveTrackColor = if (style == 0) inactive else Color.Transparent))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(time(value.toInt()), color = M.Primary, fontSize = 12.sp)
        Text(time(duration), color = M.Primary, fontSize = 12.sp)
    }
}
