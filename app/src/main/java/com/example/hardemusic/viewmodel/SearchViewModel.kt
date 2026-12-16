package com.example.hardemusic.viewmodel

import com.example.hardemusic.data.SearchKey
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hardemusic.data.Album
import com.example.hardemusic.data.Artist
import com.example.hardemusic.data.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class SearchFilterType {
    SONGS, ARTISTS, ALBUMS, ALL
}

class SearchViewModel(
    songsFlow: StateFlow<List<Song>>,
    artistsFlow: StateFlow<List<Artist>>,
    albumsFlow: StateFlow<List<Album>>
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _filterType = MutableStateFlow(SearchFilterType.ALL)
    val filterType: StateFlow<SearchFilterType> = _filterType

    fun updateQuery(newValue: String) {
        _query.value = newValue
    }

    fun clearQuery() {
        _query.value = ""
    }

    fun updateFilterType(type: SearchFilterType) {
        _filterType.value = type
    }

    private val terms = query.map(SearchKey::terms).distinctUntilChanged()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun <T> search(source: StateFlow<List<T>>, label: (T) -> String) =
        source.mapLatest { items ->
            items.mapIndexed { i, item ->
                if (i % 128 == 0) coroutineContext.ensureActive()
                item to label(item)
            }
        }.combine(terms) { index, words ->
            if (words.isEmpty()) emptyList() else index.mapNotNull { (item, key) ->
                item.takeIf { SearchKey.matches(key, words) }
            }
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000, 0), emptyList())

    val filteredSongs = search(songsFlow) { SearchKey.of(it.title) + " " + SearchKey.of(it.artist) + " " + SearchKey.of(it.albumName.orEmpty()) }
    val filteredArtists = search(artistsFlow) { SearchKey.of(it.name) }
    val filteredAlbums = search(albumsFlow) { SearchKey.of(it.name) + " " + SearchKey.of(it.artist) }
}
