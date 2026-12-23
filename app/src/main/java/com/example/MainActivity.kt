package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.configureAppCheck
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.DeployGuideBottomSheet
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProfileAndGuideScreen
import com.example.ui.screens.VideoPreviewScreen
import com.example.ui.theme.MomoGradients
import com.example.ui.theme.MomoStudioTheme
import com.example.ui.viewmodel.StudioTab
import com.example.ui.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val viewModel: StudioViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            MomoStudioTheme(darkTheme = state.isDarkTheme) {
                MomoStudioApp(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }
    }
}

@Composable
private fun MomoStudioApp(
    state: com.example.ui.viewmodel.StudioUiState,
    viewModel: StudioViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMessage) {
        val msg = state.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(state.errorMessage, state.user) {
        val err = state.errorMessage
        if (!err.isNullOrBlank() && state.user != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearError()
        }
    }

    if (!state.isReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MomoGradients.darkBackdrop),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    if (state.user == null) {
        AuthScreen(
            errorMessage = state.errorMessage,
            onSignIn = viewModel::signIn,
        )
        return
    }

    val backdropBrush = if (state.isDarkTheme) {
        MomoGradients.darkBackdrop
    } else {
        MomoGradients.lightBackdrop
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(16.dp),
                    )
                }
            },
            bottomBar = {
                if (state.previewProject == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                        tonalElevation = 8.dp,
                        modifier = Modifier.clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                    ) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        NavigationBarItem(
                            selected = state.activeTab == StudioTab.CREATE,
                            onClick = { viewModel.selectTab(StudioTab.CREATE) },
                            icon = {
                                Icon(
                                    imageVector = if (state.activeTab == StudioTab.CREATE) {
                                        Icons.Rounded.AutoAwesome
                                    } else {
                                        Icons.Outlined.AutoAwesome
                                    },
                                    contentDescription = stringResource(R.string.nav_create),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_create)) },
                            colors = navColors,
                            modifier = Modifier.testTag("nav_create"),
                        )
                        NavigationBarItem(
                            selected = state.activeTab == StudioTab.LIBRARY,
                            onClick = { viewModel.selectTab(StudioTab.LIBRARY) },
                            icon = {
                                Icon(
                                    imageVector = if (state.activeTab == StudioTab.LIBRARY) {
                                        Icons.Rounded.VideoLibrary
                                    } else {
                                        Icons.Outlined.VideoLibrary
                                    },
                                    contentDescription = stringResource(R.string.nav_library),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_library)) },
                            colors = navColors,
                            modifier = Modifier.testTag("nav_library"),
                        )
                        NavigationBarItem(
                            selected = state.activeTab == StudioTab.PROFILE,
                            onClick = { viewModel.selectTab(StudioTab.PROFILE) },
                            icon = {
                                Icon(
                                    imageVector = if (state.activeTab == StudioTab.PROFILE) {
                                        Icons.Rounded.Person
                                    } else {
                                        Icons.Outlined.Person
                                    },
                                    contentDescription = stringResource(R.string.nav_profile),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_profile)) },
                            colors = navColors,
                            modifier = Modifier.testTag("nav_profile"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "studioTab",
            ) { tab ->
                when (tab) {
                    StudioTab.CREATE -> CreateStudioScreen(
                        state = state,
                        onPromptChange = viewModel::updatePrompt,
                        onStarterPromptClick = viewModel::applyStarterPrompt,
                        onEnhancePrompt = viewModel::enhancePrompt,
                        onSelectStyle = viewModel::selectStyle,
                        onSelectResolution = viewModel::selectResolution,
                        onSelectAspectRatio = viewModel::selectAspectRatio,
                        onSelectDuration = viewModel::selectDuration,
                        onVoiceEnabledChange = viewModel::setVoiceEnabled,
                        onSelectVoicePreset = viewModel::selectVoicePreset,
                        onVoiceScriptChange = viewModel::updateVoiceScript,
                        onTestVoice = {
                            viewModel.toggleVoicePreview(
                                script = state.voiceScript.ifBlank { state.prompt },
                                preset = state.selectedVoicePreset,
                            )
                        },
                        onGenerateClick = viewModel::generateVideo,
                        onOpenDeployGuide = viewModel::openDeployGuide,
                        onQuotaClick = { viewModel.selectTab(StudioTab.PROFILE) },
                        contentPadding = innerPadding,
                    )

                    StudioTab.LIBRARY -> LibraryScreen(
                        projects = state.projects,
                        filter = state.libraryFilter,
                        onFilterChange = viewModel::setLibraryFilter,
                        onProjectClick = viewModel::openPreview,
                        onDownloadClick = viewModel::exportPoster,
                        onDeleteProject = viewModel::deleteProject,
                        onCreateFirstClick = { viewModel.selectTab(StudioTab.CREATE) },
                        contentPadding = innerPadding,
                    )

                    StudioTab.PROFILE -> ProfileAndGuideScreen(
                        user = state.user,
                        quota = state.quota,
                        savedCount = state.projects.size,
                        isDarkTheme = state.isDarkTheme,
                        onToggleTheme = viewModel::toggleTheme,
                        onOpenDeployGuide = viewModel::openDeployGuide,
                        onSignOut = viewModel::signOut,
                        contentPadding = innerPadding,
                    )
                }
            }
        }

        // Dedicated full-screen Video Preview modal
        val preview = state.previewProject
        if (preview != null) {
            VideoPreviewScreen(
                project = preview,
                isVoiceSpeaking = state.isVoiceSpeaking,
                isExporting = state.isExporting,
                onBack = viewModel::closePreview,
                onToggleVoice = {
                    viewModel.toggleVoicePreview(preview.voiceScript, preview.voicePreset)
                },
                onDownloadPoster = { viewModel.exportPoster(preview) },
                onExportJson = { viewModel.exportScriptJson(preview) },
                onBuildShareIntent = viewModel::buildShareIntent,
                onDelete = { viewModel.deleteProject(preview.id) },
                onOpenDeployGuide = viewModel::openDeployGuide,
            )
        }

        // Beginner-friendly Free Deployment & Live AI Guide sheet
        if (state.showDeployGuideSheet) {
            DeployGuideBottomSheet(onDismiss = viewModel::closeDeployGuide)
        }
    }
}
