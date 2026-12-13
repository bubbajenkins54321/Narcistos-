package com.example.voice

import android.content.Context
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.data.ai.EmbeddedTtsStatus
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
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
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

/**
 * On-device Kokoro-82M INT8 speech synthesizer powered by sherpa-onnx and AudioTrack.
 *
 * Asset availability is checked lightweight on IO without loading native ONNX weights during
 * Activity startup; native JNI initialization happens lazily on first synthesis or explicit warmup.
 * Any missing assets or native/memory errors degrade safely to [EmbeddedTtsStatus.FAILED_FALLBACK]
 * so [NarcistosVoiceEngine] can fall back transparently to Android System TTS.
 */
class EmbeddedKokoroSynthesizer(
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
    private var offlineTts: OfflineTts? = null

    @Volatile
    private var currentTrack: AudioTrack? = null

    private var activeSpeakJob: Job? = null
    private val generationCounter = AtomicLong(0L)
    private val initLock = Any()

    /**
     * Lightweight startup verification that checks if bundled Kokoro asset files are present
     * without loading libsherpa-onnx-jni.so or allocating the 128 MB ONNX graph on launch.
     */
    fun verifyAssetsAsync() {
        scope.launch {
            val present = runCatching {
                assetPresenceCheck?.invoke() ?: (hasLocalFilesDirAssets() || hasKokoroAssets(appContext.assets))
            }.getOrDefault(false)
            _hasBundledAssets.value = present
            if (!present && _status.value == EmbeddedTtsStatus.UNINITIALIZED) {
                _status.value = EmbeddedTtsStatus.FAILED_FALLBACK
            }
        }
    }

    fun warmUpAsync() {
        if (_status.value == EmbeddedTtsStatus.READY ||
            _status.value == EmbeddedTtsStatus.PREPARING ||
            _status.value == EmbeddedTtsStatus.FAILED_FALLBACK
        ) {
            return
        }
        scope.launch {
            ensureInitialized()
        }
    }

    fun isReady(): Boolean = _status.value == EmbeddedTtsStatus.READY && offlineTts != null

    fun ensureInitialized(): Boolean {
        offlineTts?.let {
            if (_status.value != EmbeddedTtsStatus.READY) {
                _status.value = EmbeddedTtsStatus.READY
            }
            return true
        }
        if (_status.value == EmbeddedTtsStatus.FAILED_FALLBACK) return false

        synchronized(initLock) {
            offlineTts?.let { return true }
            if (_status.value == EmbeddedTtsStatus.FAILED_FALLBACK) return false

            _status.value = EmbeddedTtsStatus.PREPARING
            return try {
                val useLocalFilesDir = assetPresenceCheck == null && hasLocalFilesDirAssets()
                val hasAssets = assetPresenceCheck?.invoke()
                    ?: (useLocalFilesDir || hasKokoroAssets(appContext.assets))
                _hasBundledAssets.value = hasAssets
                if (!hasAssets) {
                    Log.i(TAG, "Optional Kokoro neural weights not present; using Android System TTS.")
                    _status.value = EmbeddedTtsStatus.FAILED_FALLBACK
                    return false
                }

                val espeakTargetDir = File(appContext.filesDir, "kokoro_v0_19/espeak-ng-data")
                val readyStamp = File(appContext.filesDir, "kokoro_v0_19/.espeak_ready_v2")
                if (!useLocalFilesDir && (!readyStamp.exists() ||
                    !File(espeakTargetDir, "phontab").exists() ||
                    !File(espeakTargetDir, "en_dict").exists())
                ) {
                    espeakTargetDir.parentFile?.mkdirs()
                    copyAssetDirectory(appContext.assets, ASSET_ESPEAK_DIR, espeakTargetDir)
                    readyStamp.writeText("ok")
                }

                val localRoot = File(appContext.filesDir, "kokoro_v0_19")
                val kokoroConfig = OfflineTtsKokoroModelConfig(
                    model = if (useLocalFilesDir) File(localRoot, "model.int8.onnx").absolutePath else "$ASSET_ROOT_DIR/model.int8.onnx",
                    voices = if (useLocalFilesDir) File(localRoot, "voices.bin").absolutePath else "$ASSET_ROOT_DIR/voices.bin",
                    tokens = if (useLocalFilesDir) File(localRoot, "tokens.txt").absolutePath else "$ASSET_ROOT_DIR/tokens.txt",
                    dataDir = espeakTargetDir.absolutePath,
                    lang = "en"
                )
                val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
                val modelConfig = OfflineTtsModelConfig(
                    kokoro = kokoroConfig,
                    numThreads = threads,
                    debug = false,
                    provider = "cpu"
                )
                val ttsConfig = OfflineTtsConfig(model = modelConfig)
                val engine = OfflineTts(
                    assetManager = if (useLocalFilesDir) null else appContext.assets,
                    config = ttsConfig
                )
                offlineTts = engine
                _status.value = EmbeddedTtsStatus.READY
                true
            } catch (t: Throwable) {
                Log.w(TAG, "Embedded Kokoro initialization failed; using fallback TTS.", t)
                _status.value = EmbeddedTtsStatus.FAILED_FALLBACK
                false
            }
        }
    }

    fun speak(
        text: String,
        speakerId: Int,
        speed: Float,
        onSynthesisStart: () -> Unit,
        onAudioStart: () -> Unit,
        onComplete: () -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val genId = generationCounter.incrementAndGet()
        stopInternal(bumpGeneration = false)

        activeSpeakJob = scope.launch {
            try {
                onSynthesisStart()
                if (!ensureInitialized()) {
                    throw IllegalStateException("Embedded Kokoro engine unavailable on this device.")
                }
                val engine = offlineTts
                    ?: throw IllegalStateException("Embedded Kokoro engine not initialized.")
                val chunks = splitIntoSpeechChunks(text)
                if (chunks.isEmpty()) {
                    if (generationCounter.get() == genId) onComplete()
                    return@launch
                }

                var notifiedAudioStart = false
                for (chunk in chunks) {
                    currentCoroutineContext().ensureActive()
                    if (generationCounter.get() != genId) return@launch

                    val generated = engine.generate(
                        text = chunk,
                        sid = speakerId,
                        speed = speed.coerceIn(0.65f, 1.45f)
                    )
                    if (generationCounter.get() != genId) return@launch

                    val floatSamples = generated.samples
                    val sampleRate = generated.sampleRate.coerceAtLeast(8_000)
                    if (floatSamples.isEmpty()) continue

                    if (!notifiedAudioStart) {
                        notifiedAudioStart = true
                        onAudioStart()
                    }
                    playPcmBlocking(
                        floatSamples = floatSamples,
                        sampleRate = sampleRate,
                        expectedGenId = genId
                    )
                }

                if (generationCounter.get() == genId) {
                    onComplete()
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                if (generationCounter.get() == genId) {
                    Log.w(TAG, "Embedded Kokoro synthesis error", t)
                    onError(t)
                }
            }
        }
    }

    fun stop() {
        stopInternal(bumpGeneration = true)
    }

    private fun stopInternal(bumpGeneration: Boolean) {
        if (bumpGeneration) {
            generationCounter.incrementAndGet()
        }
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        val track = currentTrack
        currentTrack = null
        if (track != null) {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
                track.stop()
            }
            runCatching { track.release() }
        }
    }

    fun release() {
        stop()
        runCatching { offlineTts?.release() }
        offlineTts = null
        scope.cancel()
    }

    private suspend fun playPcmBlocking(
        floatSamples: FloatArray,
        sampleRate: Int,
        expectedGenId: Long
    ) {
        val pcm16 = floatToPcm16(floatSamples)
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val bufferBytes = maxOf(minBuf, sampleRate / 2 * 2)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (generationCounter.get() != expectedGenId) {
            runCatching { track.release() }
            return
        }

        currentTrack = track
        try {
            track.play()
            var offset = 0
            val chunkSize = 2048
            while (offset < pcm16.size) {
                currentCoroutineContext().ensureActive()
                if (generationCounter.get() != expectedGenId) break
                val count = minOf(chunkSize, pcm16.size - offset)
                val written = track.write(pcm16, offset, count, AudioTrack.WRITE_BLOCKING)
                if (written <= 0) break
                offset += written
            }
            if (generationCounter.get() == expectedGenId) {
                runCatching { track.stop() }
            }
        } finally {
            if (currentTrack === track) {
                currentTrack = null
            }
            runCatching { track.release() }
        }
    }

    private fun hasLocalFilesDirAssets(): Boolean {
        val root = File(appContext.filesDir, "kokoro_v0_19")
        val espeak = File(root, "espeak-ng-data")
        return File(root, "model.int8.onnx").exists() &&
            File(root, "voices.bin").exists() &&
            File(root, "tokens.txt").exists() &&
            File(espeak, "phontab").exists() &&
            File(espeak, "en_dict").exists()
    }

    private fun hasKokoroAssets(assets: AssetManager): Boolean {
        val rootEntries = runCatching { assets.list(ASSET_ROOT_DIR)?.toSet().orEmpty() }
            .getOrDefault(emptySet())
        val espeakEntries = runCatching { assets.list(ASSET_ESPEAK_DIR)?.toSet().orEmpty() }
            .getOrDefault(emptySet())
        return "model.int8.onnx" in rootEntries &&
            "voices.bin" in rootEntries &&
            "tokens.txt" in rootEntries &&
            "phontab" in espeakEntries &&
            "en_dict" in espeakEntries
    }

    private fun copyAssetDirectory(assets: AssetManager, assetPath: String, destDir: File) {
        val children = assets.list(assetPath).orEmpty()
        if (children.isEmpty()) {
            destDir.parentFile?.mkdirs()
            assets.open(assetPath).use { input ->
                destDir.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        } else {
            destDir.mkdirs()
            for (child in children) {
                copyAssetDirectory(assets, "$assetPath/$child", File(destDir, child))
            }
        }
    }

    companion object {
        private const val TAG = "EmbeddedKokoroSynth"
        const val ASSET_ROOT_DIR = "kokoro"
        const val ASSET_ESPEAK_DIR = "kokoro/espeak-ng-data"

        internal fun floatToPcm16(samples: FloatArray): ShortArray {
            val out = ShortArray(samples.size)
            for (i in samples.indices) {
                val clamped = samples[i].coerceIn(-1f, 1f)
                out[i] = (clamped * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
            }
            return out
        }

        internal fun splitIntoSpeechChunks(text: String, maxChunkChars: Int = 220): List<String> {
            val clean = text.trim()
            if (clean.isEmpty()) return emptyList()
            val sentences = clean
                .split(Regex("(?<=[.!?;:])\\s+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (sentences.isEmpty()) return listOf(clean)

            val chunks = mutableListOf<String>()
            val current = StringBuilder()
            for (sentence in sentences) {
                if (current.isEmpty()) {
                    current.append(sentence)
                } else if (current.length + 1 + sentence.length <= maxChunkChars) {
                    current.append(' ').append(sentence)
                } else {
                    chunks += current.toString()
                    current.clear()
                    current.append(sentence)
                }
            }
            if (current.isNotEmpty()) {
                chunks += current.toString()
            }
            return chunks
        }
    }
}
