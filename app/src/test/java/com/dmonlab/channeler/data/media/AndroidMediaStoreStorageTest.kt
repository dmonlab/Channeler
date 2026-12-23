package com.dmonlab.channeler.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

class AndroidMediaStoreStorageTest {

    @Test
    fun writeAndCloseMediaStreamCopiesFlushesAndClosesOnSuccess() {
        val payload = "hello media".toByteArray()
        val sink = ByteArrayOutputStream()
        var flushed = false
        var closed = false
        val output = object : OutputStream() {
            override fun write(b: Int) = sink.write(b)
            override fun write(b: ByteArray, off: Int, len: Int) = sink.write(b, off, len)
            override fun flush() {
                flushed = true
            }
            override fun close() {
                closed = true
            }
        }
        val progress = mutableListOf<Long>()

        val bytes = writeAndCloseMediaStream(
            inputStream = ByteArrayInputStream(payload),
            output = output,
            expectedBytes = payload.size.toLong(),
            onProgress = { downloaded, _ -> progress += downloaded },
        )

        assertEquals(payload.size.toLong(), bytes)
        assertEquals("hello media", sink.toString())
        assertTrue(flushed)
        assertTrue(closed)
        assertEquals(listOf(payload.size.toLong()), progress)
    }

    @Test
    fun writeAndCloseMediaStreamThrowsWhenCloseFails() {
        val output = object : OutputStream() {
            override fun write(b: Int) = Unit
            override fun write(b: ByteArray, off: Int, len: Int) = Unit
            override fun close() {
                throw IOException("delayed commit failure")
            }
        }

        try {
            writeAndCloseMediaStream(
                inputStream = ByteArrayInputStream("abc".toByteArray()),
                output = output,
                expectedBytes = 3L,
                onProgress = { _, _ -> },
            )
            fail("Expected MediaStorageException when close() fails")
        } catch (e: MediaStorageException) {
            assertEquals(MediaStorageFailure.WRITE_FAILED, e.failure)
        }
    }

    @Test
    fun writeAndCloseMediaStreamMapsOutOfSpaceOnClose() {
        val output = object : OutputStream() {
            override fun write(b: Int) = Unit
            override fun write(b: ByteArray, off: Int, len: Int) = Unit
            override fun close() {
                throw IOException("write failed: ENOSPC (No space left on device)")
            }
        }

        try {
            writeAndCloseMediaStream(
                inputStream = ByteArrayInputStream("abc".toByteArray()),
                output = output,
                expectedBytes = 3L,
                onProgress = { _, _ -> },
            )
            fail("Expected MediaStorageException(OUT_OF_SPACE) when close() hits ENOSPC")
        } catch (e: MediaStorageException) {
            assertEquals(MediaStorageFailure.OUT_OF_SPACE, e.failure)
        }
    }

    @Test
    fun writeAndCloseMediaStreamPreservesPrimaryReadFailureWhenCloseAlsoFails() {
        val failingInput = object : InputStream() {
            override fun read(): Int = throw IOException("network reset")
            override fun read(b: ByteArray, off: Int, len: Int): Int =
                throw IOException("network reset")
        }
        val failingCloseOutput = object : OutputStream() {
            override fun write(b: Int) = Unit
            override fun close() {
                throw IOException("close error")
            }
        }

        try {
            writeAndCloseMediaStream(
                inputStream = failingInput,
                output = failingCloseOutput,
                expectedBytes = 10L,
                onProgress = { _, _ -> },
            )
            fail("Expected MediaStorageException(READ_FAILED)")
        } catch (e: MediaStorageException) {
            assertEquals(MediaStorageFailure.READ_FAILED, e.failure)
            assertEquals(1, e.suppressed.size)
        }
    }
}
