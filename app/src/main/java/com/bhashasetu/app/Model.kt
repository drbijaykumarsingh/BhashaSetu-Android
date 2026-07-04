package com.bhashasetu.app

enum class Language { ASSAMESE, BENGALI }

data class AsrModel(
    val displayName: String,
    val modelId: String,
    val language: Language,
    val architecture: String
) {
    override fun toString() = displayName
}

object ModelRepository {
    val all = listOf(
        // ── Assamese ─────────────────────────────────────────────────────────
        AsrModel(
            displayName  = "IndicWav2Vec Assamese (Fine-tuned)",
            modelId      = "bijaykumarsingh/indicwav2vec-assamese-asr-finetuned_on_bn",
            language     = Language.ASSAMESE,
            architecture = "Wav2Vec2"
        ),
        AsrModel(
            displayName  = "IndicWav2Vec Assamese",
            modelId      = "bijaykumarsingh/indicwav2vec-assamese-asr",
            language     = Language.ASSAMESE,
            architecture = "Wav2Vec2"
        ),
        AsrModel(
            displayName  = "Wav2Vec2 Assamese",
            modelId      = "bijaykumarsingh/wav2vec2-assamese-asr",
            language     = Language.ASSAMESE,
            architecture = "Wav2Vec2"
        ),
        AsrModel(
            displayName  = "Whisper Turbo Assamese (LDCIL)",
            modelId      = "bijaykumarsingh/whisper-turbo-as-LDCIL-sentence-Aligned_Dataset",
            language     = Language.ASSAMESE,
            architecture = "Whisper"
        ),
        AsrModel(
            displayName  = "Whisper Small Assamese (CV17)",
            modelId      = "bijaykumarsingh/whisper-small-as-cv17",
            language     = Language.ASSAMESE,
            architecture = "Whisper"
        ),
        // ── Bengali ───────────────────────────────────────────────────────────
        AsrModel(
            displayName  = "Whisper Large-v3 Bengali (CV17)",
            modelId      = "bijaykumarsingh/whisper-large-v3-bn-cv17",
            language     = Language.BENGALI,
            architecture = "Whisper"
        ),
        AsrModel(
            displayName  = "Whisper Turbo Bengali (CV17)",
            modelId      = "bijaykumarsingh/whisper-turbo-bn-cv17",
            language     = Language.BENGALI,
            architecture = "Whisper"
        ),
        AsrModel(
            displayName  = "Whisper Medium Bengali (CV17)",
            modelId      = "bijaykumarsingh/whisper-medium-bn-cv17",
            language     = Language.BENGALI,
            architecture = "Whisper"
        ),
        AsrModel(
            displayName  = "Whisper Small Bengali (CV17)",
            modelId      = "bijaykumarsingh/whisper-small-bn-cv17",
            language     = Language.BENGALI,
            architecture = "Whisper"
        ),
        AsrModel(
            displayName  = "Whisper Base Bengali (CV17)",
            modelId      = "bijaykumarsingh/whisper-base-bn-cv17",
            language     = Language.BENGALI,
            architecture = "Whisper"
        ),
        AsrModel(
            displayName  = "Whisper Tiny Bengali (CV17)",
            modelId      = "bijaykumarsingh/whisper-tiny-bn-cv17",
            language     = Language.BENGALI,
            architecture = "Whisper"
        )
    )

    fun forLanguage(lang: Language) = all.filter { it.language == lang }
}
