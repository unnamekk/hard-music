package com.example.hardemusic.gui.screens

import com.example.hardemusic.gui.notifyUser
import com.example.hardemusic.gui.recordPanel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.hardemusic.data.*
import com.example.hardemusic.data.AppText as T
import com.example.hardemusic.data.AppText.localized as tr
import com.example.hardemusic.ui.theme.MusicDesign as M
import com.mpatric.mp3agic.Mp3File
import java.io.File
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.*

@Composable
internal fun ReviewEdits(old: List<Song>, changes: List<Song>, cancel: () -> Unit, save: (EditPlan) -> Unit) {
    var rename by remember { mutableStateOf(false) }
    var backup by remember { mutableStateOf(false) }
    var pattern by remember { mutableStateOf("{artist} - {title}") }
    val plan = EditPlan(if (rename) pattern else "", backup)
    val names = remember(pattern, rename, changes) { if (rename) changes.map { plan.name(it) } else emptyList() }
    val valid = !rename || (pattern.isNotBlank() && names.none { it.substringBeforeLast('.').isBlank() } &&
        names.indices.distinctBy { (changes[it].path?.substringBeforeLast('/') to names[it].lowercase()) }.size == names.size)
    AlertDialog(onDismissRequest = cancel, title = { Text(T.previewLabel) }, text = {
        LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(backup, { backup = it })
                    Text(tr("Copia en Descargas/HardMusic (.bak)", "Backup in Downloads/HardMusic (.bak)"))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(rename, { rename = it })
                    Text(tr("Renombrar archivos", "Rename files"))
                }
                if (rename) {
                    OutlinedTextField(pattern, { pattern = it }, singleLine = true, isError = !valid,
                        label = { Text(tr("Patrón", "Pattern")) })
                    Text("{track} · {artist} · {title} · {album}", style = MaterialTheme.typography.bodySmall)
                    if (!valid) Text(tr("Revisa nombres vacíos o repetidos", "Check empty or duplicate names"), color = M.Danger)
                }
            }
            itemsIndexed(changes) { i, next ->
                val before = old[i]
                HorizontalDivider()
                Text(before.title, style = MaterialTheme.typography.titleSmall)
                val fields = listOf(T.songTitleTitle to (before.title to next.title),
                    T.artistsLabelTitle to (before.artist to next.artist), T.albumLabelTitle to (before.albumName to next.albumName),
                    tr("Artista del álbum","Album artist") to (before.albumArtist to next.albumArtist),
                    tr("Año","Year") to (before.year to next.year), "#" to (before.trackNumber to next.trackNumber))
                fields.forEach { (label, pair) ->
                    if (pair.first != pair.second) Text(label + " · " + (pair.first ?: "—") + " → " + (pair.second ?: "—"))
                }
                if (before.albumArtUri != next.albumArtUri) Text(T.coverTitle + " ✓", color = M.Accent)
                if (rename) Text(names[i], color = M.Accent)
            }
        }
    }, confirmButton = { TextButton({ save(plan) }, enabled = valid) { Text(T.saveButton) } },
        dismissButton = { TextButton(cancel) { Text(T.cancelButton) } })
}

