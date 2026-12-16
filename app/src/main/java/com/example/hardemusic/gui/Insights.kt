package com.example.hardemusic.gui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import com.example.hardemusic.data.*
import com.example.hardemusic.data.AppText as T
import com.example.hardemusic.data.AppText.localized as tr
import com.example.hardemusic.ui.theme.MusicDesign as M
import com.example.hardemusic.viewmodel.MainViewModel
import kotlinx.coroutines.*
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

@Composable
internal fun Heart(model: MainViewModel, song: Song) {
    val favorites by model.listening.favorites.collectAsState()
    val id = song.uri.toString()
    val active = id in favorites
    val pulse = remember(id) { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val tap = feedback(model)
    IconToggleButton(active, {
        tap()
        model.listening.toggle(id)
        if (M.look.transitions) scope.launch {
            pulse.snapTo(.78f)
            pulse.animateTo(1f, keyframes { durationMillis = 290; 1.25f at 130 })
        }
    }) {
        Icon(if (active) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            tr("Favoritos", "Favorites"), Modifier.graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }, tint = if (active) M.Danger else M.Secondary)
    }
}

private fun mixes() = listOf(tr("Favoritos","Favorites"), tr("Más escuchadas","Most played"),
    tr("Redescubre","Rediscover"), T.newSongs, tr("Nunca reproducidas","Never played"),
    tr("Este mes","This month"), tr("Artistas frecuentes","Top artists"), tr("Mezcla diaria","Daily mix"))

@Composable
internal fun MixLinks(open: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        mixes().forEachIndexed { index, label ->
            AssistChip({ open(index) }, { Text(label) }, leadingIcon = {
                Icon(if (index == 0) Icons.Default.Favorite else Icons.Default.AutoAwesome,
                    null, Modifier.size(17.dp), tint = if (index == 0) M.Danger else M.Accent)
            })
        }
    }
}

@Composable
internal fun MixScreen(index: Int, model: MainViewModel, nav: NavHostController) {
    val songs by model.songsList.collectAsState()
    val counts by model.listening.counts.collectAsState()
    val favorites by model.listening.favorites.collectAsState()
    val day = LocalDate.now()
    val mix by produceState<List<Song>?>(null, songs, counts, favorites, index, day) {
        value = withContext(Dispatchers.Default) {
            fun plays(s: Song) = counts[s.uri.toString()]?.plays ?: 0L
            val heard = if (index in listOf(1, 2, 6, 7)) songs.filter { plays(it) > 0 } else emptyList()
            val cutoff = day.minusDays(30).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            when (index) {
                0 -> songs.filter { it.uri.toString() in favorites }
                1 -> heard.sortedByDescending(::plays).take(50)
                2 -> heard.filter { counts.getValue(it.uri.toString()).last < cutoff }
                    .sortedBy { counts.getValue(it.uri.toString()).last }
                3 -> songs.sortedByDescending { it.timestamp }.take(30)
                4 -> songs.filter { plays(it) == 0L }
                5 -> songs.filter { it.timestamp.toLocalDate() in day.withDayOfMonth(1)..day }
                    .sortedByDescending { it.timestamp }
                6 -> {
                    val top = heard.groupBy { it.artist }.entries.sortedByDescending { it.value.sumOf(::plays) }
                        .take(5).map { it.key }.toSet()
                    songs.filter { it.artist in top }.sortedByDescending(::plays)
                }
                else -> {
                    val random = Random(day.toEpochDay())
                    val preferred = heard.sortedByDescending(::plays).take(60).shuffled(random).take(15)
                    (preferred + songs.shuffled(random).take(45)).distinctBy { it.uri }.take(30).shuffled(random)
                }
            }
        }
    }
    val list = mix
    if (list == null) LinearProgressIndicator()
    else SongListView(list, { model.playFrom(it, list, contextType = "ordered") }, model, nav,
        showTitle = mixes()[index])
}

