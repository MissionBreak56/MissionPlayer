package com.missionbreak56.musicplayer.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

/**
 * Copy of the last song list on disk, so the lists can appear instantly when the app opens
 * while the real MediaStore scan runs in the background.
 */
object SongCache {
    private const val FILE_NAME = "song_cache.bin"
    private const val VERSION = 1
    private const val MAX_SONGS = 250_000
    private const val MAX_CACHE_BYTES = 64L * 1024 * 1024

    fun exists(context: Context): Boolean {
        val file = File(context.filesDir, FILE_NAME)
        return file.isFile && file.length() in 1..MAX_CACHE_BYTES
    }

    fun read(context: Context): List<Song>? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.isFile || file.length() !in 8..MAX_CACHE_BYTES) return null
        return try {
            DataInputStream(BufferedInputStream(file.inputStream(), 64 * 1024)).use { input ->
                if (input.readInt() != VERSION) return null
                val count = input.readInt()
                if (count !in 0..MAX_SONGS) return null
                val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                val songs = ArrayList<Song>(count)
                repeat(count) {
                    val id = input.readLong()
                    if (id <= 0L) return null
                    songs += Song(
                        id = id,
                        title = input.readUTF(),
                        artist = input.readUTF(),
                        album = input.readUTF(),
                        albumId = input.readLong(),
                        durationMs = input.readLong(),
                        uri = ContentUris.withAppendedId(collection, id),
                        dateAdded = input.readLong(),
                        track = input.readInt(),
                        path = input.readUTF()
                    )
                }
                if (input.read() != -1) return null
                songs
            }
        } catch (_: Exception) {
            null
        }
    }

    fun write(context: Context, songs: List<Song>) {
        val target = File(context.filesDir, FILE_NAME)
        val temp = File(context.filesDir, "$FILE_NAME.tmp")
        if (songs.size > MAX_SONGS) return
        try {
            DataOutputStream(BufferedOutputStream(temp.outputStream(), 64 * 1024)).use { out ->
                out.writeInt(VERSION)
                out.writeInt(songs.size)
                for (s in songs) {
                    out.writeLong(s.id)
                    out.writeUTF(s.title)
                    out.writeUTF(s.artist)
                    out.writeUTF(s.album)
                    out.writeLong(s.albumId)
                    out.writeLong(s.durationMs)
                    out.writeLong(s.dateAdded)
                    out.writeInt(s.track)
                    out.writeUTF(s.path)
                }
            }
            if (temp.length() > MAX_CACHE_BYTES || !temp.renameTo(target)) {
                // Keep the previous valid cache if the replacement cannot be committed.
                temp.delete()
            }
        } catch (_: Exception) {
            temp.delete()
        }
    }
}
