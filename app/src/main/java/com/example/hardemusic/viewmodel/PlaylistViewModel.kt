package com.example.hardemusic.viewmodel

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.example.hardemusic.data.AppText
import com.example.hardemusic.data.Playlist
import com.example.hardemusic.data.Song
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.reflect.Type
import java.time.LocalDateTime

class PlaylistViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("playlists_prefs", Context.MODE_PRIVATE)

    private val gson by lazy { GsonBuilder()
        .registerTypeAdapter(Uri::class.java, UriTypeAdapter())
        .registerTypeAdapter(LocalDateTime::class.java, LocalDateTimeTypeAdapter())
        .create() }

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready = _ready.asStateFlow()
    private companion object {
        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        val storage = Dispatchers.IO.limitedParallelism(1)
    }
    private val loading = viewModelScope.launch(storage) {
        loadPlaylists()
        _ready.value = true
    }

    private fun update(next: List<Playlist>) {
        if (next == playlists.value) return
        _playlists.value = next
        savePlaylists()
    }

    fun saveNames(names: Map<String, String>, image: String?, creating: Boolean, firstSong: Song? = null): Boolean {
        val current = playlists.value
        if (!creating && current.count { it.name in names } != names.size) return false
        val next = if (creating) current + Playlist(names.values.single(), listOfNotNull(firstSong), image)
        else current.map { list ->
            val name = names[list.name] ?: return@map list
            list.copy(name = name, imageUri = image ?: list.imageUri)
        }
        if (next.any { it.name.isBlank() } || next.distinctBy { it.name.lowercase() }.size != next.size) return false
        update(next)
        return true
    }

    internal fun refreshMetadata(changes: Map<Uri, Song>) = viewModelScope.launch {
        loading.join()
        update(playlists.value.map { list ->
            list.copy(songs = list.songs.map { changes[it.uri] ?: it })
        })
    }

    fun deleteLists(names: Set<String>) = update(playlists.value.filterNot { it.name in names })

    fun addSongToPlaylist(name: String, song: Song, onResult: (String, Boolean) -> Unit) {
        val target = playlists.value.firstOrNull { it.name == name } ?: return
        if (target.songs.any { it.uri == song.uri }) return onResult(AppText.inPlaylist, false)
        update(playlists.value.map { if (it === target) it.copy(songs = it.songs + song) else it })
        onResult(AppText.playlistSaved, true)
    }

    fun removeSongFromPlaylist(playlistName: String, song: Song) { removeFiles(setOf(song.uri), playlistName) }

    fun removeFiles(uris: Set<Uri>, name: String? = null) = viewModelScope.launch {
        loading.join()
        update(playlists.value.map { list ->
            if (name != null && list.name != name) list
            else list.copy(songs = list.songs.filterNot { it.uri in uris })
        })
    }

    private fun loadPlaylists() {
        val json = prefs.getString("playlists_data", null)
        if (json != null) {
            val type = object : TypeToken<List<Playlist>>() {}.type
            // Older versions allowed multiple lists with the same navigation key.
            val used = mutableSetOf<String>()
            _playlists.value = gson.fromJson<List<Playlist>>(json, type).map { list ->
                val base = list.name.trim().ifBlank { "Playlist" }
                var name = base
                var n = 2
                while (!used.add(name.lowercase())) name = "$base (${n++})"
                list.copy(name = name)
            }
        }
    }

    private fun savePlaylists() {
        val snapshot = _playlists.value
        // A final queued save must survive navigation and run before the next load.
        kotlinx.coroutines.CoroutineScope(storage).launch {
            if (snapshot !== _playlists.value) return@launch
            runCatching { prefs.edit().putString("playlists_data", gson.toJson(snapshot)).apply() }
                .onFailure { android.util.Log.e("HardMusic", "Cannot persist playlists", it) }
        }
    }

    private class UriTypeAdapter : JsonSerializer<Uri>, JsonDeserializer<Uri> {
        override fun serialize(
            src: Uri?,
            typeOfSrc: Type?,
            context: JsonSerializationContext?
        ): JsonElement {
            return JsonPrimitive(src?.toString())
        }

        override fun deserialize(
            json: JsonElement?,
            typeOfT: Type?,
            context: JsonDeserializationContext?
        ): Uri {
            return Uri.parse(json?.asString)
        }
    }

    private class LocalDateTimeTypeAdapter : JsonSerializer<LocalDateTime>,
        JsonDeserializer<LocalDateTime> {
        override fun serialize(
            src: LocalDateTime?,
            typeOfSrc: Type?,
            context: JsonSerializationContext?
        ): JsonElement {
            return JsonPrimitive(src?.toString())
        }

        override fun deserialize(
            json: JsonElement?,
            typeOfT: Type?,
            context: JsonDeserializationContext?
        ): LocalDateTime {
            return LocalDateTime.parse(json?.asString)
        }
    }

}
