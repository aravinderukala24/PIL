package com.example.ai

import android.util.Log
import com.example.model.DiaryEntry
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MemoryAssistantService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class MonthlyRecapResult(
    val headline: String,
    val narrative: String,
    val recurringTopics: List<String>,
    val highlights: List<String>
)

class MemoryAssistantService {
    private val summaryInstruction = content {
        text(
            "You are a warm, respectful personal diary memory companion. " +
                "Write concise, thoughtful reflections grounded strictly in the user's journal text. " +
                "Keep daily summaries to 2-3 gentle sentences without lecturing or inventing details."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = summaryInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val monthlyRecapSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short literary title for the month's chapter"),
            "narrative" to Schema.string(description = "Warm 3-4 sentence recap of the month's entries"),
            "recurringTopics" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 recurring themes or topics across the entries"
            ),
            "highlights" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 memorable moments mentioned in the entries"
            )
        )
    )

    private fun createRecapConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = monthlyRecapSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryRecapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = summaryInstruction,
            generationConfig = createRecapConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackRecapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = summaryInstruction,
            generationConfig = createRecapConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamDailySummary(entry: DiaryEntry): Flow<String> = flow {
        val prompt = buildString {
            appendLine("Summarize this diary page warmly in 2-3 sentences and note the emotional tone:")
            appendLine("Date: ${entry.dateKey}")
            if (entry.moodLabel.isNotBlank()) {
                appendLine("Mood: ${entry.moodEmoji} ${entry.moodLabel}")
            }
            if (entry.title.isNotBlank()) {
                appendLine("Title: ${entry.title}")
            }
            appendLine("Entry:")
            appendLine(entry.bodyText.take(6000))
        }

        val accumulated = StringBuilder()
        runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            accumulated.clear()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("AI returned an empty summary.")
        }
    }

    suspend fun generateMonthlyRecap(monthLabel: String, entries: List<DiaryEntry>): MonthlyRecapResult {
        val digest = entries.take(31).joinToString("\n---\n") { entry ->
            buildString {
                append("Date: ${entry.dateKey}")
                if (entry.moodLabel.isNotBlank()) append(" | Mood: ${entry.moodLabel}")
                if (entry.title.isNotBlank()) append(" | Title: ${entry.title}")
                append("\n")
                append(entry.bodyText.take(600))
            }
        }
        val prompt = "Create a monthly recap for $monthLabel based on these diary entries:\n\n$digest"

        val jsonString = runWithFallback(primaryRecapModel, fallbackRecapModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty monthly recap.")
        }

        val json = JSONObject(jsonString)
        val topicsArr = json.optJSONArray("recurringTopics")
        val topics = if (topicsArr != null) {
            (0 until topicsArr.length()).mapNotNull { topicsArr.optString(it).takeIf(String::isNotBlank) }
        } else {
            emptyList()
        }
        val highlightsArr = json.optJSONArray("highlights")
        val highlights = if (highlightsArr != null) {
            (0 until highlightsArr.length()).mapNotNull { highlightsArr.optString(it).takeIf(String::isNotBlank) }
        } else {
            emptyList()
        }

        return MonthlyRecapResult(
            headline = json.optString("headline", "$monthLabel Chapter"),
            narrative = json.optString("narrative", ""),
            recurringTopics = topics,
            highlights = highlights
        )
    }
}
