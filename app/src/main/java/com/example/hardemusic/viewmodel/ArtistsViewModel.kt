package com.example.hardemusic.viewmodel

import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hardemusic.data.Artist
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow


class ArtistsViewModel(mainViewModel: MainViewModel) : ViewModel() {

    val artists: StateFlow<List<Artist>> = mainViewModel.songsList.map { songs ->
        val uniqueArtists = mutableMapOf<String, String?>()

        for (song in songs) {
            val rawName = song.artist

            val names = splitArtistNames(rawName)

            for (name in names) {
                if (name !in uniqueArtists) {
                    uniqueArtists[name] = song.albumArtUri.toString()
                }
            }
        }

        uniqueArtists.map { (name, uri) ->
            Artist(name = name, albumArtUri = uri)
        }.sortedBy { it.name.lowercase() }
    }.flowOn(Dispatchers.Default).stateIn(mainViewModel.viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun splitArtistNames(raw: String): List<String> {
        return if (raw.trim() == "Tyler, The Creator") {
            listOf("Tyler, The Creator")
        } else {
            raw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
    }
}
