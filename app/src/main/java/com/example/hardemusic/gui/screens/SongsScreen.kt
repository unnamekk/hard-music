package com.example.hardemusic.gui.screens

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.hardemusic.data.AppText
import com.example.hardemusic.ui.theme.MusicDesign
import com.example.hardemusic.gui.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.hardemusic.gui.AlphabetScrollbar
import com.example.hardemusic.gui.SongRow
import com.example.hardemusic.viewmodel.MainViewModel

@Composable
fun SongsScreen(viewModel: MainViewModel, navController: NavController) {
    val library by viewModel.songsList.collectAsState()
    val stats = viewModel.listening
    val counts by stats.counts.collectAsState()
    val order = stats.sort
    val reverse = stats.reverse
    val sorted by produceState(library, library, order, reverse, if (order == 5) counts else null) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val result = when (order) {
                1 -> library.sortedBy { it.artist.lowercase() }
                2 -> library.sortedBy { it.durationMs }
                3 -> library.sortedBy { it.year ?: 0 }
                4 -> library.sortedBy { it.timestamp }
                5 -> library.sortedBy { counts[it.uri.toString()]?.plays ?: 0L }
                else -> library
            }
            if (reverse) result.asReversed() else result
        }
    }
    val songs = sorted

    DisposableEffect(Unit) {
        onDispose {
            viewModel.clearSelection()
        }
    }

    val grouped = remember(songs, order, reverse) {
        if (order != 0 || reverse) emptyMap() else songs.groupBy {
            val firstChar = it.title.firstOrNull()?.uppercaseChar()
            if (firstChar != null && firstChar.isLetter()) firstChar else firstChar ?: '#'
        }.toSortedMap()
    }

    val listState = rememberLazyListState()

    val indexMap = remember(grouped) {
        var index = 0
        buildMap<Char, Int> {
            grouped.forEach { (initial, songsByLetter) ->
                put(initial, index)
                index += 1 + songsByLetter.size
            }
        }
    }

    val ready by viewModel.libraryReady.collectAsState()
    if (!ready) { LibraryLoading(); return }
    if (library.isEmpty()) {
        EmptyLibrary(com.example.hardemusic.data.AppText.noSongsTitle)
        return
    }

    LaunchedEffect(order, reverse) { listState.scrollToItem(0) }
    Column {
        val labels = listOf(AppText.localized("Título", "Title"), AppText.localized("Artista","Artist"),
            AppText.localized("Duración","Duration"), AppText.localized("Año","Year"),
            AppText.localized("Fecha de incorporación","Date added"), AppText.localized("Reproducciones","Plays"))
        var menu by remember { mutableStateOf(false) }
        Box {
            TextButton({ menu = true }) { Text(labels[order] + if (reverse) " ↓" else " ↑") }
            DropdownMenu(menu, { menu = false }) {
                labels.forEachIndexed { i, name ->
                    DropdownMenuItem({ Text(name) }, { stats.order(i, if (i == order) !reverse else i >= 3); menu = false })
                }
                DropdownMenuItem({ Text(AppText.localized("Invertir orden","Reverse order")) },
                    { stats.order(order, !reverse); menu = false })
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 23.dp),
                    contentPadding = PaddingValues(bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (grouped.isEmpty()) items(songs, key = { it.uri.toString() }) { song ->
                    SongRow(song, { viewModel.playFrom(it, songs, contextType = "ordered") }, navController, viewModel)
                }
                grouped.forEach { (initial, group) ->
                    item {
                        SectionLetter(initial.toString())
                    }

                    items(group) { song ->
                        SongRow(
                            song = song, onSongClick = { viewModel.playFrom(song) },
                            navController = navController, viewModel
                        )
                    }
                }
            }

            if (grouped.isNotEmpty()) AlphabetScrollbar(
                groupedItems = grouped,
                listState = listState,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(vertical = 16.dp),
                onScrollToIndex = { letter -> indexMap[letter] ?: 0 }
            )

            FloatingActionButton(
                onClick = { viewModel.playRandomSong(songs) },
                containerColor = MusicDesign.Accent,
                contentColor = MusicDesign.Black, shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Shuffle, contentDescription = AppText.shuffle)
            }
        }
    }
}
