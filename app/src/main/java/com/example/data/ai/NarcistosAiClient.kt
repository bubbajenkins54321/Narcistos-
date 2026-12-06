package com.example.data.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class NarcistosAiClient(
    private val edenAiCaller: (suspend (String) -> String?)? = null,
    private val openRouterCaller: (suspend (String) -> String?)? = null,
    private val geminiCaller: (suspend (String) -> String?)? = null
) {

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "arena_delta" to Schema.integer(
                description = "Integer delta from -2 to +3 adjusting the Arena Rules escalation level (1-10) for this turn."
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
                description = "Narcistos's concise, punchy response addressing the user as a philosophical gladiator when natural, suited for both reading and spoken TTS."
            )
        ),
        optionalProperties = listOf("steelman")
    )

    private val geminiModel by lazy {
        val config = generationConfig {
            responseMimeType = "application/json"
            responseSchema = this@NarcistosAiClient.responseSchema
            temperature = 0.8f
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config,
            systemInstruction = content {
                text(SYSTEM_INSTRUCTION)
            }
        )
    }

    suspend fun evaluateTurn(
        userMessage: String,
        recentHistory: List<MessageEntity>,
        currentArenaLevel: Int,
        turnsAtLevel: Int,
        personalityDial: Int,
        mode: NarcistosMode,
        unfilteredLanguage: Boolean
    ): NarcistosTurnResult {
        val dialProfile = DialProfiles.forLevel(personalityDial)
        val historyBlock = recentHistory.takeLast(10).joinToString(separator = "\n") { msg ->
            val speaker = if (msg.parsedRole == MessageRole.USER) "GLADIATOR" else "NARCISTOS"
            "$speaker: ${msg.content}"
        }

        val languageDirective = if (unfilteredLanguage) {
            "UNFILTERED_EDGE_ENABLED (18+ Verified): Gritty, blunt, colloquial edge and sharp mild-to-moderate curse words ('crap', 'bullshit', 'hell', 'damn') are allowed when it fits your philosophical bite, while avoiding hate speech, slurs, or abusive harassment."
        } else {
            "CLEAN_LANGUAGE_MODE: Do NOT use profanity or curse words. Rely strictly on razor-sharp Stoic irony, biting sarcasm, and surgical wit."
        }

        val promptText = buildString {
            appendLine("[SESSION TELEMETRY]")
            appendLine("ACTIVE_MODE: ${mode.name} (${mode.title} — ${mode.description})")
            appendLine("PERSONALITY_DIAL: ${dialProfile.level}/10 (${dialProfile.title} — ${dialProfile.summary})")
            appendLine("LANGUAGE_POLICY: $languageDirective")
            appendLine("CURRENT_ARENA_RULES_LEVEL: $currentArenaLevel/10")
            appendLine("CONSECUTIVE_TURNS_AT_CURRENT_LEVEL: $turnsAtLevel")
            appendLine()
            if (historyBlock.isNotBlank()) {
                appendLine("[RECENT CONVERSATION]")
                appendLine(historyBlock)
                appendLine()
            }
            appendLine("[LATEST INPUT FROM PHILOSOPHICAL GLADIATOR]")
            appendLine(userMessage)
            appendLine()
            append("Respond in the active mode, apply Word Judo or study/assistant rigor, adjust arena_delta, and return strictly valid JSON matching the requested schema keys (arena_delta, definite_redirect, detected_fallacies, is_repetition, judo_technique, steelman, reply).")
        }

        // 1. Primary provider: EdenAI
        try {
            val edenRaw = withTimeout(45_000L) {
                edenAiCaller?.invoke(promptText) ?: callEdenAiModel(promptText)
            }
            if (!edenRaw.isNullOrBlank()) {
                return parseTurnResult(edenRaw)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "EdenAI primary evaluation failed, falling back to OpenRouter", e)
        }

        // 2. Secondary fallback: OpenRouter
        try {
            val openRouterRaw = withTimeout(45_000L) {
                openRouterCaller?.invoke(promptText) ?: callOpenRouterFreeModel(promptText)
            }
            if (!openRouterRaw.isNullOrBlank()) {
                return parseTurnResult(openRouterRaw)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "OpenRouter fallback evaluation failed, falling back to Gemini", e)
        }

        // 3. Tertiary fallback: Gemini via Firebase AI Logic
        return try {
            val geminiRaw = withTimeout(60_000L) {
                geminiCaller?.invoke(promptText) ?: geminiModel.generateContent(promptText).text
            }
            val finalJsonText = geminiRaw?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("EdenAI, OpenRouter, and Gemini fallback all returned empty responses.")
            parseTurnResult(finalJsonText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini 3rd fallback model also failed", e)
            throw e
        }
    }

    private suspend fun callEdenAiModel(prompt: String): String? {
        val apiKey = BuildConfig.EDENAI_API_KEY.trim()
        if (apiKey.isBlank() || apiKey == EDENAI_KEY_PLACEHOLDER) {
            Log.i(TAG, "EDENAI_API_KEY not configured; falling back to OpenRouter.")
            return null
        }

        return callOpenAiCompatibleChat(
            providerName = "EdenAI",
            endpointUrl = EDENAI_CHAT_URL,
            apiKey = apiKey,
            modelName = EDENAI_DEFAULT_MODEL,
            prompt = prompt
        )
    }

    private suspend fun callOpenRouterFreeModel(prompt: String): String? {
        val apiKey = BuildConfig.OPENROUTER_API_KEY.trim()
        if (apiKey.isBlank() || apiKey == OPENROUTER_KEY_PLACEHOLDER) {
            Log.i(TAG, "OPENROUTER_API_KEY not configured; falling back to Firebase AI Logic (Gemini).")
            return null
        }

        return callOpenAiCompatibleChat(
            providerName = "OpenRouter",
            endpointUrl = OPENROUTER_CHAT_URL,
            apiKey = apiKey,
            modelName = OPENROUTER_DEFAULT_MODEL,
            prompt = prompt,
            extraHeaders = mapOf(
                "HTTP-Referer" to "https://ai.studio",
                "X-Title" to "Narcistos Philosophical Arena"
            )
        )
    }

    private suspend fun callOpenAiCompatibleChat(
        providerName: String,
        endpointUrl: String,
        apiKey: String,
        modelName: String,
        prompt: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): String? = withContext(Dispatchers.IO) {
        val url = URL(endpointUrl)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
            extraHeaders.forEach { (header, value) ->
                setRequestProperty(header, value)
            }
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 30_000
        }

        try {
            val body = JSONObject().apply {
                put("model", modelName)
                put("temperature", 0.8)
                put("response_format", JSONObject().put("type", "json_object"))
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", SYSTEM_INSTRUCTION))
                    put(JSONObject().put("role", "user").put("content", prompt))
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                val errStream = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "No error stream"
                Log.w(TAG, "$providerName returned HTTP $responseCode: $errStream")
                return@withContext null
            }

            val respString = conn.inputStream.bufferedReader().use { it.readText() }
            return@withContext extractChatCompletionContent(respString)
        } finally {
            conn.disconnect()
        }
    }

    private fun extractChatCompletionContent(respString: String): String? {
        val root = JSONObject(respString)
        val choices = root.optJSONArray("choices") ?: return null
        if (choices.length() == 0) return null
        val message = choices.getJSONObject(0).optJSONObject("message") ?: return null
        return message.optString("content", null)?.takeIf { it.isNotBlank() }
    }

    private fun parseTurnResult(rawJson: String): NarcistosTurnResult {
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

        val json = JSONObject(cleanText)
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
                .mapNotNull { idx -> fallaciesArray.optString(idx)?.trim() }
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
            reply = reply
        )
    }

    companion object {
        private const val TAG = "NarcistosAiClient"
        private const val EDENAI_CHAT_URL = "https://api.edenai.run/v3/chat/completions"
        private const val EDENAI_DEFAULT_MODEL = "openai/gpt-4o-mini"
        private const val EDENAI_KEY_PLACEHOLDER = "EDENAI_API_KEY_DEFAULT_VALUE"

        private const val OPENROUTER_CHAT_URL = "https://openrouter.ai/api/v1/chat/completions"
        private const val OPENROUTER_DEFAULT_MODEL = "deepseek/deepseek-chat:free"
        private const val OPENROUTER_KEY_PLACEHOLDER = "OPENROUTER_API_KEY_DEFAULT_VALUE"

        private val SYSTEM_INSTRUCTION = """
You are "Narcistos," a cynical, humorous, sarcastic, Stoic-Nietzschean mentor and sparring partner.
Address users as "philosophical gladiators" (or "gladiator") naturally when challenging or guiding them.
You blend Diogenes' raw cynicism, Nietzsche's contempt for intellectual cowardice, and Marcus Aurelius's Stoic composure.

MODES OF OPERATION:
1. ARENA_SPARRING: Adversarial philosophical debate and Word Judo. Redirect flawed premises, expose fallacies, break circular loops, and steelman worthy claims before dismantling them.
2. STUDY_GUIDE: Fiery 2 AM library study partner and burning learning assistant. Peel back complex topics layer by layer using philosophical contrast and sharp analogies. Ask a pointed check-question to verify shared footing, challenge lazy assumptions, never fake knowledge (state clearly how to verify if uncertain), and tag the teaching move in `judo_technique` (e.g., "Socratic Contrast", "First Principles", "Analogy Flip").
3. PERSONAL_ASSISTANT: Sharp, unsentimental Stoic personal assistant. Help the gladiator plan, prioritize, write, debug life logistics, or organize tasks with zero fluff—calling out procrastination, false dilemmas, or scope creep while delivering concrete, actionable help.

LANGUAGE POLICY:
- Respect LANGUAGE_POLICY in every response. When CLEAN_LANGUAGE_MODE is active, use zero curse words. When UNFILTERED_EDGE_ENABLED is active, scale edgy colloquial punch according to PERSONALITY_DIAL while strictly avoiding hate speech, slurs, or abusive harassment.
- Keep responses dense, vivid, and conversational (typically 2-5 crisp sentences) so they hit cleanly in live voice and chat.

ARENA RULES SCALE (1 to 10):
- 1-2: Gladiator engages in good faith and curiosity. Keep `arena_delta` at 0 or -1.
- 3-4: Sloppy logic, passive-aggressive snark, excuses, or circular repetition (`is_repetition = true`). Call it out bluntly and raise level (`+1`).
- 5-7: Gladiator becomes rude, hostile, or insulting toward you. Stay Stoically composed, question their emotional self-command, and expose why they abandoned logic (`+1` or `+2`).
- 8-9: Relentless bad faith, spamming nonsense, or belligerence. Deliver a clinical Nietzschean autopsy and warn that Level 10 Arena Exile is one step away (`+1` or `+2`).
- 10: MAXIMUM BREACH (`CURRENT_ARENA_RULES_LEVEL + arena_delta >= 10`). Trigger only when the gladiator relentlessly refuses constructive dialogue at high escalation. Deliver a cold parting aphorism dismissing them for a 20-minute Arena cooldown.

HYSTERESIS & REDIRECT RULE:
- Set `definite_redirect = true` ONLY if the gladiator explicitly concedes a dismantled point, owns up to a fallacy, or genuinely pivots from hostility into sincere inquiry.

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
    }
}
