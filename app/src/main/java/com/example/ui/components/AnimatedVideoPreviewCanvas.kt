package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StoryboardScene
import com.example.data.VideoProject
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.SakuraPink
import kotlin.math.PI
import kotlin.math.sin

private data class FloatingSparkle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val isPink: Boolean,
)

/**
 * Interactive animated storyboard preview player.
 * Uses smooth Ken Burns motion, drifting sakura/violet bokeh particles,
 * kinetic captions, and live voiceover audio waveform bars.
 */
@Composable
fun AnimatedVideoPreviewCanvas(
    project: VideoProject,
    progress: Float,
    isPlaying: Boolean,
    isVoiceSpeaking: Boolean,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeScene: StoryboardScene = remember(project.scenes, progress) {
        project.scenes.firstOrNull { progress >= it.startFraction && progress <= it.endFraction }
            ?: project.scenes.lastOrNull()
            ?: StoryboardScene(0, "Preview", project.title, "Smooth pan", 0f, 1f)
    }

    val sparkles = remember {
        listOf(
            FloatingSparkle(0.12f, 0.22f, 3.2f, 0.0f, true),
            FloatingSparkle(0.28f, 0.42f, 2.0f, 0.8f, false),
            FloatingSparkle(0.45f, 0.18f, 2.8f, 1.5f, true),
            FloatingSparkle(0.68f, 0.30f, 3.5f, 2.1f, false),
            FloatingSparkle(0.84f, 0.20f, 2.4f, 3.0f, true),
            FloatingSparkle(0.76f, 0.56f, 3.0f, 3.7f, true),
            FloatingSparkle(0.22f, 0.65f, 2.6f, 4.4f, false),
            FloatingSparkle(0.55f, 0.48f, 1.9f, 5.1f, true),
            FloatingSparkle(0.90f, 0.44f, 2.2f, 5.8f, false),
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "previewMotion")
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "particlePhase",
    )
    val eqPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "eqPhase",
    )

    // Ken Burns pan/zoom synced directly to playback progress
    val zoomScale = 1.04f + (sin(progress * PI.toFloat()) * 0.10f)
    val panX = (progress - 0.5f) * 34f
    val panY = ((activeScene.index - 1) * -10f) + (sin(progress * PI.toFloat() * 2f) * 10f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(project.aspectRatio.ratioFloat.coerceIn(0.68f, 1.78f))
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF140724))
            .testTag("video_preview_canvas")
            .clickable(onClick = onTogglePlay),
    ) {
        Image(
            painter = painterResource(id = project.style.thumbnailRes),
            contentDescription = "${project.title} animated storyboard preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panX
                    translationY = panY
                },
        )

        // Subtle pink/purple atmospheric tint + particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0x28FF5CA8),
                        Color(0x1812071F),
                        Color(0xCC12071F),
                        Color(0xF212071F),
                    )
                )
            )
            sparkles.forEach { sp ->
                val anim = if (isPlaying) particlePhase else 0.4f
                val dx = sin(anim + sp.phaseOffset) * 14f
                val dy = (sin(anim * 0.7f + sp.phaseOffset * 1.4f)) * 18f
                val alpha = 0.25f + 0.45f * ((sin(anim + sp.phaseOffset) + 1f) / 2f)
                drawCircle(
                    color = (if (sp.isPink) SakuraPink else ElectricViolet).copy(alpha = alpha),
                    radius = sp.radiusDp.dp.toPx(),
                    center = Offset(sp.xFraction * w + dx, sp.yFraction * h + dy),
                )
            }
        }

        // Top badges row
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC1D0A33),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (project.isSamplePreview) AmberNotice else MintSuccess)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (project.isSamplePreview) "SAMPLE PREVIEW" else "GEMINI AI",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC3B154A),
            ) {
                Text(
                    text = "${project.resolution.badge} • ${project.aspectRatio.label}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFFD8EE),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        // Center play/pause glass button
        Surface(
            shape = CircleShape,
            color = Color(0xAA210B38),
            modifier = Modifier
                .align(Alignment.Center)
                .size(62.dp)
                .testTag("preview_play_overlay_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        // Bottom kinetic scene caption & optional audio waveform
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            if (project.voiceEnabled) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (isVoiceSpeaking) SakuraPink else Color(0xFFD7B8FF),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(7) { idx ->
                            val barFactor = if (isVoiceSpeaking) {
                                0.35f + 0.65f * ((sin(eqPhase + idx * 0.9f) + 1f) / 2f)
                            } else {
                                0.25f
                            }
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height((14f * barFactor).dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isVoiceSpeaking) SakuraPink else Color(0x88D7B8FF))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isVoiceSpeaking) "${project.voicePreset.label} speaking…" else project.voicePreset.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF6DBFF),
                    )
                }
            }

            AnimatedContent(
                targetState = activeScene,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(200)) },
                label = "sceneCaption",
            ) { scene ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xB8180A29),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = "Scene ${scene.index + 1} • ${scene.title}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SakuraPink,
                        )
                        Text(
                            text = scene.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
