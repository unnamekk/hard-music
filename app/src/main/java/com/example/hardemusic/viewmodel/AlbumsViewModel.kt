package com.example.hardemusic.viewmodel

import com.example.hardemusic.data.AppText
import kotlinx.coroutines.isActive
import android.app.Application
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hardemusic.data.Album
import com.example.hardemusic.viewmodel.MainViewModel.ViewModelBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Suppress("DEPRECATION")
class AlbumsViewModel(application: Application) :
    AndroidViewModel(application) {

    private val _albums = MutableStateFlow<List<Album>>(emptyList())
    val albums: StateFlow<List<Album>> = _albums

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready
    private val context = application.applicationContext

    init {
        loadAlbums()
    }

    private var loading: kotlinx.coroutines.Job? = null
    fun loadAlbums() {
        loading?.cancel()
        loading = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val excludeWhatsApp = ViewModelBridge.mainViewModel?.excludeWhatsApp?.value ?: false

            val resolver = getApplication<Application>().contentResolver
            val uri = MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Audio.Albums._ID,
                MediaStore.Audio.Albums.ALBUM,
                MediaStore.Audio.Albums.ARTIST,
                MediaStore.Audio.Albums.ALBUM_ART
            )

            val cursor = try { resolver.query(uri, projection, null, null, null) } catch (_: SecurityException) { null }
            val albumsList = mutableListOf<Album>()

            cursor?.use {
                val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Albums._ID)
                val nameColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Albums.ALBUM)
                val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Albums.ARTIST)
                val artColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Albums.ALBUM_ART)

                while (it.moveToNext()) {
                    val id = it.getLong(idColumn)
                    val name = it.getString(nameColumn) ?: AppText.unknownAlbum
                    val artist = it.getString(artistColumn) ?: AppText.unknownArtist
                    val artPath = it.getString(artColumn)
                    val artUri =
                        if (artPath != null) Uri.parse(artPath) else ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"), id
                        )

                    if (!(excludeWhatsApp && name.contains("WhatsApp", ignoreCase = true))) {
                        albumsList.add(Album(id, name, artist, artUri))
                    }
                }
            }

            if (!kotlinx.coroutines.currentCoroutineContext().isActive) return@launch
            _albums.value = albumsList.sortedBy { it.name.lowercase() }
            _ready.value = true
        }
    }
}
