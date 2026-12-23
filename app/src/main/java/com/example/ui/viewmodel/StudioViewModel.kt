package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AspectRatioOption
import com.example.data.DAILY_VIDEO_LIMIT
import com.example.data.DailyQuota
import com.example.data.GenerationResult
import com.example.data.LocalStudioStore
import com.example.data.PlaceholderAiRepository
import com.example.data.UserProfile
import com.example.data.VideoDuration
import com.example.data.VideoGenerationRequest
import com.example.data.VideoProject
import com.example.data.VideoResolution
import com.example.data.VideoStyle
import com.example.data.VoicePreset
import com.example.media.VideoExporter
import com.example.media.VoicePreviewPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudioTab {
    CREATE,
    LIBRARY,
    PROFILE,
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    CARTOON("Cartoon"),
    REALISTIC("Realistic"),
}

data class StudioUiState(
    val isReady: Boolean = false,
    val user: UserProfile? = null,
    val isDarkTheme: Boolean = true,
    val activeTab: StudioTab = StudioTab.CREATE,
    val quota: DailyQuota = DailyQuota(dateKey = "", usedCount = 0, limit = DAILY_VIDEO_LIMIT),
    val projects: List<VideoProject> = emptyList(),
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,

    // Creation form state
    val prompt: String = "",
    val selectedStyle: VideoStyle = VideoStyle.CARTOON,
    val selectedResolution: VideoResolution = VideoResolution.FHD_1080P,
    val selectedAspectRatio: AspectRatioOption = AspectRatioOption.PORTRAIT,
    val selectedDuration: VideoDuration = VideoDuration.MEDIUM,
    val voiceEnabled: Boolean = true,
    val selectedVoicePreset: VoicePreset = VoicePreset.WARM,
    val voiceScript: String = "",

    // Generation state
    val isEnhancingPrompt: Boolean = false,
    val isGenerating: Boolean = false,
    val generationStage: String = "",
    val generationProgress: Float = 0f,

    // Navigation / modals
    val previewProject: VideoProject? = null,
    val showDeployGuideSheet: Boolean = false,
    val isExporting: Boolean = false,

    // Feedback
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val isLiveBackendConnected: Boolean = false,
    val backendNotice: String = "",
    val isVoiceSpeaking: Boolean = false,
)