@Composable
internal fun FileDetails(song: Song, applyMatch: (Song) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Song>?>(null) }
    var report by remember(song.uri, T.language) { mutableStateOf<AudioCheck?>(null) }
    val info by produceState("", song.uri) {
        value = withContext(Dispatchers.IO) {
            val reader = MediaExtractor()
            runCatching {
                reader.setDataSource(context, song.uri, null)
                val f = (0 until reader.trackCount).map(reader::getTrackFormat)
                    .first { it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
                val size = context.contentResolver.openAssetFileDescriptor(song.uri, "r")?.use { it.length } ?: -1
                val bitrate = if (f.containsKey(MediaFormat.KEY_BIT_RATE)) f.getInteger(MediaFormat.KEY_BIT_RATE) / 1000L
                    else if (size > 0 && song.durationMs > 0) size * 8 / song.durationMs else 0L
                listOfNotNull(f.getString(MediaFormat.KEY_MIME),
                    if (bitrate > 0) "$bitrate kbps" else null,
                    if (f.containsKey(MediaFormat.KEY_SAMPLE_RATE)) f.getInteger(MediaFormat.KEY_SAMPLE_RATE).toString() + " Hz" else null,
                    if (size > 0) "%.2f MB".format(size / 1e6) else null).joinToString(" · ")
            }.getOrDefault("").also { reader.release() }
        }
    }
    Text(info, color = M.Secondary, style = MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton({
            busy = true
            scope.launch {
                results = runCatching { CoverArtService.metadata(song) }.getOrDefault(emptyList())
                busy = false
            }
        }, Modifier.weight(1f), enabled = !busy) { Text(tr("Buscar datos", "Find tags")) }
        OutlinedButton({
            busy = true
            scope.launch {
                report = withContext(Dispatchers.IO) { verifyAudio(context, song) }
                busy = false
            }
        }, Modifier.weight(1f), enabled = !busy) { Text(tr("Verificar audio", "Check audio")) }
    }
    if (busy) LinearProgressIndicator()
    report?.let { result ->
        val tint = if (result.ok) M.Accent else M.Primary
        Row(Modifier.fillMaxWidth().recordPanel(16.dp).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (result.ok) Icons.Default.CheckCircle else Icons.Default.Info, null, tint = tint)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(result.title, color = tint, style = MaterialTheme.typography.titleSmall)
                Text(result.detail, color = M.Secondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    results?.let { matches ->
        AlertDialog(onDismissRequest = { results = null }, title = { Text("iTunes") }, text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                if (matches.isEmpty()) item { Text(T.noResults) }
                items(matches) { item ->
                    Column(Modifier.fillMaxWidth().clickable { applyMatch(item); results = null }.padding(vertical = 10.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        Text(listOfNotNull(item.artist, item.albumName, item.year).joinToString(" · "), color = M.Secondary)
                    }
                }
            }
        }, confirmButton = { TextButton({ results = null }) { Text(T.cancelButton) } })
    }
}

private fun bytes(context: Context, art: Any): ByteArray? = when (art) {
    is ByteArray -> art
    is Uri -> context.contentResolver.openInputStream(art)?.use { it.readBytes() }
    else -> null
}

private fun square(source: Bitmap, zoom: Float, x: Float, y: Float): Bitmap {
    val side = (minOf(source.width, source.height) / zoom).toInt().coerceAtLeast(1)
    return Bitmap.createBitmap(source, ((source.width - side) * x).toInt(),
        ((source.height - side) * y).toInt(), side, side)
}

@Composable
internal fun CoverTools(art: Any?, update: (Uri) -> Unit) {
    if (art == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember(art) { mutableStateOf(false) }
    val info by produceState("", art) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val data = requireNotNull(bytes(context, art))
                val opt = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(data, 0, data.size, opt)
                if (opt.outWidth <= 0) "" else "${opt.outWidth} × ${opt.outHeight} · ${data.size / 1024} KB"
            }.getOrDefault("")
        }
    }
    if (info.isNotBlank()) TextButton({ open = true }) { Text(tr("Recortar","Crop") + " · " + info) }
    if (!open) return
    val bitmap by produceState<Bitmap?>(null, art) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val data = requireNotNull(bytes(context, art))
                val opt = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(data, 0, data.size, opt)
                opt.inJustDecodeBounds = false
                opt.inSampleSize = 1
                while (maxOf(opt.outWidth, opt.outHeight) / opt.inSampleSize > 2048) opt.inSampleSize *= 2
                BitmapFactory.decodeByteArray(data, 0, data.size, opt)
            }.getOrNull()
        }
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    var x by remember { mutableFloatStateOf(.5f) }
    var y by remember { mutableFloatStateOf(.5f) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = { open = false }, title = { Text(T.coverTitle) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            bitmap?.let { img ->
                val side = minOf(img.width, img.height) / zoom
                Canvas(Modifier.size(210.dp).clipToBounds()) {
                    drawImage(img.asImageBitmap(),
                        srcOffset = androidx.compose.ui.unit.IntOffset(((img.width-side)*x).toInt(), ((img.height-side)*y).toInt()),
                        srcSize = androidx.compose.ui.unit.IntSize(side.toInt().coerceAtLeast(1), side.toInt().coerceAtLeast(1)),
                        dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(),size.height.toInt()))
                }
                Text(tr("Ampliación", "Zoom"))
                Slider(zoom, { zoom = it }, valueRange = 1f..4f)
                Text("↔")
                Slider(x, { x = it })
                Text("↕")
                Slider(y, { y = it })
            }
        }
    }, confirmButton = {
        TextButton({
            val source = bitmap ?: return@TextButton
            busy = true
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val out = ByteArrayOutputStream()
                        check(square(source, zoom, x, y).compress(Bitmap.CompressFormat.JPEG, 94, out))
                        writeBytesToTempImageUri(context, out.toByteArray(), "crop")
                    }
                }.onSuccess { update(it); open = false }.onFailure {
                    notifyUser(T.coverError)
                }
                busy = false
            }
        }, enabled = bitmap != null && !busy) { Text(T.confirmAction) }
    }, dismissButton = { TextButton({ open = false }) { Text(T.cancelButton) } })
}

