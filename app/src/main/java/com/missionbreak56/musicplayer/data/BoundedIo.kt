package com.missionbreak56.musicplayer.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Reads or copies untrusted streams without allowing unbounded decompression or response bodies. */
internal object BoundedIo {
    fun readBytes(input: InputStream, maxBytes: Int): ByteArray {
        require(maxBytes >= 0) { "maxBytes must not be negative" }
        val output = ByteArrayOutputStream(minOf(maxBytes, 8192))
        copy(input, output, maxBytes.toLong())
        return output.toByteArray()
    }

    @Throws(IOException::class)
    fun copy(input: InputStream, output: OutputStream?, maxBytes: Long): Long {
        if (maxBytes < 0L) throw IOException("stream size limit exceeded")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) {
                break
            }
            if (count > 0) {
                if (count.toLong() > maxBytes - total) {
                    throw IOException("stream exceeds the $maxBytes byte limit")
                }
                output?.write(buffer, 0, count)
                total += count
            }
        }
        return total
    }
}
