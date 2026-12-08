package com.example.data.ai

data class NarcistosTurnResult(
    val arenaDelta: Int,
    val definiteRedirect: Boolean,
    val detectedFallacies: List<String>,
    val isRepetition: Boolean,
    val judoTechnique: String,
    val steelman: String?,
    val reply: String
)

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

enum class MarmaladeModelFamily(
    val displayName: String,
    val badgeLabel: String,
    val description: String
) {
    AUTO(
        displayName = "Auto Match",
        badgeLabel = "Auto",
        description = "Matches each persona across Kitten Nano, Kokoro TTS, and Pocket TTS."
    ),
    KITTEN_NANO(
        displayName = "Kitten Nano",
        badgeLabel = "Kitten Nano",
        description = "Ultra-lightweight offline Marmalade English synthesis."
    ),
    KOKORO_TTS(
        displayName = "Kokoro TTS",
        badgeLabel = "Kokoro TTS",
        description = "High-clarity multilingual Marmalade neural voice models."
    ),
    POCKET_TTS(
        displayName = "Pocket TTS",
        badgeLabel = "Pocket TTS",
        description = "Kyutai Labs expressive conversational Marmalade voice models."
    );

    companion object {
        fun fromName(name: String?): MarmaladeModelFamily =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

data class VoicePreset(
    val id: String,
    val label: String,
    val gender: VoiceGender,
    val accentCode: String,
    val accentLabel: String,
    val marmaladeModel: MarmaladeModelFamily,
    val marmaladeVoiceHint: String,
    val voiceCharacteristic: String,
    val bcp47Locale: String,
    val styleDirection: String
)

object VoicePresets {
    val all: List<VoicePreset> = listOf(
        VoicePreset(
            id = "gb_male",
            label = "Marcus • British Male",
            gender = VoiceGender.MALE,
            accentCode = "GB",
            accentLabel = "British",
            marmaladeModel = MarmaladeModelFamily.KOKORO_TTS,
            marmaladeVoiceHint = "bm_george",
            voiceCharacteristic = "Kokoro TTS • Calm & Dry",
            bcp47Locale = "en-GB",
            styleDirection = "Natural British English accent, calm Stoic composure, dry wit, unhurried crisp pacing"
        ),
        VoicePreset(
            id = "gb_female",
            label = "Athena • British Female",
            gender = VoiceGender.FEMALE,
            accentCode = "GB",
            accentLabel = "British",
            marmaladeModel = MarmaladeModelFamily.KOKORO_TTS,
            marmaladeVoiceHint = "bf_emma",
            voiceCharacteristic = "Kokoro TTS • Firm & Sharp",
            bcp47Locale = "en-GB",
            styleDirection = "Natural British English accent, firm intellectual authority, poised wry edge"
        ),
        VoicePreset(
            id = "us_male",
            label = "Aurelius • US Male",
            gender = VoiceGender.MALE,
            accentCode = "US",
            accentLabel = "American",
            marmaladeModel = MarmaladeModelFamily.POCKET_TTS,
            marmaladeVoiceHint = "pocket_orion",
            voiceCharacteristic = "Pocket TTS • Firm & Resonant",
            bcp47Locale = "en-US",
            styleDirection = "Natural American English accent, grounded resonant weight, sardonic clarity"
        ),
        VoicePreset(
            id = "us_female",
            label = "Hypatia • US Female",
            gender = VoiceGender.FEMALE,
            accentCode = "US",
            accentLabel = "American",
            marmaladeModel = MarmaladeModelFamily.POCKET_TTS,
            marmaladeVoiceHint = "alba",
            voiceCharacteristic = "Pocket TTS (Alba) • Smooth & Incisive",
            bcp47Locale = "en-US",
            styleDirection = "Natural American English accent, smooth conversational cadence, sharp analytical poise"
        ),
        VoicePreset(
            id = "au_male",
            label = "Diogenes • Australian Male",
            gender = VoiceGender.MALE,
            accentCode = "AU",
            accentLabel = "Australian",
            marmaladeModel = MarmaladeModelFamily.KITTEN_NANO,
            marmaladeVoiceHint = "kitten_nano_m",
            voiceCharacteristic = "Kitten Nano • Gravelly & Blunt",
            bcp47Locale = "en-AU",
            styleDirection = "Natural Australian English accent, gravelly blunt candor, dry irreverent humor"
        ),
        VoicePreset(
            id = "au_female",
            label = "Cassandra • Australian Female",
            gender = VoiceGender.FEMALE,
            accentCode = "AU",
            accentLabel = "Australian",
            marmaladeModel = MarmaladeModelFamily.KITTEN_NANO,
            marmaladeVoiceHint = "kitten_nano_f",
            voiceCharacteristic = "Kitten Nano • Breezy & Cutting",
            bcp47Locale = "en-AU",
            styleDirection = "Natural Australian English accent, effortless natural cadence, sharp teasing irony"
        ),
        VoicePreset(
            id = "in_male",
            label = "Seneca • Indian Male",
            gender = VoiceGender.MALE,
            accentCode = "IN",
            accentLabel = "Indian",
            marmaladeModel = MarmaladeModelFamily.KOKORO_TTS,
            marmaladeVoiceHint = "am_adam",
            voiceCharacteristic = "Kokoro TTS • Energetic & Crisp",
            bcp47Locale = "en-IN",
            styleDirection = "Natural Indian English accent, crisp articulation, incisive philosophical intensity"
        ),
        VoicePreset(
            id = "ie_female",
            label = "Cleanthes • Irish Female",
            gender = VoiceGender.FEMALE,
            accentCode = "IE",
            accentLabel = "Irish",
            marmaladeModel = MarmaladeModelFamily.KOKORO_TTS,
            marmaladeVoiceHint = "af_heart",
            voiceCharacteristic = "Kokoro TTS (Heart) • Mature & Wry",
            bcp47Locale = "en-IE",
            styleDirection = "Natural Irish English accent, mature expressive warmth with wry philosophical edge"
        )
    )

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
