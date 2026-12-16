package com.example.hardemusic.data

import java.io.File
import com.example.hardemusic.data.M4aIssue.Reason
import java.io.RandomAccessFile

internal class M4aIssue(val reason: Reason) : UnsupportedOperationException(reason.name) {
    enum class Reason { STRUCTURE, TRACKS, PROTECTED, CODEC, METADATA, FRAGMENTS, ARTWORK, VALIDATION }
}

/** Validate before opening the output. Keep media bytes intact. */
internal class M4aTags(private val input: RandomAccessFile) {
    private data class Box(val type: String, val start: Long, val end: Long)
    private val buffer = ByteArray(65536)
    private lateinit var out: RandomAccessFile

    private fun supported(ok: Boolean, reason: Reason = Reason.STRUCTURE) {
        if (!ok) throw M4aIssue(reason)
    }

    private fun boxes(start: Long, end: Long): List<Box> = buildList {
        var pos = start
        supported(start <= end)
        while (pos < end) {
            supported(size < 65536 && end - pos >= 8)
            input.seek(pos)
            var length = input.readInt().toLong() and 0xffffffffL
            val name = ByteArray(4).also { input.readFully(it) }.toString(Charsets.ISO_8859_1)
            if (length == 1L && name == "mdat" && end - pos >= 16) {
                length = input.readLong()
                supported(length >= 16)
            }
            if (length == 0L && name == "mdat" && end - pos <= 0xffffffffL) length = end - pos
            supported(length in 8..(end - pos))
            add(Box(name, pos, pos + length))
            pos += length
        }
    }

    private fun children(parent: Box?, skip: Int = 0) =
        if (parent == null) emptyList() else boxes(parent.start + 8 + skip, parent.end)

    private fun List<Box>.unique(type: String): Box? {
        supported(count { it.type == type } <= 1)
        return find { it.type == type }
    }

    private fun copy(box: Box, clear: Boolean = false) {
        input.seek(box.start)
        var remaining = box.end - box.start
        if (box.type == "mdat") {
            val size = input.readInt()
            out.writeInt(if (size == 0) remaining.toInt() else size)
            remaining -= 4
        }
        if (clear) {
            out.writeInt(remaining.toInt())
            out.writeBytes("free")
            buffer.fill(0)
            remaining -= 8
        }
        while (remaining > 0) {
            val count = minOf(remaining, buffer.size.toLong()).toInt()
            if (!clear) input.readFully(buffer, 0, count)
            out.write(buffer, 0, count)
            remaining -= count
        }
    }

    private fun box(name: String, body: () -> Unit) {
        val start = out.filePointer
        out.writeInt(0)
        out.writeBytes(name)
        body()
        val end = out.filePointer
        supported(end - start <= Int.MAX_VALUE)
        out.seek(start)
        out.writeInt((end - start).toInt())
        out.seek(end)
    }

    private fun tag(key: String, kind: Int, bytes: ByteArray) = box(key) {
        box("data") { out.writeInt(kind); out.writeInt(0); out.write(bytes) }
    }

    // Fragment-relative offsets stay valid when the entire segment moves.
    // Absolute references in tfhd and tfra must follow the relocated fragments.
    private data class Pointer(val at: Long, val value: Long, val width: Int)

    private fun pointers(tail: List<Box>): List<Pointer> = buildList {
        val starts = tail.filter { it.type == "moof" }.mapTo(hashSetOf()) { it.start }
        fun requireLayout(ok: Boolean) = supported(ok, Reason.FRAGMENTS)
        for (entry in tail) when (entry.type) {
            "moof" -> {
                val traf = children(entry).unique("traf") ?: throw M4aIssue(Reason.FRAGMENTS)
                val fields = children(traf)
                requireLayout(fields.none { it.type == "saio" || it.type == "senc" })
                val header = fields.unique("tfhd") ?: throw M4aIssue(Reason.FRAGMENTS)
                requireLayout(header.end - header.start >= 16)
                input.seek(header.start + 8)
                if (input.readInt() and 1 != 0) {
                    requireLayout(header.end - header.start >= 24)
                    input.seek(header.start + 16)
                    val base = input.readLong()
                    requireLayout(base == entry.start)
                    add(Pointer(header.start + 16, base, 8))
                }
            }
            "mfra" -> for (index in children(entry).filter { it.type == "tfra" }) {
                requireLayout(index.end - index.start >= 24)
                input.seek(index.start + 8)
                val version = input.readInt() ushr 24
                requireLayout(version <= 1)
                val width = if (version == 1) 8 else 4
                input.readInt()
                val lengths = input.readInt()
                val stride = 2 * width + 3 + (lengths and 3) + ((lengths shr 2) and 3) + ((lengths shr 4) and 3)
                val count = input.readInt()
                requireLayout(count in 0..starts.size && index.start + 24 + count.toLong() * stride == index.end)
                repeat(count) { i ->
                    val at = index.start + 24 + i * stride + width
                    input.seek(at)
                    val base = if (width == 8) input.readLong() else input.readInt().toLong() and 0xffffffffL
                    requireLayout(base in starts)
                    add(Pointer(at, base, width))
                }
            }
        }
    }

    fun verify() { prepare(emptyMap(), null, null, false) }

