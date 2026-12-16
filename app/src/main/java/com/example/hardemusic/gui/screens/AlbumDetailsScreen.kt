package com.example.hardemusic.gui.screens

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.combinedClickable
import com.example.hardemusic.gui.SelectionActions
import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.example.hardemusic.data.Album
import com.example.hardemusic.data.AppText
import com.example.hardemusic.data.Song
import com.example.hardemusic.gui.SongOptionsMenu
import com.example.hardemusic.viewmodel.MainViewModel

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun AlbumDetailScreen(
    album: Album,
    songs: List<Song>,
    onBack: () -> Unit,
    mainViewModel: MainViewModel,
    navController: NavHostController,
    hasNowPlayingBarAppeared: Boolean
) {
    val orderedSongs = remember(songs) { songs.sortedBy { it.trackNumber ?: Int.MAX_VALUE } }
    val selecting by mainViewModel.isSelectionMode.collectAsState()
    val selected by mainViewModel.selectedSongs.collectAsState()
    androidx.compose.runtime.DisposableEffect(mainViewModel) { onDispose { mainViewModel.clearSelection() } }
    val currentSong by mainViewModel.currentSong.collectAsState()

    Column(Modifier.fillMaxSize()) {
        if (selecting) SelectionActions(mainViewModel, navController, songs)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!selecting) IconButton(
                        onClick = onBack,
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = AppText.backLabel,
                            tint = MusicDesign.Primary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Image(
                        painter = rememberAsyncImagePainter(album.albumArtUri),
                        contentDescription = AppText.albumCover,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .widthIn(max = 340.dp).fillMaxWidth(.82f).aspectRatio(1f).artwork(22.dp),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    com.example.hardemusic.gui.ScrollingText(album.name, Modifier.fillMaxWidth(), fontSize = 24.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(album.artist, color = MusicDesign.Secondary, fontSize = 16.sp)

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            mainViewModel.playRandomSong(songs, contextType = "album")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MusicDesign.Active,
                            contentColor = MusicDesign.Primary
                        ),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Shuffle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppText.shuffelAlbumButton)
                    }

                    SectionLetter(com.example.hardemusic.data.AppText.songsTitle + "  ·  " + songs.size)
                }
            }
            items(orderedSongs, key = { it.uri.toString() }) { song ->
                val isSelected = if (selecting) selected.any { it.uri == song.uri } else currentSong?.uri == song.uri

                val backgroundColor by animateColorAsState(
                    if (isSelected) MusicDesign.Active else Color.Transparent,
                    label = "song selection background"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(backgroundColor)
                        .padding(vertical = 5.dp, horizontal = 8.dp)
                        .combinedClickable(
                            onLongClick = { mainViewModel.startSelection(song) },
                            onClick = {
                                if (selecting) mainViewModel.toggleSelection(song)
                                else mainViewModel.playFrom(song, songs, contextType = "album")
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = "${song.trackNumber ?: "-"}",
                        color = MusicDesign.Primary,
                        fontSize = 14.sp,
                        modifier = Modifier.width(32.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    TrackText(song.title, song.artist, Modifier.weight(1f), isSelected)

                    var expanded by remember { mutableStateOf(false) }

                    IconButton(onClick = { expanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = AppText.moreActions,
                            tint = MusicDesign.Primary
                        )
                    }

                    SongOptionsMenu(
                        expanded = expanded,
                        onDismiss = { expanded = false },
                        song = song,
                        navController = navController,
                        mainViewModel = mainViewModel,
                        hasNowPlayingBarAppeared = hasNowPlayingBarAppeared
                    )

                }
            }
            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }
}
