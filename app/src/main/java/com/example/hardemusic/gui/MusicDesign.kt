package com.example.hardemusic.gui

import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.material3.MaterialTheme
import com.example.hardemusic.ui.theme.MusicDesign
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.example.hardemusic.data.AppText
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sin

internal fun Modifier.recordPanel(radius: Dp = 20.dp, active: Boolean = false): Modifier {
    val shape = RoundedCornerShape(radius)
    val stroke = if (active) MusicDesign.Accent else MusicDesign.Line
    val base = clip(shape).border(1.dp, stroke, shape)
    return if (active) base.background(MusicDesign.Active) else base.background(MusicDesign.Surface)
}

internal fun Modifier.artwork(radius: Dp = 12.dp): Modifier {
    val art = MusicDesign.look.art
    val shape = when (art) {
        0 -> RoundedCornerShape(0.dp)
        1 -> RoundedCornerShape(radius)
        else -> CircleShape
    }
    val frame = clip(shape).background(MusicDesign.Raised).border(1.dp, MusicDesign.Line, shape)
    if (art != 3) return frame
    return frame.drawWithCache {
        val grooves = Brush.sweepGradient(listOf(Color.Black, Color.DarkGray, Color.Black, Color.DarkGray, Color.Black))
        onDrawWithContent {
            drawCircle(grooves)
            val radiusPx = size.minDimension / 2
            repeat(6) { drawCircle(Color.White.copy(alpha = .14f), radiusPx * (.62f + it * .065f), style = Stroke(1f)) }
            scale(.58f) { this@onDrawWithContent.drawContent() }
            drawCircle(Color.Black, radiusPx * .055f)
        }
    }
}

@Composable
internal fun SoundWave(modifier: Modifier, tint: Color = MusicDesign.Secondary, playing: Boolean = false) {
    val phase = cycle(playing && MusicDesign.look.equalizer, 1250)
    Canvas(modifier) {
        val step = size.width / 37f
        repeat(37) { index ->
            val x = (index + .5f) * step
            val falloff = 1f - abs(index - 18) / 19f
            val length = size.height * (.06f + .43f * falloff * abs(sin(index * 1.93f + phase.value * 6.283185f)))
            drawLine(tint, Offset(x, center.y - length), Offset(x, center.y + length),
                step * .48f, StrokeCap.Round)
        }
    }
}

@Composable
internal fun Vinyl(modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension * .495f
        val dark = Color(0xFF08090B)
        val silver = Color(0xFF62666D)
        val reflection = Brush.sweepGradient(listOf(dark, dark, silver, dark, dark, dark, silver, dark, dark), center)
        drawCircle(reflection, r)
        drawCircle(Color(0xFF80848D), r, style = Stroke(1.dp.toPx()))
        repeat(28) { i ->
            val groove = r * (.33f + .023f * i)
            drawCircle(Color.Black.copy(alpha = .52f), groove, style = Stroke(r * .009f))
            drawArc(Color.White.copy(alpha = if (i % 4 == 0) .48f else .19f),
                (i * 53 % 360).toFloat(), 18f + i % 6 * 6f, false,
                center - Offset(groove, groove), androidx.compose.ui.geometry.Size(groove * 2, groove * 2),
                style = Stroke(r * .005f))
        }
        drawCircle(dark, r * .315f)
        drawCircle(Color(0xFFA6AAB2), r * .31f, style = Stroke(1.dp.toPx()))
        drawCircle(Color.White, r * .04f)
        drawCircle(dark, r * .023f)
    }
}

@Composable
internal fun TransportControls(
    model: com.example.hardemusic.viewmodel.MainViewModel,
    playing: Boolean,
    compact: Boolean = false
) {
    val tap = feedback(model)
    val scale = if (compact) 24.dp else 34.dp
    androidx.compose.material3.IconButton(onClick = { tap(); model.playPrevious() }) {
        Icon(Icons.Default.SkipPrevious, AppText.previousHint,
            Modifier.size(scale), MusicDesign.Primary)
    }
    androidx.compose.material3.IconButton(
        onClick = { tap(); model.togglePlayPause() },
        modifier = Modifier.size(if (compact) 44.dp else 66.dp)
    ) {
        Box(Modifier.fillMaxSize().background(MusicDesign.Primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                if (playing) AppText.pause else AppText.play, Modifier.size(if (compact) 26.dp else 38.dp), MusicDesign.Black)
        }
    }
    androidx.compose.material3.IconButton(onClick = { tap(); model.playNext() }) {
        Icon(Icons.Default.SkipNext, AppText.next,
            Modifier.size(scale), MusicDesign.Primary)
    }
}

@Composable
internal fun SectionLetter(letter: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(letter, color = MusicDesign.Accent, style = MaterialTheme.typography.titleMedium)
        androidx.compose.material3.HorizontalDivider(Modifier.weight(1f), color = MusicDesign.Line)
    }
}

@Composable
internal fun TrackText(title: String, artist: String, modifier: Modifier = Modifier, active: Boolean = false) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            color = if (active) MusicDesign.Accent else MusicDesign.Primary, style = MaterialTheme.typography.titleSmall)
        Text(artist, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            color = MusicDesign.Secondary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun EmptyLibrary(message: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp).recordPanel().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(84.dp).background(MusicDesign.Active, CircleShape), contentAlignment = Alignment.Center) {
            Vinyl(Modifier.size(60.dp))
        }
        Text(message, color = MusicDesign.Secondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
internal fun LibraryLoading() {
    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(AppText.loadingPlaceholder, style = MaterialTheme.typography.titleSmall, color = MusicDesign.Secondary)
        androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
        repeat(3) { row ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(46.dp).artwork())
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(.75f - row * .1f).height(12.dp).background(MusicDesign.Raised, CircleShape))
                    Box(Modifier.fillMaxWidth(.38f).height(8.dp).background(MusicDesign.Panel, CircleShape))
                }
            }
        }
    }
}
