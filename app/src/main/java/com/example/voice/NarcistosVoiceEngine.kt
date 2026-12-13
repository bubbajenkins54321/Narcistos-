package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.ai.EmbeddedTtsStatus
import com.example.data.ai.NarcistosMode
import com.example.data.ai.VoiceEngineMode
import com.example.data.ai.VoiceGender
import com.example.data.ai.VoicePreset
import com.example.data.ai.VoicePresets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

data class VoiceUiState(
    val isListening: Boolean = false,
    val isSynthesizingVoice: Boolean = false,
    val isSpeaking: Boolean = false,
    val isTtsReady: Boolean = false,
    val isSpeechRecognitionAvailable: Boolean = true,
    val isKokoroBundled: Boolean = false,
    val isEmbeddedKokoroActive: Boolean = false,
    val embeddedStatus: EmbeddedTtsStatus = EmbeddedTtsStatus.UNINITIALIZED,
    val isSttBundled: Boolean = false,
    val isEmbeddedSttActive: Boolean = false,
    val sttStatus: EmbeddedTtsStatus = EmbeddedTtsStatus.UNINITIALIZED,
    val activeEngineLabel: String = "Sherpa-ONNX Ready",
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

class NarcistosVoiceEngine(
    context: Context,
    private val speechRecognitionAvailabilityProvider: (() -> Boolean)? = null,
    kokoroAssetPresenceProvider: (() -> Boolean)? = null,
    sttAssetPresenceProvider: (() -> Boolean)? = null
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val kokoroSynthesizer = EmbeddedKokoroSynthesizer(
        context = appContext,
        assetPresenceCheck = kokoroAssetPresenceProvider
    )
    private val sttRecognizer = EmbeddedSherpaSttRecognizer(
        context = appContext,
        assetPresenceCheck = sttAssetPresenceProvider
    )

    private val _state = MutableStateFlow(
        VoiceUiState(
            isSpeechRecognitionAvailable = speechRecognitionAvailabilityProvider?.invoke()
                ?: SpeechRecognizer.isRecognitionAvailable(appContext)
        )
    )
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var isSystemTtsInitialized = false
    @Volatile
    private var isReleased = false
    @Volatile
    private var activeUtteranceId: String? = null
    @Volatile
    private var listeningWithEmbeddedStt = false
    @Volatile
    private var lastEngineMode: VoiceEngineMode = VoiceEngineMode.SHERPA_PRIMARY

    private var speechRecognizer: SpeechRecognizer? = null
    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onUtteranceCompletedCallback: (() -> Unit)? = null
    private var onListeningTimeoutCallback: ((Int) -> Unit)? = null
    private var ttsVoiceObjects: List<Voice> = emptyList()

    init {
        observeEmbeddedState()
        kokoroSynthesizer.verifyAssetsAsync()
        sttRecognizer.verifyAssetsAsync()
        initSystemTextToSpeech()
    }

    private fun observeEmbeddedState() {
        engineScope.launch {
            kokoroSynthesizer.hasBundledAssets.collect { bundled ->
                _state.update { current ->
                    current.copy(
                        isKokoroBundled = bundled,
                        isTtsReady = current.isEmbeddedKokoroActive || isSystemTtsInitialized || bundled,
                        activeEngineLabel = computeIdleEngineLabel(current.copy(isKokoroBundled = bundled))
                    )
                }
            }
        }
        engineScope.launch {
            kokoroSynthesizer.status.collect { status ->
                val active = status == EmbeddedTtsStatus.READY
                _state.update { current ->
                    val updated = current.copy(
                        embeddedStatus = status,
                        isEmbeddedKokoroActive = active,
                        isTtsReady = active || isSystemTtsInitialized || current.isKokoroBundled
                    )
                    updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                }
            }
        }
        engineScope.launch {
            sttRecognizer.hasBundledAssets.collect { bundled ->
                _state.update { current ->
                    val speechAvailable = bundled ||
                        (speechRecognitionAvailabilityProvider?.invoke()
                            ?: SpeechRecognizer.isRecognitionAvailable(appContext))
                    current.copy(
                        isSttBundled = bundled,
                        isSpeechRecognitionAvailable = speechAvailable
                    )
                }
            }
        }
        engineScope.launch {
            sttRecognizer.status.collect { status ->
                val active = status == EmbeddedTtsStatus.READY
                _state.update { current ->
                    current.copy(
                        sttStatus = status,
                        isEmbeddedSttActive = active
                    )
                }
            }
        }
    }

    private fun computeIdleEngineLabel(state: VoiceUiState): String {
        if (state.isSpeaking || state.isSynthesizingVoice) {
            return state.activeEngineLabel
        }
        if (lastEngineMode == VoiceEngineMode.SYSTEM_TTS) {
            return if (isSystemTtsInitialized) "Android System TTS Active" else "Initializing System TTS…"
        }
        return when {
            state.embeddedStatus == EmbeddedTtsStatus.READY -> "Sherpa-ONNX (Kokoro + Zipformer)"
            state.embeddedStatus == EmbeddedTtsStatus.PREPARING -> "Loading Kokoro INT8…"
            state.isKokoroBundled && state.embeddedStatus != EmbeddedTtsStatus.FAILED_FALLBACK ->
                "Sherpa-ONNX Ready"
            isSystemTtsInitialized -> "System TTS Fallback"
            else -> "Initializing Speech Engine…"
        }
    }

    fun setOnUtteranceCompletedListener(listener: (() -> Unit)?) {
        onUtteranceCompletedCallback = listener
    }

    fun setOnListeningTimeoutListener(listener: ((Int) -> Unit)?) {
        onListeningTimeoutCallback = listener
    }

    fun refreshTtsEngine() {
        if (isReleased) return
        kokoroSynthesizer.verifyAssetsAsync()
        sttRecognizer.verifyAssetsAsync()
        mainHandler.post {
            if (isReleased) return@post
            activeUtteranceId = null
            isSystemTtsInitialized = false
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
            ttsVoiceObjects = emptyList()
            _state.update { current ->
                val updated = current.copy(
                    isTtsReady = current.isEmbeddedKokoroActive || current.isKokoroBundled,
                    isSpeaking = false,
                    isSynthesizingVoice = false
                )
                updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
            }
            initSystemTextToSpeech()
        }
    }

    private fun initSystemTextToSpeech() {
        val listener = TextToSpeech.OnInitListener { status ->
            mainHandler.post {
                if (isReleased) {
                    runCatching { tts?.shutdown() }
                    return@post
                }
                val engine = tts
                if (status == TextToSpeech.SUCCESS && engine != null) {
                    configureSystemTts(engine)
                } else {
                    Log.w(TAG, "Android System TextToSpeech init failed with status=$status")
                    isSystemTtsInitialized = false
                    _state.update { current ->
                        val updated = current.copy(
                            isTtsReady = current.isEmbeddedKokoroActive || current.isKokoroBundled
                        )
                        updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                    }
                }
            }
        }
        tts = TextToSpeech(appContext, listener)
    }

    private fun configureSystemTts(engine: TextToSpeech) {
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
        val voiceOptions = englishVoices.take(24).mapIndexed { index, voice ->
            val regionCode = voice.locale.country.ifBlank { "US" }.uppercase(Locale.US)
            val accentName = accentLabelForCode(regionCode)
            val gender = inferGender(voice.name)
            val genderLabel = when (gender) {
                VoiceGender.MALE -> "Male"
                VoiceGender.FEMALE -> "Female"
                null -> "Voice"
            }
            val qualityTag = if (voice.quality >= Voice.QUALITY_HIGH) "HD" else "Std"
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
                if (isReleased || utteranceId != activeUtteranceId) return
                _state.update { it.copy(isSpeaking = true, isSynthesizingVoice = false) }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    val isCurrent = !isReleased && utteranceId != null && utteranceId == activeUtteranceId
                    if (isCurrent) activeUtteranceId = null
                    _state.update { current ->
                        val updated = current.copy(isSpeaking = false, isSynthesizingVoice = false)
                        updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                    }
                    if (isCurrent) {
                        onUtteranceCompletedCallback?.invoke()
                    }
                }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                mainHandler.post {
                    if (utteranceId == activeUtteranceId) activeUtteranceId = null
                    _state.update { current ->
                        val updated = current.copy(isSpeaking = false, isSynthesizingVoice = false)
                        updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    if (utteranceId == activeUtteranceId) activeUtteranceId = null
                    _state.update { current ->
                        val updated = current.copy(isSpeaking = false, isSynthesizingVoice = false)
                        updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                    }
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                    if (utteranceId == activeUtteranceId) activeUtteranceId = null
                    _state.update { current ->
                        val updated = current.copy(isSpeaking = false, isSynthesizingVoice = false)
                        updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                    }
                }
            }
        })

        isSystemTtsInitialized = true
        _state.update { current ->
            val updated = current.copy(
                isTtsReady = true,
                availableVoices = voiceOptions
            )
            updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
        }
    }

    fun bargeIn() {
        activeUtteranceId = null
        kokoroSynthesizer.stop()
        mainHandler.post {
            runCatching { tts?.stop() }
            _state.update { current ->
                val updated = current.copy(isSpeaking = false, isSynthesizingVoice = false)
                updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
            }
        }
    }

    fun speak(
        text: String,
        presetId: String,
        preferredVoiceName: String?,
        voiceEngineMode: VoiceEngineMode = VoiceEngineMode.SHERPA_PRIMARY,
        mode: NarcistosMode = NarcistosMode.ARENA_SPARRING,
        isExplicitTest: Boolean = false
    ) {
        if (isReleased) return
        lastEngineMode = voiceEngineMode
        val cleanText = sanitizeForSpeech(text)
        if (cleanText.isEmpty()) return

        bargeIn()

        val preset = VoicePresets.byId(presetId)
        val canTryEmbedded = voiceEngineMode == VoiceEngineMode.SHERPA_PRIMARY &&
            kokoroSynthesizer.status.value != EmbeddedTtsStatus.FAILED_FALLBACK &&
            preferredVoiceName.isNullOrBlank()

        if (canTryEmbedded) {
            val utteranceToken = UUID.randomUUID().toString()
            activeUtteranceId = utteranceToken
            val rate = computeEffectiveSpeechRate(preset, mode)
            kokoroSynthesizer.speak(
                text = cleanText,
                speakerId = preset.kokoroSpeakerId,
                speed = rate,
                onSynthesisStart = {
                    if (!isReleased && activeUtteranceId == utteranceToken) {
                        _state.update {
                            it.copy(
                                isSynthesizingVoice = true,
                                isSpeaking = false,
                                voiceError = null,
                                activeEngineLabel = "Kokoro INT8 • ${preset.label}"
                            )
                        }
                    }
                },
                onAudioStart = {
                    if (!isReleased && activeUtteranceId == utteranceToken) {
                        _state.update {
                            it.copy(
                                isSynthesizingVoice = false,
                                isSpeaking = true,
                                isEmbeddedKokoroActive = true,
                                voiceError = null,
                                activeEngineLabel = "Kokoro INT8 • ${preset.label}"
                            )
                        }
                    }
                },
                onComplete = {
                    mainHandler.post {
                        val isCurrent = !isReleased && activeUtteranceId == utteranceToken
                        if (isCurrent) activeUtteranceId = null
                        _state.update { current ->
                            val updated = current.copy(isSpeaking = false, isSynthesizingVoice = false)
                            updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                        }
                        if (isCurrent) {
                            onUtteranceCompletedCallback?.invoke()
                        }
                    }
                },
                onError = {
                    mainHandler.post {
                        if (!isReleased && activeUtteranceId == utteranceToken) {
                            speakWithSystemTts(
                                cleanText = cleanText,
                                preset = preset,
                                preferredVoiceName = preferredVoiceName,
                                mode = mode,
                                isExplicitTest = isExplicitTest
                            )
                        }
                    }
                }
            )
            return
        }

        speakWithSystemTts(
            cleanText = cleanText,
            preset = preset,
            preferredVoiceName = preferredVoiceName,
            mode = mode,
            isExplicitTest = isExplicitTest
        )
    }

    private fun speakWithSystemTts(
        cleanText: String,
        preset: VoicePreset,
        preferredVoiceName: String?,
        mode: NarcistosMode,
        isExplicitTest: Boolean
    ) {
        mainHandler.post {
            val engine = tts
            if (isReleased || engine == null || !isSystemTtsInitialized) {
                _state.update {
                    it.copy(
                        isSpeaking = false,
                        isSynthesizingVoice = false,
                        voiceError = if (isExplicitTest) {
                            "Text-to-speech engine is unavailable or still initializing on this device."
                        } else {
                            it.voiceError
                        }
                    )
                }
                return@post
            }

            activeUtteranceId = null
            engine.stop()

            val targetVoice = resolveBestVoice(
                preset = preset,
                preferredVoiceName = preferredVoiceName
            )
            if (targetVoice != null) {
                runCatching { engine.voice = targetVoice }
            } else {
                val locale = runCatching {
                    Locale.forLanguageTag(preset.bcp47Locale)
                }.getOrDefault(
                    Locale.Builder()
                        .setLanguage("en")
                        .setRegion(preset.accentCode)
                        .build()
                )
                runCatching { engine.language = locale }
            }

            engine.setPitch(computeEffectivePitch(preset))
            engine.setSpeechRate(computeEffectiveSpeechRate(preset, mode))

            val maxInput = TextToSpeech.getMaxSpeechInputLength().coerceAtLeast(500)
            val boundedText = if (cleanText.length > maxInput) {
                cleanText.take(maxInput - 3) + "..."
            } else {
                cleanText
            }

            val utteranceId = UUID.randomUUID().toString()
            activeUtteranceId = utteranceId
            val speechParams = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }

            _state.update {
                it.copy(
                    isSynthesizingVoice = false,
                    isSpeaking = true,
                    voiceError = null,
                    activeEngineLabel = "System TTS • ${preset.accentLabel}"
                )
            }

            val result = engine.speak(boundedText, TextToSpeech.QUEUE_FLUSH, speechParams, utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                activeUtteranceId = null
                _state.update {
                    it.copy(
                        isSpeaking = false,
                        isSynthesizingVoice = false,
                        voiceError = if (isExplicitTest) "Unable to play speech sample on this device." else it.voiceError
                    )
                }
            }
        }
    }

    fun startListening(onFinalResult: (String) -> Unit) {
        if (isReleased) return
        bargeIn()
        mainHandler.post {
            if (isReleased) return@post
            onFinalResultCallback = onFinalResult

            val canTryEmbeddedStt = sttRecognizer.status.value != EmbeddedTtsStatus.FAILED_FALLBACK &&
                (sttRecognizer.hasBundledAssets.value || sttRecognizer.status.value == EmbeddedTtsStatus.UNINITIALIZED)

            if (canTryEmbeddedStt) {
                listeningWithEmbeddedStt = true
                _state.update {
                    it.copy(
                        isListening = true,
                        partialTranscript = "",
                        voiceError = null,
                        activeEngineLabel = "Zipformer STT • Listening…"
                    )
                }
                sttRecognizer.startListening(
                    onReady = {
                        mainHandler.post {
                            if (!isReleased && listeningWithEmbeddedStt) {
                                _state.update {
                                    it.copy(
                                        isListening = true,
                                        isEmbeddedSttActive = true,
                                        partialTranscript = "",
                                        voiceError = null,
                                        activeEngineLabel = "Zipformer STT • Listening…"
                                    )
                                }
                            }
                        }
                    },
                    onPartial = { partial ->
                        mainHandler.post {
                            if (!isReleased && listeningWithEmbeddedStt) {
                                _state.update { it.copy(partialTranscript = partial) }
                            }
                        }
                    },
                    onFinal = { finalText ->
                        mainHandler.post {
                            listeningWithEmbeddedStt = false
                            _state.update { current ->
                                val updated = current.copy(isListening = false, partialTranscript = "")
                                updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                            }
                            if (!isReleased && finalText.isNotBlank()) {
                                onFinalResultCallback?.invoke(finalText)
                            }
                        }
                    },
                    onTimeout = {
                        mainHandler.post {
                            listeningWithEmbeddedStt = false
                            _state.update { current ->
                                val updated = current.copy(isListening = false, partialTranscript = "")
                                updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                            }
                            onListeningTimeoutCallback?.invoke(SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                        }
                    },
                    onError = { error ->
                        mainHandler.post {
                            listeningWithEmbeddedStt = false
                            if (isReleased) return@post
                            if (error is SecurityException) {
                                _state.update { current ->
                                    val updated = current.copy(
                                        isListening = false,
                                        partialTranscript = "",
                                        voiceError = "Microphone permission denied."
                                    )
                                    updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                                }
                            } else {
                                Log.w(TAG, "Embedded Zipformer STT failed; switching to System SpeechRecognizer.", error)
                                startAndroidSpeechRecognizer(onFinalResult)
                            }
                        }
                    }
                )
                return@post
            }

            startAndroidSpeechRecognizer(onFinalResult)
        }
    }

    private fun startAndroidSpeechRecognizer(onFinalResult: (String) -> Unit) {
        val recognitionAvailable = speechRecognitionAvailabilityProvider?.invoke()
            ?: SpeechRecognizer.isRecognitionAvailable(appContext)
        if (!recognitionAvailable) {
            _state.update { current ->
                val updated = current.copy(
                    isListening = false,
                    isSpeechRecognitionAvailable = false,
                    voiceError = "Speech recognition service is unavailable on this device."
                )
                updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
            }
            return
        }

        listeningWithEmbeddedStt = false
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
            Log.e(TAG, "Failed to start Android SpeechRecognizer", error)
            resetSpeechRecognizer()
            _state.update {
                it.copy(
                    isListening = false,
                    voiceError = error.localizedMessage ?: "Unable to start microphone."
                )
            }
        }
    }

    /**
     * Stops active recording and commits any recognized partial utterance.
     */
    fun stopListening() {
        mainHandler.post {
            if (listeningWithEmbeddedStt) {
                listeningWithEmbeddedStt = false
                sttRecognizer.stopAndCommit()
            } else {
                val stopped = runCatching { speechRecognizer?.stopListening() }
                if (stopped.isFailure) {
                    resetSpeechRecognizer()
                }
            }
            _state.update { current ->
                val updated = current.copy(isListening = false, partialTranscript = "")
                updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
            }
        }
    }

    /**
     * Cancels active recording immediately without committing any partial transcript.
     */
    fun cancelListening() {
        listeningWithEmbeddedStt = false
        sttRecognizer.cancel()
        mainHandler.post {
            resetSpeechRecognizer()
            _state.update { current ->
                val updated = current.copy(isListening = false, partialTranscript = "")
                updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
            }
        }
    }

    fun clearVoiceError() {
        _state.update { it.copy(voiceError = null) }
    }

    private fun resetSpeechRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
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
                    if (error == SpeechRecognizer.ERROR_CLIENT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                    ) {
                        resetSpeechRecognizer()
                    }
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "Microphone permission denied."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Speech service network error."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                            "Speech recognizer reset after busy state. Tap mic to try again."
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                        SpeechRecognizer.ERROR_CLIENT -> null
                        else -> "Voice recognition failed (code $error)."
                    }
                    _state.update { current ->
                        val updated = current.copy(
                            isListening = false,
                            partialTranscript = "",
                            voiceError = message
                        )
                        updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
                    }
                    if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                    ) {
                        onListeningTimeoutCallback?.invoke(error)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _state.update { current ->
                        val updated = current.copy(isListening = false, partialTranscript = "")
                        updated.copy(activeEngineLabel = computeIdleEngineLabel(updated))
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

    fun release() {
        isReleased = true
        isSystemTtsInitialized = false
        listeningWithEmbeddedStt = false
        activeUtteranceId = null
        onUtteranceCompletedCallback = null
        onListeningTimeoutCallback = null
        onFinalResultCallback = null
        kokoroSynthesizer.release()
        sttRecognizer.release()
        engineScope.cancel()
        mainHandler.post {
            resetSpeechRecognizer()
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
            _state.update {
                it.copy(
                    isListening = false,
                    isSpeaking = false,
                    isSynthesizingVoice = false,
                    isTtsReady = false,
                    isEmbeddedKokoroActive = false,
                    isEmbeddedSttActive = false
                )
            }
        }
    }

    companion object {
        private const val TAG = "CynicalSageVoiceEngine"

        fun openSystemTtsSettings(context: Context) {
            val ttsSettingsIntent = Intent("com.android.settings.TTS_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching { context.startActivity(ttsSettingsIntent) }.isSuccess
            if (!started) {
                val fallback = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val fallbackStarted = runCatching { context.startActivity(fallback) }.isSuccess
                if (!fallbackStarted) {
                    val appSettings = Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(appSettings) }
                }
            }
        }

        internal fun computeEffectivePitch(preset: VoicePreset): Float =
            preset.basePitch.coerceIn(0.65f, 1.45f)

        internal fun computeEffectiveSpeechRate(
            preset: VoicePreset,
            mode: NarcistosMode
        ): Float {
            val modeDelta = when (mode) {
                NarcistosMode.STUDY_GUIDE -> -0.03f
                NarcistosMode.ARENA_SPARRING -> 0.02f
                NarcistosMode.PERSONAL_ASSISTANT -> 0.0f
            }
            return (preset.baseSpeechRate + modeDelta).coerceIn(0.75f, 1.35f)
        }

        internal fun resolveBestVoice(
            preset: VoicePreset,
            preferredVoiceName: String?,
            candidates: List<Voice>
        ): Voice? {
            if (!preferredVoiceName.isNullOrBlank()) {
                candidates.firstOrNull { it.name == preferredVoiceName }?.let { return it }
            }
            if (candidates.isEmpty()) return null

            return candidates.maxByOrNull { voice ->
                scoreVoiceCandidate(
                    voiceName = voice.name,
                    countryCode = voice.locale.country.uppercase(Locale.US),
                    quality = voice.quality,
                    preset = preset
                )
            }
        }

        internal fun scoreVoiceCandidate(
            voiceName: String,
            countryCode: String,
            quality: Int,
            preset: VoicePreset
        ): Int {
            var score = 0
            val lowerName = voiceName.lowercase(Locale.US)
            if (lowerName.contains(preset.speakerHint.lowercase(Locale.US))) {
                score += 25
            }
            if (countryCode == preset.accentCode) score += 15
            val guessedGender = inferGender(voiceName)
            if (guessedGender == preset.gender) score += 12
            if (quality >= Voice.QUALITY_VERY_HIGH) score += 5
            else if (quality >= Voice.QUALITY_HIGH) score += 3
            return score
        }

        internal fun inferGender(voiceName: String): VoiceGender? {
            val lower = voiceName.lowercase(Locale.US)
            return when {
                lower.contains("female") ||
                    lower.contains("-f-") ||
                    lower.contains("_f_") ||
                    lower.endsWith("_f") ||
                    lower.endsWith("-f") ||
                    lower.startsWith("af_") ||
                    lower.startsWith("bf_") ||
                    lower.contains("emma") ||
                    lower.contains("bella") ||
                    lower.contains("sarah") ||
                    lower.contains("isabella") ||
                    lower.contains("samantha") ||
                    lower.contains("karen") ||
                    lower.contains("serena") ||
                    lower.contains("iob") ||
                    lower.contains("sfb") ||
                    lower.contains("tpf") ||
                    lower.contains("gba") ||
                    lower.contains("gbc") -> VoiceGender.FEMALE

                lower.contains("male") ||
                    lower.contains("-m-") ||
                    lower.contains("_m_") ||
                    lower.endsWith("_m") ||
                    lower.endsWith("-m") ||
                    lower.startsWith("am_") ||
                    lower.startsWith("bm_") ||
                    lower.contains("george") ||
                    lower.contains("lewis") ||
                    lower.contains("adam") ||
                    lower.contains("michael") ||
                    lower.contains("daniel") ||
                    lower.contains("arthur") ||
                    lower.contains("oliver") ||
                    lower.contains("iol") ||
                    lower.contains("rjs") ||
                    lower.contains("iom") ||
                    lower.contains("tpd") ||
                    lower.contains("gbb") ||
                    lower.contains("gbd") -> VoiceGender.MALE

                else -> null
            }
        }
    }

    private fun resolveBestVoice(
        preset: VoicePreset,
        preferredVoiceName: String?
    ): Voice? = resolveBestVoice(
        preset = preset,
        preferredVoiceName = preferredVoiceName,
        candidates = ttsVoiceObjects
    )
}
