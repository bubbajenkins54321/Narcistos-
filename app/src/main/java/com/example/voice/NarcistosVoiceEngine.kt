package com.example.voice

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import com.example.data.ai.MarmaladeModelFamily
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
    val isMarmaladeInstalled: Boolean = false,
    val isUsingMarmalade: Boolean = false,
    val activeEnginePackage: String = "",
    val activeEngineLabel: String = "Initializing Speech Engine…",
    val partialTranscript: String = "",
    val availableVoices: List<VoiceOption> = emptyList(),
    val voiceError: String? = null
)

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val accentCode: String,
    val genderHint: VoiceGender?,
    val modelFamily: MarmaladeModelFamily,
    val isNetwork: Boolean
)

class NarcistosVoiceEngine(
    context: Context,
    private val installedTtsPackagesProvider: (() -> Set<String>)? = null,
    private val speechRecognitionAvailabilityProvider: (() -> Boolean)? = null
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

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
    private var isReleased = false
    @Volatile
    private var activeUtteranceId: String? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onUtteranceCompletedCallback: (() -> Unit)? = null
    private var onListeningTimeoutCallback: ((Int) -> Unit)? = null
    private var ttsVoiceObjects: List<Voice> = emptyList()

    init {
        initTextToSpeech()
    }

    fun setOnUtteranceCompletedListener(listener: (() -> Unit)?) {
        onUtteranceCompletedCallback = listener
    }

    fun setOnListeningTimeoutListener(listener: ((Int) -> Unit)?) {
        onListeningTimeoutCallback = listener
    }

    fun refreshTtsEngine() {
        if (isReleased) return
        mainHandler.post {
            if (isReleased) return@post
            activeUtteranceId = null
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
            ttsVoiceObjects = emptyList()
            _state.update {
                it.copy(
                    isTtsReady = false,
                    isSpeaking = false,
                    isSynthesizingVoice = false,
                    activeEngineLabel = "Refreshing TTS Engine…"
                )
            }
            initTextToSpeech()
        }
    }

    private fun detectInstalledTtsPackages(): Set<String> {
        installedTtsPackagesProvider?.let { return it.invoke() }
        val packages = mutableSetOf<String>()
        runCatching {
            val intent = Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.queryIntentServices(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.queryIntentServices(intent, 0)
            }
            resolved.forEach { info ->
                info.serviceInfo?.packageName?.takeIf { it.isNotBlank() }?.let { packages += it }
            }
        }
        runCatching {
            tts?.engines?.forEach { engineInfo ->
                engineInfo.name?.takeIf { it.isNotBlank() }?.let { packages += it }
            }
        }
        return packages
    }

    private fun initTextToSpeech() {
        val installedPackages = detectInstalledTtsPackages()
        val marmaladeInstalled = MARMALADE_TTS_PACKAGE in installedPackages
        _state.update { it.copy(isMarmaladeInstalled = marmaladeInstalled) }

        if (marmaladeInstalled) {
            bindTtsEngine(enginePackage = MARMALADE_TTS_PACKAGE, allowFallback = true)
        } else {
            bindTtsEngine(enginePackage = null, allowFallback = false)
        }
    }

    private fun bindTtsEngine(enginePackage: String?, allowFallback: Boolean) {
        val targetIsMarmalade = enginePackage == MARMALADE_TTS_PACKAGE
        val listener = TextToSpeech.OnInitListener { status ->
            mainHandler.post {
                if (isReleased) {
                    runCatching { tts?.shutdown() }
                    return@post
                }

                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@post
                    val detectedPackages = detectInstalledTtsPackages()
                    val currentDefaultOrActive = runCatching { engine.defaultEngine }.getOrNull().orEmpty()
                    val actualPackage = enginePackage ?: currentDefaultOrActive
                    val isMarmalade = targetIsMarmalade || actualPackage == MARMALADE_TTS_PACKAGE

                    configureInitializedEngine(
                        engine = engine,
                        enginePackage = actualPackage,
                        isUsingMarmalade = isMarmalade,
                        isMarmaladeInstalled = (MARMALADE_TTS_PACKAGE in detectedPackages) || isMarmalade
                    )
                } else if (allowFallback) {
                    Log.w(TAG, "Marmalade TTS init failed (status=$status); falling back to system TTS.")
                    runCatching { tts?.shutdown() }
                    tts = null
                    bindTtsEngine(enginePackage = null, allowFallback = false)
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                    _state.update {
                        it.copy(
                            isTtsReady = false,
                            isUsingMarmalade = false,
                            activeEngineLabel = "Speech Engine Unavailable"
                        )
                    }
                }
            }
        }

        tts = if (enginePackage != null) {
            TextToSpeech(appContext, listener, enginePackage)
        } else {
            TextToSpeech(appContext, listener)
        }
    }

    private fun configureInitializedEngine(
        engine: TextToSpeech,
        enginePackage: String,
        isUsingMarmalade: Boolean,
        isMarmaladeInstalled: Boolean
    ) {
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
            val modelFamily = inferMarmaladeModelFamily(voice.name, isUsingMarmalade)
            val genderLabel = when (gender) {
                VoiceGender.MALE -> "Male"
                VoiceGender.FEMALE -> "Female"
                null -> "Voice"
            }
            val modelPrefix = if (isUsingMarmalade && modelFamily != MarmaladeModelFamily.AUTO) {
                "${modelFamily.badgeLabel} • "
            } else {
                ""
            }
            val qualityTag = if (voice.quality >= Voice.QUALITY_HIGH) "HD" else "Std"
            VoiceOption(
                name = voice.name,
                displayLabel = "$modelPrefix$accentName $genderLabel #${index + 1} ($qualityTag)",
                accentCode = regionCode,
                genderHint = gender,
                modelFamily = modelFamily,
                isNetwork = voice.isNetworkConnectionRequired
            )
        }

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (isReleased || utteranceId != activeUtteranceId) return
                _state.update {
                    it.copy(
                        isSpeaking = true,
                        isSynthesizingVoice = false
                    )
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    val isCurrent = !isReleased && utteranceId != null && utteranceId == activeUtteranceId
                    if (isCurrent) {
                        activeUtteranceId = null
                    }
                    _state.update {
                        it.copy(
                            isSpeaking = false,
                            isSynthesizingVoice = false
                        )
                    }
                    if (isCurrent) {
                        onUtteranceCompletedCallback?.invoke()
                    }
                }
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                mainHandler.post {
                    if (utteranceId == activeUtteranceId) {
                        activeUtteranceId = null
                    }
                    _state.update {
                        it.copy(
                            isSpeaking = false,
                            isSynthesizingVoice = false
                        )
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    if (utteranceId == activeUtteranceId) {
                        activeUtteranceId = null
                    }
                    _state.update {
                        it.copy(
                            isSpeaking = false,
                            isSynthesizingVoice = false
                        )
                    }
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                    if (utteranceId == activeUtteranceId) {
                        activeUtteranceId = null
                    }
                    _state.update {
                        it.copy(
                            isSpeaking = false,
                            isSynthesizingVoice = false
                        )
                    }
                }
            }
        })

        val baseEngineLabel = if (isUsingMarmalade) {
            "Marmalade TTS Active"
        } else {
            "System TTS Fallback"
        }

        _state.update {
            it.copy(
                isTtsReady = true,
                isMarmaladeInstalled = isMarmaladeInstalled,
                isUsingMarmalade = isUsingMarmalade,
                activeEnginePackage = enginePackage,
                availableVoices = voiceOptions,
                activeEngineLabel = baseEngineLabel
            )
        }
    }

    fun bargeIn() {
        activeUtteranceId = null
        mainHandler.post {
            runCatching { tts?.stop() }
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
        modelFamily: MarmaladeModelFamily = MarmaladeModelFamily.AUTO,
        mode: NarcistosMode = NarcistosMode.ARENA_SPARRING,
        isExplicitTest: Boolean = false
    ) {
        if (isReleased) return
        val cleanText = sanitizeForSpeech(text)
        if (cleanText.isEmpty()) return

        bargeIn()

        val preset = VoicePresets.byId(presetId)
        val effectiveModel = if (modelFamily == MarmaladeModelFamily.AUTO) {
            preset.marmaladeModel
        } else {
            modelFamily
        }

        mainHandler.post {
            val engine = tts
            if (isReleased || engine == null || !_state.value.isTtsReady) {
                if (isExplicitTest) {
                    _state.update {
                        it.copy(
                            isSpeaking = false,
                            isSynthesizingVoice = false,
                            voiceError = "Text-to-speech engine is unavailable or still initializing on this device."
                        )
                    }
                }
                return@post
            }

            activeUtteranceId = null
            engine.stop()

            val targetVoice = resolveBestVoice(
                preset = preset,
                preferredVoiceName = preferredVoiceName,
                targetModelFamily = effectiveModel,
                isUsingMarmalade = _state.value.isUsingMarmalade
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

            engine.setPitch(1.0f)
            engine.setSpeechRate(1.0f)

            val maxInput = TextToSpeech.getMaxSpeechInputLength().coerceAtLeast(500)
            val boundedText = if (cleanText.length > maxInput) {
                cleanText.take(maxInput - 3) + "..."
            } else {
                cleanText
            }

            val enginePrefix = if (_state.value.isUsingMarmalade) {
                "Marmalade (${effectiveModel.badgeLabel})"
            } else {
                "System Fallback (${effectiveModel.badgeLabel})"
            }

            val utteranceId = UUID.randomUUID().toString()
            activeUtteranceId = utteranceId

            _state.update {
                it.copy(
                    isSynthesizingVoice = false,
                    isSpeaking = true,
                    voiceError = null,
                    activeEngineLabel = "$enginePrefix • ${preset.accentLabel}"
                )
            }

            val result = engine.speak(boundedText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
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
            val recognitionAvailable = speechRecognitionAvailabilityProvider?.invoke()
                ?: SpeechRecognizer.isRecognitionAvailable(appContext)
            if (!recognitionAvailable) {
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
                resetSpeechRecognizer()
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
            val stopped = runCatching { speechRecognizer?.stopListening() }
            if (stopped.isFailure) {
                resetSpeechRecognizer()
            }
            _state.update { it.copy(isListening = false, partialTranscript = "") }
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
                    _state.update {
                        it.copy(
                            isListening = false,
                            partialTranscript = "",
                            voiceError = message
                        )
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

    fun release() {
        isReleased = true
        activeUtteranceId = null
        onUtteranceCompletedCallback = null
        onListeningTimeoutCallback = null
        onFinalResultCallback = null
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
                    isTtsReady = false
                )
            }
        }
    }

    companion object {
        private const val TAG = "CynicalSageVoiceEngine"
        const val MARMALADE_TTS_PACKAGE = "app.marmalade.tts"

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

        internal fun inferMarmaladeModelFamily(
            voiceName: String,
            isMarmaladeEngine: Boolean = true
        ): MarmaladeModelFamily {
            val lower = voiceName.lowercase(Locale.US)
            return when {
                "kitten" in lower || "nano" in lower -> MarmaladeModelFamily.KITTEN_NANO
                "pocket" in lower || "alba" in lower || "kyutai" in lower -> MarmaladeModelFamily.POCKET_TTS
                "kokoro" in lower ||
                    lower.startsWith("af_") ||
                    lower.startsWith("am_") ||
                    lower.startsWith("bf_") ||
                    lower.startsWith("bm_") ||
                    lower.contains("_kokoro") -> MarmaladeModelFamily.KOKORO_TTS
                isMarmaladeEngine -> MarmaladeModelFamily.KOKORO_TTS
                else -> MarmaladeModelFamily.AUTO
            }
        }

        internal fun resolveBestVoice(
            preset: VoicePreset,
            preferredVoiceName: String?,
            targetModelFamily: MarmaladeModelFamily,
            isUsingMarmalade: Boolean,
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
                    preset = preset,
                    targetModelFamily = targetModelFamily,
                    isUsingMarmalade = isUsingMarmalade
                )
            }
        }

        internal fun scoreVoiceCandidate(
            voiceName: String,
            countryCode: String,
            quality: Int,
            preset: VoicePreset,
            targetModelFamily: MarmaladeModelFamily,
            isUsingMarmalade: Boolean
        ): Int {
            var score = 0
            val lowerName = voiceName.lowercase(Locale.US)
            val voiceFamily = inferMarmaladeModelFamily(voiceName, isUsingMarmalade)
            if (targetModelFamily != MarmaladeModelFamily.AUTO && voiceFamily == targetModelFamily) {
                score += 25
            }
            if (lowerName.contains(preset.marmaladeVoiceHint.lowercase(Locale.US))) {
                score += 20
            }
            if (countryCode == preset.accentCode) score += 12
            val guessedGender = inferGender(voiceName)
            if (guessedGender == preset.gender) score += 10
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
                    lower.startsWith("af_") ||
                    lower.startsWith("bf_") ||
                    lower.contains("alba") ||
                    lower.contains("heart") ||
                    lower.contains("emma") ||
                    lower.contains("bella") ||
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
                    lower.startsWith("am_") ||
                    lower.startsWith("bm_") ||
                    lower.contains("george") ||
                    lower.contains("adam") ||
                    lower.contains("orion") ||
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
    }

    private fun resolveBestVoice(
        preset: VoicePreset,
        preferredVoiceName: String?,
        targetModelFamily: MarmaladeModelFamily,
        isUsingMarmalade: Boolean
    ): Voice? = resolveBestVoice(
        preset = preset,
        preferredVoiceName = preferredVoiceName,
        targetModelFamily = targetModelFamily,
        isUsingMarmalade = isUsingMarmalade,
        candidates = ttsVoiceObjects
    )
}
