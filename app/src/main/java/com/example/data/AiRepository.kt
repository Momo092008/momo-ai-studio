package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "FirebaseAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Single AI boundary for Momo AI Studio.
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
 * Live Gemini integration powered by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Generates real enhanced video prompts, structured 3-scene storyboards, camera directions,
 * and voiceover scripts. Actual server-side MP4 rendering requires pairing with a video model backend.
 */
class FirebaseAiRepository : AiRepository {
    override val isLiveBackendConnected: Boolean = true
    override val backendStatusNotice: String =
        "Gemini AI Connected via Firebase AI Logic: Prompts, storyboards, and voice scripts are generated live by Gemini."

    private val promptSystemInstruction = content {
        text(
            "You are a creative short-form video director for Momo AI Studio. " +
                "Rewrite the user's idea into one vivid, concise cinematic prompt under 280 characters. " +
                "Include lighting, atmosphere, and camera motion. Output only the rewritten prompt text with no quotes or preamble."
        )
    }

    private val storyboardSystemInstruction = content {
        text(
            "You are a creative video director for Momo AI Studio. " +
                "Create a punchy 3-scene video storyboard plan and voiceover script matching the requested style, resolution, aspect ratio, and duration. " +
                "Keep titles crisp (2-4 words), captions vivid (under 90 chars), camera notes short (under 36 chars), and voiceScript natural for text-to-speech."
        )
    }

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy 2-5 word title for the video"),
            "voiceScript" to Schema.string(description = "Natural spoken narration script matching the requested duration"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short scene title (2-3 words)"),
                        "caption" to Schema.string(description = "Vivid visual description and on-screen caption"),
                        "cameraNote" to Schema.string(description = "Short camera movement direction"),
                    ),
                ),
                description = "Exactly 3 sequential video scenes covering opening, motion beat, and finale",
            ),
        ),
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = promptSystemInstruction,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun createStoryboardModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = storyboardSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = storyboardSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryTextModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryStoryboardModel by lazy {
        createStoryboardModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackStoryboardModel by lazy {
        createStoryboardModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun enhancePrompt(rawPrompt: String, style: VideoStyle): Result<String> {
        val seed = rawPrompt.trim().ifBlank { "a dreamy pink and purple twilight scene" }
        val userPrompt = "Style: ${style.label} (${style.subtitle}). Idea: $seed"

        return try {
            val enhanced = runWithFallback(
                primary = primaryTextModel,
                fallback = fallbackTextModel,
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }
            if (enhanced.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty prompt enhancement."))
            } else {
                Result.success(enhanced.take(320))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Prompt enhancement timed out", e)
            Result.failure(IllegalStateException("Prompt enhancement timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Prompt enhancement failed", e)
            Result.failure(e)
        }
    }

    override suspend fun generateVideoPreview(
        request: VideoGenerationRequest,
        onStageChanged: (stage: String, progress: Float) -> Unit,
    ): GenerationResult {
        val promptClean = request.prompt.trim()
        if (promptClean.length < 4) {
            return GenerationResult.Failure("Please describe your video idea in at least 4 characters.")
        }

        val directorPrompt = buildString {
            appendLine("Video idea: $promptClean")
            appendLine("Style: ${request.style.label} (${request.style.subtitle})")
            appendLine("Resolution: ${request.resolution.label} (${request.resolution.dimensions})")
            appendLine("Aspect ratio: ${request.aspectRatio.label}")
            appendLine("Duration: ${request.duration.seconds} seconds")
            appendLine("Voiceover enabled: ${request.voiceEnabled} (preset: ${request.voicePreset.label} - ${request.voicePreset.description})")
            if (request.voiceScript.isNotBlank()) {
                appendLine("User voice script draft to refine: ${request.voiceScript.trim()}")
            }
        }

        return try {
            onStageChanged("Sending concept to Gemini director…", 0.22f)
            val jsonString = runWithFallback(
                primary = primaryStoryboardModel,
                fallback = fallbackStoryboardModel,
            ) { model ->
                onStageChanged("Writing ${request.style.label} scenes & voiceover…", 0.56f)
                val buffer = StringBuilder()
                model.generateContentStream(directorPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return GenerationResult.Failure("Gemini returned an empty storyboard response.")
            }

            onStageChanged("Assembling ${request.resolution.badge} storyboard preview…", 0.88f)
            val json = JSONObject(jsonString)
            val title = json.optString("title", "").trim().ifBlank {
                promptClean.split(Regex("\\s+")).take(4).joinToString(" ")
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            val voiceScript = json.optString("voiceScript", "").trim().ifBlank {
                request.voiceScript.trim().ifBlank { "Watch this ${request.style.label} story unfold." }
            }

            val scenesArray = json.optJSONArray("scenes")
            if (scenesArray == null || scenesArray.length() == 0) {
                return GenerationResult.Failure("Gemini response did not include storyboard scenes.")
            }

            val sceneCount = scenesArray.length().coerceAtMost(3)
            val scenes = buildList {
                for (i in 0 until sceneCount) {
                    val s = scenesArray.getJSONObject(i)
                    val startFrac = i.toFloat() / sceneCount.toFloat()
                    val endFrac = if (i == sceneCount - 1) 1f else (i + 1).toFloat() / sceneCount.toFloat()
                    add(
                        StoryboardScene(
                            index = i,
                            title = s.optString("title", "Scene ${i + 1}").trim(),
                            caption = s.optString("caption", promptClean).trim(),
                            cameraNote = s.optString("cameraNote", "Smooth motion • ${request.aspectRatio.label}").trim(),
                            startFraction = startFrac,
                            endFraction = endFrac,
                        )
                    )
                }
            }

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
                voiceScript = voiceScript,
                scenes = scenes,
                createdAtMillis = System.currentTimeMillis(),
                isSamplePreview = false,
            )

            onStageChanged("Ready to preview!", 1.0f)
            GenerationResult.Success(
                project = project,
                notice = "Gemini created your storyboard & voice script! Play to preview or export HD poster.",
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Storyboard generation timed out after fallback attempt", e)
            GenerationResult.Failure("Gemini generation timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini storyboard generation failed", e)
            GenerationResult.Failure(e.localizedMessage ?: "Failed to generate storyboard with Gemini.")
        }
    }
}
