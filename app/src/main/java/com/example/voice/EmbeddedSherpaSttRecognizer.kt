package com.example.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.ai.EmbeddedTtsStatus
import com.k2fsa.sherpa.onnx.EndpointConfig
import com.k2fsa.sherpa.onnx.EndpointRule
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * On-device streaming English speech-to-text powered by sherpa-onnx Zipformer-EN 20M INT8
 * and Android AudioRecord (16 kHz mono PCM16).
 *
 * Asset availability is checked lightly on Dispatchers.IO without loading native ONNX weights
 * during Activity startup; OnlineRecognizer initializes lazily on first mic tap. Any missing
 * assets, native errors, or AudioRecord failures degrade safely to [EmbeddedTtsStatus.FAILED_FALLBACK]
 * so [NarcistosVoiceEngine] can fall back transparently to Android SpeechRecognizer.
 */
class EmbeddedSherpaSttRecognizer(
    context: Context,
    private val assetPresenceCheck: (() -> Boolean)? = null
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow(EmbeddedTtsStatus.UNINITIALIZED)
    val status: StateFlow<EmbeddedTtsStatus> = _status.asStateFlow()

    private val _hasBundledAssets = MutableStateFlow(false)
    val hasBundledAssets: StateFlow<Boolean> = _hasBundledAssets.asStateFlow()

    @Volatile
    private var recognizer: OnlineRecognizer? = null

    private var activeListenJob: Job? = null
    private val sessionCounter = AtomicLong(0L)
    private val stopRequestedCommit = AtomicBoolean(false)
    private val cancelRequestedDiscard = AtomicBoolean(false)
    private val initLock = Any()

    fun verifyAssetsAsync() {
        scope.launch {
            val present = runCatching {
                assetPresenceCheck?.invoke() ?: (hasLocalFilesDirAsrAssets() || hasAsrAssets(appContext.assets))
            }.getOrDefault(false)
            _hasBundledAssets.value = present
            if (!present && _status.value == EmbeddedTtsStatus.UNINITIALIZED) {
                _status.value = EmbeddedTtsStatus.FAILED_FALLBACK
            }
        }
    }

    fun ensureInitialized(): Boolean {
        recognizer?.let {
            if (_status.value != EmbeddedTtsStatus.READY) {
                _status.value = EmbeddedTtsStatus.READY
            }
            return true
        }
        if (_status.value == EmbeddedTtsStatus.FAILED_FALLBACK) return false

        synchronized(initLock) {
            recognizer?.let { return true }
            if (_status.value == EmbeddedTtsStatus.FAILED_FALLBACK) return false

            _status.value = EmbeddedTtsStatus.PREPARING
            return try {
                val useLocalFilesDir = assetPresenceCheck == null && hasLocalFilesDirAsrAssets()
                val hasAssets = assetPresenceCheck?.invoke()
                    ?: (useLocalFilesDir || hasAsrAssets(appContext.assets))
                _hasBundledAssets.value = hasAssets
                if (!hasAssets) {
                    Log.i(TAG, "Optional Zipformer ASR weights not present; using Android SpeechRecognizer.")
                    _status.value = EmbeddedTtsStatus.FAILED_FALLBACK
                    return false
                }

                val localAsrDir = File(appContext.filesDir, ASSET_ASR_DIR)
                val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
                val config = OnlineRecognizerConfig(
                    featConfig = FeatureConfig(
                        sampleRate = SAMPLE_RATE_HZ,
                        featureDim = 80
                    ),
                    modelConfig = OnlineModelConfig(
                        transducer = OnlineTransducerModelConfig(
                            encoder = if (useLocalFilesDir) File(localAsrDir, ENCODER_FILE).absolutePath else "$ASSET_ASR_DIR/$ENCODER_FILE",
                            decoder = if (useLocalFilesDir) File(localAsrDir, DECODER_FILE).absolutePath else "$ASSET_ASR_DIR/$DECODER_FILE",
                            joiner = if (useLocalFilesDir) File(localAsrDir, JOINER_FILE).absolutePath else "$ASSET_ASR_DIR/$JOINER_FILE"
                        ),
                        tokens = if (useLocalFilesDir) File(localAsrDir, TOKENS_FILE).absolutePath else "$ASSET_ASR_DIR/$TOKENS_FILE",
                        numThreads = threads,
                        debug = false,
                        provider = "cpu",
                        modelType = "zipformer"
                    ),
                    endpointConfig = EndpointConfig(
                        rule1 = EndpointRule(false, 2.6f, 0.0f),
                        rule2 = EndpointRule(true, 1.15f, 0.0f),
                        rule3 = EndpointRule(false, 0.0f, 25.0f)
                    ),
                    enableEndpoint = true,
                    decodingMethod = "greedy_search"
                )
                val engine = OnlineRecognizer(
                    assetManager = if (useLocalFilesDir) null else appContext.assets,
                    config = config
                )
                recognizer = engine
                _status.value = EmbeddedTtsStatus.READY
                true
            } catch (t: Throwable) {
                Log.w(TAG, "Embedded Zipformer STT initialization failed; falling back to system recognizer.", t)
                _status.value = EmbeddedTtsStatus.FAILED_FALLBACK
                false
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startListening(
        onReady: () -> Unit,
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onTimeout: () -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val sessionId = sessionCounter.incrementAndGet()
        cancelInternal(bumpSession = false)
        stopRequestedCommit.set(false)
        cancelRequestedDiscard.set(false)

        activeListenJob = scope.launch {
            var audioRecord: AudioRecord? = null
            var echoCanceler: AcousticEchoCanceler? = null
            var noiseSuppressor: NoiseSuppressor? = null
            var stream: OnlineStream? = null

            try {
                if (ContextCompat.checkSelfPermission(
                        appContext,
                        Manifest.permission.RECORD_AUDIO
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    throw SecurityException("Microphone permission is not granted.")
                }

                if (!ensureInitialized()) {
                    throw IllegalStateException("Embedded Zipformer STT is unavailable on this device.")
                }
                val engine = recognizer
                    ?: throw IllegalStateException("Embedded Zipformer STT not initialized.")

                val minBufBytes = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBufBytes <= 0) {
                    throw IllegalStateException("AudioRecord unavailable on this audio hardware.")
                }
                val bufferBytes = maxOf(minBufBytes * 2, SAMPLE_RATE_HZ / 5 * 2)

                val record = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes
                )
                if (record.state != AudioRecord.STATE_INITIALIZED) {
                    runCatching { record.release() }
                    throw IllegalStateException("AudioRecord failed to initialize for 16 kHz capture.")
                }
                audioRecord = record

                runCatching {
                    if (AcousticEchoCanceler.isAvailable()) {
                        echoCanceler = AcousticEchoCanceler.create(record.audioSessionId)?.apply {
                            enabled = true
                        }
                    }
                }
                runCatching {
                    if (NoiseSuppressor.isAvailable()) {
                        noiseSuppressor = NoiseSuppressor.create(record.audioSessionId)?.apply {
                            enabled = true
                        }
                    }
                }

                stream = engine.createStream("")
                record.startRecording()
                if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    throw IllegalStateException("AudioRecord could not start recording.")
                }

                if (sessionCounter.get() != sessionId || cancelRequestedDiscard.get()) return@launch
                onReady()

                val pcmBuffer = ShortArray(CHUNK_SAMPLES)
                var lastPublishedPartial = ""
                var lastSpeechActivityMs = System.currentTimeMillis()
                var capturedAnySpeech = false
                var committedText = ""

                while (
                    sessionCounter.get() == sessionId &&
                    !cancelRequestedDiscard.get() &&
                    !stopRequestedCommit.get()
                ) {
                    currentCoroutineContext().ensureActive()
                    val readCount = record.read(pcmBuffer, 0, pcmBuffer.size)
                    if (readCount > 0) {
                        val samples = pcm16ToFloat(pcmBuffer, readCount)
                        stream.acceptWaveform(samples, SAMPLE_RATE_HZ)

                        while (engine.isReady(stream)) {
                            engine.decode(stream)
                        }

                        val rawText = engine.getResult(stream).text.trim()
                        val formatted = formatTranscript(rawText)
                        if (formatted.isNotEmpty() && formatted != lastPublishedPartial) {
                            lastPublishedPartial = formatted
                            capturedAnySpeech = true
                            lastSpeechActivityMs = System.currentTimeMillis()
                            onPartial(formatted)
                        }

                        if (engine.isEndpoint(stream)) {
                            if (formatted.isNotBlank()) {
                                committedText = formatted
                                break
                            } else {
                                engine.reset(stream)
                            }
                        } else if (!capturedAnySpeech &&
                            System.currentTimeMillis() - lastSpeechActivityMs >= INITIAL_SILENCE_TIMEOUT_MS
                        ) {
                            if (sessionCounter.get() == sessionId && !cancelRequestedDiscard.get()) {
                                onTimeout()
                            }
                            return@launch
                        }
                    } else if (readCount < 0) {
                        throw IllegalStateException("AudioRecord read error ($readCount)")
                    }
                }

                if (cancelRequestedDiscard.get() || sessionCounter.get() != sessionId) {
                    return@launch
                }

                if (committedText.isBlank() && stopRequestedCommit.get()) {
                    stream.inputFinished()
                    while (engine.isReady(stream)) {
                        engine.decode(stream)
                    }
                    committedText = formatTranscript(engine.getResult(stream).text)
                }

                if (committedText.isNotBlank()) {
                    onFinal(committedText)
                } else {
                    onTimeout()
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                if (sessionCounter.get() == sessionId && !cancelRequestedDiscard.get()) {
                    Log.w(TAG, "Embedded Zipformer STT capture error", t)
                    onError(t)
                }
            } finally {
                runCatching { stream?.release() }
                runCatching { echoCanceler?.release() }
                runCatching { noiseSuppressor?.release() }
                runCatching {
                    if (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        audioRecord.stop()
                    }
                }
                runCatching { audioRecord?.release() }
            }
        }
    }

    /**
     * Signals the capture loop to flush buffered audio and emit whatever has been spoken so far.
     */
    fun stopAndCommit() {
        stopRequestedCommit.set(true)
    }

    /**
     * Aborts the active listening session immediately without emitting a final transcript.
     */
    fun cancel() {
        cancelInternal(bumpSession = true)
    }

    private fun cancelInternal(bumpSession: Boolean) {
        if (bumpSession) {
            sessionCounter.incrementAndGet()
        }
        cancelRequestedDiscard.set(true)
        activeListenJob?.cancel()
        activeListenJob = null
    }

    fun release() {
        cancel()
        runCatching { recognizer?.release() }
        recognizer = null
        scope.cancel()
    }

    private fun hasLocalFilesDirAsrAssets(): Boolean {
        val dir = File(appContext.filesDir, ASSET_ASR_DIR)
        return File(dir, ENCODER_FILE).exists() &&
            File(dir, DECODER_FILE).exists() &&
            File(dir, JOINER_FILE).exists() &&
            File(dir, TOKENS_FILE).exists()
    }

    private fun hasAsrAssets(assets: AssetManager): Boolean {
        val entries = runCatching { assets.list(ASSET_ASR_DIR)?.toSet().orEmpty() }
            .getOrDefault(emptySet())
        return ENCODER_FILE in entries &&
            DECODER_FILE in entries &&
            JOINER_FILE in entries &&
            TOKENS_FILE in entries
    }

    companion object {
        private const val TAG = "EmbeddedSherpaStt"
        const val ASSET_ASR_DIR = "asr"
        const val ENCODER_FILE = "encoder-epoch-99-avg-1.int8.onnx"
        const val DECODER_FILE = "decoder-epoch-99-avg-1.onnx"
        const val JOINER_FILE = "joiner-epoch-99-avg-1.int8.onnx"
        const val TOKENS_FILE = "tokens.txt"
        const val SAMPLE_RATE_HZ = 16_000
        private const val CHUNK_SAMPLES = 1_600 // 100 ms frames at 16 kHz
        private const val INITIAL_SILENCE_TIMEOUT_MS = 7_500L

        internal fun pcm16ToFloat(samples: ShortArray, count: Int = samples.size): FloatArray {
            val safeCount = count.coerceIn(0, samples.size)
            val out = FloatArray(safeCount)
            for (i in 0 until safeCount) {
                out[i] = samples[i] / 32768.0f
            }
            return out
        }

        internal fun formatTranscript(raw: String): String {
            val collapsed = raw.trim().replace(Regex("\\s+"), " ")
            if (collapsed.isEmpty()) return ""
            val lower = collapsed.lowercase(Locale.US)
            val restoredPronoun = lower
                .replace(Regex("\\bi\\b"), "I")
                .replace(Regex("\\bi'"), "I'")
            return restoredPronoun.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
            }
        }
    }
}