@Composable
internal fun AudioOptions(model: MainViewModel, back: () -> Unit) {
    val sound = model.sound
    var seconds by remember { mutableFloatStateOf(sound.fade.toFloat()) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header(tr("Sonido","Sound"), back)
        SectionLetter(tr("Fundido entre canciones", "Crossfade") + " · " + seconds.toInt() + " s")
        Slider(seconds, { seconds = kotlin.math.round(it) }, valueRange = 0f..12f, steps = 11,
            onValueChangeFinished = { model.options(seconds.toInt(), sound.gapless) })
        Row(Modifier.fillMaxWidth().recordPanel().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Sin pausas","Gapless"), Modifier.weight(1f))
            Switch(sound.gapless && seconds == 0f, { model.options(0, it) }, enabled = seconds == 0f)
        }
        Text(tr("El encadenamiento sin pausas requiere archivos compatibles y crossfade a 0 s.",
            "Gapless requires compatible files and crossfade set to 0 s."), color = M.Secondary)
        SectionLetter(tr("Ecualizador","Equalizer"))
        Options(listOf(tr("Apagado","Off"), "Rock", "Metal", "Pop", "Jazz", tr("Personal","Custom"), "Rap", "Trap"),
            sound.preset, sound::select)
        when {
            sound.unavailable -> Text(tr("Este dispositivo no permite controlar el ecualizador.",
                "Equalizer control is unavailable on this device."), color = M.Secondary)
            sound.frequencies.isEmpty() -> Text(tr("Reproduce una canción para detectar las bandas.",
                "Play a track to detect the available bands."), color = M.Secondary)
            else -> sound.frequencies.forEachIndexed { i, hz ->
                var draft by remember(sound.levels, i) { mutableFloatStateOf(sound.levels[i].toFloat()) }
                Text("$hz Hz   ·   " + "%.1f dB".format(draft / 100f))
                Slider(draft, { draft = it }, valueRange = sound.range.first.toFloat()..sound.range.last.toFloat(),
                    onValueChangeFinished = { sound.adjust(i, draft.toInt()) })
            }
        }
    }
}

@Composable
private fun Header(text: String, back: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, T.backLabel) }
        Text(text, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Options(names: List<String>, value: Int, select: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        names.forEachIndexed { i, title -> FilterChip(i == value, { select(i) }, { Text(title) }) }
    }
}

private fun duration(ms: Long): String {
    val seconds = ms / 1000
    return if (seconds < 60) "$seconds s" else (seconds / 3600).toString() + " h " + seconds / 60 % 60 + " min"
}

