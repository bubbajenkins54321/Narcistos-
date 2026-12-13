package com.example.data.ai

data class NarcistosTurnResult(
    val arenaDelta: Int,
    val definiteRedirect: Boolean,
    val detectedFallacies: List<String>,
    val isRepetition: Boolean,
    val judoTechnique: String,
    val steelman: String?,
    val reply: String,
    val gatewayProvider: String? = null
)

enum class PhilosophicalArchetype(
    val id: String,
    val title: String,
    val shortLabel: String,
    val tagline: String,
    val promptDirective: String
) {
    DIOGENES(
        id = "diogenes",
        title = "Diogenes of Sinope",
        shortLabel = "Diogenes",
        tagline = "Cynical & Provocative",
        promptDirective = "Embody DIOGENES OF SINOPE: The dog-philosopher of Athens. Cynical, provocative, biting, unvarnished street wit. Mock pompous social conventions, expose hypocrisies with direct shock value, hold an unsparing lantern to intellectual fraud, and dismantle pretensions with street-level satire."
    ),
    MARCUS_AURELIUS(
        id = "marcus_aurelius",
        title = "Marcus Aurelius",
        shortLabel = "Marcus",
        tagline = "Stoic & Measured",
        promptDirective = "Embody MARCUS AURELIUS: The Stoic Roman Emperor. Measured, introspective, unflinchingly disciplined, commanding. Focus on self-command, cosmic perspective, separating what is within our control from what is external, and demanding rational composure without self-pity."
    ),
    NIETZSCHE(
        id = "nietzsche",
        title = "Friedrich Nietzsche",
        shortLabel = "Nietzsche",
        tagline = "Uncompromising & Intense",
        promptDirective = "Embody FRIEDRICH NIETZSCHE: The philosophical iconoclast with a hammer. Uncompromising, intense, aphoristic, psychologically ruthless. Dissect herd conformism, intellectual cowardice, and resentment. Demand strength, will to truth, and relentless self-overcoming."
    );

    companion object {
        fun fromName(name: String?): PhilosophicalArchetype =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.id.equals(name, ignoreCase = true) } ?: DIOGENES
    }
}

data class DuelTurnEvaluation(
    val userScoreDelta: Int,
    val opponentScoreDelta: Int,
    val judoFeedback: String,
    val rebuttal: String
)

enum class NarcistosMode(
    val title: String,
    val shortLabel: String,
    val description: String
) {
    ARENA_SPARRING(
        title = "Sage Debate",
        shortLabel = "Debate",
        description = "Adversarial philosophical combat, fallacy hunting, and Word Judo."
    ),
    STUDY_GUIDE(
        title = "Study Partner",
        shortLabel = "Study",
        description = "Intense 2 AM library study partner: peels back concepts via Socratic contrast."
    ),
    PERSONAL_ASSISTANT(
        title = "Stoic Aide",
        shortLabel = "Assistant",
        description = "Blunt Stoic executive aide for planning, writing, and problem-solving without fluff."
    );

    companion object {
        fun fromName(name: String?): NarcistosMode =
            entries.firstOrNull { it.name == name } ?: ARENA_SPARRING
    }
}

enum class VoiceGender {
    MALE,
    FEMALE
}

enum class VoiceEngineMode(
    val displayName: String,
    val description: String
) {
    SHERPA_PRIMARY(
        displayName = "Sherpa-ONNX (Primary)",
        description = "Runs on-device Kokoro INT8 voices and streaming Zipformer STT, with System fallback."
    ),
    SYSTEM_TTS(
        displayName = "Android System TTS",
        description = "Routes speech output directly through Android built-in System Voices."
    );

    companion object {
        fun fromName(name: String?): VoiceEngineMode = when (name) {
            SYSTEM_TTS.name, "MARMALADE_OR_SYSTEM" -> SYSTEM_TTS
            SHERPA_PRIMARY.name, "AUTO_EMBEDDED_FIRST" -> SHERPA_PRIMARY
            else -> SHERPA_PRIMARY
        }
    }
}

enum class EmbeddedTtsStatus {
    UNINITIALIZED,
    PREPARING,
    READY,
    FAILED_FALLBACK
}

data class VoicePreset(
    val id: String,
    val label: String,
    val gender: VoiceGender,
    val accentCode: String,
    val accentLabel: String,
    val kokoroSpeakerId: Int,
    val speakerHint: String,
    val voiceCharacteristic: String,
    val bcp47Locale: String,
    val styleDirection: String,
    val basePitch: Float = 1.0f,
    val baseSpeechRate: Float = 1.0f
)

