package com.example.hardemusic.gui.screens

import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.hardemusic.data.AppText
import com.example.hardemusic.data.Song
import com.example.hardemusic.viewmodel.MainViewModel

@Composable
fun PlayerQueueScreen(
    mainViewModel: MainViewModel,
    onBack: () -> Unit
) {
    val queue by mainViewModel.playbackQueue.collectAsState()
    val currentSong by mainViewModel.currentSong.collectAsState()
    val currentIndex by mainViewModel.currentIndexFlow.collectAsState()

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(currentIndex, queue.size) {
        if (currentIndex in queue.indices) listState.scrollToItem(currentIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = AppText.backLabel,
                    tint = MusicDesign.Primary
                )
            }
            Text(
                text = AppText.queueTitle,
                color = MusicDesign.Primary,
                fontSize = 21.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            SoundWave(Modifier.size(54.dp, 22.dp), MusicDesign.Accent)
        }

        Spacer(Modifier.height(10.dp))

        if (queue.isEmpty()) com.example.hardemusic.gui.EmptyLibrary(AppText.noSongsTitle)
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            itemsIndexed(queue) { index, song ->
                PlaybackQueueItem(
                    song = song,
                    isCurrent = index == currentIndex && song.uri == currentSong?.uri,
                    onClick = { mainViewModel.playFromQueue(song, index) }
                )
            }
        }
    }
}

@Composable
fun PlaybackQueueItem(
    song: Song,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isCurrent) MusicDesign.Active else Color.Transparent

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)).background(backgroundColor)
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 12.dp)
    ) {

        song.albumArtUri?.let { uri ->
            Image(
                painter = rememberAsyncImagePainter(uri),
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .artwork(),
                contentScale = ContentScale.Crop
            )
        } ?: Vinyl(Modifier.size(48.dp))

        Spacer(modifier = Modifier.width(12.dp))

        TrackText(song.title, song.artist, Modifier.weight(1f), isCurrent)

        if (isCurrent) {
            Icon(
                imageVector = Icons.Default.Equalizer,
                contentDescription = AppText.nowPlaying,
                tint = MusicDesign.Accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
