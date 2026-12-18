package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "VillageGeminiService"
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
    "deadline exceeded"
)

class VillageGeminiService {
    private val sharedSystemInstruction = content {
        text(
            "Kamu adalah penduduk desa ramah di game RPG bertani ala Harvest Moon bernama Lembah Panen. " +
                "Jawablah singkat (2-3 kalimat hangat) dalam bahasa Indonesia yang natural, akrab, dan sesuai peranmu di desa. " +
                "Jangan pernah menyebut AI, model, atau hal di luar dunia pedesaan Lembah Panen."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    /**
     * Streams a natural in-character Harvest Moon villager reply using Firebase AI Logic
     * with automatic split-timeout failover from gemini-4-hydrogen to gemini-3.5-flash-lite.
     */
    suspend fun streamNpcReply(
        npc: NpcState,
        worldState: GameWorldUiState,
        hearts: Int,
        playerQuestion: String,
        onChunk: (String) -> Unit
    ): String {
        val hh = (worldState.minuteOfDay / 60).toString().padStart(2, '0')
        val mm = (worldState.minuteOfDay % 60).toString().padStart(2, '0')
        val plantedCount = worldState.plots.count { it.cropId.isNotEmpty() }
        val prompt = buildString {
            append("Peranmu: ${npc.name} (${npc.role}). Aktivitas sekarang: ${npc.activityLabel}. ")
            append("Petani: ${worldState.appearance.farmerName}, Hari ${worldState.day} musim ${worldState.season.label}, ")
            append("jam $hh:$mm, cuaca ${worldState.weather.label}. ")
            append("Kedekatan: ${hearts / 2}/5 hati. Kebun punya $plantedCount tanaman dan ${worldState.animals.size} ternak. ")
            if (playerQuestion.isBlank()) {
                append("Sapa petani dengan obrolan hangat atau tips bertani/beternak/memasak yang relevan dengan cuaca hari ini.")
            } else {
                append("Petani berkata: \"$playerQuestion\". Balaslah secara alami sesuai karaktermu.")
            }
        }

        return runWithFallback { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
