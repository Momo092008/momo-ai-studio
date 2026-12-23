package com.example.data

import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Single AI boundary for Momo AI Studio.
 *
 * When Firebase setup is enabled, swap [PlaceholderAiRepository] for a
 * Firebase AI Logic (`Firebase.ai`) + Cloud Function implementation backed by a
 * real video generation API (e.g. Veo / Vertex AI / Replicate) without changing
 * any ViewModel or Compose screen.
 */
interface AiRepository {
    val isLiveBackendConnected: Boolean
    val backendStatusNotice: String

    suspend fun enhancePrompt(rawPrompt: String, style: VideoStyle): Result<String>

    suspend fun generateVideoPreview(
        request: VideoGenerationRequest,
        onStageChanged: (stage: String, progress: Float) -> Unit,
    ): GenerationResult
}

/**
 * Clearly labeled placeholder implementation used while Firebase AI Logic is
 * not connected. Never claims to perform cloud AI video rendering.
 */
class PlaceholderAiRepository : AiRepository {
    override val isLiveBackendConnected: Boolean = false
    override val backendStatusNotice: String =
        "Sample Preview Mode: Live AI video generation requires enabling Firebase AI Logic and connecting a cloud video backend."

    override suspend fun enhancePrompt(rawPrompt: String, style: VideoStyle): Result<String> {
        delay(550)
        val trimmed = rawPrompt.trim().ifBlank { "a dreamy pink and purple twilight scene" }
        val styleDetails = when (style) {
            VideoStyle.CARTOON ->
                "stylized 3D animated world, soft pastel lighting, floating cherry blossoms, expressive gentle camera orbit"
            VideoStyle.REALISTIC ->
                "cinematic 35mm film photography, shallow depth of field, glowing rose and violet twilight reflections, smooth drone push-in"
        }
        val enhanced = "[Sample Enhancement] $trimmed, $styleDetails, smooth motion, atmospheric studio glow."
        return Result.success(enhanced)
    }

    override suspend fun generateVideoPreview(
        request: VideoGenerationRequest,
        onStageChanged: (stage: String, progress: Float) -> Unit,
    ): GenerationResult {
        val promptClean = request.prompt.trim()
        if (promptClean.length < 4) {
            return GenerationResult.Failure("Please describe your video idea in at least 4 characters.")
        }

        onStageChanged("Preparing storyboard plan (Sample Preview)…", 0.22f)
        delay(420)
        onStageChanged("Drafting ${request.style.label} camera beats…", 0.52f)
        delay(480)
        onStageChanged("Syncing ${request.resolution.label} preview & narration…", 0.80f)
        delay(460)
        onStageChanged("Finalizing sample studio preview…", 1.0f)
        delay(240)

        val script = request.voiceScript.trim().ifBlank {
            "Sample narration: Welcome to Momo AI Studio. Here is a preview storyboard for $promptClean, styled in ${request.style.label}."
        }

        val title = buildShortTitle(promptClean)
        val scenes = listOf(
            StoryboardScene(
                index = 0,
                title = "Opening Shot",
                caption = "Establishing ${request.style.label.lowercase()} mood: $title",
                cameraNote = "Slow push-in • ${request.aspectRatio.label}",
                startFraction = 0f,
                endFraction = 0.34f,
            ),
            StoryboardScene(
                index = 1,
                title = "Main Motion Beat",
                caption = promptClean.take(78) + if (promptClean.length > 78) "…" else "",
                cameraNote = "Smooth pan • ${request.resolution.badge}",
                startFraction = 0.34f,
                endFraction = 0.72f,
            ),
            StoryboardScene(
                index = 2,
                title = "Finale Glow",
                caption = if (request.voiceEnabled) {
                    "Voiceover cue (${request.voicePreset.label}) • Fade out"
                } else {
                    "Atmospheric ${request.duration.label} ending frame"
                },
                cameraNote = "Gentle pull-back • Soft bloom",
                startFraction = 0.72f,
                endFraction = 1f,
            ),
        )

        val project = VideoProject(
            id = UUID.randomUUID().toString(),
            title = title,
            prompt = promptClean,
            style = request.style,
            resolution = request.resolution,
            aspectRatio = request.aspectRatio,
            duration = request.duration,
            voiceEnabled = request.voiceEnabled,
            voicePreset = request.voicePreset,
            voiceScript = script,
            scenes = scenes,
            createdAtMillis = System.currentTimeMillis(),
            isSamplePreview = true,
        )

        return GenerationResult.Success(
            project = project,
            notice = "Sample storyboard created. Enable Firebase to switch to real cloud AI video generation.",
        )
    }

    private fun buildShortTitle(prompt: String): String {
        val cleaned = prompt
            .removePrefix("[Sample Enhancement]")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(5)
            .joinToString(" ")
        return cleaned.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            .ifBlank { "Dreamy Studio Clip" }
    }
}
