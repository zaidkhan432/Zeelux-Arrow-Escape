package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.arrowescape.ui.screens.AchievementsScreen
import com.example.arrowescape.ui.screens.GameplayScreen
import com.example.arrowescape.ui.screens.LevelSelectScreen
import com.example.arrowescape.ui.screens.MainMenuScreen
import com.example.arrowescape.ui.screens.SettingsScreen
import com.example.arrowescape.ui.screens.SplashScreen
import com.example.arrowescape.ui.screens.StatisticsScreen
import com.example.arrowescape.ui.theme.ZeeLuxEscapeTheme
import com.example.arrowescape.viewmodel.AppScreen
import com.example.arrowescape.viewmodel.EscapeViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: EscapeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                var lastNanos = 0L
                while (true) {
                    withFrameNanos { nanos ->
                        if (lastNanos != 0L) {
                            val dt = (nanos - lastNanos) / 1_000_000_000f
                            viewModel.tick(dt)
                        }
                        lastNanos = nanos
                    }
                }
            }

            BackHandler(
                enabled = state.screen != AppScreen.MENU && state.screen != AppScreen.SPLASH,
            ) {
                viewModel.handleBack()
            }

            ZeeLuxEscapeTheme {
                Crossfade(
                    targetState = state.screen,
                    animationSpec = tween(200),
                    label = "escape_screen",
                ) { screen ->
                    when (screen) {
                        AppScreen.SPLASH -> SplashScreen(
                            onFinished = { viewModel.finishSplash() },
                        )

                        AppScreen.MENU -> MainMenuScreen(
                            state = state,
                            onPlayContinue = { viewModel.playContinue() },
                            onStartDaily = { viewModel.startDailyChallenge() },
                            onOpenLevels = { viewModel.openLevelSelect() },
                            onOpenAchievements = { viewModel.openAchievements() },
                            onOpenStatistics = { viewModel.openStatistics() },
                            onOpenSettings = { viewModel.openSettings() },
                        )

                        AppScreen.LEVEL_SELECT -> LevelSelectScreen(
                            state = state,
                            onSelectLevel = { viewModel.startLevel(it) },
                            onBack = { viewModel.handleBack() },
                        )

                        AppScreen.ACHIEVEMENTS -> AchievementsScreen(
                            state = state,
                            onBack = { viewModel.handleBack() },
                        )

                        AppScreen.STATISTICS -> StatisticsScreen(
                            state = state,
                            onBack = { viewModel.handleBack() },
                        )

                        AppScreen.GAMEPLAY -> GameplayScreen(
                            state = state,
                            onBack = { viewModel.handleBack() },
                            onPause = { viewModel.pauseGame() },
                            onResume = { viewModel.resumeGame() },
                            onRestart = { viewModel.restartLevel() },
                            onHint = { viewModel.triggerHint() },
                            onNextLevel = { viewModel.nextLevel() },
                            onOpenLevels = { viewModel.openLevelSelect() },
                            onOpenAchievements = { viewModel.openAchievements() },
                            onOpenSettings = { viewModel.openSettings() },
                            onGoMenu = { viewModel.goToMainMenu() },
                            onArrowPressDown = { viewModel.onArrowPressDown(it) },
                            onArrowPressCancel = { viewModel.onArrowPressCancel() },
                            onArrowTap = { viewModel.onArrowTapped(it) },
                        )

                        AppScreen.SETTINGS -> SettingsScreen(
                            state = state,
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onSelectBackgroundPreset = { viewModel.selectOrUnlockBackgroundPreset(it) },
                            onPickCustomBackground = { viewModel.saveCustomBackground(it) },
                            onTestAudio = { viewModel.testAudio() },
                            onResetProgress = { viewModel.resetProgress() },
                            onBack = { viewModel.handleBack() },
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }
}
