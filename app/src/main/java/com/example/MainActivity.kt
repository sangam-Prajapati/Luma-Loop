package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.GameScreen
import com.example.ui.GameViewModel
import com.example.ui.theme.LumaLoopTheme
import com.example.ui.theme.paletteFor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        enableEdgeToEdge()
        setContent {
            val viewModel: GameViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val palette = paletteFor(uiState.themeId, uiState.mode)

            SideEffect {
                val barStyle = if (palette.isLight) {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            LumaLoopTheme(
                themeId = uiState.themeId,
                mode = uiState.mode
            ) {
                GameScreen(
                    uiState = uiState,
                    onTileTap = viewModel::onTileTap,
                    onNextLevel = viewModel::onNextLevel,
                    onUndo = viewModel::onUndo,
                    onRequestHint = viewModel::onRequestHint,
                    onShuffle = viewModel::onShuffleBoard,
                    onSkip = viewModel::onSkipLevel,
                    onSelectMode = viewModel::onSelectMode,
                    onStartDailyZen = viewModel::onStartDailyZen,
                    onSelectTheme = viewModel::onSelectTheme,
                    onToggleSound = viewModel::onToggleSound,
                    onToggleHaptics = viewModel::onToggleHaptics,
                    onPlaySilhouette = viewModel::onPlaySilhouette,
                    onJumpToLevel = viewModel::onJumpToLevel,
                    onResetProgress = viewModel::onResetProgress
                )
            }
        }
    }
}
