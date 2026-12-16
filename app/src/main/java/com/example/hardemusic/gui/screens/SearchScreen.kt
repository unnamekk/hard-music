package com.example.hardemusic.gui.screens

import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.hardemusic.data.Album
import com.example.hardemusic.data.AppText
import com.example.hardemusic.data.Artist
import com.example.hardemusic.data.Song
import com.example.hardemusic.viewmodel.MainViewModel
import com.example.hardemusic.viewmodel.SearchFilterType
import com.example.hardemusic.viewmodel.SearchViewModel

@Composable
fun SearchScreen(
    navController: NavController,
    mainViewModel: MainViewModel,
    searchViewModel: SearchViewModel
) {
    val query by searchViewModel.query.collectAsState()
    val filterType by searchViewModel.filterType.collectAsState()

    val filteredSongs by searchViewModel.filteredSongs.collectAsState()
    val filteredArtists by searchViewModel.filteredArtists.collectAsState()
    val filteredAlbums by searchViewModel.filteredAlbums.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { searchViewModel.updateQuery(it) },
            placeholder = { Text(AppText.searchPlaceholder) }, singleLine = true,
            shape = RoundedCornerShape(20.dp),
            leadingIcon = {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, AppText.backLabel, tint = MusicDesign.Primary)
                }
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { searchViewModel.clearQuery() }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppText.localized("Borrar búsqueda", "Clear search")
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.Center
        ) {
            FilterIconButton(
                icon = Icons.Default.GridView,
                contentDescription = AppText.localized("Todo", "All"),
                selected = filterType == SearchFilterType.ALL,
                onClick = { searchViewModel.updateFilterType(SearchFilterType.ALL) }
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilterIconButton(
                icon = Icons.Default.MusicNote,
                contentDescription = AppText.songsTitle,
                selected = filterType == SearchFilterType.SONGS,
                onClick = { searchViewModel.updateFilterType(SearchFilterType.SONGS) }
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilterIconButton(
                icon = Icons.Default.Album,
                contentDescription = AppText.albumsTitle,
                selected = filterType == SearchFilterType.ALBUMS,
                onClick = { searchViewModel.updateFilterType(SearchFilterType.ALBUMS) }
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilterIconButton(
                icon = Icons.Default.Person,
                contentDescription = AppText.artistsTitle,
                selected = filterType == SearchFilterType.ARTISTS,
                onClick = { searchViewModel.updateFilterType(SearchFilterType.ARTISTS) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val empty = when (filterType) {
            SearchFilterType.SONGS -> filteredSongs.isEmpty()
            SearchFilterType.ARTISTS -> filteredArtists.isEmpty()
            SearchFilterType.ALBUMS -> filteredAlbums.isEmpty()
            else -> filteredSongs.isEmpty() && filteredArtists.isEmpty() && filteredAlbums.isEmpty()
        }
        if (empty) {
            EmptyLibrary(if (query.isBlank()) AppText.localized("Busca por título, artista o álbum", "Search by title, artist or album")
                else AppText.noResults)
            return@Column
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (filterType == SearchFilterType.ALL || filterType == SearchFilterType.SONGS) {
                if (filteredSongs.isNotEmpty()) {
                    item { SectionLetter(AppText.songsTitle) }
                    items(filteredSongs) { song ->
                        SongItem(song = song, onClick = {
                            mainViewModel.playFrom(song)
                        })
                    }
                }
            }

            if (filterType == SearchFilterType.ALL || filterType == SearchFilterType.ARTISTS) {
                if (filteredArtists.isNotEmpty()) {
                    item { SectionLetter(AppText.artistsTitle) }
                    items(filteredArtists) { artist ->
                        ArtistItem(artist = artist, onClick = {
                            navController.navigate("artist_detail/${android.net.Uri.encode(artist.name)}") { launchSingleTop = true }
                        })
                    }
                }
            }

            if (filterType == SearchFilterType.ALL || filterType == SearchFilterType.ALBUMS) {
                if (filteredAlbums.isNotEmpty()) {
                    item { SectionLetter(AppText.albumsTitle) }
                    items(filteredAlbums) { album ->
                        AlbumItem(album = album, onClick = {
                            navController.navigate("album_detail/${album.id}") { launchSingleTop = true }
                        })
                    }
                }
            }
        }
    }
}

@Composable
fun SongItem(song: Song, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverTile(song.albumArtUri, song.title, Modifier.size(48.dp).artwork())
        Spacer(Modifier.width(12.dp))
        TrackText(song.title, song.artist, Modifier.weight(1f))
    }
}

@Composable
fun ArtistItem(artist: Artist, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverTile(artist.albumArtUri, artist.name, Modifier.size(48.dp).clip(CircleShape))
        Spacer(Modifier.width(12.dp))
        Text(artist.name, color = MusicDesign.Primary, fontSize = 16.sp)
    }
}

@Composable
fun AlbumItem(album: Album, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverTile(album.albumArtUri, album.name, Modifier.size(48.dp).artwork())
        Spacer(Modifier.width(12.dp))
        TrackText(album.name, album.artist, Modifier.weight(1f))
    }
}

@Composable
fun FilterIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (selected) MusicDesign.Accent else MusicDesign.Raised
    val iconColor = if (selected) MusicDesign.Black else MusicDesign.Secondary

    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
    }
}
