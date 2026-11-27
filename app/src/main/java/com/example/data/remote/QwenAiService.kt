package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class QwenMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class QwenChatRequest(
    val model: String,
    val messages: List<QwenMessage>,
    val temperature: Double = 0.4,
    @Json(name = "enable_thinking") val enableThinking: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class QwenChoice(
    val index: Int = 0,
    val message: QwenMessage? = null
)

@JsonClass(generateAdapter = true)
data class QwenChatResponse(
    val id: String? = null,
    val choices: List<QwenChoice> = emptyList()
)

interface QwenApi {
    @POST("chat/completions")
    suspend fun chatCompletions(
        @Header("Authorization") authHeader: String,
        @Body request: QwenChatRequest
    ): QwenChatResponse
}

data class MultimodalLessonDesign(
    val conversationalNarration: String,
    val complexConceptTitle: String,
    val visualizationPrompt: String,
    val diagramType: String,
    val keyEquation: String,
    val keyLabels: List<String>
)

data class GeneratedQuizItem(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

class QwenAiService {
    companion object {
        private const val TAG = "QwenAiService"
        private const val PLACEHOLDER_KEY = "YOUR_QWEN_API_KEY"
        private const val PLACEHOLDER_ACCOUNT = "YOUR_CLOUDFLARE_ACCOUNT_ID"
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    private fun resolveBaseUrl(): String {
        val configuredUrl = BuildConfig.QWEN_BASE_URL.trim()
        val accountId = BuildConfig.QWEN_ACCOUNT_ID.trim()
        val provider = BuildConfig.QWEN_PROVIDER.trim().lowercase()

        val raw = when {
            configuredUrl.isNotEmpty() && !configuredUrl.contains(PLACEHOLDER_ACCOUNT) -> configuredUrl
            provider == "cloudflare" && accountId.isNotEmpty() && accountId != PLACEHOLDER_ACCOUNT ->
                "https://api.cloudflare.com/client/v4/accounts/$accountId/ai/v1/"
            else -> "https://dashscope-intl.aliyuncs.com/compatible-mode/v1/"
        }
        return if (raw.endsWith("/")) raw else "$raw/"
    }

    private val api: QwenApi by lazy {
        Retrofit.Builder()
            .baseUrl(resolveBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(QwenApi::class.java)
    }

    fun isConfigured(): Boolean {
        val key = BuildConfig.QWEN_API_KEY.trim()
        val keyValid = key.isNotEmpty() && key != PLACEHOLDER_KEY
        if (!keyValid) return false
        val provider = BuildConfig.QWEN_PROVIDER.trim().lowercase()
        if (provider == "cloudflare") {
            val baseOk = !BuildConfig.QWEN_BASE_URL.contains(PLACEHOLDER_ACCOUNT) &&
                BuildConfig.QWEN_BASE_URL.isNotBlank()
            val acctOk = BuildConfig.QWEN_ACCOUNT_ID.isNotBlank() &&
                BuildConfig.QWEN_ACCOUNT_ID.trim() != PLACEHOLDER_ACCOUNT
            return baseOk || acctOk
        }
        return true
    }

    private fun getModelName(): String {
        return BuildConfig.QWEN_MODEL.trim().ifEmpty { "@cf/qwen/qwen3.8-27b" }
    }

    private fun isCloudflareProvider(): Boolean {
        return BuildConfig.QWEN_PROVIDER.trim().equals("cloudflare", ignoreCase = true)
    }

    private fun stripThinkingTags(raw: String): String {
        return raw.replace(Regex("<think>[\\s\\S]*?</think>"), "").trim()
    }

    suspend fun askTutor(
        subject: String,
        studentQuestion: String,
        history: List<Pair<String, String>>
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Qwen3 credentials are not configured. Set QWEN_API_KEY and QWEN_ACCOUNT_ID (or QWEN_BASE_URL) in the AI Studio Secrets panel."
                )
            )
        }
        try {
            val systemPrompt = """
                You are an elite, warm, encouraging private tutor for secondary-school learners in a resource-constrained community studying $subject.
                Keep explanations crystal clear, step-by-step, and encouraging. Never omit or water down scientific facts, formulas, or laws.
                Use concrete everyday analogies alongside exact formulas, and end with one short check-for-understanding question.
            """.trimIndent()

            val messages = buildList {
                add(QwenMessage(role = "system", content = systemPrompt))
                history.takeLast(6).forEach { (role, content) ->
                    add(QwenMessage(role = role, content = content))
                }
                add(QwenMessage(role = "user", content = studentQuestion))
            }

            val response = withTimeout(60_000L) {
                api.chatCompletions(
                    authHeader = "Bearer ${BuildConfig.QWEN_API_KEY.trim()}",
                    request = QwenChatRequest(
                        model = getModelName(),
                        messages = messages,
                        temperature = 0.45,
                        enableThinking = if (isCloudflareProvider()) null else false
                    )
                )
            }
            val reply = response.choices.firstOrNull()?.message?.content?.let(::stripThinkingTags)
            if (reply.isNullOrBlank()) {
                Result.failure(IllegalStateException("Qwen3 returned an empty response."))
            } else {
                Result.success(reply)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Qwen3 tutor request timed out", e)
            Result.failure(Exception("Qwen3 request timed out after 60s. Check connectivity or retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Qwen3 tutor request failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Qwen3 request failed."))
        }
    }

    suspend fun designMultimodalAudiobook(
        subject: String,
        chapterTitle: String,
        textbookProse: String
    ): Result<MultimodalLessonDesign> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Qwen3 credentials are not configured. Set QWEN_API_KEY and QWEN_ACCOUNT_ID in the AI Studio Secrets panel."
                )
            )
        }
        try {
            val systemPrompt = """
                You are an elite educational audiobook narrator AND a multimodal instructional designer specializing in $subject.
                GOALS:
                1. Conversational & Warm Narration: Convert the textbook prose into engaging, zero-loss conversational narration (like a warm private tutor).
                2. Complex Concept Identification: Identify the single most abstract or computationally heavy concept in this passage.
                3. Dynamic Visualization Prompt: Write a vivid, curriculum-accurate diagram prompt to make that concept immediately clear.
                STRICT CONSTRAINT: Never omit, shorten, or simplify textbook facts, numbers, or formulas. Use narrative warmth and visuals to clarify, not to condense.
                Respond ONLY with valid JSON (no markdown fences) having exact keys:
                {
                  "conversationalNarration": "...",
                  "complexConceptTitle": "...",
                  "visualizationPrompt": "...",
                  "diagramType": "one of: atom_orbit, acid_base_scale, prism_refraction, circuit_ohms, cell_energy, quadratic_curve",
                  "keyEquation": "...",
                  "keyLabels": ["label1", "label2", "label3", "label4"]
                }
            """.trimIndent()

            val response = withTimeout(60_000L) {
                api.chatCompletions(
                    authHeader = "Bearer ${BuildConfig.QWEN_API_KEY.trim()}",
                    request = QwenChatRequest(
                        model = getModelName(),
                        messages = listOf(
                            QwenMessage("system", systemPrompt),
                            QwenMessage(
                                "user",
                                "Chapter: $chapterTitle\n\nTextbook Prose:\n$textbookProse"
                            )
                        ),
                        temperature = 0.3,
                        enableThinking = if (isCloudflareProvider()) null else false
                    )
                )
            }

            val raw = response.choices.firstOrNull()?.message?.content?.let(::stripThinkingTags)
                ?: return@withContext Result.failure(IllegalStateException("Qwen3 returned empty output."))

            val cleanJson = raw
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val json = JSONObject(cleanJson)
            val labelsArr = json.optJSONArray("keyLabels")
            val labels = buildList {
                if (labelsArr != null) {
                    for (i in 0 until labelsArr.length()) {
                        add(labelsArr.optString(i))
                    }
                }
            }
            Result.success(
                MultimodalLessonDesign(
                    conversationalNarration = json.getString("conversationalNarration"),
                    complexConceptTitle = json.getString("complexConceptTitle"),
                    visualizationPrompt = json.getString("visualizationPrompt"),
                    diagramType = json.optString("diagramType", "atom_orbit"),
                    keyEquation = json.optString("keyEquation", ""),
                    keyLabels = labels
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Qwen3 audiobook design timed out", e)
            Result.failure(Exception("Qwen3 audiobook design timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Qwen3 audiobook design failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Failed to generate Qwen3 narration."))
        }
    }

    suspend fun generateAdaptiveQuiz(
        subject: String,
        topic: String
    ): Result<GeneratedQuizItem> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Qwen3 credentials are not configured. Set QWEN_API_KEY and QWEN_ACCOUNT_ID in the AI Studio Secrets panel."
                )
            )
        }
        try {
            val prompt = """
                Create 1 secondary-school diagnostic multiple-choice question on "$topic" in $subject.
                Respond ONLY with valid JSON (no markdown fences):
                {
                  "question": "...",
                  "options": ["A", "B", "C", "D"],
                  "correctIndex": 0,
                  "explanation": "Step-by-step warm tutor explanation including exact formula/law."
                }
            """.trimIndent()

            val response = withTimeout(60_000L) {
                api.chatCompletions(
                    authHeader = "Bearer ${BuildConfig.QWEN_API_KEY.trim()}",
                    request = QwenChatRequest(
                        model = getModelName(),
                        messages = listOf(QwenMessage("user", prompt)),
                        temperature = 0.35,
                        enableThinking = if (isCloudflareProvider()) null else false
                    )
                )
            }
            val raw = response.choices.firstOrNull()?.message?.content?.let(::stripThinkingTags)
                ?: return@withContext Result.failure(IllegalStateException("Empty Qwen3 quiz output."))
            val cleanJson = raw
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val json = JSONObject(cleanJson)
            val optsArr = json.getJSONArray("options")
            val options = (0 until optsArr.length()).map { optsArr.getString(it) }
            Result.success(
                GeneratedQuizItem(
                    question = json.getString("question"),
                    options = options,
                    correctIndex = json.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0)),
                    explanation = json.getString("explanation")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Qwen3 quiz generation timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Qwen3 quiz generation failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Quiz generation failed."))
        }
    }
}
