package com.example.hardemusic.data

import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.RandomAccessFile
import android.content.ContentValues
import android.provider.MediaStore
import android.os.Build
import android.content.Context
import android.graphics.BitmapFactory
import android.os.ParcelFileDescriptor
import com.mpatric.mp3agic.ID3v24Tag
import com.mpatric.mp3agic.Mp3File
import java.io.File
import java.nio.channels.FileChannel

data class EditPlan(val pattern: String = "", val backup: Boolean = false) {
    fun name(song: Song, extension: String = if (song.path?.endsWith(".m4a", true) == true) "m4a" else "mp3") =
        ListeningRules.fileName(pattern, song.title, song.artist, song.albumName, song.trackNumber, extension)
}

internal fun Song.audioExtension(context: Context): String? {
    val type = context.contentResolver.getType(uri)
    val suffix = (path ?: uri.toString()).substringAfterLast('.', "").lowercase()
    return when {
        suffix == "m4a" || type in setOf("audio/mp4", "audio/m4a", "audio/x-m4a") -> "m4a"
        suffix == "mp3" || type in setOf("audio/mpeg", "audio/mp3", "audio/x-mp3") -> "mp3"
        else -> null
    }
}

internal object Mp3Editor {
    fun verifyM4a(context: Context, song: Song): Long {
        val descriptor = requireNotNull(context.contentResolver.openFileDescriptor(song.uri, "r"))
        descriptor.use {
            val file = File("/proc/self/fd/" + it.fd)
            if (file.isFile && file.canRead()) return inspect(file)
        }
        val cached = File.createTempFile("scan_", ".m4a", context.cacheDir)
        try {
            requireNotNull(context.contentResolver.openInputStream(song.uri)).use { src ->
                cached.outputStream().use { src.copyTo(it) }
            }
            return inspect(cached)
        } finally { cached.delete() }
    }

    private fun inspect(file: File): Long {
        RandomAccessFile(file, "r").use { M4aTags(it).verify() }
        return audioInfo(file).second / 1000
    }

    private fun audioInfo(file: File): Pair<String, Long> {
        val reader = MediaExtractor()
        try {
            file.inputStream().use { reader.setDataSource(it.fd) }
            for (i in 0 until reader.trackCount) {
                val format = reader.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!mime.startsWith("audio/")) continue
                reader.selectTrack(i)
                val duration = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
                if (reader.sampleTrackIndex != i) throw M4aIssue(M4aIssue.Reason.VALIDATION)
                return mime to duration
            }
            throw M4aIssue(M4aIssue.Reason.TRACKS)
        } catch (e: M4aIssue) {
            throw e
        } catch (_: Exception) {
            throw M4aIssue(M4aIssue.Reason.VALIDATION)
        } finally { reader.release() }
    }

    private fun backup(context: Context, song: Song, source: File) {
        check(Build.VERSION.SDK_INT >= 29)
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, ListeningRules.fileName("{title}", song.title, "", null, null, source.extension)
                + "." + System.currentTimeMillis() + ".bak")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/HardMusic")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val target = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
        try {
            requireNotNull(resolver.openOutputStream(target)).use { output ->
                source.inputStream().use { check(it.copyTo(output) == source.length()) }
            }
            check(resolver.update(target, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null) == 1)
        } catch (e: Exception) {
            resolver.delete(target, null, null)
            throw e
        }
    }

    fun write(context: Context, song: Song, changeArt: Boolean, plan: EditPlan): Song {
        val resolver = context.contentResolver
        val uri = song.uri
        val ext = song.audioExtension(context) ?: throw UnsupportedOperationException()
        val newName = if (plan.pattern.isNotBlank()) plan.name(song, ext) else null
        val old = song.path?.let { File(it) }
        val dest = if (newName != null && old?.parentFile != null) File(old.parentFile, newName) else null
        if (newName != null) {
            require(newName != ".$ext" && dest != null)
            check(old == dest || !dest.exists())
        }
        var keepBackup = false
        val original = File.createTempFile("original_", ".$ext", context.cacheDir)
        try {
            requireNotNull(resolver.openInputStream(uri)).use { input ->
                original.outputStream().use { input.copyTo(it) }
            }
            val art = song.albumArtUri?.takeIf { changeArt }?.let { artUri ->
                val bytes = requireNotNull(resolver.openInputStream(artUri)).use { it.readBytes() }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                require(bounds.outWidth > 0 && bounds.outHeight > 0)
                bytes to requireNotNull(bounds.outMimeType)
            }
            val edited = File.createTempFile("edited_", ".$ext", context.cacheDir)
            try {
                if (ext == "m4a") {
                    if (art != null && art.second !in setOf("image/png", "image/jpeg")) throw M4aIssue(M4aIssue.Reason.ARTWORK)
                    RandomAccessFile(original, "r").use { input ->
                        M4aTags(input).write(edited, mapOf("©nam" to song.title, "©ART" to song.artist,
                            "©alb" to song.albumName.orEmpty(), "aART" to song.albumArtist.orEmpty(),
                            "©day" to song.year?.toString().orEmpty()), song.trackNumber, art?.first, art?.second == "image/png")
                    }
                    if (audioInfo(original) != audioInfo(edited)) throw M4aIssue(M4aIssue.Reason.VALIDATION)
                } else {
                    val mp3 = Mp3File(original.absolutePath)
                    val tag = mp3.id3v2Tag ?: ID3v24Tag()
                    tag.title = song.title
                    tag.artist = song.artist
                    tag.album = song.albumName.orEmpty()
                    tag.albumArtist = song.albumArtist.orEmpty()
                    tag.track = song.trackNumber?.toString().orEmpty()
                    tag.year = song.year?.toString().orEmpty()
                    if (art != null) tag.setAlbumImage(art.first, art.second)
                    mp3.id3v2Tag = tag
                    mp3.save(edited.absolutePath)
                    check(Mp3File(edited.absolutePath).frameCount == mp3.frameCount)
                }
                if (plan.backup) backup(context, song, original)
                val fd = requireNotNull(resolver.openFileDescriptor(uri, "rw"))
                ParcelFileDescriptor.AutoCloseOutputStream(fd).use { stream ->
                    val channel = stream.channel
                    check(channel.size() == original.length())
                    try {
                        replaceContents(channel, edited)
                        if (dest != null && dest != old) {
                            val values = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, dest.name) }
                            check(resolver.update(uri, values, null, null) == 1)
                        }
                    } catch (failure: Exception) {
                        try {
                            replaceContents(channel, original)
                        } catch (rollback: Exception) {
                            failure.addSuppressed(rollback)
                            // Retain a recovery copy if the provider also rejected rollback.
                            keepBackup = true
                            android.util.Log.e("Mp3Editor", "Backup: $original", failure)
                        }
                        throw failure
                    }
                }
            } finally {
                edited.delete()
            }
            return if (dest == null) song else song.copy(path = dest.absolutePath)
        } finally {
            if (!keepBackup) original.delete()
        }
    }
}

internal fun replaceContents(channel: FileChannel, source: File) {
    channel.position(0)
    source.inputStream().use { input ->
        val buffer = java.nio.ByteBuffer.allocate(64 * 1024)
        while (input.channel.read(buffer) >= 0) {
            buffer.flip()
            while (buffer.hasRemaining()) check(channel.write(buffer) > 0)
            buffer.clear()
        }
    }
    // Smaller ID3 tags must not leave the old audio tail behind.
    channel.truncate(source.length())
    channel.force(true)
    check(channel.size() == source.length())
}
