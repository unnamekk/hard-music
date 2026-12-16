package com.example.hardemusic.gui.screens

import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.hardemusic.data.AppText
import com.example.hardemusic.gui.AlphabetScrollbar
import com.example.hardemusic.gui.DetailTopBar
import com.example.hardemusic.gui.SongRow
import com.example.hardemusic.viewmodel.MainViewModel
import com.example.hardemusic.viewmodel.PlaylistViewModel

@Composable
fun PlaylistDetailScreen(
    playlistName: String,
    playlistViewModel: PlaylistViewModel,
    onBack: () -> Unit,
    mainViewModel: MainViewModel,
    navController: NavController
) {
    val playlists by playlistViewModel.playlists.collectAsState()
    val playlist = remember(playlists, playlistName) {
        playlists.firstOrNull { it.name == playlistName }
    }
    if (playlist == null) {
        val ready by playlistViewModel.ready.collectAsState()
        com.example.hardemusic.gui.WaitForContent(ready, onBack)
        return
    }

    DisposableEffect(Unit) {
        onDispose {
            mainViewModel.clearSelection()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp)
    ) {
        DetailTopBar(
            title = playlist.name,
            navController = navController,
            mainViewModel = mainViewModel,
            songs = playlist.songs,
            onBack = onBack
        )

        if (playlist.songs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(AppText.addSongstoPlaylistTitle, color = MusicDesign.Secondary)
            }
            return@Column
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).recordPanel().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Vinyl(Modifier.size(52.dp))
            Text("${playlist.songs.size} ${com.example.hardemusic.data.AppText.songsTitle}",
                color = MusicDesign.Primary, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            SoundWave(Modifier.width(68.dp).height(22.dp), MusicDesign.Accent)
        }

        val groupedSongs = remember(playlist.songs) { groupSongsByTitleFirstLetter(playlist.songs) }
        val listState = rememberLazyListState()

        Row(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp)
            ) {
                items(playlist.songs) { song ->
                    SongRow(
                        song = song,
                        onSongClick = { clicked ->
                            mainViewModel.playFrom(clicked, playlist.songs, playlist.name,contextType = "playlist",playlistName=playlist.name)
                        },
                        navController = navController,
                        mainViewModel = mainViewModel
                    )
                }
            }

            AlphabetScrollbar(
                groupedItems = groupedSongs,
                listState = listState,
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .width(20.dp),
                onScrollToIndex = { letter ->
                    playlist.songs.indexOfFirst { it.title.startsWith(letter, ignoreCase = true) }
                        .takeIf { it != -1 } ?: 0
                }
            )
        }
    }
}
