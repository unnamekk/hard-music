package com.example.hardemusic.gui

import android.os.SystemClock
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.hardemusic.data.AppText.localized as tr
import com.example.hardemusic.ui.theme.MusicDesign as M
import com.example.hardemusic.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
internal fun feedback(model: MainViewModel): () -> Unit {
    val view = LocalView.current
    return { if (model.haptics) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SleepControl(model: MainViewModel) {
    val plan by model.sleep.collectAsState()
    var open by remember { mutableStateOf(false) }
    val tap = feedback(model)
    val label = tr("Temporizador de apagado", "Sleep timer")
    val end = tr("Al terminar esta canción", "End of this song")
    IconButton({ open = true }) {
        Icon(Icons.Default.Bedtime, label,
            tint = if (plan != null) M.Accent else M.Primary)
    }
    if (!open) return
    val remaining by produceState("", plan) {
        val timer = plan ?: return@produceState
        if (timer.atEnd) { value = end; return@produceState }
        while (true) {
            val s = (timer.remaining(SystemClock.elapsedRealtime()) + 999) / 1000
            value = "%d:%02d".format(s / 60, s % 60)
            if (s == 0L) break
            delay(1000)
        }
    }
    var minutes by remember { mutableIntStateOf(plan?.minutes?.takeIf { it > 0 } ?: 30) }
    fun choose(value: Int?) { tap(); model.setSleep(value); open = false }
    ModalBottomSheet(onDismissRequest = { open = false }, containerColor = M.Panel, contentColor = M.Primary,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(label, style = MaterialTheme.typography.titleLarge)
            if (plan != null) Text(remaining, color = M.Accent, style = MaterialTheme.typography.headlineSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 15, 30, 45, 60, 90).forEach { n ->
                    FilterChip(minutes == n, { minutes = n }, { Text("$n min") })
                }
            }
            Slider(minutes.toFloat(), { minutes = it.roundToInt() }, valueRange = 1f..180f, steps = 178)
            Button({ choose(minutes) }, Modifier.fillMaxWidth()) {
                Text(tr("Pausar en ", "Pause in ") + minutes + " min")
            }
            OutlinedButton({ choose(0) }, Modifier.fillMaxWidth()) { Text(end) }
            if (plan != null) TextButton({ choose(null) }, Modifier.fillMaxWidth()) {
                Text(tr("Cancelar temporizador", "Cancel timer"), color = M.Danger)
            }
        }
    }
}

@Composable
internal fun MiniProgress(model: MainViewModel) {
    val duration by model.currentDuration.collectAsState()
    if (duration <= 0) return
    val position by model.currentPosition.collectAsState()
    val song by model.currentSong.collectAsState()
    var pending by remember(song?.uri) { mutableStateOf<Float?>(null) }
    val max = duration.toFloat()
    val value = pending ?: position.toFloat().coerceIn(0f, max)
    Box(Modifier.fillMaxWidth().height(30.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(if (pending == null) 3.dp else 6.dp)
            .background(M.Line, CircleShape)) {
            Box(Modifier.fillMaxWidth(value / max).fillMaxHeight().background(M.Accent, CircleShape))
        }
        Slider(value, { pending = it }, Modifier.fillMaxSize(), valueRange = 0f..max,
            onValueChangeFinished = { pending?.let { model.seekTo(it.toInt()) }; pending = null },
            colors = SliderDefaults.colors(activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent,
                thumbColor = if (pending == null) Color.Transparent else M.Accent))
    }
}

@Composable
internal fun CoverTile(model: Any?, title: String, modifier: Modifier, large: Boolean = false) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (model is android.graphics.Bitmap) {
            Image(model.asImageBitmap(), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            return@Box
        }
        var missing by remember(model) { mutableStateOf(model == null) }
        if (!missing) {
            AsyncImage(model, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
                onError = { missing = true })
        } else {
            val hue = (title.hashCode() and 0xffff) % 360f
            Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color.hsv(hue, .65f, .58f),
                Color.hsv((hue + 54) % 360, .85f, .21f)))), contentAlignment = Alignment.Center) {
                if (large) Vinyl(Modifier.fillMaxSize(.72f))
                Text(title.trim().take(1).uppercase(), color = Color.White,
                    style = if (large) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge)
            }
        }
    }
}
