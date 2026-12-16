package com.example.hardemusic.gui

import android.graphics.Color as HSV
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.example.hardemusic.data.AppText as T
import com.example.hardemusic.data.AppText.localized as tr
import com.example.hardemusic.ui.theme.*
import com.example.hardemusic.ui.theme.MusicDesign as M
import kotlin.math.*

private fun rgb(value: Int) = Color(value or 0xff000000.toInt())
private fun hex(value: Int) = "#%06X".format(value and 0xffffff)

@Composable
internal fun AppearanceScreen(back: () -> Unit) {
    val context = LocalContext.current
    val look = M.look
    fun save(change: Look) = M.apply(context, change)
    var page by rememberSaveable { mutableIntStateOf(0) }
    var reset by remember { mutableStateOf(false) }
    val pages = listOf(T.palette, tr("Reproductor", "Player"), T.homeLabel,
        tr("Navegación", "Navigation"), tr("Movimiento", "Motion"))
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, T.backLabel) }
            Text(T.appearance, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            IconButton({ reset = true }) { Icon(Icons.Default.RestartAlt, tr("Restablecer", "Reset")) }
        }
        Choices(pages, page) { page = it }
        key(page) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (page) {
                    0 -> ColorSettings(look, ::save)
                    1 -> {
                        SectionLetter(pages[1])
                        Choices(listOf(tr("Clásico", "Classic"), tr("Minimalista", "Minimal"),
                            tr("Vinilo", "Vinyl"), tr("Carátula completa", "Full cover")), look.player) {
                            save(look.copy(player = it))
                        }
                        Toggle(tr("Fondo desenfocado", "Blurred backdrop"), look.blur) { save(look.copy(blur = it)) }
                        SectionLetter(T.coverTitle)
                        Choices(listOf(tr("Cuadrada", "Square"), tr("Redondeada", "Rounded"),
                            tr("Circular", "Circle"), tr("Vinilo", "Vinyl")), look.art) { save(look.copy(art = it)) }
                        SectionLetter(tr("Barra de progreso", "Progress bar"))
                        Choices(listOf(tr("Tradicional", "Classic"), tr("Onda", "Wave"), tr("Línea", "Line")),
                            look.progress) { save(look.copy(progress = it)) }
                    }
                    2 -> Arrange(sections, look.home, listOf(tr("Perfil", "Profile"), tr("Accesos rápidos", "Shortcuts"),
                        T.shuffle, T.suggestions, T.history, T.queueTitle, T.listLabel)) { save(look.copy(home = it)) }
                    3 -> Arrange(tabs, look.nav, listOf(T.homeLabel, T.songsTitle, T.albumsTitle,
                        T.artistsTitle, T.listLabel)) { save(look.copy(nav = it)) }
                    else -> {
                        Toggle(tr("Transiciones entre pantallas", "Screen transitions"), look.transitions) {
                            save(look.copy(transitions = it))
                        }
                        Toggle(tr("Rotación del vinilo", "Spinning vinyl"), look.rotation) { save(look.copy(rotation = it)) }
                        Toggle(tr("Ecualizador animado", "Animated equalizer"), look.equalizer) { save(look.copy(equalizer = it)) }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
    if (reset) AlertDialog(onDismissRequest = { reset = false },
        title = { Text(tr("¿Restablecer toda la apariencia?", "Reset all appearance settings?")) },
        confirmButton = { TextButton({ save(Look()); reset = false }) { Text(T.confirmAction) } },
        dismissButton = { TextButton({ reset = false }) { Text(T.cancelButton) } })
}

@Composable
private fun Choices(labels: List<String>, selected: Int, choose: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, label -> FilterChip(selected == i, { choose(i) }, { Text(label) }) }
    }
}

@Composable
private fun Toggle(title: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().recordPanel().clickable { change(!value) }.padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(value, change)
    }
}

@Composable
private fun Arrange(keys: List<String>, active: List<String>, labels: List<String>, save: (List<String>) -> Unit) {
    Text(tr("Usa las flechas para ordenar. Deja al menos una opción visible.",
        "Use the arrows to reorder. Keep at least one item visible."), color = M.Secondary,
        style = MaterialTheme.typography.bodyMedium)
    (active + (keys - active.toSet())).forEachIndexed { i, id ->
        val visible = i < active.size
        fun move(to: Int) {
            if (to in active.indices) save(active.toMutableList().apply { add(to, removeAt(i)) })
        }
        Row(Modifier.fillMaxWidth().recordPanel(16.dp).padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(labels[keys.indexOf(id)], Modifier.weight(1f), color = if (visible) M.Primary else M.Secondary)
            if (visible) {
                IconButton({ move(i - 1) }, enabled = i > 0) { Icon(Icons.Default.KeyboardArrowUp, tr("Subir", "Up")) }
                IconButton({ move(i + 1) }, enabled = i < active.lastIndex) { Icon(Icons.Default.KeyboardArrowDown, tr("Bajar", "Down")) }
            }
            IconButton({ save(if (visible) active - id else active + id) }, enabled = !visible || active.size > 1) {
                Icon(if (visible) Icons.Default.RemoveCircleOutline else Icons.Default.AddCircleOutline,
                    if (visible) tr("Ocultar", "Hide") else tr("Agregar", "Add"))
            }
        }
    }
}

