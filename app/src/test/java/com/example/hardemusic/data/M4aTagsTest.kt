package com.example.hardemusic.data

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import org.junit.Assert.*
import org.junit.Test

class M4aTagsTest {
    private fun box(type: String, bytes: ByteArray) = ByteBuffer.allocate(8 + bytes.size)
        .putInt(8 + bytes.size).put(type.toByteArray()).put(bytes).array()

    private val header = box("ftyp", "M4A ".toByteArray())
    private val frames = box("mdat", ByteArray(70000) { it.toByte() })
    private val handler = box("hdlr", ByteArray(8) + "soun".toByteArray())
    private val desc = box("stsd", ByteArray(7) + byteArrayOf(1) + box("mp4a", ByteArray(8)))
    private val movie = box("moov", box("trak", box("mdia",
        handler + box("minf", box("stbl", desc)))))

    private fun edit(bytes: ByteArray): ByteArray {
        val source = File.createTempFile("input", ".m4a")
        val target = File.createTempFile("output", ".m4a")
        try {
            source.writeBytes(bytes)
            RandomAccessFile(source, "r").use {
                M4aTags(it).write(target, mapOf("©nam" to "Álbum"), 1, null, false)
            }
            return target.readBytes()
        } finally { source.delete(); target.delete() }
    }

    @Test fun preservesOffsetsAndDoesNotGrowOnRepeatedEdits() {
        for (prefix in listOf(header, header + movie)) {
            val edited = edit(prefix + frames + if (prefix === header) movie else byteArrayOf())
            assertArrayEquals(frames, edited.copyOfRange(prefix.size, prefix.size + frames.size))
            assertArrayEquals(edited, edit(edited))
        }
    }

    @Test(expected = UnsupportedOperationException::class)
    fun rejectsTruncatedData() { edit(header + movie + frames.dropLast(1).toByteArray()) }

    @Test(expected = UnsupportedOperationException::class)
    fun rejectsIncompleteFragments() { edit(header + movie + box("moof", ByteArray(8)) + frames) }

    @Test fun keepsM4aExtension() {
        assertEquals("A.m4a", ListeningRules.fileName("{title}.m4a", "A", "B", "", 0, "m4a"))
    }

    @Test fun relativeFragmentsKeepTheirMediaAndIndex() {
        val fragmented = box("moov", movie.copyOfRange(8, movie.size) + box("mvex", ByteArray(0)))
        val tfhd = box("tfhd", byteArrayOf(0, 2, 0, 0, 0, 0, 0, 1))
        val segment = box("moof", box("traf", tfhd)) + frames
        val edited = edit(header + fragmented + segment)
        assertArrayEquals(segment, edited.takeLast(segment.size).toByteArray())
        assertArrayEquals(edited, edit(edited))
    }

    @Test fun verifyAndWriteRejectTheSameProtectedFile() {
        val bytes = header + movie + box("pssh", ByteArray(8)) + frames
        val source = File.createTempFile("protected", ".m4a")
        try {
            source.writeBytes(bytes)
            val failure = runCatching {
                RandomAccessFile(source, "r").use { M4aTags(it).verify() }
            }.exceptionOrNull() as M4aIssue
            assertEquals(M4aIssue.Reason.PROTECTED, failure.reason)
            assertEquals(failure.reason, (runCatching { edit(bytes) }.exceptionOrNull() as M4aIssue).reason)
        } finally { source.delete() }
    }
}
