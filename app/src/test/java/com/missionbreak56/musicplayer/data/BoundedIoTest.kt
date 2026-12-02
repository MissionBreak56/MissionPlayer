package com.missionbreak56.musicplayer.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

class BoundedIoTest {
    @Test
    fun readsContentAtExactLimit() {
        val expected = byteArrayOf(1, 2, 3, 4)
        assertArrayEquals(expected, BoundedIo.readBytes(ByteArrayInputStream(expected), 4))
    }

    @Test
    fun rejectsContentAboveLimit() {
        try {
            BoundedIo.readBytes(ByteArrayInputStream(byteArrayOf(1, 2, 3)), 2)
            fail("Expected IOException")
        } catch (_: IOException) {
            // Expected: the stream must stop at the configured limit.
        }
    }

    @Test
    fun copiesToOutputAndReportsByteCount() {
        val output = ByteArrayOutputStream()
        val count = BoundedIo.copy(ByteArrayInputStream(byteArrayOf(7, 8, 9)), output, 3)
        assertEquals(3L, count)
        assertArrayEquals(byteArrayOf(7, 8, 9), output.toByteArray())
    }
}
