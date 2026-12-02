package com.missionbreak56.musicplayer.data

import android.os.Build
import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val MAX_TRANSLATION_RESPONSE_BYTES = 1024 * 1024

/**
 * Uses MyMemory's public endpoint. It does not require an API key, but it has public-service
 * quotas and availability limits. Lyrics are sent to this third-party service when requested.
 */
class MyMemoryTranslationProvider : LyricsTranslationProvider {
    override suspend fun translateBatch(texts: List<String>, targetLanguage: String): List<String> =
        coroutineScope {
            val semaphore = Semaphore(4)
            texts.map { text ->
                async(Dispatchers.IO) {
                    semaphore.withPermit { translate(text, targetLanguage) }
                }
            }.map { it.await() }
        }

    override suspend fun translate(text: String, targetLanguage: String): String =
        withContext(Dispatchers.IO) {
            if (text.isBlank()) return@withContext ""
            if (text.toByteArray(Charsets.UTF_8).size > 500) {
                throw IOException("Translation segment exceeds the service's 500-byte limit")
            }
            val query = URLEncoder.encode(text, "UTF-8")
            val language = URLEncoder.encode("autodetect|$targetLanguage", "UTF-8")
            val connection = URL(
                "https://api.mymemory.translated.net/get?q=$query&langpair=$language"
            ).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 5_000
                connection.readTimeout = 10_000
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "MissionPlayer/2.7")
                val code = connection.responseCode
                if (code !in 200..299) throw IOException("Translation service HTTP $code")
                val body = String(BoundedIo.readBytes(connection.inputStream, MAX_TRANSLATION_RESPONSE_BYTES), Charsets.UTF_8)
                val json = JSONObject(body)
                if (json.optInt("responseStatus", 0) != 200) {
                    throw IOException(json.optString("responseDetails", "Translation unavailable"))
                }
                val translated = json.optJSONObject("responseData")
                    ?.optString("translatedText").orEmpty()
                if (translated.isBlank()) throw IOException("Translation service returned an empty result")
                if (Build.VERSION.SDK_INT >= 24) {
                    Html.fromHtml(translated, Html.FROM_HTML_MODE_LEGACY).toString()
                } else {
                    @Suppress("DEPRECATION")
                    Html.fromHtml(translated).toString()
                }
            } finally {
                connection.disconnect()
            }
        }
}

/**
 * Google Translate's web endpoint is a secondary provider. It is undocumented and can change
 * or throttle requests, so it must never be the only translation path.
 */
/**
 * Google web endpoint; supports batching several verses into a single HTTP request.
 * It is undocumented and may throttle requests, so independent fallbacks remain available.
 */
class GoogleWebTranslationProvider : LyricsTranslationProvider {
    override suspend fun translateBatch(texts: List<String>, targetLanguage: String): List<String> =
        withContext(Dispatchers.IO) {
            if (texts.isEmpty()) return@withContext emptyList()
            if (texts.size == 1) return@withContext listOf(translate(texts[0], targetLanguage))
            val marker = "__MP_LINE_SPLIT_7F3A__"
            val combined = texts.joinToString("\n$marker\n")
            val target = targetLanguage.substringBefore('-').ifBlank { "pt" }
            val query = URLEncoder.encode(combined, "UTF-8")
            val url = URL(
                "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$target&dt=t&q=$query"
            )
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 5_000
                connection.readTimeout = 12_000
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 MissionPlayer")
                val code = connection.responseCode
                if (code !in 200..299) throw IOException("Google translation HTTP $code")
                val body = String(BoundedIo.readBytes(connection.inputStream, MAX_TRANSLATION_RESPONSE_BYTES), Charsets.UTF_8)
                val segments = JSONArray(body).optJSONArray(0)
                    ?: throw IOException("Invalid Google translation response")
                val translated = buildString {
                    for (index in 0 until segments.length()) {
                        val segment = segments.optJSONArray(index) ?: continue
                        append(segment.optString(0))
                    }
                }.trim()
                val parts = translated.split(marker).map { it.trim() }
                if (parts.size != texts.size || parts.any { it.isBlank() }) {
                    throw IOException("Google translation changed the verse separators")
                }
                parts
            } finally {
                connection.disconnect()
            }
        }

    override suspend fun translate(text: String, targetLanguage: String): String =
        withContext(Dispatchers.IO) {
            if (text.isBlank()) return@withContext ""
            val target = targetLanguage.substringBefore('-').ifBlank { "pt" }
            val query = URLEncoder.encode(text, "UTF-8")
            val url = URL(
                "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$target&dt=t&q=$query"
            )
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 5_000
                connection.readTimeout = 12_000
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 MissionPlayer")
                val code = connection.responseCode
                if (code !in 200..299) throw IOException("Google translation HTTP $code")
                val body = String(BoundedIo.readBytes(connection.inputStream, MAX_TRANSLATION_RESPONSE_BYTES), Charsets.UTF_8)
                val segments = JSONArray(body).optJSONArray(0)
                    ?: throw IOException("Invalid Google translation response")
                val translated = buildString {
                    for (index in 0 until segments.length()) {
                        val segment = segments.optJSONArray(index) ?: continue
                        append(segment.optString(0))
                    }
                }.trim()
                if (translated.isBlank()) throw IOException("Google translation returned an empty result")
                translated
            } finally {
                connection.disconnect()
            }
        }
}

