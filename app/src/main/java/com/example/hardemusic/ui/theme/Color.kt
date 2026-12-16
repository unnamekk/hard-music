package com.example.hardemusic.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp

internal object MusicDesign {
    val backgrounds = listOf(0x090A0C, 0x14171B, 0x0B172B, 0x19132C, 0x28142B, 0x2B131D,
        0x291917, 0x24210F, 0x0E2319, 0x082226, 0x151D23, 0x000000,
        0xFFFFFF, 0xEDF3FC, 0xF3EDFF, 0xFFEFF3, 0xFFF3DC, 0xEBFBF1)
    private val bright = listOf(0xF5F6F8, 0x80BEFF, 0x8FDDFF, 0x79E7DC, 0x89EFAF, 0xC8F084,
        0xFFE787, 0xFFC17C, 0xFFA38B, 0xFF909F, 0xFF9ADA, 0xDAACFF,
        0xB9ADFF, 0x9AAEFF, 0xC6D1DD, 0xF3D4BD, 0xEAC7FC, 0xC2FFFA)
    private val deep = listOf(0x12151A, 0x084C97, 0x005478, 0x005959, 0x12582D, 0x384E06,
        0x604800, 0x853B00, 0x8A3018, 0x981834, 0x890F5C, 0x6A218C,
        0x4B3095, 0x293D91, 0x344354, 0x6A4633, 0x662969, 0x115459)
    private fun rgb(value: Int) = Color(value or 0xFF000000.toInt())
    private const val PREFS = "music_colors"

    var look by mutableStateOf(Look())
        private set
    var sampled by mutableStateOf<Colors?>(null)
    val manual by derivedStateOf { look.colors.readable() }
    val active by derivedStateOf { if (look.dynamic) sampled ?: manual else manual }
    val inks get() = if (Colors.luminance(look.colors.bg) > .179) deep else bright

    fun restore(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val original = Look()
        val bg = backgrounds.getOrNull(p.getInt("bg", 0)) ?: original.colors.bg
        val legacy = if (Colors.luminance(bg) > .179) deep else bright
        fun color(key: String, default: Int) = p.getInt(key, default) and 0xffffff
        fun flag(key: String, default: Boolean = true) = p.getBoolean(key, default)
        fun keys(key: String) = p.getString(key, "").orEmpty().split(',')
        look = Look(
            colors = Colors(color("background", bg), color("text", legacy.getOrNull(p.getInt("ink", 0)) ?: legacy[0]),
                color("highlight", legacy.getOrNull(p.getInt("accent", 1)) ?: legacy[1])),
            dynamic = flag("dynamic", false), blur = flag("blur", false),
            player = p.getInt("player", 0).coerceIn(0, 3), art = p.getInt("art", 1).coerceIn(0, 3),
            progress = p.getInt("progress", 0).coerceIn(0, 2),
            transitions = flag("transitions"), rotation = flag("rotation"), equalizer = flag("equalizer"),
            home = ordered(keys("home"), sections, original.home), nav = ordered(keys("nav"), tabs, tabs)
        )
    }

    fun apply(context: Context, choice: Look) {
        look = choice
        with(choice) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt("background", colors.bg).putInt("text", colors.ink).putInt("highlight", colors.accent)
                .putBoolean("dynamic", dynamic).putBoolean("blur", blur)
                .putInt("player", player).putInt("art", art).putInt("progress", progress)
                .putBoolean("transitions", transitions).putBoolean("rotation", rotation).putBoolean("equalizer", equalizer)
                .putString("home", home.joinToString(",")).putString("nav", nav.joinToString(",")).apply()
        }
    }

    val Black get() = rgb(active.bg)
    val light get() = Black.luminance() > .179f
    val Primary get() = rgb(active.ink)
    val Accent get() = rgb(active.accent)
    val Danger by derivedStateOf { rgb(active.copy(ink = if (light) 0xA20C28 else 0xFF9999).readable().ink) }
    private val neutral get() = if (light) Color.Black else Color.White
    val Secondary get() = lerp(Black, neutral, .68f)
    val Line get() = lerp(Black, neutral, .21f)
    val Panel get() = lerp(Black, neutral, .05f)
    val Raised get() = lerp(Black, neutral, .09f)
    val Active get() = lerp(Black, Accent, .14f)
    val Page get() = Brush.verticalGradient(listOf(if (active.bg == 0) Black else Panel, Black, Black))
    val Surface get() = Brush.linearGradient(listOf(Raised, Panel))
    val Shape = RoundedCornerShape(20.dp)
}