class StudioViewModel @JvmOverloads constructor(
    application: Application,
) : AndroidViewModel(application) {

    private val store = LocalStudioStore(application)
    private val aiRepository: AiRepository = PlaceholderAiRepository()
    private val voicePlayer = VoicePreviewPlayer(application)

    private val _uiState = MutableStateFlow(
        StudioUiState(
            isLiveBackendConnected = aiRepository.isLiveBackendConnected,
            backendNotice = aiRepository.backendStatusNotice,
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            store.stateFlow.collect { stored ->
                _uiState.update { state ->
                    state.copy(
                        isReady = true,
                        user = stored.user,
                        quota = stored.quota,
                        projects = stored.projects,
                        isDarkTheme = stored.isDarkTheme,
                    )
                }
            }
        }
        viewModelScope.launch {
            voicePlayer.isSpeaking.collect { speaking ->
                _uiState.update { it.copy(isVoiceSpeaking = speaking) }
            }
        }
        viewModelScope.launch {
            voicePlayer.statusMessage.collect { msg ->
                if (!msg.isNullOrBlank()) {
                    _uiState.update { it.copy(errorMessage = msg) }
                    voicePlayer.clearMessage()
                }
            }
        }
    }

    fun signIn(name: String, email: String) {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        if (cleanName.length < 2) {
            _uiState.update { it.copy(errorMessage = "Please enter your display name (at least 2 characters).") }
            return
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
            return
        }
        viewModelScope.launch {
            store.signIn(cleanName, cleanEmail)
            _uiState.update { it.copy(errorMessage = null, activeTab = StudioTab.CREATE) }
        }
    }

    fun signOut() {
        voicePlayer.stop()
        viewModelScope.launch {
            store.signOut()
            _uiState.update {
                it.copy(
                    previewProject = null,
                    showDeployGuideSheet = false,
                    activeTab = StudioTab.CREATE,
                )
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _uiState.update { it.copy(libraryFilter = filter) }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        viewModelScope.launch {
            store.setDarkTheme(next)
        }
    }

    fun updatePrompt(value: String) {
        if (value.length <= 320) {
            _uiState.update { it.copy(prompt = value, errorMessage = null) }
        }
    }

    fun applyStarterPrompt(prompt: String) {
        _uiState.update {
            it.copy(
                prompt = prompt,
                voiceScript = if (it.voiceScript.isBlank()) {
                    "Watch this dreamy scene unfold: $prompt."
                } else {
                    it.voiceScript
                },
                errorMessage = null,
            )
        }
    }

    fun selectStyle(style: VideoStyle) {
        _uiState.update { it.copy(selectedStyle = style) }
    }

    fun selectResolution(resolution: VideoResolution) {
        _uiState.update { it.copy(selectedResolution = resolution) }
    }

    fun selectAspectRatio(aspectRatio: AspectRatioOption) {
        _uiState.update { it.copy(selectedAspectRatio = aspectRatio) }
    }

    fun selectDuration(duration: VideoDuration) {
        _uiState.update { it.copy(selectedDuration = duration) }
    }

    fun setVoiceEnabled(enabled: Boolean) {
        if (!enabled) voicePlayer.stop()
        _uiState.update { it.copy(voiceEnabled = enabled) }
    }

    fun selectVoicePreset(preset: VoicePreset) {
        _uiState.update { it.copy(selectedVoicePreset = preset) }
    }

    fun updateVoiceScript(value: String) {
        if (value.length <= 280) {
            _uiState.update { it.copy(voiceScript = value) }
        }
    }

    fun enhancePrompt() {
        val state = _uiState.value
        if (state.isEnhancingPrompt || state.isGenerating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isEnhancingPrompt = true, errorMessage = null) }
            val result = aiRepository.enhancePrompt(state.prompt, state.selectedStyle)
            result.fold(
                onSuccess = { enhanced ->
                    _uiState.update {
                        it.copy(
                            isEnhancingPrompt = false,
                            prompt = enhanced.take(320),
                            bannerMessage = "Sample enhancement applied. Connect Firebase for live Gemini prompt writing.",
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isEnhancingPrompt = false,
                            errorMessage = e.localizedMessage ?: "Could not enhance prompt.",
                        )
                    }
                },
            )
        }
    }

    fun generateVideo() {
        val state = _uiState.value
        if (state.isGenerating) return
        if (state.quota.isExhausted) {
            _uiState.update {
                it.copy(
                    errorMessage = "Daily limit reached (${state.quota.limit}/${state.quota.limit}). Come back tomorrow for 10 fresh videos!",
                )
            }
            return
        }
        if (state.prompt.trim().length < 4) {
            _uiState.update {
                it.copy(errorMessage = "Describe your video idea first (at least 4 characters).")
            }
            return
        }

        val request = VideoGenerationRequest(
            prompt = state.prompt,
            style = state.selectedStyle,
            resolution = state.selectedResolution,
            aspectRatio = state.selectedAspectRatio,
            duration = state.selectedDuration,
            voiceEnabled = state.voiceEnabled,
            voicePreset = state.selectedVoicePreset,
            voiceScript = state.voiceScript.ifBlank {
                "Here is a ${state.selectedStyle.label} preview for ${state.prompt.trim()}."
            },
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGenerating = true,
                    generationStage = "Starting studio preview…",
                    generationProgress = 0.08f,
                    errorMessage = null,
                )
            }

            when (
                val result = aiRepository.generateVideoPreview(request) { stage, progress ->
                    _uiState.update {
                        it.copy(generationStage = stage, generationProgress = progress)
                    }
                }
            ) {
                is GenerationResult.Success -> {
                    val saved = store.recordGenerationAndSave(result.project)
                    if (!saved) {
                        _uiState.update {
                            it.copy(
                                isGenerating = false,
                                errorMessage = "Daily limit of ${DAILY_VIDEO_LIMIT} videos reached.",
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isGenerating = false,
                                generationProgress = 0f,
                                generationStage = "",
                                previewProject = result.project,
                                bannerMessage = result.notice,
                            )
                        }
                    }
                }
                is GenerationResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            generationProgress = 0f,
                            generationStage = "",
                            errorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    fun openPreview(project: VideoProject) {
        voicePlayer.stop()
        _uiState.update { it.copy(previewProject = project) }
    }

    fun closePreview() {
        voicePlayer.stop()
        _uiState.update { it.copy(previewProject = null) }
    }

    fun openDeployGuide() {
        _uiState.update { it.copy(showDeployGuideSheet = true) }
    }

    fun closeDeployGuide() {
        _uiState.update { it.copy(showDeployGuideSheet = false) }
    }

    fun toggleVoicePreview(script: String, preset: VoicePreset) {
        if (_uiState.value.isVoiceSpeaking) {
            voicePlayer.stop()
        } else {
            val text = script.ifBlank {
                "Hello from Momo AI Studio! This is a preview of the ${preset.label} voice style."
            }
            voicePlayer.speak(text, preset)
        }
    }

    fun stopVoicePreview() {
        voicePlayer.stop()
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            store.deleteProject(projectId)
            _uiState.update { state ->
                val updatedPreview = if (state.previewProject?.id == projectId) null else state.previewProject
                state.copy(previewProject = updatedPreview, bannerMessage = "Removed from studio library.")
            }
        }
    }

    fun exportPoster(project: VideoProject) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = VideoExporter.exportStoryboardPosterPng(getApplication(), project)
            result.fold(
                onSuccess = { msg ->
                    _uiState.update { it.copy(isExporting = false, bannerMessage = msg) }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            errorMessage = e.localizedMessage ?: "Export failed.",
                        )
                    }
                },
            )
        }
    }

    fun exportScriptJson(project: VideoProject) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null) }
            val result = VideoExporter.exportProjectJson(getApplication(), project)
            result.fold(
                onSuccess = { msg ->
                    _uiState.update { it.copy(isExporting = false, bannerMessage = msg) }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            errorMessage = e.localizedMessage ?: "Could not export script JSON.",
                        )
                    }
                },
            )
        }
    }

    fun buildShareIntent(project: VideoProject): Intent {
        val text = buildString {
            appendLine("Momo AI Studio — ${project.title}")
            appendLine("Style: ${project.style.label} | ${project.resolution.label} | ${project.aspectRatio.label} | ${project.duration.label}")
            appendLine("Prompt: ${project.prompt}")
            if (project.voiceEnabled) {
                appendLine("Voice (${project.voicePreset.label}): ${project.voiceScript}")
            }
            appendLine("(Created in Momo AI Studio Sample Preview Mode)")
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Momo AI Studio: ${project.title}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        voicePlayer.release()
    }
}
