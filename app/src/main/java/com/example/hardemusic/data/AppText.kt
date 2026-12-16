package com.example.hardemusic.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object AppText {
    var language by mutableStateOf("Es")
        internal set

    val play get() = localized("Reproducir", "Play")
    val pause get() = localized("Pausar", "Pause")
    val next get() = localized("Siguiente", "Next")
    val nowPlaying get() = localized("En reproducción", "Now playing")
    val albumCover get() = localized("Carátula del álbum", "Album cover")
    val player get() = localized("Reproductor", "Player")
    val controls get() = localized("Controles de reproducción", "Playback controls")
    val unknownAlbum get() = localized("Álbum desconocido", "Unknown album")
    val unknownArtist get() = localized("Artista desconocido", "Unknown artist")

    internal fun localized(es: String, en: String) = if (language == "Es") es else en

    val appearance get() = localized("Apariencia", "Appearance")
    val homeLabel get() = localized("Inicio", "Home")
    val listLabel get() = localized("Listas", "Playlists")
    val unavailable get() = localized("Este contenido ya no está disponible.", "This content is no longer available.")
    val backLabel get() = localized("Volver", "Back")
    val playbackError get() = localized("No se pudo abrir esta canción", "Unable to open this track")
    val deletionUnavailable get() = localized("Espera a que termine la operación actual y selecciona hasta 2.000 canciones.", "Wait for the current operation and select up to 2,000 tracks.")
    val palette get() = localized("Colores", "Colors")
    val backgroundTone get() = localized("Fondo", "Background")
    val textTone get() = localized("Texto", "Text")
    val accentTone get() = localized("Acento", "Accent")
    val restoreColors get() = localized("Restablecer colores", "Reset colors")
    val deleteAction get() = localized("Eliminar", "Delete")
    val editAction get() = localized("Editar", "Edit")
    val selectAllAction get() = localized("Seleccionar todo", "Select all")
    val moreActions get() = localized("Más opciones", "More options")
    val listHint get() = localized("Mantén pulsada una lista para seleccionar varias.", "Touch and hold a playlist to select several.")
    val listNamesError get() = localized("Usa nombres únicos que no estén vacíos.", "Use unique, non-empty names.")
    val listPrefix get() = localized("Prefijo", "Prefix")
    val listSuffix get() = localized("Sufijo", "Suffix")
    val commonArt get() = localized("Portada para todas", "Cover for all")
    val previewLabel get() = localized("Vista previa", "Preview")
    val inPlaylist get() = localized("Ya añadida", "Already added")
    val noResults get() = localized("Sin resultados", "No matches")
    val removeOnly get() = localized("Quitar de esta lista", "Remove from this playlist")
    val keepCover get() = localized("Conservar portadas", "Keep covers")
    val coverReadError get() = localized("No se pudo conservar el acceso a la imagen.", "Could not retain access to image.")
    val listEdit get() = localized("Editar listas", "Edit playlists")
    val listDelete get() = localized("Eliminar listas", "Delete playlists")
    val deviceWarning get() = localized("Android pedirá confirmación para borrar los archivos de audio del dispositivo.", "Android will ask you to confirm permanent deletion of the audio files.")
    val playlistSaved get() = localized("Canción añadida a la lista", "Track added to playlist")
    val listsKept get() = localized("Los archivos de música seguirán en el dispositivo.", "Your music files will stay on your device.")
    val confirmAction get() = localized("Continuar", "Continue")
    val emptyName get() = localized("Nombre", "Name")
    val albumArtLabel get() = localized("Cambiar portada", "Change artwork")
    val colorHelp get() = localized("Los tonos se adaptan al fondo para mantener el contraste.", "Tones adapt to the background to keep text legible.")
    fun deletedCount(count: Int) = if (count == 1) songDeletedToast else localized("Canciones eliminadas: $count", "Tracks deleted: $count")
    fun tracks(count: Int) = if (count == 1) localized("1 canción", "1 track") else localized("$count canciones", "$count tracks")
    fun lists(count: Int) = if (count == 1) localized("1 lista", "1 playlist") else localized("$count listas", "$count playlists")

    val previousHint get() = localized("Reiniciar canción. Pulsa dos veces para volver a la anterior.",
        "Restart track. Press twice for the previous track.")
    val welcomeTitle get() = localized("Tu música, a tu ritmo", "Your music, your way")
    val welcomeIntro get() = localized("Bienvenido a HardMusic. Escucha y organiza las canciones de tu teléfono.",
        "Welcome to HardMusic. Play and organize the songs on your phone.")
    val audioAccess get() = localized("Música y audio", "Music and audio")
    val audioReason get() = localized("Necesario para encontrar y reproducir tus canciones.",
        "Required to find and play your songs.")
    val audioEnabled get() = localized("Acceso concedido", "Access granted")
    val notificationAccess get() = localized("Notificaciones", "Notifications")
    val notificationReason get() = localized("Opcional. Muestra los controles de reproducción.",
        "Optional. Show playback controls.")
    val accessDenied get() = localized("Necesitamos acceso a tu música para abrir la biblioteca.",
        "Allow music access to open your library.")
    val accessSettings get() = localized("En Ajustes, abre Permisos y permite el acceso a tu música.",
        "In Settings, open Permissions and allow music access.")
    val openSettings get() = localized("Abrir ajustes", "Open settings")
    val allowMusic get() = localized("Permitir acceso", "Allow access")
    val welcomeContinue get() = confirmAction
    val enterLibrary get() = localized("Abrir mi biblioteca", "Open my library")
    val retryAccess get() = localized("Volver a intentar", "Try again")

    val welcome get() = localized("¡Bienvenido!", "Welcome!")

    val history get() = localized("Historial", "History")

    val newSongs get() = localized("Nuevas canciones", "New songs")

    val shuffle get() = localized("Aleatorio", "Shuffle")

    val suggestions get() = localized("Sugerencias", "Suggestions")

    val profilePlaceholder: String
        get() = "👤"

    val saveName get() = localized("Guardar nombre", "Save name")

    val languageLabel get() = localized("Idioma", "Language")

    val namePlaceholder get() = localized("Escribe tu nombre", "Enter your name")

    val songsTitle get() = localized("Canciones", "Songs")
    val albumsTitle get() = localized("Álbumes", "Albums")
    val artistsTitle get() = localized("Artistas", "Artists")

    val noSongsTitle get() = localized("No hay canciones disponibles.", "There are no songs available")

    val nextQueueOption get() = localized("Poner como siguiente", "Play next")

    val goAlbumOption get() = localized("Ir a álbum", "Go to album")

    val goArtistOption get() = localized("Ir a artista", "Go to artist")

    val addPlaylistOption get() = localized("Agregar a una lista", "Add to a playlist")

    val editLabelOption get() = localized("Editar etiquetas", "Edit tags")

    val deletePlaylistOption get() = localized("Eliminar de la lista", "Delete from the playlist")

    val deleteDeviceOption get() = localized("Eliminar del dispositivo", "Delete from the device")

    val deleteDevice11Option get() = localized("Eliminar solo disponible en Android 11+", "Delete only available on Android 11+")

    val selectPlaylistOption get() = localized("Selecciona una lista", "Select a Playlist")

    val shuffelAlbumButton get() = localized("Reproducir en aleatorio", "Shuffle play")

    val HistoryTitle get() = localized("Historial de hoy", "Daily History")

    val newSongsTitle get() = newSongs

    val noPlaylistsTitle get() = localized("No tienes listas", "You don't have any playlists")

    val newPlaylistTitle get() = localized("Nueva lista", "New Playlist")

    val namePlaylistPlaceholder get() = localized("Nombre de la lista", "Name of the playlist")

    val selectImageButton get() = localized("Seleccionar imagen", "Select Image")

    val createButton get() = localized("Crear", "Create")

    val saveButton get() = localized("Guardar", "Save")

    val cancelButton get() = localized("Cancelar", "Cancel")

    val editPlaylistOption get() = localized("Editar lista", "Edit Playlist")

    val deleteComPlaylistOption get() = localized("Eliminar lista", "Delete Playlist")

    val addSongstoPlaylistTitle get() = localized("Agrega alguna canción a la lista", "Add some songs to the playlist")

    val SettingsTitle get() = localized("Configuración", "Settings")

    val excludeAudios get() = localized("Excluir audios de WhatsApp", "Exclude WhatsApp audios")

    val searchPlaceholder get() = localized("Buscar...", "Search...")

    val loadingPlaceholder get() = localized("Cargando...", "Loading...")

    val daysOfWeek: List<String>
        get() = if (language == "Es") {
            listOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")
        } else {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        }

    val editLabelScreen get() = localized("Editor de etiquetas", "Tag editor")

    val fileRouteTitle get() = localized("Ruta de archivo", "File path")

    val coverTitle get() = localized("Carátula", "Cover")

    val useCoverButton get() = localized("Usar carátula del álbum", "Use Album Cover")

    val songTitleTitle get() = localized("Título de la canción", "Song Title")

    val artistsLabelTitle get() = localized("Artista(s)", "Artist(s)")

    val albumLabelTitle get() = localized("Álbum", "Album")

    val artistAlbumLabelTitle get() = localized("Artista del álbum", "Album artist")

    val yearLabelTitle get() = localized("Año", "Year")

    val trackNumberLabelTitle get() = localized("Número de pista", "Track Number")

    val mutipleEditionTitle get() = localized("Edición múltiple", "Edit multiple tracks")

    val noChangeText get() = localized("Sin cambio", "No Change")

    val newText get() = localized("Nuevo", "New")

    val newImageText get() = localized("Nuevo (elegir imagen)", "New (choose image)")

    val albumCoverText get() = localized("Imagen de álbum", "Album Cover")

    val queueTitle get() = localized("Cola de reproducción", "Playback queue")

    val grantedPermissionsToast get() = localized("Permisos otorgados correctamente. Reiniciando la app", "Permissions granted successfully. Restarting the app")

    val deniedPermissionsToast get() = localized("Permisos denegados. Cerrando aplicación", "Permissions denied. Closing the app")

    val songDeletedToast get() = localized("Canción eliminada", "Song deleted")

    val songNotDeletedToast get() = localized("No se pudo eliminar la canción", "Song not deleted")

    val notEditionToast get() = localized("Edición cancelada. No se concedió el permiso.", "Edit canceled. Permission was not granted.")

    val errorPermissionToast get() = localized("Error al solicitar permiso de edición", "Error requesting permission to edit")

    val notEditionSongsToast get() = notEditionToast

    val deletedSongToast get() = localized("Canción eliminada de la lista", "Song deleted from the playlist")

    val songQueueToast get() = localized("Canción agregada a la cola", "Song added to the queue")

    val songSuccessToast get() = localized("Canción actualizada correctamente", "Song updated successfully")

    val notSupportedToast get() = localized("Formato de audio no compatible", "Unsupported audio format")

    internal fun editIssue(issue: M4aIssue) = when (issue.reason) {
        M4aIssue.Reason.STRUCTURE -> localized("Estructura M4A no admitida o incompleta", "Unsupported or incomplete M4A layout")
        M4aIssue.Reason.TRACKS -> localized("Esta combinación de pistas no admite edición", "Unsupported track layout")
        M4aIssue.Reason.PROTECTED -> localized("No se puede editar audio protegido", "Protected audio cannot be edited")
        M4aIssue.Reason.CODEC -> localized("Códec M4A no admitido para edición", "Unsupported M4A codec for editing")
        M4aIssue.Reason.METADATA -> localized("Formato de metadatos M4A no admitido", "Unsupported M4A metadata format")
        M4aIssue.Reason.FRAGMENTS -> localized("Índice de fragmentos M4A no admitido", "Unsupported M4A fragment index")
        M4aIssue.Reason.ARTWORK -> localized("Elige una carátula JPG o PNG para este M4A", "Choose JPG or PNG artwork for this M4A")
        M4aIssue.Reason.VALIDATION -> localized("No se pudo validar el audio. Se conservó el original", "Audio validation failed. Original kept")
    }

    val requiredPermissionToast get() = localized("Autoriza a HardMusic a modificar los archivos seleccionados.", "Allow HardMusic to edit the selected files.")

    val errorUpdateToast get() = localized("Error al actualizar la canción", "Error updating the song")

    val SuccessSongsToast get() = localized("Canciones actualizadas correctamente", "Songs updated successfully")

    val errorUpdatesToast get() = localized("Error al actualizar canciones", "Error updating songs")

    val internetRequired get() = if (language == "Es") "Se requiere conexión a Internet" else "Internet connection required"
    val noCovers get() = if (language == "Es") "No se encontraron carátulas" else "No covers found"
    val coverError get() = if (language == "Es") "No se pudo obtener la carátula" else "Could not load cover"

    val searchOnlineButton get() = localized("Buscar online", "Search online")

    val calendarTitle get() = localized("Calendario", "Calendar")

    val english get() = localized("Inglés", "English")

    val spanish get() = localized("Español", "Spanish")
}
