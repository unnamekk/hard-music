package com.example.hardemusic.gui.screens

import androidx.compose.runtime.remember
import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.example.hardemusic.gui.AlphabetScrollbar
import com.example.hardemusic.viewmodel.ArtistsViewModel

@Composable
fun ArtistsScreen(
    artistsViewModel: ArtistsViewModel,
    navController: NavHostController
) {
    val artists by artistsViewModel.artists.collectAsState()
    val listState = rememberLazyListState()

    val grouped = remember(artists) { artists.groupBy { it.name.firstOrNull()?.uppercaseChar() ?: '#' } }
    val indexMap = remember(grouped) {
        var index = 0
        grouped.mapValues { (_, group) ->
            val start = index
            index += 1 + (group.size + 2) / 3
            start
        }
    }

    if (grouped.isEmpty()) {
        EmptyLibrary(com.example.hardemusic.data.AppText.noSongsTitle)
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 24.dp)
        ) {
            grouped.forEach { (char, artistsInGroup) ->
                item {
                    SectionLetter(char.toString())
                }

                items(artistsInGroup.chunked(3)) { rowGroup ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowGroup.forEach { artist ->
                            Column(
                                modifier = Modifier
                                    .weight(1f).clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        navController.navigate("artist_detail/${Uri.encode(artist.name)}") { launchSingleTop = true }
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = rememberAsyncImagePainter(artist.albumArtUri),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(82.dp).artwork(50.dp),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = artist.name,
                                    color = MusicDesign.Primary,
                                    fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }

                        repeat(3 - rowGroup.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        AlphabetScrollbar(
            groupedItems = grouped,
            listState = listState,
            modifier = Modifier
                .align(Alignment.CenterEnd),
            onScrollToIndex = { letter -> indexMap[letter] ?: 0 }
        )
    }
}
