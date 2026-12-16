package com.example.hardemusic.data

import com.mpatric.mp3agic.ID3v24Tag
import com.mpatric.mp3agic.Mp3File
import java.io.RandomAccessFile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Mp3EditorTest {
    @get:Rule val directory = TemporaryFolder()

    @Test fun smallerCoverLeavesNoAudioTail() = rewrite(250000, 9000)

    @Test fun largerCoverKeepsAllFrames() = rewrite(5000, 180000)

    @Test fun equalSizeReplacesFromStart() = rewrite(12000, 12000)

    private fun rewrite(oldSize: Int, newSize: Int) {
        // MPEG-1 Layer III, 128 kbps at 44.1 kHz, no padding.
        val audio = directory.newFile("audio.mp3")
        val frame = ByteArray(417)
        byteArrayOf(0xff.toByte(), 0xfb.toByte(), 0x90.toByte(), 0x64).copyInto(frame)
        audio.outputStream().use { output ->
            repeat(500) { index ->
                frame[416] = index.toByte()
                output.write(frame)
            }
        }
        val song = directory.newFile("song.mp3")
        val edited = directory.newFile("edited.mp3")
        val first = Mp3File(audio.absolutePath)
        first.id3v2Tag = ID3v24Tag().apply { setAlbumImage(ByteArray(oldSize) { 1 }, "image/jpeg") }
        first.save(song.absolutePath)
        val next = Mp3File(song.absolutePath)
        next.id3v2Tag.setAlbumImage(ByteArray(newSize) { 2 }, "image/jpeg")
        next.save(edited.absolutePath)
        RandomAccessFile(song, "rw").use {
            it.seek(37)
            replaceContents(it.channel, edited)
        }
        assertArrayEquals(edited.readBytes(), song.readBytes())
        val result = Mp3File(song.absolutePath)
        assertEquals(first.frameCount, result.frameCount)
        assertEquals(newSize, result.id3v2Tag.albumImage.size)
        assertArrayEquals(audio.readBytes(), song.readBytes().copyOfRange(result.startOffset, result.endOffset + 1))
    }
}