private data class AudioCheck(val title: String, val detail: String, val ok: Boolean = false)

private fun verifyAudio(context: Context, song: Song): AudioCheck {
    fun unreadable() = AudioCheck(tr("No se pudo leer el archivo", "Unable to read file"),
        tr("Comprueba el acceso y el espacio disponible.", "Check permissions and available space."))
    fun structure() = AudioCheck(tr("Estructura no reconocida", "Unrecognized structure"),
        tr("No se pudieron confirmar las tramas o la duración. El archivo puede ser reproducible.",
            "Frames or duration could not be confirmed. The file may still play."))
    fun duration(ms: Long, label: String): AudioCheck {
        if (ms <= 0) return structure()
        fun time(value: Long) = "%.1f s".format(value / 1000.0)
        if (song.durationMs > 0 && kotlin.math.abs(song.durationMs - ms) >= 3000) {
            return AudioCheck(tr("Las duraciones difieren", "Duration mismatch"),
                tr("Archivo", "File") + ": " + time(ms) + "  ·  Android: " + time(song.durationMs) +
                    tr(". Puede ser una estimación o un dato desactualizado.", ". Estimates or stale metadata can cause this."))
        }
        return AudioCheck(tr("Estructura legible", "Readable structure"), "$label  ·  " + time(ms), true)
    }
    return try {
        when (song.audioExtension(context)) {
            "mp3" -> {
                val file = File.createTempFile("scan_", ".mp3", context.cacheDir)
                try {
                    val stream = context.contentResolver.openInputStream(song.uri) ?: return unreadable()
                    stream.use { src -> file.outputStream().use { src.copyTo(it) } }
                    val mp3 = try { Mp3File(file.absolutePath) } catch (_: Exception) { return structure() }
                    if (mp3.frameCount <= 0) structure()
                    else duration(mp3.lengthInMilliseconds, "MP3 · " + mp3.frameCount + tr(" tramas", " frames"))
                } finally { file.delete() }
            }
            "m4a" -> {
                val ms = Mp3Editor.verifyM4a(context, song)
                val title = tr("M4A compatible con el editor", "Editor supports this M4A")
                if (ms <= 0) AudioCheck(title, tr("Duración no disponible", "Duration unavailable"), true)
                else duration(ms, "M4A").let { if (it.ok) it.copy(title = title) else it.copy(detail = "$title. " + it.detail) }
            }
            else -> AudioCheck(tr("Formato no compatible", "Unsupported format"),
                tr("La verificación admite MP3 y M4A.", "Verification supports MP3 and M4A."))
        }
    } catch (issue: M4aIssue) {
        AudioCheck(tr("Edición no disponible", "Editing unavailable"), T.editIssue(issue))
    } catch (_: Exception) { unreadable() }
}