@Composable
internal fun Insights(model: MainViewModel, back: () -> Unit) {
    val today = LocalDate.now()
    val periods = listOf(tr("Hoy","Today"), tr("Semana","Week"), tr("Mes","Month"), tr("Año","Year"), tr("Todo","All"))
    var period by rememberSaveable { mutableIntStateOf(2) }
    var offset by rememberSaveable(period) { mutableIntStateOf(0) }
    val window = Period.select(today, period, offset)
    val start = window.from
    val periodLabel = when (period) {
        2 -> start.toString().take(7)
        3 -> start.year.toString()
        else -> periods[period]
    }
    val songs by model.songsList.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val result by produceState<Report?>(null, window, songs) {
        value = null
        val rows = try { model.listening.report(window.previous ?: start, window.until) } catch (_: android.database.SQLException) {
            notifyUser(tr("No se pudieron cargar las estadísticas","Cannot load statistics"))
            emptyList()
        }
        value = withContext(Dispatchers.Default) {
            val genres = buildMap {
                for (song in songs) song.genre?.takeUnless { it.isBlank() || it == "<unknown>" }
                    ?.let { put(song.uri.toString(), it) }
            }
            summarize(rows, window, genres)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
        Header(tr("Tus estadísticas", "Your statistics"), back)
        Options(periods, period) { period = it }
        if (period in 2..3) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            IconButton({ offset++ }, enabled = start.year > 1970) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, T.backLabel)
            }
            Text(periodLabel, style = MaterialTheme.typography.titleMedium)
            IconButton({ offset-- }, enabled = offset > 0) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, tr("Siguiente", "Next"))
            }
        }
        val report = result
        if (report == null) { LibraryLoading(); return@Column }
        val time = duration(report.total)
        val plays = report.plays.toString() + tr(" reproducciones", " plays")
        val streak = tr("Mejor racha · ", "Best streak · ") + report.streak + tr(" días"," days")
        val headings = listOf(T.songsTitle, T.artistsTitle, T.albumsTitle, tr("Géneros", "Genres"),
            tr("Más saltadas con Siguiente", "Most skipped with Next"))
        var month by rememberSaveable(period, offset) { mutableStateOf(minOf(today, window.until.minusDays(1)).withDayOfMonth(1).toString()) }
        val first = LocalDate.parse(month)
        val state = rememberLazyListState()
        LaunchedEffect(window) { state.scrollToItem(0) }
        LazyColumn(state = state, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.fillMaxWidth().recordPanel(active = true).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("HARDMUSIC   /   " + periodLabel.uppercase(), style = MaterialTheme.typography.labelMedium)
                    Text(time, style = MaterialTheme.typography.headlineMedium, color = M.Accent)
                    Text(plays)
                    report.ranks[1].firstOrNull()?.let {
                        Text("01   " + it.first, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    report.bestDay?.let {
                        Text(tr("Día récord  ·  ", "Peak day  ·  ") + it.key + "   /   " + duration(it.value))
                    }
                    report.previous?.let {
                        Text(tr("Mes anterior completo  ·  ", "Previous full month  ·  ") + duration(it) +
                            "  (%+.1f%%)".format((report.total.toDouble() / it - 1) * 100), color = M.Accent)
                    }
                    Text(streak, color = M.Secondary)
                    Text(tr("Una reproducción cuenta a los 5 s o a mitad de pista si es más corta.",
                        "A play counts after 5 s or halfway for shorter tracks."), style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Actividad", "Activity"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton({ month = first.minusMonths(1).toString() },
                        enabled = first > maxOf(start, report.days.keys.minOrNull() ?: today).withDayOfMonth(1)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, T.backLabel)
                    }
                    Text(month.take(7))
                    IconButton({ month = first.plusMonths(1).toString() }, enabled = first.plusMonths(1) < window.until && first.plusMonths(1) <= today) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, tr("Siguiente","Next"))
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    val labels = if (T.language == "Es") "LMXJVSD" else "MTWTFSS"
                    labels.forEach { day -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(day.toString(), color = M.Secondary, style = MaterialTheme.typography.labelSmall)
                    } }
                }
                val peak = report.bestDay?.value ?: 1L
                val paddingDays = first.dayOfWeek.value - 1
                val dates = first.lengthOfMonth()
                repeat((paddingDays + dates + 6) / 7) { week ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { col ->
                            val day = week * 7 + col - paddingDays + 1
                            val ms = if (day in 1..dates) report.days[first.withDayOfMonth(day)] ?: 0 else 0
                            Box(Modifier.weight(1f).padding(2.dp).height(36.dp)
                                .background(if (ms > 0) M.Accent.copy(alpha = .18f + .82f * ms / peak) else M.Panel,
                                    CircleShape), contentAlignment = Alignment.Center) {
                                if (day in 1..dates) Text(day.toString(), color = if (ms > peak / 2) M.Black else M.Primary)
                            }
                        }
                    }
                }
                val max = report.peak
                SectionLetter(tr("Hora más activa", "Busiest hour") + " · " +
                    if (report.total > 0) "%02d:00".format(report.hours.indexOf(max)) else "—")
                Row(Modifier.height(72.dp), verticalAlignment = Alignment.Bottom) {
                    report.hours.forEach { n -> Box(Modifier.weight(1f).padding(horizontal = 2.dp)
                        .height((2 + 68f * n / max).dp).background(M.Accent, CircleShape)) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("00","06","12","18","23").forEach { Text(it, color = M.Secondary) }
                }
            }
            report.ranks.forEachIndexed { i, ranking ->
                if (ranking.isEmpty()) return@forEachIndexed
                item { SectionLetter(headings[i]) }
                items(ranking) { (label, n) ->
                    Row(Modifier.fillMaxWidth().recordPanel().padding(14.dp)) {
                        Text(label, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(n.toString(), color = M.Accent)
                    }
                }
            }
            if (report.total == 0L) item { EmptyLibrary(tr("Sin escuchas en este período", "No listening in this period")) }
            if (period == 4) item { Rediscover(model, songs, today) }
            item {
                Button({
                    val lines = listOf("HardMusic   /   " + periodLabel, time, plays, streak) +
                        headings.take(4).mapIndexedNotNull { i, label -> report.ranks[i].firstOrNull()?.let { label + " · " + it.first } }
                    scope.launch {
                        runCatching { share(context, lines) }.onFailure {
                            notifyUser(tr("No se pudo compartir","Couldn't share"))
                        }
                    }
                }, Modifier.fillMaxWidth(), enabled = report.total > 0) { Text(tr("Compartir tarjeta","Share card")) }
            }
        }
    }
}