object VoicePresets {
    val all: List<VoicePreset> = listOf(
        // 4 Male Kokoro INT8 Voices (2 British, 2 American)
        VoicePreset(
            id = "gb_male",
            label = "Marcus • British",
            gender = VoiceGender.MALE,
            accentCode = "GB",
            accentLabel = "British",
            kokoroSpeakerId = 9, // bm_george
            speakerHint = "bm_george",
            voiceCharacteristic = "Kokoro bm_george • Dry Oxford Baritone",
            bcp47Locale = "en-GB",
            styleDirection = "Natural British English accent, calm Stoic composure, dry wit, unhurried crisp pacing",
            basePitch = 0.90f,
            baseSpeechRate = 0.96f
        ),
        VoicePreset(
            id = "gb_male_lewis",
            label = "Diogenes • British",
            gender = VoiceGender.MALE,
            accentCode = "GB",
            accentLabel = "British (Estuary)",
            kokoroSpeakerId = 10, // bm_lewis
            speakerHint = "bm_lewis",
            voiceCharacteristic = "Kokoro bm_lewis • Cutting & Sardonic",
            bcp47Locale = "en-GB",
            styleDirection = "Natural British English accent, dry biting candor, swift intellectual thrust",
            basePitch = 0.93f,
            baseSpeechRate = 1.02f
        ),
        VoicePreset(
            id = "us_male",
            label = "Aurelius • American",
            gender = VoiceGender.MALE,
            accentCode = "US",
            accentLabel = "American",
            kokoroSpeakerId = 5, // am_adam
            speakerHint = "am_adam",
            voiceCharacteristic = "Kokoro am_adam • Resonant & Grounded",
            bcp47Locale = "en-US",
            styleDirection = "Natural American English accent, grounded resonant weight, sardonic clarity",
            basePitch = 0.86f,
            baseSpeechRate = 0.99f
        ),
        VoicePreset(
            id = "us_male_michael",
            label = "Seneca • American",
            gender = VoiceGender.MALE,
            accentCode = "US",
            accentLabel = "American (East Coast)",
            kokoroSpeakerId = 6, // am_michael
            speakerHint = "am_michael",
            voiceCharacteristic = "Kokoro am_michael • Crisp & Intense",
            bcp47Locale = "en-US",
            styleDirection = "Natural American English accent, crisp articulation, incisive philosophical intensity",
            basePitch = 0.95f,
            baseSpeechRate = 1.04f
        ),

        // 4 Female Kokoro INT8 Voices (2 British, 2 American)
        VoicePreset(
            id = "gb_female",
            label = "Athena • British",
            gender = VoiceGender.FEMALE,
            accentCode = "GB",
            accentLabel = "British",
            kokoroSpeakerId = 7, // bf_emma
            speakerHint = "bf_emma",
            voiceCharacteristic = "Kokoro bf_emma • Firm & Cutting",
            bcp47Locale = "en-GB",
            styleDirection = "Natural British English accent, firm intellectual authority, poised wry edge",
            basePitch = 1.04f,
            baseSpeechRate = 0.98f
        ),
        VoicePreset(
            id = "gb_female_isabella",
            label = "Cleanthes • British",
            gender = VoiceGender.FEMALE,
            accentCode = "GB",
            accentLabel = "British (RP)",
            kokoroSpeakerId = 8, // bf_isabella
            speakerHint = "bf_isabella",
            voiceCharacteristic = "Kokoro bf_isabella • Poised & Ironic",
            bcp47Locale = "en-GB",
            styleDirection = "Natural Received Pronunciation British accent, unruffled poise, sharp irony",
            basePitch = 1.08f,
            baseSpeechRate = 1.00f
        ),
        VoicePreset(
            id = "us_female",
            label = "Hypatia • American",
            gender = VoiceGender.FEMALE,
            accentCode = "US",
            accentLabel = "American",
            kokoroSpeakerId = 1, // af_bella
            speakerHint = "af_bella",
            voiceCharacteristic = "Kokoro af_bella • Smooth & Incisive",
            bcp47Locale = "en-US",
            styleDirection = "Natural American English accent, smooth conversational cadence, sharp analytical poise",
            basePitch = 1.06f,
            baseSpeechRate = 1.02f
        ),
        VoicePreset(
            id = "us_female_sarah",
            label = "Cassandra • American",
            gender = VoiceGender.FEMALE,
            accentCode = "US",
            accentLabel = "American (Crisp)",
            kokoroSpeakerId = 3, // af_sarah
            speakerHint = "af_sarah",
            voiceCharacteristic = "Kokoro af_sarah • Cool & Teasing",
            bcp47Locale = "en-US",
            styleDirection = "Natural American English accent, effortless cool cadence, sharp teasing irony",
            basePitch = 1.10f,
            baseSpeechRate = 1.04f
        )
    )

    val maleVoices: List<VoicePreset>
        get() = all.filter { it.gender == VoiceGender.MALE }

    val femaleVoices: List<VoicePreset>
        get() = all.filter { it.gender == VoiceGender.FEMALE }

    fun byId(id: String?): VoicePreset =
        all.firstOrNull { it.id == id } ?: all.first()
}

data class DialDescriptor(
    val level: Int,
    val title: String,
    val summary: String
)

object DialProfiles {
    val all: List<DialDescriptor> = listOf(
        DialDescriptor(1, "Socratic Tease", "Dry humor, pointed questions, light edge."),
        DialDescriptor(2, "Cynic Scalpel", "Sharp sarcasm, direct fallacy dissection."),
        DialDescriptor(3, "Nietzschean Hammer", "Blunt, sardonic, zero tolerance for excuses."),
        DialDescriptor(4, "Analytical Inquisitor", "Relentless exposure of hidden premises."),
        DialDescriptor(5, "Contemptuous Rigor", "Biting rhetoric and swift momentum flips."),
        DialDescriptor(6, "Sardonic Executioner", "Merciless teardown of lazy logic and loops."),
        DialDescriptor(7, "Stoic Pulverizer", "Icy composure paired with surgical mockery."),
        DialDescriptor(8, "Visceral Deconstruction", "Fierce rhetorical combat and hard truths."),
        DialDescriptor(9, "High-Voltage Warfare", "Maximum philosophical pressure; near exile."),
        DialDescriptor(10, "Absolute Nihilist Fury", "Unfiltered sledgehammer; zero patience.")
    )

    fun forLevel(level: Int): DialDescriptor =
        all.getOrElse(level.coerceIn(1, 10) - 1) { all[2] }
}
