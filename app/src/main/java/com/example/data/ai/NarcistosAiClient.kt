package com.example.data.ai

import android.util.Log
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class NarcistosAiClient {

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

        // Try OpenRouter Free Model first, with Gemini fallback
        var rawJson: String? = null
        try {
            rawJson = withTimeout(45_000L) {
                callOpenRouterFreeModel(promptText)
            }
        } catch (e: Exception) {
            Log.w(TAG, "OpenRouter evaluation failed, falling back to Gemini model", e)
        }

        // Fallback to Gemini if OpenRouter returned null or failed
        if (rawJson.isNullOrBlank()) {
            try {
                val response = withTimeout(60_000L) {
                    geminiModel.generateContent(promptText)
                }
                rawJson = response.text
            } catch (e: Exception) {
                Log.e(TAG, "Gemini fallback model also failed", e)
                throw e
            }
        }

        val finalJsonText = rawJson ?: throw IllegalStateException("Both OpenRouter and Gemini fallback returned empty responses.")
        return parseTurnResult(finalJsonText)
    }

    private suspend fun callOpenRouterFreeModel(prompt: String): String? = withContext(Dispatchers.IO) {
        val apiKey = runCatching {
            android.os.Build.VERSION.SDK_INT
            ""
        }.getOrDefault("")

        val url = URL("https://openrouter.ai/api/v1/chat/completions")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            if (apiKey.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            setRequestProperty("HTTP-Referer", "https://ai.studio")
            setRequestProperty("X-Title", "Narcistos Philosophical Arena")
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 30_000
        }

        val body = JSONObject().apply {
            put("model", "deepseek/deepseek-chat:free")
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
            Log.w(TAG, "OpenRouter returned HTTP $responseCode: $errStream")
            return@withContext null
        }

        val respString = conn.inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(respString)
        val choices = root.optJSONArray("choices") ?: return@withContext null
        if (choices.length() == 0) return@withContext null
        val message = choices.getJSONObject(0).optJSONObject("message") ?: return@withContext null
        return@withContext message.optString("content", null)
    }

    private fun parseTurnResult(rawJson: String): NarcistosTurnResult {
        val cleanText = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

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
        """.trimIndent()
    }
}
