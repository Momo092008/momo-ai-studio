package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AspectRatioOption
import com.example.data.StarterPrompts
import com.example.data.VideoDuration
import com.example.data.VideoResolution
import com.example.data.VideoStyle
import com.example.data.VoicePreset
import com.example.ui.components.DailyQuotaBadge
import com.example.ui.components.FirebasePreviewNoticeCard
import com.example.ui.components.GradientStudioButton
import com.example.ui.components.StudioOptionPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StyleChoiceCard
import com.example.ui.theme.MomoGradients
import com.example.ui.theme.SakuraPink
import com.example.ui.viewmodel.StudioUiState

@Composable
fun CreateStudioScreen(
    state: StudioUiState,
    onPromptChange: (String) -> Unit,
    onStarterPromptClick: (String) -> Unit,
    onEnhancePrompt: () -> Unit,
    onSelectStyle: (VideoStyle) -> Unit,
    onSelectResolution: (VideoResolution) -> Unit,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onSelectDuration: (VideoDuration) -> Unit,
    onVoiceEnabledChange: (Boolean) -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onVoiceScriptChange: (String) -> Unit,
    onTestVoice: () -> Unit,
    onGenerateClick: () -> Unit,
    onOpenDeployGuide: () -> Unit,
    onQuotaClick: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Header row with Momo avatar, title & daily quota badge
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF2A0E3F),
                            border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.6f)),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_momo_logo),
                                contentDescription = stringResource(R.string.cd_momo_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Momo AI Studio",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Hi, ${state.user?.name?.split(" ")?.firstOrNull() ?: "Creator"} ✨",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    DailyQuotaBadge(
                        quota = state.quota,
                        onClick = onQuotaClick,
                    )
                }
            }

            // Preview Mode notice (required transparently while Firebase is disabled)
            item {
                FirebasePreviewNoticeCard(onOpenGuide = onOpenDeployGuide)
            }

            // Hero Prompt Composer Card
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Rounded.MovieCreation,
                            title = "Describe Your Video",
                            subtitle = "Write a scene, mood, or story idea",
                            trailing = {
                                TextButton(
                                    onClick = onEnhancePrompt,
                                    enabled = !state.isEnhancingPrompt && !state.isGenerating,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("enhance_prompt_button"),
                                ) {
                                    if (state.isEnhancingPrompt) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoFixHigh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Enhance",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            },
                        )

                        OutlinedTextField(
                            value = state.prompt,
                            onValueChange = onPromptChange,
                            placeholder = {
                                Text("e.g. A cozy pastel cafe floating in pink twilight clouds with warm glowing lanterns…")
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f),
                            ),
                            supportingText = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Beginner tip: add lighting + camera motion")
                                    Text("${state.prompt.length}/320")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prompt_input"),
                        )

                        // Quick inspiration chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StarterPrompts.forEachIndexed { idx, idea ->
                                Surface(
                                    onClick = { onStarterPromptClick(idea) },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("starter_prompt_chip_$idx"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = idea.take(32) + if (idea.length > 32) "…" else "",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Style Picker (Cartoon vs Realistic)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSectionHeader(
                        icon = Icons.Rounded.Palette,
                        title = "Visual Style",
                        subtitle = "Choose Cartoon 3D or Realistic Cinema",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        VideoStyle.entries.forEach { style ->
                            StyleChoiceCard(
                                style = style,
                                selected = state.selectedStyle == style,
                                onClick = { onSelectStyle(style) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // HD Quality, Aspect Ratio, Duration Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Rounded.Hd,
                            title = "HD Quality & Format",
                            subtitle = "Pick resolution, framing & duration",
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VideoResolution.entries.forEach { res ->
                                StudioOptionPill(
                                    label = res.badge,
                                    sublabel = res.dimensions,
                                    selected = state.selectedResolution == res,
                                    onClick = { onSelectResolution(res) },
                                    testTag = "resolution_${res.id}",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AspectRatio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Frame",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(50.dp),
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AspectRatioOption.entries.forEach { ratio ->
                                    StudioOptionPill(
                                        label = ratio.label,
                                        sublabel = ratio.hint,
                                        selected = state.selectedAspectRatio == ratio,
                                        onClick = { onSelectAspectRatio(ratio) },
                                        testTag = "ratio_${ratio.id}",
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Length",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(50.dp),
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VideoDuration.entries.forEach { dur ->
                                    StudioOptionPill(
                                        label = dur.label,
                                        selected = state.selectedDuration == dur,
                                        onClick = { onSelectDuration(dur) },
                                        testTag = "duration_${dur.seconds}",
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Voice Generation Card (uses real on-device Android TextToSpeech preview!)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StudioSectionHeader(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Voiceover Studio",
                            subtitle = "Real on-device speech preview",
                            trailing = {
                                Switch(
                                    checked = state.voiceEnabled,
                                    onCheckedChange = onVoiceEnabledChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier.testTag("voice_toggle_switch"),
                                )
                            },
                        )

                        AnimatedVisibility(visible = state.voiceEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    VoicePreset.entries.forEach { preset ->
                                        StudioOptionPill(
                                            label = preset.label,
                                            sublabel = preset.description,
                                            selected = state.selectedVoicePreset == preset,
                                            onClick = { onSelectVoicePreset(preset) },
                                            testTag = "voice_preset_${preset.id}",
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = state.voiceScript,
                                    onValueChange = onVoiceScriptChange,
                                    label = { Text("Narration script (optional)") },
                                    placeholder = { Text("Write what the voice should say…") },
                                    minLines = 2,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("voice_script_input"),
                                )

                                Surface(
                                    onClick = onTestVoice,
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (state.isVoiceSpeaking) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("test_voice_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = if (state.isVoiceSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = if (state.isVoiceSpeaking) "Stop voice" else "Test voice",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (state.isVoiceSpeaking) {
                                                stringResource(R.string.action_stop_voice)
                                            } else {
                                                "${stringResource(R.string.action_test_voice)} (${state.selectedVoicePreset.label})"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Generate CTA & daily limit meter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.quota.isExhausted) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = stringResource(R.string.quota_exhausted_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Text(
                                    text = stringResource(R.string.quota_exhausted_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    GradientStudioButton(
                        text = if (state.quota.isExhausted) {
                            "Daily Limit Reached (10/10)"
                        } else {
                            "Generate ${state.selectedResolution.badge} Preview (${state.quota.remaining} left)"
                        },
                        enabled = !state.quota.isExhausted && !state.isGenerating,
                        onClick = onGenerateClick,
                        icon = Icons.Rounded.AutoAwesome,
                        testTag = "generate_video_button",
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        text = "Generates a labeled sample storyboard preview. Connect Firebase AI Logic via Deploy Guide for live cloud AI video rendering.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }
        }

        // Generating progress overlay
        if (state.isGenerating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC12071F))
                    .clickable(enabled = false, onClick = {}),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.5.dp, SakuraPink.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .padding(horizontal = 24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(MomoGradients.pinkToViolet),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Text(
                            text = "Creating Studio Preview",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = state.generationStage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        LinearProgressIndicator(
                            progress = { state.generationProgress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        Text(
                            text = "${(state.generationProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
