package com.example.hardemusic.gui.screens

import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import android.annotation.SuppressLint
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.example.hardemusic.data.Album
import com.example.hardemusic.data.AppText
import com.example.hardemusic.data.Song
import com.example.hardemusic.gui.AlphabetScrollbar
import com.example.hardemusic.gui.DetailTopBar
import com.example.hardemusic.gui.ScrollingText
import com.example.hardemusic.gui.SongRow
import com.example.hardemusic.viewmodel.AlbumsViewModel
import com.example.hardemusic.viewmodel.MainViewModel

fun groupSongsByTitleFirstLetter(songs: List<Song>): Map<Char, List<Song>> {
    return songs.groupBy { song ->
        song.title.firstOrNull()?.uppercaseChar() ?: '#'
    }.toSortedMap()
}

@SuppressLint("DefaultLocale")
@Composable
fun ArtistDetailScreen(
    artistName: String,
    mainViewModel: MainViewModel,
    albumsViewModel: AlbumsViewModel,
    navController: NavHostController,
    onBack: () -> Unit
) {

    DisposableEffect(Unit) {
        onDispose {
            mainViewModel.clearSelection()
        }
    }

    val allSongs by mainViewModel.songsList.collectAsState()
    val allAlbums by albumsViewModel.albums.collectAsState()

    val songs = remember(allSongs, artistName) {
        val target = artistName.trim()
        allSongs.filter { song ->
            song.artist.equals(target, true) || (!song.artist.equals("Tyler, The Creator", true) &&
                song.artist.split(',').any { it.trim().equals(target, true) })
        }
    }
    val artistAlbums = remember(songs, allAlbums) {
        val ids = songs.mapNotNullTo(hashSetOf()) { it.albumId }
        allAlbums.filter { it.id in ids }.distinctBy { it.name.lowercase() to it.artist.lowercase() }
    }
    val ready by mainViewModel.libraryReady.collectAsState()
    if (songs.isEmpty()) {
        com.example.hardemusic.gui.WaitForContent(ready, onBack)
        return
    }
    var totalDuration by remember { mutableStateOf(0L) }

    LaunchedEffect(songs) {
            totalDuration = mainViewModel.getTotalDuration(songs)
    }

    val formattedDuration = String.format(
        "%02d:%02d:%02d",
        totalDuration / 3600000,
        (totalDuration % 3600000) / 60000,
        (totalDuration % 60000) / 1000
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp)
    ) {
        DetailTopBar(
            title = artistName,
            navController = navController,
            mainViewModel = mainViewModel,
            songs = songs,
            onBack = onBack
        )

        val groupedSongs = remember(songs) { groupSongsByTitleFirstLetter(songs) }
        val listState = rememberLazyListState()
        val indexedList = remember(groupedSongs) {
            groupedSongs.flatMap { (letter, songsForLetter) ->
                listOf(SongListItem.Header(letter)) +
                        songsForLetter.map { SongListItem.Entry(it) }
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp)
            ) {
                item {
                    SoundWave(Modifier.fillMaxWidth().height(24.dp).padding(horizontal = 16.dp), MusicDesign.Secondary)
                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "${artistAlbums.size} ${AppText.albumsTitle}  •  ${songs.size} ${AppText.songsTitle}  •  $formattedDuration",
                        color = MusicDesign.Secondary,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                mainViewModel.playRandomSong(songs, artistName, "artist")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MusicDesign.Active,
                                contentColor = MusicDesign.Primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null, tint = MusicDesign.Primary,  modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppText.shuffelAlbumButton, color = MusicDesign.Primary,fontSize = 14.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (artistAlbums.isNotEmpty()) {
                        Text(
                            text = AppText.albumsTitle,
                            color = MusicDesign.Primary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(artistAlbums) { album ->
                                Column(
                                    modifier = Modifier
                                        .width(88.dp)
                                        .clickable {
                                            navController.navigate("album_group_detail/${Uri.encode(album.name)}/${Uri.encode(album.artist)}") { launchSingleTop = true }
                                        }
                                ) {
                                    Image(
                                        painter = rememberAsyncImagePainter(album.albumArtUri),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(88.dp).artwork(14.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    ScrollingText(
                                        text = album.name,
                                          modifier = Modifier.fillMaxWidth(),
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                    }
                    Text(
                        text = AppText.songsTitle,
                        color = MusicDesign.Primary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }
                itemsIndexed(indexedList) { _, item ->
                    when (item) {
                        is SongListItem.Header -> {
                            SectionLetter(item.letter.toString())
                        }

                        is SongListItem.Entry -> {
                            SongRow(
                                song = item.song,
                                onSongClick = { clicked ->
                                    mainViewModel.playFrom(clicked, songs, artistName = artistName, contextType = "artist")
                                },
                                navController = navController,
                                mainViewModel = mainViewModel
                            )
                        }
                    }
                }
            }

            AlphabetScrollbar(
                groupedItems = groupedSongs,
                listState = listState,
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .width(20.dp),
                onScrollToIndex = { letter ->
                    indexedList.indexOfFirst { item ->
                        item is SongListItem.Header && item.letter.equals(letter, ignoreCase = true)
                    }.let { it + 1 }
                }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
fun AlbumGroupDetailScreen(
    albumName: String,
    artistName: String,
    mainViewModel: MainViewModel,
    albumsViewModel: AlbumsViewModel,
    navController: NavHostController,
    onBack: () -> Unit,
    hasNowPlayingBarAppeared: Boolean
) {
    val allSongs by mainViewModel.songsList.collectAsState()
    val allAlbums by albumsViewModel.albums.collectAsState()

    val matchingAlbumIds = remember(allAlbums, albumName, artistName) { allAlbums
        .filter {
            it.name.equals(albumName, ignoreCase = true) &&
                    it.artist.equals(artistName, ignoreCase = true)
        }
        .map { it.id }.toSet() }

    val songs = remember(allSongs, matchingAlbumIds) {
        allSongs.filter { it.albumId in matchingAlbumIds }
    }

    if (songs.isEmpty()) {
        val loaded by mainViewModel.libraryReady.collectAsState()
        val ready by albumsViewModel.ready.collectAsState()
        com.example.hardemusic.gui.WaitForContent(loaded && ready, onBack)
        return
    }

    val representativeAlbumArt = songs.first().albumArtUri ?: Uri.EMPTY
    val album = Album(
        id = -1,
        name = albumName,
        artist = artistName,
        albumArtUri = representativeAlbumArt
    )

    AlbumDetailScreen(
        album = album,
        songs = songs,
        onBack = onBack,
        mainViewModel = mainViewModel,
        navController = navController,
        hasNowPlayingBarAppeared = hasNowPlayingBarAppeared
    )
}

sealed class SongListItem {
    data class Header(val letter: Char) : SongListItem()
    data class Entry(val song: Song) : SongListItem()
}
