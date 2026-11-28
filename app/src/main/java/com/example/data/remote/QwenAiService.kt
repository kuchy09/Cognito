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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

@JsonClass(generateAdapter = true)
data class QwenMessage(
    val role: String = "assistant",
    val content: String? = null,
    @Json(name = "reasoning_content") val reasoningContent: String? = null
)

@JsonClass(generateAdapter = true)
data class QwenChatRequest(
    val model: String,
    val messages: List<QwenMessage>,
    val temperature: Double = 0.4,
    @Json(name = "max_tokens") val maxTokens: Int? = 1400,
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
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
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

    private fun JSONObject.optNonNullString(key: String): String {
        if (!has(key) || isNull(key)) return ""
        val value = opt(key) ?: return ""
        if (value === JSONObject.NULL) return ""
        return when (value) {
            is JSONArray -> buildString {
                for (i in 0 until value.length()) {
                    val item = value.opt(i)
                    when (item) {
                        is JSONObject -> append(item.optNonNullString("text").ifEmpty { item.optNonNullString("content") })
                        is String -> append(item)
                    }
                }
            }
            else -> {
                val s = value.toString()
                if (s == "null") "" else s
            }
        }
    }

    private fun stripThinkingTags(raw: String, salvageUnclosedIfEmpty: Boolean = false): String {
        val withoutClosed = raw.replace(Regex("<think>[\\s\\S]*?</think>"), "")
        val openIdx = withoutClosed.indexOf("<think>")
        val stripped = if (openIdx != -1) {
            withoutClosed.substring(0, openIdx).trim()
        } else {
            withoutClosed.trim()
        }
        if (stripped.isNotEmpty() || !salvageUnclosedIfEmpty) return stripped
        return raw.replace("<think>", "")
            .replace("</think>", "")
            .trim()
    }

    private data class ParsedChunk(
        val content: String = "",
        val reasoning: String = "",
        val errorMessage: String? = null
    )

    private data class TutorExchangeOutcome(
        val visibleText: String,
        val reasoningText: String,
        val errorMessage: String? = null
    )

    suspend fun askTutor(
        subject: String,
        studentQuestion: String,
        history: List<Pair<String, String>>,
        libraryContext: String = "",
        learnerProfileContext: String = "",
        fastMode: Boolean = true,
        onPartialResponse: (String) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Qwen3 credentials are not configured. Set QWEN_API_KEY and QWEN_ACCOUNT_ID (or QWEN_BASE_URL) in the AI Studio Secrets panel."
                )
            )
        }
        try {
            val d = '$'
            val dd = "$$"
            val systemPrompt = buildString {
                append("You are Sage, a warm, personalized STEM tutor connected to the learner's Cognito Library for ")
                append(subject)
                append(".\n")
                append("RULES:\n")
                append("1. LIBRARY-FIRST: Answer from the provided Library books/passages first and cite the exact book title & chapter. Only add outside content if the topic is absent from those passages (briefly note when supplementing).\n")
                append("2. ADAPTIVE: Match the learner's level below (steps, analogies, rigor) and end with 1 short check question.\n")
                append("3. FORMATTING: Use concise Markdown and LaTeX math (").append(d).append("...").append(d).append(" inline, ").append(dd).append("...").append(dd).append(" block equations).\n")
                if (fastMode) {
                    append("4. CONCISE SPEED: Be clear, direct, and focused—avoid unnecessary filler.\n")
                }
                if (libraryContext.isNotBlank()) {
                    append("\n").append(libraryContext).append("\n")
                }
                if (learnerProfileContext.isNotBlank()) {
                    append(learnerProfileContext).append("\n")
                }
            }

            val historyLimit = if (fastMode) 2 else 4
            val historyMaxChars = if (fastMode) 350 else 650

            // Attempt 1: Live SSE streaming for instant first-token delivery
            val primaryOutcome = withTimeout(115_000L) {
                executeTutorCall(
                    systemPrompt = systemPrompt,
                    history = history.takeLast(historyLimit),
                    historyMaxChars = historyMaxChars,
                    studentQuestion = studentQuestion,
                    useNoThinkHint = getModelName().contains("qwen3", ignoreCase = true) && fastMode,
                    maxTokens = if (fastMode) 1200 else 2048,
                    stream = true,
                    onPartialResponse = onPartialResponse
                )
            }

            if (primaryOutcome.visibleText.isNotBlank()) {
                return@withContext Result.success(primaryOutcome.visibleText)
            }

            // Attempt 2 (Automatic non-streaming recovery): handles providers/models where stream=true
            // yields null deltas, emits only reasoning within max_tokens, or drops [DONE] early.
            Log.w(
                TAG,
                "Primary stream returned empty visible content (reasoningLen=${primaryOutcome.reasoningText.length}, err=${primaryOutcome.errorMessage}); retrying non-streaming."
            )
            val fallbackOutcome = withTimeout(115_000L) {
                executeTutorCall(
                    systemPrompt = systemPrompt,
                    history = history.takeLast(historyLimit),
                    historyMaxChars = historyMaxChars,
                    studentQuestion = studentQuestion,
                    useNoThinkHint = false,
                    maxTokens = 2048,
                    stream = false,
                    onPartialResponse = onPartialResponse
                )
            }

            val resolvedReply = when {
                fallbackOutcome.visibleText.isNotBlank() -> fallbackOutcome.visibleText
                fallbackOutcome.reasoningText.isNotBlank() -> fallbackOutcome.reasoningText
                primaryOutcome.reasoningText.isNotBlank() -> primaryOutcome.reasoningText
                else -> ""
            }

            if (resolvedReply.isNotBlank()) {
                onPartialResponse(resolvedReply)
                Result.success(resolvedReply)
            } else {
                val upstreamError = fallbackOutcome.errorMessage ?: primaryOutcome.errorMessage
                Result.failure(
                    IllegalStateException(
                        upstreamError ?: "Qwen3 returned no answer tokens. Check QWEN_MODEL / QWEN_BASE_URL in Secrets and tap Retry."
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Qwen3 tutor request timed out", e)
            Result.failure(Exception("Qwen3 request timed out. Tap Retry or switch to Fast mode."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Qwen3 tutor request failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Qwen3 request failed."))
        }
    }

    private suspend fun executeTutorCall(
        systemPrompt: String,
        history: List<Pair<String, String>>,
        historyMaxChars: Int,
        studentQuestion: String,
        useNoThinkHint: Boolean,
        maxTokens: Int,
        stream: Boolean,
        onPartialResponse: (String) -> Unit
    ): TutorExchangeOutcome {
        val userContent = if (useNoThinkHint) "$studentQuestion\n/no_think" else studentQuestion
        val messagesArr = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.forEach { (role, content) ->
                put(JSONObject().put("role", role).put("content", content.take(historyMaxChars)))
            }
            put(JSONObject().put("role", "user").put("content", userContent))
        }

        val payloadJson = JSONObject().apply {
            put("model", getModelName())
            put("messages", messagesArr)
            put("temperature", 0.4)
            put("max_tokens", maxTokens)
            put("stream", stream)
            if (!isCloudflareProvider()) {
                put("enable_thinking", false)
            }
        }

        val endpoint = resolveBaseUrl() + "chat/completions"
        val httpReq = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer ${BuildConfig.QWEN_API_KEY.trim()}")
            .addHeader("Accept", if (stream) "text/event-stream, application/json" else "application/json")
            .post(payloadJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        okHttpClient.newCall(httpReq).execute().use { resp ->
            val body = resp.body ?: throw IllegalStateException("Empty HTTP response body from Qwen3.")
            if (!resp.isSuccessful) {
                val errSnippet = runCatching { body.string().take(300) }.getOrDefault("")
                throw IllegalStateException("HTTP ${resp.code}: ${errSnippet.ifBlank { resp.message }}")
            }

            val contentType = resp.header("Content-Type").orEmpty().lowercase()
            if (stream && (contentType.contains("event-stream") || contentType.contains("ndjson"))) {
                val contentAcc = StringBuilder()
                val reasoningAcc = StringBuilder()
                var lastErr: String? = null
                var lastUiEmitMs = 0L
                var lastUiLen = 0
                BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val line = reader.readLine() ?: break
                        val trimmed = line.trim()
                        if (trimmed.isEmpty() || trimmed.startsWith(":")) continue
                        val payloadLine = when {
                            trimmed.startsWith("data:") -> trimmed.removePrefix("data:").trim()
                            trimmed.startsWith("{") -> trimmed
                            else -> continue
                        }
                        if (payloadLine == "[DONE]") break
                        if (payloadLine.isEmpty()) continue

                        val chunk = extractDeltaFromSseJson(payloadLine)
                        if (chunk.errorMessage != null && lastErr == null) {
                            lastErr = chunk.errorMessage
                        }
                        if (chunk.reasoning.isNotEmpty()) {
                            reasoningAcc.append(chunk.reasoning)
                        }
                        if (chunk.content.isNotEmpty()) {
                            contentAcc.append(chunk.content)
                            val now = System.currentTimeMillis()
                            if (now - lastUiEmitMs >= 75L || contentAcc.length - lastUiLen >= 16) {
                                val cleanSoFar = stripThinkingTags(contentAcc.toString())
                                if (cleanSoFar.isNotEmpty()) {
                                    onPartialResponse(cleanSoFar)
                                }
                                lastUiEmitMs = now
                                lastUiLen = contentAcc.length
                            }
                        }
                    }
                }
                val rawCombined = contentAcc.toString()
                val finalClean = stripThinkingTags(rawCombined)
                if (finalClean.isNotEmpty()) {
                    onPartialResponse(finalClean)
                }
                val fallbackReasoning = if (finalClean.isBlank()) {
                    reasoningAcc.toString().trim().ifBlank {
                        stripThinkingTags(rawCombined, salvageUnclosedIfEmpty = true)
                    }
                } else {
                    reasoningAcc.toString().trim()
                }
                return TutorExchangeOutcome(
                    visibleText = finalClean,
                    reasoningText = fallbackReasoning,
                    errorMessage = lastErr
                )
            } else {
                val rawBody = body.string()
                // Handle providers that return SSE "data: ..." text with Content-Type: text/plain or application/json
                if (rawBody.lineSequence().any { it.trimStart().startsWith("data:") }) {
                    val contentAcc = StringBuilder()
                    val reasoningAcc = StringBuilder()
                    var lastErr: String? = null
                    rawBody.lineSequence().forEach { line ->
                        val trimmed = line.trim()
                        if (!trimmed.startsWith("data:")) return@forEach
                        val payloadLine = trimmed.removePrefix("data:").trim()
                        if (payloadLine == "[DONE]" || payloadLine.isEmpty()) return@forEach
                        val chunk = extractDeltaFromSseJson(payloadLine)
                        if (chunk.errorMessage != null && lastErr == null) lastErr = chunk.errorMessage
                        if (chunk.reasoning.isNotEmpty()) reasoningAcc.append(chunk.reasoning)
                        if (chunk.content.isNotEmpty()) contentAcc.append(chunk.content)
                    }
                    val rawCombined = contentAcc.toString()
                    val clean = stripThinkingTags(rawCombined)
                    if (clean.isNotEmpty()) onPartialResponse(clean)
                    val fallbackReasoning = if (clean.isBlank()) {
                        reasoningAcc.toString().trim().ifBlank {
                            stripThinkingTags(rawCombined, salvageUnclosedIfEmpty = true)
                        }
                    } else {
                        reasoningAcc.toString().trim()
                    }
                    return TutorExchangeOutcome(clean, fallbackReasoning, lastErr)
                }

                val parsed = extractTextFromNonStreamJson(rawBody)
                val clean = stripThinkingTags(parsed.content)
                if (clean.isNotEmpty()) onPartialResponse(clean)
                val fallbackReasoning = if (clean.isBlank()) {
                    parsed.reasoning.ifBlank {
                        stripThinkingTags(parsed.content, salvageUnclosedIfEmpty = true)
                    }
                } else {
                    parsed.reasoning
                }
                return TutorExchangeOutcome(
                    visibleText = clean,
                    reasoningText = fallbackReasoning,
                    errorMessage = parsed.errorMessage
                )
            }
        }
    }

    private fun extractUpstreamError(obj: JSONObject): String? {
        val errObj = obj.optJSONObject("error")
        if (errObj != null) {
            val msg = errObj.optNonNullString("message")
            if (msg.isNotBlank()) return msg
        }
        val errStr = obj.optNonNullString("error")
        if (errStr.isNotBlank()) return errStr

        val errorsArr = obj.optJSONArray("errors")
        if (errorsArr != null && errorsArr.length() > 0) {
            val firstErr = errorsArr.optJSONObject(0)
            val msg = firstErr?.optNonNullString("message").orEmpty()
                .ifBlank { errorsArr.optString(0, "") }
            if (msg.isNotBlank() && msg != "null") return msg
        }
        return null
    }

    private fun extractDeltaFromSseJson(jsonStr: String): ParsedChunk {
        return try {
            val obj = JSONObject(jsonStr)
            val errMsg = extractUpstreamError(obj)
            val choices = obj.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val first = choices.getJSONObject(0)
                val delta = first.optJSONObject("delta")
                val message = first.optJSONObject("message")

                val content = when {
                    delta != null -> delta.optNonNullString("content")
                        .ifEmpty { delta.optNonNullString("text") }
                    message != null -> message.optNonNullString("content")
                    else -> first.optNonNullString("text")
                }

                val reasoning = when {
                    delta != null -> delta.optNonNullString("reasoning_content")
                        .ifEmpty { delta.optNonNullString("reasoning") }
                        .ifEmpty { delta.optNonNullString("thinking") }
                    message != null -> message.optNonNullString("reasoning_content")
                        .ifEmpty { message.optNonNullString("reasoning") }
                        .ifEmpty { message.optNonNullString("thinking") }
                    else -> ""
                }
                return ParsedChunk(content = content, reasoning = reasoning, errorMessage = errMsg)
            }
            val cfResponse = obj.optNonNullString("response")
                .ifEmpty { obj.optNonNullString("output_text") }
                .ifEmpty { obj.optJSONObject("result")?.optNonNullString("response").orEmpty() }
            ParsedChunk(content = cfResponse, errorMessage = errMsg)
        } catch (_: Exception) {
            ParsedChunk()
        }
    }

    private fun extractTextFromNonStreamJson(rawJson: String): ParsedChunk {
        return try {
            val obj = JSONObject(rawJson)
            val errMsg = extractUpstreamError(obj)
            val choices = obj.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val first = choices.getJSONObject(0)
                val message = first.optJSONObject("message")
                val content = message?.optNonNullString("content").orEmpty()
                    .ifEmpty { first.optNonNullString("text") }
                val reasoning = message?.optNonNullString("reasoning_content").orEmpty()
                    .ifEmpty { message?.optNonNullString("reasoning").orEmpty() }
                    .ifEmpty { message?.optNonNullString("thinking").orEmpty() }
                ParsedChunk(content = content, reasoning = reasoning, errorMessage = errMsg)
            } else {
                val cfResponse = obj.optJSONObject("result")?.optNonNullString("response").orEmpty()
                    .ifEmpty { obj.optNonNullString("response") }
                    .ifEmpty { obj.optNonNullString("output_text") }
                val cfReasoning = obj.optJSONObject("result")?.optNonNullString("reasoning_content").orEmpty()
                ParsedChunk(content = cfResponse, reasoning = cfReasoning, errorMessage = errMsg)
            }
        } catch (_: Exception) {
            ParsedChunk()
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

            val response = withTimeout(115_000L) {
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
                        maxTokens = 1600,
                        enableThinking = if (isCloudflareProvider()) null else false
                    )
                )
            }

            val raw = response.choices.firstOrNull()?.message?.let { msg ->
                (msg.content?.takeIf { it.isNotBlank() } ?: msg.reasoningContent)
            }?.let {
                stripThinkingTags(it, salvageUnclosedIfEmpty = true)
            }?.takeIf { it.isNotBlank() }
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
        topic: String,
        libraryContext: String = "",
        learnerProfileContext: String = ""
    ): Result<GeneratedQuizItem> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Qwen3 credentials are not configured. Set QWEN_API_KEY and QWEN_ACCOUNT_ID in the AI Studio Secrets panel."
                )
            )
        }
        try {
            val prompt = buildString {
                append("Create 1 secondary-school diagnostic multiple-choice question on \"$topic\" in $subject.\n")
                append("Prioritize concepts from the learner's Library books below when present, and calibrate difficulty to the learner's adaptive level.\n")
                append("Use LaTeX math notation enclosed in dollar signs for formulas/symbols where helpful.\n")
                if (libraryContext.isNotBlank()) append("\n").append(libraryContext).append("\n")
                if (learnerProfileContext.isNotBlank()) append("\n").append(learnerProfileContext).append("\n")
                append(
                    """
                    Respond ONLY with valid JSON (no markdown fences):
                    {
                      "question": "...",
                      "options": ["A", "B", "C", "D"],
                      "correctIndex": 0,
                      "explanation": "Step-by-step warm tutor explanation citing the Library book if covered and including exact formula/law."
                    }
                    """.trimIndent()
                )
            }

            val response = withTimeout(115_000L) {
                api.chatCompletions(
                    authHeader = "Bearer ${BuildConfig.QWEN_API_KEY.trim()}",
                    request = QwenChatRequest(
                        model = getModelName(),
                        messages = listOf(QwenMessage("user", prompt)),
                        temperature = 0.35,
                        maxTokens = 1200,
                        enableThinking = if (isCloudflareProvider()) null else false
                    )
                )
            }
            val raw = response.choices.firstOrNull()?.message?.let { msg ->
                (msg.content?.takeIf { it.isNotBlank() } ?: msg.reasoningContent)
            }?.let {
                stripThinkingTags(it, salvageUnclosedIfEmpty = true)
            }?.takeIf { it.isNotBlank() }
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