    fun write(target: File, text: Map<String, String>, track: Int?, cover: ByteArray?, png: Boolean) {
        val render = prepare(text, track, cover, png)
        RandomAccessFile(target, "rw").use {
            out = it
            out.setLength(0)
            render()
        }
    }

    private fun prepare(text: Map<String, String>, track: Int?, cover: ByteArray?, png: Boolean): () -> Unit {
        val top = boxes(0, input.length())
        val movie = top.unique("moov") ?: throw M4aIssue(Reason.STRUCTURE)
        supported(top.any { it.type == "ftyp" } && top.any { it.type == "mdat" })
        val parts = children(movie)
        supported((top + parts).none { it.type == "pssh" }, Reason.PROTECTED)
        val fragmented = top.any { it.type == "moof" }
        val tail = top.dropWhile { it != movie }.drop(1)
        val common = setOf("ftyp", "free", "skip", "mdat", "moov", "wide", "uuid")
        val segments = setOf("moof", "sidx", "styp", "mfra", "emsg", "prft")
        supported(top.all { it.type in common || (fragmented && it.start > movie.start && it.type in segments) })
        if (fragmented) {
            supported(parts.any { it.type == "mvex" } && top.none { it.type == "mdat" && it.start < movie.start },
                Reason.FRAGMENTS)
        }
        val tracks = parts.filter { it.type == "trak" }
        supported(!fragmented || tracks.size == 1, Reason.TRACKS)
        val audio = tracks.map { children(children(it).unique("mdia")) }.singleOrNull { media ->
            val handler = media.unique("hdlr") ?: throw M4aIssue(Reason.TRACKS)
            supported(handler.end - handler.start >= 20)
            input.seek(handler.start + 16)
            input.readInt() == 0x736f756e
        } ?: throw M4aIssue(Reason.TRACKS)
        val table = children(children(audio.unique("minf")).unique("stbl"))
        if (fragmented) {
            for (offset in table.filter { it.type == "stco" || it.type == "co64" }) {
                supported(offset.end - offset.start >= 16)
                input.seek(offset.start + 12)
                supported(input.readInt() == 0, Reason.FRAGMENTS)
            }
        }
        val fixes = if (fragmented) pointers(tail) else emptyList()
        val desc = table.unique("stsd") ?: throw M4aIssue(Reason.CODEC)
        supported(desc.end - desc.start >= 24)
        val entries = children(desc, 8)
        input.seek(desc.start + 12)
        supported(entries.isNotEmpty() && entries.size == input.readInt())
        supported(entries.none { it.type == "enca" || it.type == "drms" }, Reason.PROTECTED)
        supported(entries.all { it.type == "mp4a" || it.type == "alac" }, Reason.CODEC)
        val user = children(parts.unique("udta"))
        val meta = user.unique("meta")
        val headers = children(meta, 4)
        val handler = headers.unique("hdlr")
        supported(headers.none { it.type == "keys" }, Reason.METADATA)
        if (handler != null) {
            supported(handler.end - handler.start >= 20)
            input.seek(handler.start + 16)
            supported(input.readInt() == 0x6d646972, Reason.METADATA)
        }
        val tags = children(headers.unique("ilst"))
        val number = ByteArray(8)
        tags.unique("trkn")?.let {
            val data = children(it).unique("data") ?: throw M4aIssue(Reason.METADATA)
            supported(data.end - data.start >= 22)
            input.seek(data.start + 16)
            input.readFully(number, 0, 6) // Keep the album track count.
        }
        require(track == null || track in 0..65535)
        number[2] = ((track ?: 0) ushr 8).toByte()
        number[3] = (track ?: 0).toByte()

        return {
            for (entry in top) {
                if (fragmented && entry == movie) break
                if (entry != movie) copy(entry)
                else if (entry != top.last()) copy(entry, clear = true)
            }
            box("moov") {
                parts.filterNot { it.type == "udta" }.forEach { copy(it) }
                box("udta") {
                    user.filterNot { it.type == "meta" }.forEach { copy(it) }
                    box("meta") {
                        out.writeInt(0)
                        if (handler == null) box("hdlr") {
                            out.writeLong(0); out.writeBytes("mdirappl"); out.writeLong(0); out.writeByte(0)
                        }
                        headers.filterNot { it.type == "ilst" }.forEach { copy(it) }
                        box("ilst") {
                            tags.filterNot { it.type in text || it.type == "trkn" ||
                                (cover != null && it.type == "covr") }.forEach { copy(it) }
                            text.forEach { (key, value) -> if (value.isNotBlank()) tag(key, 1, value.toByteArray()) }
                            if (track != null || number[4] != 0.toByte() || number[5] != 0.toByte()) tag("trkn", 0, number)
                            if (cover != null) tag("covr", if (png) 14 else 13, cover)
                        }
                    }
                }
            }
            if (fragmented) {
                val delta = out.filePointer - movie.end
                tail.forEach { copy(it) }
                for (fix in fixes) {
                    out.seek(fix.at + delta)
                    val value = fix.value + delta
                    if (fix.width == 8) out.writeLong(value)
                    else {
                        supported(value in 0..0xffffffffL, Reason.FRAGMENTS)
                        out.writeInt(value.toInt())
                    }
                }
            }
        }
    }
}
