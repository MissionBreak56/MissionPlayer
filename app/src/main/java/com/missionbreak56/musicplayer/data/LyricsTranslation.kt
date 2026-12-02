package com.missionbreak56.musicplayer.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest

data class TranslatedLyricLine(
    val timeMs: Long,
    val originalText: String,
    val translatedText: String
)

/** Translation is only started by an explicit user action in the player. */
interface LyricsTranslationProvider {
    suspend fun translate(text: String, targetLanguage: String): String
    suspend fun translateBatch(texts: List<String>, targetLanguage: String): List<String> =
        texts.map { translate(it, targetLanguage) }
}

/**
 * Conservative offline language check for Portuguese lyrics. It uses common function words
 * and Portuguese-specific spelling, and requires several independent signals to avoid treating
 * short or ambiguous lyrics as Portuguese.
 */
internal object LyricsLanguageDetector {
    private val portugueseWords = setOf(
        "a", "as", "ao", "aos", "com", "como", "da", "das", "de", "dela", "dele",
        "do", "dos", "e", "ela", "elas", "ele", "eles", "em", "eu", "foi", "isso",
        "me", "meu", "minha", "mais", "mas", "na", "nas", "nem", "no", "nos",
        "nossa", "não", "o", "os", "ou", "para", "pela", "pelas", "pelo", "pelos",
        "por", "porque", "que", "quem", "se", "sem", "ser", "seu", "sua", "suas",
        "te", "tem", "tua", "tuas", "um", "uma", "você", "vocês", "vou", "pra", "pro", "tá", "tô", "cê"
    )
    private val englishWords = setOf(
        "the", "and", "you", "that", "this", "with", "for", "are", "was", "have",
        "your", "not", "but", "all", "can", "will", "love", "know", "when", "what",
        "from", "they", "she", "him", "her", "our", "out", "one", "who", "how",
        "is", "of", "to", "in", "it", "we", "my", "me"
    )

    fun isPortuguese(lines: List<LyricLine>): Boolean {
        val words = lines.asSequence()
            .flatMap { it.text.lowercase().split(Regex("[^\\p{L}]+")).asSequence() }
            .filter { it.isNotBlank() }
            .toList()
        if (words.size < 12) return false

        val portugueseCount = words.count { it in portugueseWords }
        val englishCount = words.count { it in englishWords }
        val accentedPortuguese = words.count { word ->
            word.any { it in "ãõçáàâêéíóôú" }
        }

        return (portugueseCount >= 4 && portugueseCount > englishCount) ||
            (accentedPortuguese >= 2 && portugueseCount >= 2 && portugueseCount >= englishCount)
    }
}

/**
 * Persistent translation cache. A changed source lyric produces a different hash and cannot
 * accidentally reuse an old translation. This store never modifies LyricsStore or LRC files.
 */
object LyricsTranslationStore {
    private fun directory(context: Context) =
        java.io.File(context.filesDir, "lyrics_translations").apply { mkdirs() }

    fun sourceHash(source: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun file(context: Context, songId: Long, hash: String, language: String) =
        java.io.File(directory(context), "${songId}_${hash}_${language.replace(Regex("[^A-Za-z0-9-]"), "")}.json")

    fun load(
        context: Context,
        songId: Long,
        source: String,
        targetLanguage: String
    ): List<String>? {
        val f = file(context, songId, sourceHash(source), targetLanguage)
        if (!f.isFile) return null
        return try {
            val json = JSONObject(f.readText())
            if (json.optString("sourceHash") != sourceHash(source) ||
                json.optString("language") != targetLanguage
            ) return null
            val array = json.optJSONArray("lines") ?: return null
            List(array.length()) { index -> array.optString(index) }
        } catch (_: Exception) {
            null
        }
    }

    fun save(
        context: Context,
        songId: Long,
        source: String,
        targetLanguage: String,
        translations: List<String>
    ) {
        val hash = sourceHash(source)
        val json = JSONObject()
            .put("sourceHash", hash)
            .put("language", targetLanguage)
            .put("lines", JSONArray(translations))
        val target = file(context, songId, hash, targetLanguage)
        val temporary = java.io.File(target.parentFile, target.name + ".tmp")
        temporary.writeText(json.toString())
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
    }

    fun clear(context: Context, songId: Long) {
        directory(context).listFiles()
            ?.filter { it.name.startsWith("${songId}_") }
            ?.forEach { it.delete() }
    }
}

/**
 * Translates parsed lines in their existing order. Timestamps and original text are copied
 * unchanged; blank and instrumental placeholder lines do not generate network requests.
 */
class LyricsTranslationManager(
    private val provider: LyricsTranslationProvider = FallbackLyricsTranslationProvider()
) {
    suspend fun translate(
        context: Context,
        songId: Long,
        sourceRaw: String,
        lines: List<LyricLine>,
        targetLanguage: String = "pt-BR"
    ): List<TranslatedLyricLine> {
        require(songId > 0L)
        require(targetLanguage.isNotBlank())

        // Do not translate lyrics that are already in the requested language.
        if (targetLanguage.startsWith("pt", ignoreCase = true) &&
            LyricsLanguageDetector.isPortuguese(lines)
        ) {
            return lines.map { line ->
                TranslatedLyricLine(line.timeMs, line.text, "")
            }
        }

        val cached = LyricsTranslationStore.load(context, songId, sourceRaw, targetLanguage)
        val translated = if (cached != null && cached.size == lines.size) {
            cached
        } else {
            // Group verses to avoid one HTTP round-trip per lyric line.
            val uniqueTexts = lines.map { it.text.trim() }
                .filter { it.isNotBlank() && it !in setOf("♪", "♫", "♬") }
                .distinct()
            val batches = mutableListOf<List<String>>()
            var currentBatch = mutableListOf<String>()
            var currentLength = 0
            uniqueTexts.forEach { text ->
                val extraLength = text.length + 24
                if (currentBatch.isNotEmpty() &&
                    (currentLength + extraLength > 1_200 || currentBatch.size >= 8)
                ) {
                    batches += currentBatch
                    currentBatch = mutableListOf()
                    currentLength = 0
                }
                currentBatch += text
                currentLength += extraLength
            }
            if (currentBatch.isNotEmpty()) batches += currentBatch

            val semaphore = Semaphore(3)
            val translatedByText = coroutineScope {
                batches.map { batch ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val translatedBatch = provider.translateBatch(batch, targetLanguage)
                            if (translatedBatch.size != batch.size || translatedBatch.any { it.isBlank() }) {
                                throw IOException("Incomplete translation batch")
                            }
                            batch.zip(translatedBatch)
                        }
                    }
                }.map { it.await() }.flatten().toMap()
            }
            val results = lines.map { line ->
                val text = line.text.trim()
                if (text.isBlank() || text in setOf("♪", "♫", "♬")) "" else translatedByText[text].orEmpty()
            }
            if (
                results.size != lines.size ||
                results.anyIndexed { index, value ->
                    lines[index].text.isNotBlank() &&
                        lines[index].text !in setOf("♪", "♫", "♬") &&
                        value.isBlank()
                }
            ) {
                throw IOException("Incomplete translation response")
            }
            LyricsTranslationStore.save(context, songId, sourceRaw, targetLanguage, results)
            results
        }
        return lines.mapIndexed { index, line ->
            TranslatedLyricLine(line.timeMs, line.text, translated[index])
        }
    }

    private inline fun <T> List<T>.anyIndexed(predicate: (Int, T) -> Boolean): Boolean {
        forEachIndexed { index, item -> if (predicate(index, item)) return true }
        return false
    }
}


