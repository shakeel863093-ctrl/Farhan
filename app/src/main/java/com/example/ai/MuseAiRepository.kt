package com.example.ai

import android.util.Log
import com.example.model.MuseRecommendation
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MuseAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class MuseAiRepository {

    private val recommendationsSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short 3-7 word personalized headline for this vibe"),
            "songs" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Real song title"),
                        "artist" to Schema.string(description = "Real recording artist name"),
                        "language" to Schema.string(description = "Primary language of the song"),
                        "mood" to Schema.string(description = "One-word mood label"),
                        "reason" to Schema.string(description = "Concise 1-sentence reason why this matches the user")
                    )
                ),
                description = "List of 6 real, well-known songs matching the user profile and mood"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are Muse AI inside the SevenMuse music app. Recommend ONLY real, officially released songs across the user's preferred languages. Never invent fake song titles or artists. Match their listening history, favorites, mood, and custom prompt closely. Keep reasons crisp, warm, and musical."
        )
    }

    private fun createConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recommendationsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    data class MuseAiBatch(
        val headline: String,
        val recommendations: List<MuseRecommendation>
    )

    suspend fun getRecommendations(
        selectedMood: String,
        selectedLanguages: List<String>,
        favoriteArtists: List<String>,
        recentlyPlayedTitles: List<String>,
        customPrompt: String,
        onStreamingHint: (String) -> Unit
    ): MuseAiBatch {
        val prompt = buildString {
            appendLine("Recommend exactly 6 real songs tailored to this listener:")
            appendLine("Mood: $selectedMood")
            appendLine("Preferred languages: ${selectedLanguages.ifEmpty { listOf("English", "Hindi", "Korean") }.joinToString(", ")}")
            if (favoriteArtists.isNotEmpty()) {
                appendLine("Favourite artists: ${favoriteArtists.take(8).joinToString(", ")}")
            }
            if (recentlyPlayedTitles.isNotEmpty()) {
                appendLine("Recently played songs: ${recentlyPlayedTitles.take(8).joinToString(", ")}")
            }
            if (customPrompt.isNotBlank()) {
                appendLine("Specific request from user: ${customPrompt.trim()}")
            }
            appendLine("Mix well-known gems and fresh discoveries across the preferred languages.")
        }

        val jsonRaw = runWithFallback { model ->
            val buffer = StringBuilder()
            var emittedFirstChunk = false
            model.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) {
                    buffer.append(text)
                    if (!emittedFirstChunk) {
                        emittedFirstChunk = true
                        onStreamingHint("Curating songs for your $selectedMood vibe…")
                    }
                }
            }
            buffer.toString()
        }

        if (jsonRaw.isBlank()) {
            throw IllegalStateException("Muse AI returned an empty response. Please try again.")
        }

        val root = JSONObject(jsonRaw)
        val headline = root.optString("headline", "Curated for your $selectedMood mood")
        val arr = root.getJSONArray("songs")
        val recs = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    MuseRecommendation(
                        title = obj.getString("title"),
                        artist = obj.getString("artist"),
                        language = obj.optString("language", "Multi"),
                        mood = obj.optString("mood", selectedMood),
                        reason = obj.optString("reason", "Picked for your listening profile.")
                    )
                )
            }
        }
        return MuseAiBatch(headline = headline, recommendations = recs)
    }
}
