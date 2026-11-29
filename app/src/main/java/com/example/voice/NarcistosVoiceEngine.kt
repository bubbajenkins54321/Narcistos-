package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.ai.NarcistosMode
import com.example.data.ai.VoiceGender
import com.example.data.ai.VoicePreset
import com.example.data.ai.VoicePresets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

data class VoiceUiState(
    val isListening: Boolean = false,
    val isSynthesizingVoice: Boolean = false,
    val isSpeaking: Boolean = false,
    val isTtsReady: Boolean = false,
    val isSpeechRecognitionAvailable: Boolean = true,
    val activeEngineLabel: String = "Native Speech Engine",
    val partialTranscript: String = "",
    val availableVoices: List<VoiceOption> = emptyList(),
    val voiceError: String? = null
)

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val accentCode: String,
    val genderHint: VoiceGender?,
    val isNetwork: Boolean
)

class NarcistosVoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(
        VoiceUiState(
            isSpeechRecognitionAvailable = SpeechRecognizer.isRecognitionAvailable(appContext)
        )
    )
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var ttsVoiceObjects: List<Voice> = emptyList()

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                engine.language = Locale.US

                val englishVoices = runCatching {
                    engine.voices
                        ?.filter { it.locale.language == "en" }
                        ?.sortedWith(
                            compareByDescending<Voice> { it.quality }
                                .thenBy { it.locale.country }
                                .thenBy { it.name }
                        )
                        .orEmpty()
                }.getOrDefault(emptyList())

                ttsVoiceObjects = englishVoices
                val voiceOptions = englishVoices.take(16).mapIndexed { index, voice ->
                    val regionCode = voice.locale.country.ifBlank { "US" }.uppercase(Locale.US)
                    val accentName = accentLabelForCode(regionCode)
                    val gender = inferGender(voice.name)
                    val genderLabel = when (gender) {
                        VoiceGender.MALE -> "Male"
                        VoiceGender.FEMALE -> "Female"
                        null -> "Voice"
                    }
                    val qualityTag = if (voice.quality >= Voice.QUALITY_HIGH) "HD" else "Standard"
                    VoiceOption(
                        name = voice.name,
                        displayLabel = "$accentName $genderLabel #${index + 1} ($qualityTag)",
                        accentCode = regionCode,
                        genderHint = gender,
                        isNetwork = voice.isNetworkConnectionRequired
                    )
                }

                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.update {
                            it.copy(
                                isSpeaking = true,
                                isSynthesizingVoice = false
                            )
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.update {
                            it.copy(
                                isSpeaking = false,
                                isSynthesizingVoice = false
                            )
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.update {
                            it.copy(
                                isSpeaking = false,
                                isSynthesizingVoice = false
                            )
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _state.update {
                            it.copy(
                                isSpeaking = false,
                                isSynthesizingVoice = false
                            )
                        }
                    }
                })

                _state.update {
                    it.copy(
                        isTtsReady = true,
                        availableVoices = voiceOptions,
                        activeEngineLabel = "Native Speech Engine"
                    )
                }
            } else {
                Log.w(TAG, "TextToSpeech init failed with status=$status")
            }
        }
    }

    fun bargeIn() {
        mainHandler.post {
            tts?.stop()
            _state.update {
                it.copy(
                    isSpeaking = false,
                    isSynthesizingVoice = false
                )
            }
        }
    }

    fun speak(
        text: String,
        presetId: String,
        preferredVoiceName: String?,
        mode: NarcistosMode = NarcistosMode.ARENA_SPARRING
    ) {
        val cleanText = sanitizeForSpeech(text)
        if (cleanText.isEmpty()) return

        bargeIn()

        val preset = VoicePresets.byId(presetId)
        mainHandler.post {
            val engine = tts
            if (engine == null || !_state.value.isTtsReady) {
                return@post
            }

            engine.stop()

            val targetVoice = resolveBestVoice(preset, preferredVoiceName)
            if (targetVoice != null) {
                runCatching { engine.voice = targetVoice }
            } else {
                val locale = runCatching {
                    Locale.forLanguageTag(preset.bcp47Locale)
                }.getOrDefault(Locale("en", preset.accentCode))
                runCatching { engine.language = locale }
            }

            // Natural 1.0 cadence and pitch without synthetic warping
            engine.setPitch(1.0f)
            engine.setSpeechRate(1.0f)

            _state.update {
                it.copy(
                    isSynthesizingVoice = false,
                    isSpeaking = true,
                    voiceError = null,
                    activeEngineLabel = "${preset.accentLabel} ${if (preset.gender == VoiceGender.MALE) "Male" else "Female"}"
                )
            }

            val utteranceId = UUID.randomUUID().toString()
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    private fun resolveBestVoice(preset: VoicePreset, preferredVoiceName: String?): Voice? {
        if (!preferredVoiceName.isNullOrBlank()) {
            ttsVoiceObjects.firstOrNull { it.name == preferredVoiceName }?.let { return it }
        }
        if (ttsVoiceObjects.isEmpty()) return null

        return ttsVoiceObjects.maxByOrNull { voice ->
            var score = 0
            val country = voice.locale.country.uppercase(Locale.US)
            if (country == preset.accentCode) score += 12
            val guessedGender = inferGender(voice.name)
            if (guessedGender == preset.gender) score += 10
            if (voice.quality >= Voice.QUALITY_VERY_HIGH) score += 5
            else if (voice.quality >= Voice.QUALITY_HIGH) score += 3
            score
        }
    }

    fun startListening(onFinalResult: (String) -> Unit) {
        bargeIn()
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                _state.update {
                    it.copy(
                        isSpeechRecognitionAvailable = false,
                        voiceError = "Speech recognition service is unavailable on this device."
                    )
                }
                return@post
            }

            onFinalResultCallback = onFinalResult
            ensureSpeechRecognizer()

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            _state.update {
                it.copy(
                    isListening = true,
                    partialTranscript = "",
                    voiceError = null
                )
            }
            runCatching {
                speechRecognizer?.startListening(intent)
            }.onFailure { error ->
                Log.e(TAG, "Failed to start listening", error)
                _state.update {
                    it.copy(
                        isListening = false,
                        voiceError = error.localizedMessage ?: "Unable to start microphone."
                    )
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            _state.update { it.copy(isListening = false) }
        }
    }

    fun clearVoiceError() {
        _state.update { it.copy(voiceError = null) }
    }

    private fun ensureSpeechRecognizer() {
        if (speechRecognizer != null) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.update { it.copy(isListening = true, voiceError = null) }
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _state.update { it.copy(isListening = false) }
                }

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Microphone permission denied."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Speech service network error."
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> null
                        else -> "Voice recognition failed (code $error)."
                    }
                    _state.update {
                        it.copy(
                            isListening = false,
                            partialTranscript = "",
                            voiceError = message
                        )
                    }
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _state.update {
                        it.copy(
                            isListening = false,
                            partialTranscript = ""
                        )
                    }
                    if (text.isNotEmpty()) {
                        onFinalResultCallback?.invoke(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        _state.update { it.copy(partialTranscript = partial) }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
    }

    private fun sanitizeForSpeech(text: String): String =
        text
            .replace(Regex("[*_#`\\[\\]]"), "")
            .replace("—", ", ")
            .trim()

    private fun accentLabelForCode(countryCode: String): String = when (countryCode) {
        "GB" -> "British"
        "US" -> "American"
        "AU" -> "Australian"
        "IN" -> "Indian"
        "IE" -> "Irish"
        "CA" -> "Canadian"
        "ZA" -> "South African"
        else -> countryCode
    }

    private fun inferGender(voiceName: String): VoiceGender? {
        val lower = voiceName.lowercase(Locale.US)
        return when {
            lower.contains("female") ||
                lower.contains("-f-") ||
                lower.contains("_f_") ||
                lower.contains("samantha") ||
                lower.contains("karen") ||
                lower.contains("serena") ||
                lower.contains("fiona") ||
                lower.contains("moira") ||
                lower.contains("tessa") ||
                lower.contains("iob") ||
                lower.contains("sfb") ||
                lower.contains("tpf") ||
                lower.contains("gba") ||
                lower.contains("gbc") -> VoiceGender.FEMALE

            lower.contains("male") ||
                lower.contains("-m-") ||
                lower.contains("_m_") ||
                lower.contains("daniel") ||
                lower.contains("arthur") ||
                lower.contains("oliver") ||
                lower.contains("alex") ||
                lower.contains("rishi") ||
                lower.contains("iol") ||
                lower.contains("rjs") ||
                lower.contains("iom") ||
                lower.contains("tpd") ||
                lower.contains("gbb") ||
                lower.contains("gbd") -> VoiceGender.MALE

            else -> null
        }
    }

    fun release() {
        bargeIn()
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
        }
    }

    companion object {
        private const val TAG = "NarcistosVoiceEngine"
    }
}
