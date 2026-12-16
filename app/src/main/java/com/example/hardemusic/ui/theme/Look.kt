package com.example.hardemusic.ui.theme

import kotlin.math.pow

internal data class Colors(val bg: Int, val ink: Int, val accent: Int) {
    fun values() = listOf(bg, ink, accent)
    fun change(slot: Int, value: Int) = when (slot) {
        0 -> copy(bg = value)
        1 -> copy(ink = value)
        else -> copy(accent = value)
    }

    fun readable(): Colors {
        val base = luminance(bg)
        val neutral = if (base > .179) 0 else 0xffffff
        fun check(value: Int, ratio: Double): Int {
            fun passes(c: Int): Boolean {
                val l = luminance(c)
                return (maxOf(base, l) + .05) / (minOf(base, l) + .05) >= ratio
            }
            if (passes(value)) return value
            for (n in 1..10) {
                fun channel(i: Int) = (((value shr i and 255) * (10 - n) + (neutral shr i and 255) * n) / 10) shl i
                val c = channel(16) or channel(8) or channel(0)
                if (passes(c)) return c
            }
            return neutral
        }
        return Colors(bg, check(ink, 4.5), check(accent, 4.5))
    }

    companion object {
        fun luminance(rgb: Int): Double {
            fun channel(i: Int): Double {
                val v = (rgb shr i and 255) / 255.0
                return if (v <= .04045) v / 12.92 else ((v + .055) / 1.055).pow(2.4)
            }
            return .2126 * channel(16) + .7152 * channel(8) + .0722 * channel(0)
        }

        fun parse(value: String) = value.trim().removePrefix("#")
            .takeIf { it.length == 6 && it.all { ch -> ch.digitToIntOrNull(16) != null } }?.toInt(16)

        // Group nearby RGB values so compression noise doesn't split one dominant color.
        fun fromArt(pixels: IntArray): Colors? {
            val bins = IntArray(512)
            var best = -1
            fun bin(c: Int) = ((c shr 15) and 448) or ((c shr 10) and 56) or ((c shr 5) and 7)
            for (c in pixels) {
                if (c ushr 24 < 128) continue
                val key = bin(c)
                val r = c shr 16 and 255
                val g = c shr 8 and 255
                val b = c and 255
                bins[key] += 36 + maxOf(r,g,b) - minOf(r,g,b)
                if (best < 0 || bins[key] > bins[best]) best = key
            }
            if (best < 0) return null
            var n = 0
            var r = 0
            var g = 0
            var b = 0
            for (c in pixels) if (c ushr 24 >= 128 && bin(c) == best) {
                n++
                r += c shr 16 and 255
                g += c shr 8 and 255
                b += c and 255
            }
            fun tone(div: Int) = ((r / n / div) shl 16) or ((g / n / div) shl 8) or (b / n / div)
            return Colors(tone(7), 0xf8f9fc, tone(1)).readable()
        }
    }
}

internal val presets = linkedMapOf(
    "HardMusic" to Colors(0x090a0c, 0xf5f6f8, 0x80beff),
    "AMOLED" to Colors(0, 0xffffff, 0x9bbaff),
    "Midnight" to Colors(0x0d1022, 0xf1f3ff, 0x9aabff),
    "Ocean" to Colors(0x032433, 0xeaffff, 0x4cdeff),
    "Forest" to Colors(0x0d201b, 0xf4fff8, 0x75ecad),
    "Lavender" to Colors(0xf3efff, 0x211832, 0x6b3bbc),
    "Sunset" to Colors(0x2b121f, 0xfff3e7, 0xff9e79),
    "Paper" to Colors(0xfbf7ef, 0x28231d, 0x80441a),
    "Cherry" to Colors(0x240f16, 0xffedf5, 0xff80ab)
)
internal val sections = listOf("profile", "actions", "shuffle", "suggestions", "history", "queue", "lists")
internal val tabs = listOf("home", "songs", "albums", "artists", "playlists")

internal fun ordered(keys: List<String>, allowed: List<String>, fallback: List<String>) =
    keys.filter { it in allowed }.distinct().ifEmpty { fallback }

internal data class Look(
    val colors: Colors = presets.getValue("HardMusic"),
    val dynamic: Boolean = false, val blur: Boolean = false,
    val player: Int = 0, val art: Int = 1, val progress: Int = 0,
    val transitions: Boolean = true, val rotation: Boolean = true, val equalizer: Boolean = true,
    val home: List<String> = sections.take(4), val nav: List<String> = tabs
)
