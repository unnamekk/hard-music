package com.example.hardemusic.gui.screens

import com.example.hardemusic.data.Song
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.hardemusic.data.AppText
import com.example.hardemusic.data.Playlist
import com.example.hardemusic.gui.*
import com.example.hardemusic.ui.theme.MusicDesign as M
import com.example.hardemusic.viewmodel.PlaylistViewModel

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    model: PlaylistViewModel,
    onChanged: (Map<String, String?>) -> Unit,
    onMix: (Int) -> Unit,
    onPlaylistClick: (Playlist) -> Unit
) {
    val ready by model.ready.collectAsState()
    if (!ready) {
        LibraryLoading()
        return
    }
    val lists by model.playlists.collectAsState()
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var editing by remember { mutableStateOf<List<Playlist>?>(null) }
    var deleting by remember { mutableStateOf(emptySet<String>()) }
    val selecting = selected.isNotEmpty()
    BackHandler(selecting) { selected = emptySet() }

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (selecting) BulkBar(selected.size, { selected = emptySet() },
            { selected = lists.map { it.name }.toSet() },
            { editing = lists.filter { it.name in selected } }, { deleting = selected })
        else {
            MixLinks(onMix)
            Button(onClick = { editing = emptyList() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text(AppText.newPlaylistTitle)
            }
            Text(if (lists.isEmpty()) AppText.noPlaylistsTitle else AppText.listHint,
                color = M.Secondary, style = MaterialTheme.typography.bodySmall)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lists, key = { it.name }) { list ->
                val checked = list.name in selected
                fun toggle() { selected = if (checked) selected - list.name else selected + list.name }
                Row(Modifier.fillMaxWidth().recordPanel(18.dp, active = checked)
                    .combinedClickable(onLongClick = { toggle() }, onClick = {
                        if (selecting) toggle() else onPlaylistClick(list)
                    }).padding(10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlaylistCover(list, Modifier.size(60.dp))
                    TrackText(list.name, AppText.tracks(list.songs.size), Modifier.weight(1f), checked)
                    if (selecting) Checkbox(checked, { toggle() })
                    else Box {
                        var open by remember { mutableStateOf(false) }
                        IconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, AppText.moreActions) }
                        if (open) ModalBottomSheet(onDismissRequest = { open = false },
                            containerColor = M.Panel, contentColor = M.Primary) {
                            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    PlaylistCover(list, Modifier.size(58.dp))
                                    TrackText(list.name, AppText.tracks(list.songs.size), Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(14.dp))
                                Option(Icons.Default.Edit, AppText.editPlaylistOption) {
                                    open = false
                                    editing = listOf(list)
                                }
                                Option(Icons.Default.DeleteOutline, AppText.deleteComPlaylistOption, true) {
                                    open = false
                                    deleting = setOf(list.name)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    editing?.let { group ->
        PlaylistEditor(group, model, { editing = null }) { names ->
            if (group.isNotEmpty()) onChanged(names)
            selected = emptySet()
        }
    }
    if (deleting.isNotEmpty()) AlertDialog(
        onDismissRequest = { deleting = emptySet() },
        title = { Text(if (deleting.size == 1) AppText.deleteComPlaylistOption else AppText.listDelete) },
        text = { Text(AppText.lists(deleting.size) + " · " + deleting.take(3).joinToString() +
            (if (deleting.size > 3) "…" else "") + "\n\n" + AppText.listsKept) },
        confirmButton = { TextButton(onClick = {
            model.deleteLists(deleting)
            onChanged(deleting.associateWith { null })
            deleting = emptySet()
            selected = emptySet()
        }) { Text(AppText.deleteAction, color = M.Danger) } },
        dismissButton = { TextButton(onClick = { deleting = emptySet() }) { Text(AppText.cancelButton) } }
    )
}

@Composable
internal fun PlaylistEditor(
    group: List<Playlist>,
    model: PlaylistViewModel,
    dismiss: () -> Unit,
    firstSong: Song? = null,
    saved: (Map<String, String>) -> Unit
) {
    val multiple = group.size > 1
    val creating = group.isEmpty()
    val rows = remember(group) { group.ifEmpty { listOf(Playlist("", emptyList())) } }
    val edits = remember { mutableStateMapOf<String, String>() }
    var prefix by remember { mutableStateOf("") }
    var suffix by remember { mutableStateOf("") }
    var image by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val resolver = LocalContext.current.contentResolver
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            image = uri.toString()
            error = null
        } catch (_: SecurityException) { error = AppText.coverReadError }
    }
    fun result(key: String) = (prefix + (edits[key] ?: key) + suffix).trim()
    AlertDialog(onDismissRequest = dismiss, title = {
        Text(when {
            creating -> AppText.newPlaylistTitle
            multiple -> AppText.listEdit
            else -> AppText.editPlaylistOption
        })
    }, text = {
        Column {
            LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    TextButton(onClick = { picker.launch(arrayOf("image/*")) }) {
                        Icon(Icons.Default.Image, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (multiple) AppText.commonArt else AppText.selectImageButton)
                    }
                    if (image != null) TextButton(onClick = { image = null }) { Text(AppText.keepCover) }
                }
                if (multiple) item {
                    OutlinedTextField(prefix, { prefix = it }, label = { Text(AppText.listPrefix) }, singleLine = true)
                    OutlinedTextField(suffix, { suffix = it }, label = { Text(AppText.listSuffix) }, singleLine = true)
                }
                items(rows) { list ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlaylistCover(list.copy(imageUri = image ?: list.imageUri), Modifier.size(42.dp))
                        OutlinedTextField(edits[list.name] ?: list.name, { edits[list.name] = it },
                            Modifier.weight(1f), label = { Text(AppText.namePlaylistPlaceholder) }, singleLine = true)
                    }
                    if (multiple) Text(result(list.name), color = M.Accent, style = MaterialTheme.typography.bodySmall)
                }
            }
            error?.let { Text(it, color = M.Danger) }
        }
    }, confirmButton = {
        TextButton(onClick = {
            val names = rows.associate { it.name to result(it.name) }
            if (model.saveNames(names, image, creating, firstSong)) {
                dismiss()
                saved(names)
            } else error = AppText.listNamesError
        }) { Text(if (creating) AppText.createButton else AppText.saveButton) }
    }, dismissButton = { TextButton(onClick = dismiss) { Text(AppText.cancelButton) } })
}