@Composable
private fun Rediscover(model: MainViewModel, songs: List<Song>, today: LocalDate) {
    val counts by model.listening.counts.collectAsState()
    val forgotten by produceState(emptyList<Pair<String, List<Song>>>(), songs, counts, today, T.language) {
        value = withContext(Dispatchers.Default) {
            val cutoff = today.minusDays(30).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val played = songs.mapNotNull { track -> counts[track.uri.toString()]?.let { track to it } }
            val tracks = played.filter { it.second.last < cutoff }.sortedByDescending { it.second.plays }.take(5).map { it.first }
            val artists = played.groupBy { it.first.artist }.values.filter { group -> group.all { it.second.last < cutoff } }
                .sortedByDescending { group -> group.sumOf { it.second.plays } }.take(5).map { it.first().first }
            listOf(T.artistsTitle to artists, T.songsTitle to tracks)
        }
    }
    forgotten.forEach { (label, list) ->
        if (list.isNotEmpty()) {
            SectionLetter(label + tr(" · Sin escuchar en 30 días", " · Not played in 30 days"))
            list.forEach { song ->
                Text(if (label == T.artistsTitle) song.artist else song.title + " · " + song.artist,
                    Modifier.fillMaxWidth().clickable { model.playFrom(song) }.padding(12.dp))
            }
        }
    }
}

private suspend fun share(context: Context, lines: List<String>) {
    val bg = M.Black.toArgb()
    val ink = M.Primary.toArgb()
    val accent = M.Accent.toArgb()
    val uri = withContext(Dispatchers.IO) {
        val card = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(card)
        canvas.drawColor(bg)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; alpha = 30 }
        repeat(7) { i -> canvas.drawCircle(1030f, 60f, 65f + 48f * i, glow) }
        glow.alpha = 205
        canvas.drawRoundRect(64f, 305f, 1016f, 311f, 3f, 3f, glow)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        lines.forEachIndexed { i, line ->
            paint.color = if (i < 2) accent else ink
            paint.textSize = if (i == 1) 75f else 43f
            paint.isFakeBoldText = i < 2
            var text = line
            while (paint.measureText(text) > 924 && text.isNotEmpty()) text = text.dropLast(1)
            canvas.drawText(if (line == text) text else "$text…", 64f, 116f + i * 126f, paint)
        }
        val file = File(context.cacheDir, "reports/HardMusic-" + lines.hashCode().toUInt() + ".png")
        file.parentFile?.mkdirs()
        val cutoff = System.currentTimeMillis() - 86400000L
        file.parentFile?.listFiles()?.filter { it.name.startsWith("HardMusic-") && it.extension == "png" &&
            it.lastModified() < cutoff }?.forEach { it.delete() }
        file.outputStream().use { card.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, context.packageName + ".reports", file)
    }
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null))
}