/**
 * Apertium is a rule-based fallback with a limited language-pair catalogue. Restrict it to
 * English-looking input because this public APY endpoint requires an explicit source language.
 */
class ApertiumEnglishPortugueseProvider : LyricsTranslationProvider {
    override suspend fun translate(text: String, targetLanguage: String): String =
        withContext(Dispatchers.IO) {
            if (text.isBlank()) return@withContext ""
            if (!looksLikeEnglish(text)) throw IOException("Apertium supports English source text only")
            val query = URLEncoder.encode(text, "UTF-8")
            val url = URL(
                "https://apertium.org/apy/translate?langpair=en%7Cpt&markUnknown=no&format=txt&q=$query"
            )
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 5_000
                connection.readTimeout = 10_000
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "MissionPlayer/2.7")
                val code = connection.responseCode
                if (code !in 200..299) throw IOException("Apertium translation HTTP $code")
                val body = String(BoundedIo.readBytes(connection.inputStream, MAX_TRANSLATION_RESPONSE_BYTES), Charsets.UTF_8)
                val json = JSONObject(body)
                if (json.optInt("responseStatus", 0) != 200) {
                    throw IOException(json.optString("responseDetails", "Apertium unavailable"))
                }
                val translated = json.optJSONObject("responseData")
                    ?.optString("translatedText").orEmpty().trim()
                if (translated.isBlank()) throw IOException("Apertium returned an empty result")
                translated
            } finally {
                connection.disconnect()
            }
        }

    private fun looksLikeEnglish(text: String): Boolean {
        val words = text.lowercase().split(Regex("[^a-z']+")).filter { it.length > 1 }
        if (words.size < 3) return false
        val common = setOf(
            "the", "and", "you", "that", "this", "with", "for", "are", "was", "have",
            "your", "not", "but", "all", "can", "will", "love", "know", "when", "what",
            "from", "they", "she", "him", "her", "our", "out", "one", "who", "how"
        )
        return words.count { it in common } >= 2
    }
}

/** Tries independent providers in order and propagates cancellation immediately. */
class FallbackLyricsTranslationProvider(
    private val providers: List<LyricsTranslationProvider> = listOf(
        GoogleWebTranslationProvider(),
        MyMemoryTranslationProvider(),
        ApertiumEnglishPortugueseProvider()
    )
) : LyricsTranslationProvider {
    override suspend fun translate(text: String, targetLanguage: String): String =
        translateBatch(listOf(text), targetLanguage).first()

    override suspend fun translateBatch(texts: List<String>, targetLanguage: String): List<String> {
        var lastError: Exception? = null
        for (provider in providers) {
            try {
                val result = provider.translateBatch(texts, targetLanguage).map { it.trim() }
                if (result.size == texts.size && result.all { it.isNotBlank() }) return result
                lastError = IOException("Translation provider returned an incomplete batch")
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: IOException) {
                lastError = error
            } catch (error: org.json.JSONException) {
                lastError = error
            }
        }
        throw IOException("All translation providers failed", lastError)
    }
}
