package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

const val DAILY_VIDEO_LIMIT = 10

enum class VideoStyle(
    val id: String,
    val label: String,
    val subtitle: String,
    @DrawableRes val thumbnailRes: Int,
) {
    CARTOON(
        id = "cartoon",
        label = "Cartoon 3D",
        subtitle = "Playful animated glow & pastel charm",
        thumbnailRes = R.drawable.img_style_cartoon,
    ),
    REALISTIC(
        id = "realistic",
        label = "Realistic",
        subtitle = "Cinematic 35mm depth & natural light",
        thumbnailRes = R.drawable.img_style_realistic,
    ),
}

enum class VideoResolution(
    val id: String,
    val label: String,
    val badge: String,
    val dimensions: String,
) {
    HD_720P(id = "720p", label = "720p HD", badge = "HD", dimensions = "1280×720"),
    FHD_1080P(id = "1080p", label = "1080p FHD", badge = "FHD", dimensions = "1920×1080"),
    UHD_4K(id = "4k", label = "4K Ultra", badge = "4K", dimensions = "3840×2160"),
}

enum class AspectRatioOption(
    val id: String,
    val label: String,
    val ratioFloat: Float,
    val hint: String,
) {
    PORTRAIT(id = "9:16", label = "9:16", ratioFloat = 9f / 16f, hint = "Reels"),
    LANDSCAPE(id = "16:9", label = "16:9", ratioFloat = 16f / 9f, hint = "YouTube"),
    SQUARE(id = "1:1", label = "1:1", ratioFloat = 1f, hint = "Feed"),
}

enum class VideoDuration(val seconds: Int, val label: String) {
    SHORT(5, "5s"),
    MEDIUM(10, "10s"),
    LONG(15, "15s"),
}

enum class VoicePreset(
    val id: String,
    val label: String,
    val description: String,
    val pitch: Float,
    val speechRate: Float,
) {
    WARM(id = "warm", label = "Momo Warm", description = "Soft & friendly", pitch = 1.12f, speechRate = 0.96f),
    ENERGETIC(id = "energetic", label = "Sakura Pop", description = "Upbeat creator", pitch = 1.24f, speechRate = 1.08f),
    CALM(id = "calm", label = "Velvet Calm", description = "Dreamy & relaxed", pitch = 0.94f, speechRate = 0.88f),
    NARRATOR(id = "narrator", label = "Cinema Pro", description = "Deep storyteller", pitch = 0.82f, speechRate = 0.92f),
}

data class StoryboardScene(
    val index: Int,
    val title: String,
    val caption: String,
    val cameraNote: String,
    val startFraction: Float,
    val endFraction: Float,
)

data class VideoProject(
    val id: String,
    val title: String,
    val prompt: String,
    val style: VideoStyle,
    val resolution: VideoResolution,
    val aspectRatio: AspectRatioOption,
    val duration: VideoDuration,
    val voiceEnabled: Boolean,
    val voicePreset: VoicePreset,
    val voiceScript: String,
    val scenes: List<StoryboardScene>,
    val createdAtMillis: Long,
    val isSamplePreview: Boolean = true,
)

data class UserProfile(
    val name: String,
    val email: String,
    val isLocalSession: Boolean = true,
)

data class DailyQuota(
    val dateKey: String,
    val usedCount: Int,
    val limit: Int = DAILY_VIDEO_LIMIT,
) {
    val remaining: Int get() = (limit - usedCount).coerceAtLeast(0)
    val isExhausted: Boolean get() = usedCount >= limit
    val progress: Float get() = (usedCount.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
}

data class VideoGenerationRequest(
    val prompt: String,
    val style: VideoStyle,
    val resolution: VideoResolution,
    val aspectRatio: AspectRatioOption,
    val duration: VideoDuration,
    val voiceEnabled: Boolean,
    val voicePreset: VoicePreset,
    val voiceScript: String,
)

sealed interface GenerationResult {
    data class Success(val project: VideoProject, val notice: String) : GenerationResult
    data class Failure(val message: String) : GenerationResult
}

val StarterPrompts = listOf(
    "A cozy pink cafe in the clouds with glowing lanterns",
    "Sunset drive along a violet ocean cliff in 35mm film",
    "Cute bunny astronaut floating past pastel lavender moons",
    "Rainy Tokyo alley reflecting bright sakura neon signs",
)
