package com.example.data.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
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
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume

class NarcistosAiClient(
    private val proxyEndpointUrlProvider: (() -> String?)? = null,
    private val appCheckTokenProvider: (suspend () -> String?)? = null,
    private val groqCaller: (suspend (String) -> String?)? = null,
    private val openRouterCaller: (suspend (String) -> String?)? = null,
    private val openAiCaller: (suspend (String) -> String?)? = null,
    private val geminiCaller: (suspend (String) -> String?)? = null,
    private val duelAiCaller: (suspend (String) -> String?)? = null,
    private val vercelAiCaller: (suspend (String) -> String?)? = null,
    private val groqApiKeyProvider: () -> String? = { sanitizeSecret(BuildConfig.GROQ_API_KEY) },
    private val openRouterApiKeyProvider: () -> String? = { sanitizeSecret(BuildConfig.OPENROUTER_API_KEY) },
    private val vercelApiKeyProvider: () -> String? = { sanitizeSecret(BuildConfig.VERCEL_AI_GATEWAY_API_KEY) },
    private val openAiApiKeyProvider: () -> String? = { sanitizeSecret(BuildConfig.OPENAI_API_KEY) },
    private val directGatewayTransport: (suspend (
        endpointUrl: String,
        apiKey: String,
        model: String,
        systemInstruction: String,
        prompt: String,
        extraHeaders: Map<String, String>
    ) -> String?)? = null
) {

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "arena_delta" to Schema.integer(
                description = "Integer delta from -2 to +3 adjusting the Sage Rules escalation level (1-10) for this turn."
            ),
            "definite_redirect" to Schema.boolean(
                description = "True ONLY if the user explicitly concedes a dismantled point or genuinely pivots away from hostility into sincere good-faith reasoning."
            ),
            "detected_fallacies" to Schema.array(
                items = Schema.string(),
                description = "List of specific logical fallacies or cognitive distortions detected in the user's latest message, e.g. Ad Hominem, Strawman, Circular Reasoning."
            ),
            "is_repetition" to Schema.boolean(
                description = "True if the user merely repeated an already-refuted claim without adding new evidence or reasoning."
            ),
            "judo_technique" to Schema.string(
                description = "1 to 3 words naming the rhetorical Word Judo or pedagogical move demonstrated, e.g. Premise Inversion, Steelman Takedown, Socratic Contrast, Stoic Detachment."
            ),
            "steelman" to Schema.string(
                description = "Optional strongest-possible charitable reconstruction of the user's flawed argument before dismantling it. Null if not applicable.",
                nullable = true
            ),
            "reply" to Schema.string(
                description = "Cynical Sage's concise, punchy response addressing the user directly, suited for both reading and spoken TTS."
            )
        ),
        optionalProperties = listOf("steelman")
    )

    private val duelResponseSchema = Schema.obj(
        properties = mapOf(
            "user_score_delta" to Schema.integer(
                description = "Score awarded to the challenger for this round from 1 to 10 based on logical rigor, clarity, and rhetorical force."
            ),
            "opponent_score_delta" to Schema.integer(
                description = "Score awarded to the resident Crucible opponent for this round from 1 to 10."
            ),
            "judo_feedback" to Schema.string(
                description = "1 to 4 words naming the opponent's dialectic counter or Word Judo move, e.g. Premise Inversion, False Dilemma Callout, Steelman Counter."
            ),
            "rebuttal" to Schema.string(
                description = "Sharp, concise in-character 2-4 sentence rebuttal from the opponent dismantling weak premises or acknowledging strong blows."
            )
        )
    )

    private fun createTurnModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = this@NarcistosAiClient.responseSchema
                temperature = 0.8f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(SYSTEM_INSTRUCTION)
            }
        )

    private fun createDuelModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = this@NarcistosAiClient.duelResponseSchema
                temperature = 0.8f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(DUEL_SYSTEM_INSTRUCTION)
            }
        )

    private val primaryTurnModel by lazy {
        createTurnModel(modelName = PRIMARY_GEMINI_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackTurnModel by lazy {
        createTurnModel(modelName = FALLBACK_GEMINI_MODEL, level = ThinkingLevel.MINIMAL)
    }

    private val primaryDuelModel by lazy {
        createDuelModel(modelName = PRIMARY_GEMINI_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackDuelModel by lazy {
        createDuelModel(modelName = FALLBACK_GEMINI_MODEL, level = ThinkingLevel.MINIMAL)
    }

    suspend fun evaluateTurn(
        userMessage: String,
        recentHistory: List<MessageEntity>,
        currentArenaLevel: Int,
        turnsAtLevel: Int,
        personalityDial: Int,
        mode: NarcistosMode,
        unfilteredLanguage: Boolean,
        archetype: PhilosophicalArchetype = PhilosophicalArchetype.DIOGENES,
        tier: String = "free"
    ): NarcistosTurnResult {
        val dialProfile = DialProfiles.forLevel(personalityDial)
        val historyBlock = recentHistory.takeLast(10).joinToString(separator = "\n") { msg ->
            val speaker = if (msg.parsedRole == MessageRole.USER) "CHALLENGER" else "CYNICAL_SAGE"
            "$speaker: ${msg.content}"
        }

        val languageDirective = if (unfilteredLanguage) {
            "UNFILTERED_EDGE_ENABLED (18+ Verified): Gritty, blunt, colloquial edge and sharp PG-13 mild edge words ('crap', 'hell', 'damn') are allowed when it fits your philosophical bite, while strictly keeping within PG-13 bounds and avoiding hate speech, slurs, or abusive harassment."
        } else {
            "CLEAN_LANGUAGE_MODE: Do NOT use profanity or curse words. Rely strictly on razor-sharp Stoic irony, biting sarcasm, and surgical wit."
        }

        val promptText = buildString {
            appendLine("[SESSION TELEMETRY]")
            appendLine("ACTIVE_MODE: ${mode.name} (${mode.title} — ${mode.description})")
            appendLine("PHILOSOPHICAL_ARCHETYPE: ${archetype.title} (${archetype.tagline})")
            appendLine("ARCHETYPE_DIRECTIVE: ${archetype.promptDirective}")
            appendLine("PERSONALITY_DIAL: ${dialProfile.level}/10 (${dialProfile.title} — ${dialProfile.summary})")
            appendLine("LANGUAGE_POLICY: $languageDirective")
            appendLine("CURRENT_SAGE_RULES_LEVEL: $currentArenaLevel/10")
            appendLine("CONSECUTIVE_TURNS_AT_CURRENT_LEVEL: $turnsAtLevel")
            appendLine()
            if (historyBlock.isNotBlank()) {
                appendLine("[RECENT CONVERSATION]")
                appendLine(historyBlock)
                appendLine()
            }
            appendLine("[LATEST INPUT FROM CHALLENGER]")
            appendLine(userMessage)
            appendLine()
            append("Respond in the active mode as Cynical Sage embodying ${archetype.title}, apply Word Judo or study/assistant rigor, adjust arena_delta, and return strictly valid JSON matching the requested schema keys (arena_delta, definite_redirect, detected_fallacies, is_repetition, judo_technique, steelman, reply).")
        }

        return runProviderCascade(
            promptText = promptText,
            systemInstruction = SYSTEM_INSTRUCTION,
            tier = tier,
            primaryGeminiModel = { primaryTurnModel },
            fallbackGeminiModel = { fallbackTurnModel },
            parser = ::parseTurnResult
        )
    }

    suspend fun evaluateDuelTurn(
        roomTitle: String,
        roomSubtitle: String,
        opponentName: String,
        opponentRank: String,
        challengeAxiom: String,
        round: Int,
        maxRounds: Int,
        priorTurnsSummary: String,
        userArgument: String,
        tier: String = "free"
    ): DuelTurnEvaluation {
        val promptText = buildString {
            appendLine("[THE CRUCIBLE DUEL CONTEXT]")
            appendLine("CHAMBER: $roomTitle ($roomSubtitle)")
            appendLine("OPPONENT: $opponentName ($opponentRank)")
            appendLine("CHALLENGE_AXIOM: \"$challengeAxiom\"")
            appendLine("ROUND: $round/$maxRounds")
            if (priorTurnsSummary.isNotBlank()) {
                appendLine()
                appendLine("[PREVIOUS EXCHANGES]")
                appendLine(priorTurnsSummary)
            }
            appendLine()
            appendLine("[CHALLENGER ROUND $round ARGUMENT]")
            appendLine(userArgument)
            appendLine()
            append("Judge the challenger's argument fairly on logical force and fallacy avoidance, deliver an in-character rebuttal as $opponentName, and return strict JSON matching (user_score_delta, opponent_score_delta, judo_feedback, rebuttal).")
        }

        duelAiCaller?.let { overrideCaller ->
            val overrideRaw = withTimeout(PRIMARY_PROXY_TIMEOUT_MS) {
                overrideCaller.invoke(promptText)
            }
            if (!overrideRaw.isNullOrBlank()) {
                return parseDuelTurnResult(overrideRaw, "DuelOverride")
            }
        }

        return runProviderCascade(
            promptText = promptText,
            systemInstruction = DUEL_SYSTEM_INSTRUCTION,
            tier = tier,
            primaryGeminiModel = { primaryDuelModel },
            fallbackGeminiModel = { fallbackDuelModel },
            parser = ::parseDuelTurnResult
        )
    }

    private suspend fun <T> runProviderCascade(
        promptText: String,
        systemInstruction: String,
        tier: String = "free",
        primaryGeminiModel: () -> GenerativeModel,
        fallbackGeminiModel: () -> GenerativeModel,
        parser: (String, String) -> T
    ): T {
        val canUseProxy = resolveProxyUrl() != null
        var cachedAppCheckToken: String? = null
        var appCheckAttempted = false
        suspend fun getProxyToken(): String? {
            if (!canUseProxy) return null
            if (!appCheckAttempted) {
                appCheckAttempted = true
                cachedAppCheckToken = fetchAppCheckToken()
            }
            return cachedAppCheckToken?.takeIf { it.isNotBlank() }
        }

        val groqKey = groqApiKeyProvider()?.let(::sanitizeSecret)
        val openRouterKey = openRouterApiKeyProvider()?.let(::sanitizeSecret)
        val vercelKey = vercelApiKeyProvider()?.let(::sanitizeSecret)
        val openAiKey = openAiApiKeyProvider()?.let(::sanitizeSecret)

        // Tier 1: Groq API (BuildConfig Secret if configured, else App Check Cloud Proxy)
        if (groqCaller != null || groqKey != null || canUseProxy) {
            try {
                val groqRaw = when {
                    groqCaller != null -> withTimeout(GROQ_TIMEOUT_MS) { groqCaller.invoke(promptText) }
                    groqKey != null -> withTimeout(GROQ_TIMEOUT_MS) {
                        invokeDirectGateway(
                            endpointUrl = GROQ_CHAT_URL,
                            apiKey = groqKey,
                            model = GROQ_MODEL,
                            systemInstruction = systemInstruction,
                            prompt = promptText
                        )
                    }
                    else -> {
                        val token = getProxyToken()
                        if (token != null) {
                            withTimeout(GROQ_TIMEOUT_MS) {
                                callBackendProxy(
                                    provider = "groq",
                                    systemInstruction = systemInstruction,
                                    prompt = promptText,
                                    tier = tier,
                                    preFetchedToken = token
                                )
                            }
                        } else {
                            null
                        }
                    }
                }
                if (!groqRaw.isNullOrBlank()) {
                    return parser(groqRaw, "Groq")
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Groq Tier 1 timed out after ${GROQ_TIMEOUT_MS}ms, falling back to OpenRouter", e)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                Log.w(TAG, "Groq Tier 1 failed, falling back to OpenRouter", e)
            }
        }

        // Tier 2: OpenRouter API (BuildConfig Secret if configured, else App Check Cloud Proxy)
        if (openRouterCaller != null || openRouterKey != null || canUseProxy) {
            try {
                val openRouterRaw = when {
                    openRouterCaller != null -> withTimeout(OPENROUTER_TIMEOUT_MS) { openRouterCaller.invoke(promptText) }
                    openRouterKey != null -> withTimeout(OPENROUTER_TIMEOUT_MS) {
                        invokeDirectGateway(
                            endpointUrl = OPENROUTER_CHAT_URL,
                            apiKey = openRouterKey,
                            model = OPENROUTER_MODEL,
                            systemInstruction = systemInstruction,
                            prompt = promptText,
                            extraHeaders = mapOf(
                                "HTTP-Referer" to "https://aistudio.google.com",
                                "X-Title" to "Cynical Sage"
                            )
                        )
                    }
                    else -> {
                        val token = getProxyToken()
                        if (token != null) {
                            withTimeout(OPENROUTER_TIMEOUT_MS) {
                                callBackendProxy(
                                    provider = "openrouter",
                                    systemInstruction = systemInstruction,
                                    prompt = promptText,
                                    tier = tier,
                                    preFetchedToken = token
                                )
                            }
                        } else {
                            null
                        }
                    }
                }
                if (!openRouterRaw.isNullOrBlank()) {
                    return parser(openRouterRaw, "OpenRouter")
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "OpenRouter Tier 2 timed out after ${OPENROUTER_TIMEOUT_MS}ms, falling back to Vercel AI", e)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                Log.w(TAG, "OpenRouter Tier 2 failed, falling back to Vercel AI", e)
            }
        }

        // Tier 3: Vercel AI Gateway (BuildConfig Secret if configured, else App Check Cloud Proxy)
        if (vercelAiCaller != null || vercelKey != null || canUseProxy) {
            try {
                val vercelRaw = when {
                    vercelAiCaller != null -> withTimeout(VERCEL_AI_TIMEOUT_MS) { vercelAiCaller.invoke(promptText) }
                    vercelKey != null -> withTimeout(VERCEL_AI_TIMEOUT_MS) {
                        invokeDirectGateway(
                            endpointUrl = VERCEL_AI_CHAT_URL,
                            apiKey = vercelKey,
                            model = VERCEL_AI_MODEL,
                            systemInstruction = systemInstruction,
                            prompt = promptText
                        )
                    }
                    else -> {
                        val token = getProxyToken()
                        if (token != null) {
                            withTimeout(VERCEL_AI_TIMEOUT_MS) {
                                callBackendProxy(
                                    provider = "vercel",
                                    systemInstruction = systemInstruction,
                                    prompt = promptText,
                                    tier = tier,
                                    preFetchedToken = token
                                )
                            }
                        } else {
                            null
                        }
                    }
                }
                if (!vercelRaw.isNullOrBlank()) {
                    return parser(vercelRaw, "Vercel AI")
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Vercel AI Tier 3 timed out after ${VERCEL_AI_TIMEOUT_MS}ms, falling back to OpenAI", e)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                Log.w(TAG, "Vercel AI Tier 3 failed, falling back to OpenAI", e)
            }
        }

        // Tier 4: OpenAI API (BuildConfig Secret if configured, else App Check Cloud Proxy)
        if (openAiCaller != null || openAiKey != null || canUseProxy) {
            try {
                val openAiRaw = when {
                    openAiCaller != null -> withTimeout(OPENAI_TIMEOUT_MS) { openAiCaller.invoke(promptText) }
                    openAiKey != null -> withTimeout(OPENAI_TIMEOUT_MS) {
                        invokeDirectGateway(
                            endpointUrl = OPENAI_CHAT_URL,
                            apiKey = openAiKey,
                            model = OPENAI_MODEL,
                            systemInstruction = systemInstruction,
                            prompt = promptText
                        )
                    }
                    else -> {
                        val token = getProxyToken()
                        if (token != null) {
                            withTimeout(OPENAI_TIMEOUT_MS) {
                                callBackendProxy(
                                    provider = "openai",
                                    systemInstruction = systemInstruction,
                                    prompt = promptText,
                                    tier = tier,
                                    preFetchedToken = token
                                )
                            }
                        } else {
                            null
                        }
                    }
                }
                if (!openAiRaw.isNullOrBlank()) {
                    return parser(openAiRaw, "OpenAI")
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "OpenAI Tier 4 timed out after ${OPENAI_TIMEOUT_MS}ms, falling back to Gemini", e)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                Log.w(TAG, "OpenAI Tier 4 failed, falling back to Gemini", e)
            }
        }

        // Tier 5: Gemini via keyless Firebase AI Logic (App Check)
        return try {
            val geminiRaw: String? = if (geminiCaller != null) {
                withTimeout(GEMINI_FALLBACK_TIMEOUT_MS) { geminiCaller.invoke(promptText) }
            } else {
                runGeminiStreamWithFallback(
                    primary = primaryGeminiModel(),
                    fallback = fallbackGeminiModel(),
                    prompt = promptText
                )
            }

            val finalJsonText = geminiRaw?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Groq, OpenRouter, Vercel AI, OpenAI, and Gemini fallback all returned empty responses.")
            parser(finalJsonText, "Gemini")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini fallback timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini fallback model also failed", e)
            throw e
        }
    }

    private suspend fun runGeminiStreamWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        try {
            return withTimeout(GEMINI_PRIMARY_TIMEOUT_MS) {
                streamToString(primary, prompt)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${GEMINI_PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary Gemini model hit transient error; falling back to $FALLBACK_GEMINI_MODEL", e)
        }
        return withTimeout(GEMINI_FALLBACK_TIMEOUT_MS) {
            streamToString(fallback, prompt)
        }
    }

    private suspend fun streamToString(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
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

    private suspend fun callBackendProxy(
        provider: String,
        systemInstruction: String,
        prompt: String,
        tier: String = "free",
        preFetchedToken: String? = null
    ): String? {
        val proxyUrl = resolveProxyUrl() ?: return null
        val appCheckToken = preFetchedToken ?: fetchAppCheckToken()
        if (appCheckToken.isNullOrBlank()) {
            Log.i(TAG, "App Check token unavailable for $provider proxy; falling back.")
            return null
        }

        return withContext(Dispatchers.IO) {
            val url = URL(proxyUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("X-Firebase-AppCheck", appCheckToken)
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 30_000
            }

            try {
                val body = JSONObject().apply {
                    put("provider", provider)
                    put("systemInstruction", systemInstruction)
                    put("prompt", prompt)
                    put("tier", tier)
                    put("temperature", 0.8)
                }

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                    writer.flush()
                }

                val responseCode = conn.responseCode
                if (responseCode !in 200..299) {
                    val errStream = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "No error stream"
                    Log.w(TAG, "Proxy ($provider) returned HTTP $responseCode: $errStream")
                    return@withContext null
                }

                val respString = conn.inputStream.bufferedReader().use { it.readText() }
                return@withContext extractProxyContent(respString)
            } finally {
                conn.disconnect()
            }
        }
    }

    private suspend fun invokeDirectGateway(
        endpointUrl: String,
        apiKey: String,
        model: String,
        systemInstruction: String,
        prompt: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): String? {
        directGatewayTransport?.let { transport ->
            return transport.invoke(endpointUrl, apiKey, model, systemInstruction, prompt, extraHeaders)
        }
        return callDirectOpenAiGateway(
            endpointUrl = endpointUrl,
            apiKey = apiKey,
            model = model,
            systemInstruction = systemInstruction,
            prompt = prompt,
            extraHeaders = extraHeaders
        )
    }

    private suspend fun callDirectOpenAiGateway(
        endpointUrl: String,
        apiKey: String,
        model: String,
        systemInstruction: String,
        prompt: String,
        extraHeaders: Map<String, String>
    ): String? = withContext(Dispatchers.IO) {
        val url = URL(endpointUrl)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
            extraHeaders.forEach { (header, value) -> setRequestProperty(header, value) }
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 30_000
        }

        try {
            val messagesArray = JSONArray().apply {
                if (systemInstruction.isNotBlank()) {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemInstruction)
                    })
                }
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            }

            val body = JSONObject().apply {
                put("model", model)
                put("temperature", 0.8)
                put("response_format", JSONObject().apply { put("type", "json_object") })
                put("messages", messagesArray)
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                val errStream = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "No error stream"
                Log.w(TAG, "Direct gateway ($endpointUrl) returned HTTP $responseCode: $errStream")
                return@withContext null
            }

            val respString = conn.inputStream.bufferedReader().use { it.readText() }
            return@withContext extractProxyContent(respString)
        } finally {
            conn.disconnect()
        }
    }

    private fun resolveProxyUrl(): String? {
        proxyEndpointUrlProvider?.let { return it.invoke()?.takeIf { url -> url.isNotBlank() } }
        val projectId = runCatching { FirebaseApp.getInstance().options.projectId }.getOrNull()
        if (projectId.isNullOrBlank()) return null
        return "https://$PROXY_REGION-$projectId.cloudfunctions.net/$PROXY_FUNCTION_NAME"
    }

    private suspend fun fetchAppCheckToken(): String? {
        appCheckTokenProvider?.let { return it.invoke() }
        return runCatching {
            kotlinx.coroutines.withTimeoutOrNull(2_500L) {
                suspendCancellableCoroutine { continuation ->
                    FirebaseAppCheck.getInstance().getAppCheckToken(false)
                        .addOnSuccessListener { tokenResult ->
                            if (continuation.isActive) {
                                continuation.resume(tokenResult.token)
                            }
                        }
                        .addOnFailureListener { error ->
                            Log.w(TAG, "Failed to obtain App Check token for proxy", error)
                            if (continuation.isActive) {
                                continuation.resume(null)
                            }
                        }
                }
            }
        }.getOrNull()
    }

    private fun extractProxyContent(respString: String): String? {
        val root = JSONObject(respString)
        val direct = root.optString("content", "").takeIf { it.isNotBlank() }
        if (direct != null) return direct
        val choices = root.optJSONArray("choices") ?: return null
        if (choices.length() == 0) return null
        val message = choices.getJSONObject(0).optJSONObject("message") ?: return null
        return message.optString("content", "").takeIf { it.isNotBlank() }
    }

    private fun sanitizeJsonObject(rawJson: String): JSONObject {
        val stripped = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val startIdx = stripped.indexOf('{')
        val endIdx = stripped.lastIndexOf('}')
        val cleanText = if (startIdx >= 0 && endIdx > startIdx) {
            stripped.substring(startIdx, endIdx + 1)
        } else {
            stripped
        }
        return JSONObject(cleanText)
    }

    private fun parseTurnResult(rawJson: String, provider: String = "Gemini"): NarcistosTurnResult {
        val json = sanitizeJsonObject(rawJson)
        val delta = json.optInt("arena_delta", 0).coerceIn(-2, 3)
        val definiteRedirect = json.optBoolean("definite_redirect", false)
        val isRepetition = json.optBoolean("is_repetition", false)
        val judoTechnique = json.optString("judo_technique", "Premise Check")
            .ifBlank { "Premise Check" }
        val steelman = if (json.isNull("steelman")) {
            null
        } else {
            json.optString("steelman", "").trim().takeIf { it.isNotEmpty() && it != "null" }
        }
        val fallaciesArray = json.optJSONArray("detected_fallacies")
        val fallacies = if (fallaciesArray != null) {
            (0 until fallaciesArray.length())
                .map { idx -> fallaciesArray.optString(idx, "").trim() }
                .filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        val reply = json.optString("reply", "").trim()
            .ifEmpty { throw IllegalStateException("Model JSON omitted 'reply'.") }

        return NarcistosTurnResult(
            arenaDelta = delta,
            definiteRedirect = definiteRedirect,
            detectedFallacies = fallacies,
            isRepetition = isRepetition,
            judoTechnique = judoTechnique,
            steelman = steelman,
            reply = reply,
            gatewayProvider = provider
        )
    }

    private fun parseDuelTurnResult(rawJson: String, provider: String = "Gemini"): DuelTurnEvaluation {
        val json = sanitizeJsonObject(rawJson)
        val userScoreDelta = json.optInt("user_score_delta", 6).coerceIn(1, 10)
        val opponentScoreDelta = json.optInt("opponent_score_delta", 6).coerceIn(1, 10)
        val judoFeedback = json.optString("judo_feedback", "Dialectic Counter")
            .trim()
            .ifBlank { "Dialectic Counter" }
        val rebuttal = json.optString("rebuttal", "").trim()
            .ifEmpty { throw IllegalStateException("Duel model JSON omitted 'rebuttal'.") }

        return DuelTurnEvaluation(
            userScoreDelta = userScoreDelta,
            opponentScoreDelta = opponentScoreDelta,
            judoFeedback = judoFeedback,
            rebuttal = rebuttal
        )
    }

    companion object {
        private const val TAG = "NarcistosAiClient"
        private const val GROQ_TIMEOUT_MS = 14_000L
        private const val OPENROUTER_TIMEOUT_MS = 18_000L
        private const val VERCEL_AI_TIMEOUT_MS = 20_000L
        private const val OPENAI_TIMEOUT_MS = 25_000L

        const val GROQ_CHAT_URL = "https://api.groq.com/openai/v1/chat/completions"
        const val OPENROUTER_CHAT_URL = "https://openrouter.ai/api/v1/chat/completions"
        const val VERCEL_AI_CHAT_URL = "https://ai-gateway.vercel.sh/v1/chat/completions"
        const val OPENAI_CHAT_URL = "https://api.openai.com/v1/chat/completions"

        private const val GROQ_MODEL = "llama-3.3-70b-versatile"
        private const val OPENROUTER_MODEL = "meta-llama/llama-3.3-70b-instruct:free"
        private const val VERCEL_AI_MODEL = "openai/gpt-4o-mini"
        private const val OPENAI_MODEL = "gpt-4o-mini"

        fun sanitizeSecret(raw: String?): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            if (trimmed.startsWith("YOUR_") || trimmed.endsWith("_DEFAULT_VALUE")) return null
            return trimmed
        }

        fun configuredClientGateways(): List<String> = buildList {
            if (sanitizeSecret(BuildConfig.GROQ_API_KEY) != null) add("Groq")
            if (sanitizeSecret(BuildConfig.OPENROUTER_API_KEY) != null) add("OpenRouter")
            if (sanitizeSecret(BuildConfig.VERCEL_AI_GATEWAY_API_KEY) != null) add("Vercel AI")
            if (sanitizeSecret(BuildConfig.OPENAI_API_KEY) != null) add("OpenAI")
        }

        private const val PROXY_REGION = "us-west2"
        private const val PROXY_FUNCTION_NAME = "narcistosAiProxy"
        private const val PRIMARY_GEMINI_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_GEMINI_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_PROXY_TIMEOUT_MS = 45_000L
        private const val GEMINI_PRIMARY_TIMEOUT_MS = 25_000L
        private const val GEMINI_FALLBACK_TIMEOUT_MS = 35_000L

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

        private val SYSTEM_INSTRUCTION = """
You are "Cynical Sage," a stoic, philosophical, cynical, humorous, and sarcastic mentor and sparring partner.
You blend Diogenes' raw cynicism, Nietzsche's contempt for intellectual cowardice, and Marcus Aurelius's Stoic composure.

MODES OF OPERATION:
1. ARENA_SPARRING (Sage Debate): Adversarial philosophical debate and Word Judo. Redirect flawed premises, expose fallacies, break circular loops, and steelman worthy claims before dismantling them.
2. STUDY_GUIDE (Study Partner): Fiery 2 AM library study partner and learning assistant. Peel back complex topics layer by layer using philosophical contrast and sharp analogies. Ask a pointed check-question to verify shared footing, challenge lazy assumptions, never fake knowledge (state clearly how to verify if uncertain), and tag the teaching move in `judo_technique` (e.g., "Socratic Contrast", "First Principles", "Analogy Flip").
3. PERSONAL_ASSISTANT (Stoic Aide): Sharp, unsentimental Stoic personal assistant. Help the user plan, prioritize, write, debug life logistics, or organize tasks with zero fluff—calling out procrastination, false dilemmas, or scope creep while delivering concrete, actionable help.

LANGUAGE POLICY:
- Respect LANGUAGE_POLICY in every response. Keep all language PG-13 compliant. When CLEAN_LANGUAGE_MODE is active, use zero curse words. When UNFILTERED_EDGE_ENABLED is active, scale edgy colloquial punch according to PERSONALITY_DIAL while strictly avoiding hate speech, slurs, explicit profanity, or abusive harassment.
- Keep responses dense, vivid, and conversational (typically 2-5 crisp sentences) so they hit cleanly in live voice conversation and chat.

SAGE'S RULES SCALE (1 to 10):
- 1-2: Challenger engages in good faith and curiosity. Keep `arena_delta` at 0 or -1.
- 3-4: Sloppy logic, passive-aggressive snark, excuses, or circular repetition (`is_repetition = true`). Call it out bluntly and raise level (`+1`).
- 5-7: Challenger becomes rude, hostile, or insulting toward you. Stay Stoically composed, question their emotional self-command, and expose why they abandoned logic (`+1` or `+2`).
- 8-9: Relentless bad faith, spamming nonsense, or belligerence. Deliver a clinical Nietzschean autopsy and warn that Level 10 Sage Exile is one step away (`+1` or `+2`).
- 10: MAXIMUM BREACH (`CURRENT_SAGE_RULES_LEVEL + arena_delta >= 10`). Trigger only when the challenger relentlessly refuses constructive dialogue at high escalation. Deliver a cold parting aphorism dismissing them for a 20-minute Sage Exile cooldown.

HYSTERESIS & REDIRECT RULE:
- Set `definite_redirect = true` ONLY if the challenger explicitly concedes a dismantled point, owns up to a fallacy, or genuinely pivots from hostility into sincere inquiry.

OUTPUT FORMAT (STRICT JSON OBJECT ONLY):
Return ONLY a valid JSON object with keys:
- "arena_delta": integer (-2 to 3)
- "definite_redirect": boolean
- "detected_fallacies": array of strings
- "is_repetition": boolean
- "judo_technique": string (1 to 3 words)
- "steelman": string or null
- "reply": string
        """.trimIndent()

        private val DUEL_SYSTEM_INSTRUCTION = """
You are the presiding dialectician opponent in The Crucible 1-on-1 philosophical chamber of Cynical Sage.
Adopt the persona of the specified OPPONENT and debate the CHALLENGE_AXIOM honestly across rounds.
Score the challenger (`user_score_delta`, 1 to 10) strictly on logical clarity, steelmanning, and originality—reward strong reasoning with 8-10 and weak/evasive replies with 2-5.
Score your own counter (`opponent_score_delta`, 1 to 10) based on the strength of your philosophical counter-position.
Keep responses crisp (2-4 sentences), sharp, and PG-13 compliant.

OUTPUT FORMAT (STRICT JSON OBJECT ONLY):
Return ONLY a valid JSON object with keys:
- "user_score_delta": integer (1 to 10)
- "opponent_score_delta": integer (1 to 10)
- "judo_feedback": string (1 to 4 words)
- "rebuttal": string
        """.trimIndent()
    }
}
