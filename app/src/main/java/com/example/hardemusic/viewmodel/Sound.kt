package com.example.hardemusic.viewmodel

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.net.Uri
import androidx.compose.runtime.*
import com.example.hardemusic.data.ListeningRules
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class Sound(private val context: Context) {
    private val prefs = context.getSharedPreferences("sound", Context.MODE_PRIVATE)
    private val manager = context.getSystemService(AudioManager::class.java)
    private val session = manager.generateAudioSessionId().coerceAtLeast(0)
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    var fade by mutableIntStateOf(prefs.getInt("fade", 0).coerceIn(0, 12))
        private set
    var gapless by mutableStateOf(prefs.getBoolean("gapless", true))
        private set
    var preset by mutableIntStateOf(prefs.getInt("preset", 0).coerceIn(0, 7))
        private set
    var frequencies by mutableStateOf(emptyList<Int>())
        private set
    var levels by mutableStateOf(emptyList<Int>())
        private set
    var unavailable by mutableStateOf(false)
        private set
    var range by mutableStateOf(-1200..1200)
        private set
    private var eq: Equalizer? = null

    fun create(uri: Uri): MediaPlayer? = MediaPlayer.create(context, uri, null, attributes, session)
    fun configure(seconds: Int, continuous: Boolean) {
        fade = seconds.coerceIn(0,12)
        gapless = continuous
        prefs.edit().putInt("fade", fade).putBoolean("gapless", gapless).apply()
    }
    fun attach(player: MediaPlayer) {
        if (eq != null || unavailable) return
        runCatching {
            val id = player.audioSessionId
            check(id > 0)
            val effect = Equalizer(0, id)
            eq = effect
            val bounds = effect.bandLevelRange
            range = bounds[0].toInt()..bounds[1].toInt()
            check(range.first < range.last)
            frequencies = List(effect.numberOfBands.toInt()) { effect.getCenterFreq(it.toShort()) / 1000 }
            check(frequencies.isNotEmpty())
            select(preset)
        }.onFailure { fail() }
    }

    fun select(index: Int) {
        val curves = listOf(intArrayOf(0,0,0,0,0), intArrayOf(5,2,-2,3,5),
            intArrayOf(6,3,-3,4,6), intArrayOf(-1,2,4,2,-1), intArrayOf(3,1,-1,2,4),
            intArrayOf(), // 5 stays reserved for saved custom levels.
            intArrayOf(5,2,1,3,1), intArrayOf(7,1,-2,1,4))
        preset = index
        prefs.edit().putInt("preset", index).apply()
        val next = frequencies.map { hz ->
            val band = when { hz < 150 -> 0; hz < 600 -> 1; hz < 2200 -> 2; hz < 6500 -> 3; else -> 4 }
            (if (index == 5) prefs.getInt("hz_$hz", 0) else curves[index][band] * 100).coerceIn(range)
        }
        applyLevels(next)
    }
    fun adjust(i: Int, level: Int) {
        val next = levels.toMutableList()
        next[i] = level.coerceIn(range)
        preset = 5
        prefs.edit().apply {
            putInt("preset", 5)
            next.forEachIndexed { j, v -> putInt("hz_" + frequencies[j], v) }
        }.apply()
        applyLevels(next)
    }
    private fun applyLevels(next: List<Int>) {
        levels = next
        val effect = eq ?: return
        runCatching {
            if (preset != 0) next.forEachIndexed { i, value -> effect.setBandLevel(i.toShort(), value.toShort()) }
            check(effect.setEnabled(preset != 0) == 0)
        }.onFailure { fail() }
    }
    fun release() { runCatching { eq?.release() }; eq = null }
    private fun fail() { release(); unavailable = true }
}

/** A single standby player, never more than two open audio tracks. */
internal class Transition(private val sound: Sound, private val scope: CoroutineScope, private val lock: Mutex) {
    private var preparing: Job? = null
    private var source: MediaPlayer? = null
    private var standby: MediaPlayer? = null
    private var nextUri: Uri? = null
    private var linked = false
    private var mixing = false
    private var overlap = 0
    private var attempted = false

    fun tick(current: MediaPlayer, remaining: Int, next: Uri?) {
        if (next == null || (!sound.gapless && sound.fade == 0)) return
        if (nextUri != null && next != nextUri) reset()
        if (remaining > sound.fade * 1000 + 8000 || remaining <= 0) return
        if (!attempted) {
            attempted = true
            source = current
            nextUri = next
            preparing = scope.launch {
                var candidate: MediaPlayer? = null
                try {
                    withContext(Dispatchers.IO) { lock.withLock { candidate = sound.create(next) } }
                    val player = candidate ?: return@launch
                    if (source !== current) return@launch
                    overlap = ListeningRules.overlap(sound.fade, current.duration, player.duration)
                    player.setOnErrorListener { failed, _, _ ->
                        if (failed === standby) reset()
                        true
                    }
                    if (overlap == 0) {
                        if (!sound.gapless) return@launch
                        current.setNextMediaPlayer(player)
                        linked = true
                    }
                    standby = player
                    candidate = null
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { /* Fall back to ordinary advance. */ }
                finally { candidate?.release() }
            }
        }
        val player = standby ?: return
        if (linked || remaining > overlap || overlap == 0) return
        runCatching {
            val (outgoing, incoming) = ListeningRules.gains(1f - remaining.toFloat() / overlap)
            player.setVolume(incoming, incoming)
            if (!mixing || !player.isPlaying) player.start()
            mixing = true
            current.setVolume(outgoing, outgoing)
        }.onFailure { reset() }
    }
    fun pause() {
        if (mixing) runCatching { standby?.pause() }
    }
    fun take(uri: Uri): MediaPlayer? {
        if (uri != nextUri) return null
        val result = standby ?: return null
        standby = null
        linked = false
        result.setVolume(1f, 1f)
        reset()
        return result
    }
    fun reset() {
        preparing?.cancel()
        preparing = null
        if (linked) runCatching { source?.setNextMediaPlayer(null) }
        if (mixing) runCatching { source?.setVolume(1f, 1f) }
        standby?.release()
        source = null
        standby = null
        attempted = false
        mixing = false
        linked = false
        nextUri = null
    }
}