@Composable
private fun ColorSettings(look: Look, save: (Look) -> Unit) {
    var slot by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(false) }
    fun change(c: Colors) = save(look.copy(colors = c))
    Toggle(tr("Colores de la canción", "Colors from artwork"), look.dynamic) { save(look.copy(dynamic = it)) }
    if (look.dynamic) Text(tr("Tu tema se conserva y se usa cuando falta la carátula.",
        "Your theme is saved and used when artwork is unavailable."), color = M.Secondary)
    SectionLetter(tr("Temas", "Themes"))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        presets.forEach { (name, c) ->
            Column(Modifier.width(116.dp).recordPanel(18.dp, look.colors == c).clickable { change(c) }
                .background(rgb(c.bg)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Album, null, tint = rgb(c.accent))
                    Spacer(Modifier.weight(1f))
                    if (look.colors == c) Icon(Icons.Default.Check, null, tint = rgb(c.ink))
                }
                Text(name, color = rgb(c.ink), style = MaterialTheme.typography.titleSmall)
                Box(Modifier.height(4.dp).fillMaxWidth().background(rgb(c.accent), CircleShape))
            }
        }
    }
    val labels = listOf(T.backgroundTone, T.textTone, T.accentTone)
    Choices(labels, slot) { slot = it }
    val selected = look.colors.values()[slot]
    val choices = if (slot == 0) M.backgrounds else M.inks
    choices.chunked(6).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            row.forEach { value ->
                Box(Modifier.weight(1f).height(46.dp).semantics { contentDescription = hex(value) }
                    .clickable { change(look.colors.change(slot, value)) }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(36.dp).background(rgb(value), CircleShape).border(
                        if (selected == value) 3.dp else 1.dp, if (selected == value) M.Primary else M.Line, CircleShape))
                }
            }
        }
    }
    OutlinedButton({ editing = true }, Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Palette, null)
        Text("  " + tr("Personalizar", "Customize") + "  ·  " + hex(selected))
    }
    val preview = M.manual
    Row(Modifier.fillMaxWidth().recordPanel().background(rgb(preview.bg)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("HardMusic", Modifier.weight(1f), color = rgb(preview.ink), style = MaterialTheme.typography.titleLarge)
        Icon(Icons.Default.PlayCircle, null, Modifier.size(36.dp), tint = rgb(preview.accent))
    }
    if (preview != look.colors) Text(tr("Ajustamos el contraste para mantener el texto legible.",
        "Contrast adjusted to keep text readable."), color = M.Secondary)
    TextButton({ save(look.copy(colors = Look().colors, dynamic = false)) }) { Text(T.restoreColors) }
    if (editing) ColorDialog(labels[slot], selected, { editing = false }) {
        change(look.colors.change(slot, it))
        editing = false
    }
}

@Composable
private fun ColorDialog(title: String, start: Int, close: () -> Unit, save: (Int) -> Unit) {
    var hsv by remember { mutableStateOf(FloatArray(3).also { HSV.colorToHSV(rgb(start).toArgb(), it) }) }
    var code by remember { mutableStateOf(hex(start)) }
    fun set(h: Float, s: Float, v: Float) {
        hsv = floatArrayOf(h, s, v)
        code = hex(HSV.HSVToColor(hsv))
    }
    val parsed = Colors.parse(code)
    AlertDialog(onDismissRequest = close, title = { Text(title) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            val spectrum = remember { Brush.sweepGradient((0..12).map { Color.hsv(it * 30f, 1f, 1f) }) }
            Canvas(Modifier.size(206.dp).padding(8.dp).pointerInput(Unit) {
                fun pick(p: Offset) {
                    val d = p - Offset(size.width / 2f, size.height / 2f)
                    set((atan2(d.y, d.x) * 180f / PI.toFloat() + 360f) % 360f,
                        (d.getDistance() * 2 / min(size.width, size.height)).coerceIn(0f, 1f), hsv[2])
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pick(down.position)
                    drag(down.id) { it.consume(); pick(it.position) }
                }
            }) {
                val r = size.minDimension / 2
                drawCircle(spectrum)
                drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), radius = r))
                drawCircle(Color.Black.copy(alpha = 1 - hsv[2]))
                val angle = hsv[0] * PI.toFloat() / 180
                val marker = center + Offset(cos(angle), sin(angle)) * (hsv[1] * r)
                drawCircle(Color.White, 8.dp.toPx(), marker)
                drawCircle(Color.Black, 6.dp.toPx(), marker)
                drawCircle(Color(HSV.HSVToColor(hsv)), 4.dp.toPx(), marker)
            }
            Text(tr("Brillo", "Brightness"))
            Slider(hsv[2], { set(hsv[0], hsv[1], it) })
            OutlinedTextField(code, { value ->
                code = value.trim().take(8)
                Colors.parse(code)?.let { color -> hsv = FloatArray(3).also { HSV.colorToHSV(rgb(color).toArgb(), it) } }
            }, singleLine = true, label = { Text("HEX · #RRGGBB") }, isError = parsed == null,
                leadingIcon = { Box(Modifier.size(24.dp).background(rgb(parsed ?: start), CircleShape).border(1.dp, M.Line, CircleShape)) })
        }
    }, confirmButton = { TextButton({ parsed?.let(save) }, enabled = parsed != null) { Text(T.saveButton) } },
        dismissButton = { TextButton(close) { Text(T.cancelButton) } })
}
