package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.GameMode
import com.example.engine.SilhouetteCatalog
import com.example.engine.SilhouetteMilestone
import com.example.ui.theme.AuroraPalette
import com.example.ui.theme.CircuitHeartPalette
import com.example.ui.theme.LocalLumaPalette
import com.example.ui.theme.LumaThemeId
import com.example.ui.theme.NeonPulsePalette
import com.example.ui.theme.ObsidianGoldPalette

@Composable
fun GameScreen(
    uiState: GameUiState,
    onTileTap: (row: Int, col: Int) -> Unit,
    onNextLevel: () -> Unit,
    onUndo: () -> Unit,
    onRequestHint: () -> Unit,
    onShuffle: () -> Unit,
    onSkip: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onStartDailyZen: () -> Unit,
    onSelectTheme: (LumaThemeId) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onPlaySilhouette: (SilhouetteMilestone) -> Unit,
    onJumpToLevel: (Int) -> Unit,
    onResetProgress: () -> Unit
) {
    val palette = LocalLumaPalette.current
    var showGallery by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val animatedBgTop by animateColorAsState(
        targetValue = palette.bgTop,
        animationSpec = tween(durationMillis = 360),
        label = "bgTop"
    )
    val animatedBgMid by animateColorAsState(
        targetValue = palette.bgMid,
        animationSpec = tween(durationMillis = 360),
        label = "bgMid"
    )
    val animatedBgBottom by animateColorAsState(
        targetValue = palette.bgBottom,
        animationSpec = tween(durationMillis = 360),
        label = "bgBottom"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(animatedBgTop, animatedBgMid, animatedBgBottom)
                )
            )
    ) {
        // Layer 1: Delicate ambient pinpoint star motes
        AmbientBokehCanvas(modifier = Modifier.fillMaxSize())

        // Layer 2: Edge-to-edge layout column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD
            TopHudBar(
                uiState = uiState,
                onSelectMode = onSelectMode,
                onStartDailyZen = onStartDailyZen,
                onOpenGallery = { showGallery = true },
                onToggleSound = onToggleSound,
                onOpenSettings = { showSettings = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )

            // Whisper-thin luminous Harmony Progress Thread
            HarmonyProgressThread(
                progress = uiState.harmonyProgress,
                isSolved = uiState.isSolved,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .padding(horizontal = 24.dp, vertical = 2.dp)
            )

            // Contextual whisper line for Break Mode or active Hint
            AnimatedVisibility(
                visible = !uiState.isSolved && (uiState.hintCell != null || uiState.mode == GameMode.BREAK),
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(200))
            ) {
                val caption = if (uiState.hintCell != null) {
                    stringResource(R.string.hint_active_banner)
                } else {
                    stringResource(R.string.break_mode_instruction)
                }
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (uiState.hintCell != null) palette.pipeSolved else palette.onBackgroundMuted,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 3.dp)
                )
            }

            // Center Stage: Interactive Puzzle Canvas with non-shifting Top Praise Banner
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                GameCanvas(
                    uiState = uiState,
                    onTileTap = onTileTap,
                    modifier = Modifier.fillMaxSize()
                )

                // Floating "Good!" / "Excellent!" banner anchored cleanly at the TOP of the game
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.praiseBanner != null,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        initialOffsetY = { -it }
                    ) + scaleIn(initialScale = 0.86f) + fadeIn(tween(180)),
                    exit = slideOutVertically(targetOffsetY = { -it / 2 }) + scaleOut(targetScale = 0.92f) + fadeOut(tween(220)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    uiState.praiseBanner?.let { banner ->
                        ComboPraisePill(tier = banner.tier)
                    }
                }
            }

            // Bottom area: either floating Bottom Control Bar OR non-blocking Solved Overlay card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 12.dp, top = 4.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !uiState.isSolved,
                    enter = fadeIn(tween(240)),
                    exit = fadeOut(tween(180))
                ) {
                    BottomControlDeck(
                        activeTheme = uiState.themeId,
                        canUndo = uiState.canUndo,
                        onSelectTheme = onSelectTheme,
                        onUndo = onUndo,
                        onHint = onRequestHint,
                        onShuffle = onShuffle,
                        onSkip = onSkip
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.isSolved,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { it / 2 }
                    ) + fadeIn(tween(260)),
                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(180))
                ) {
                    SolvedOverlayCard(
                        uiState = uiState,
                        onNextLevel = onNextLevel
                    )
                }
            }
        }
    }

    if (showGallery) {
        GallerySheet(
            unlockedIds = uiState.unlockedSilhouettes,
            onSelectMilestone = { milestone ->
                showGallery = false
                onPlaySilhouette(milestone)
            },
            onDismiss = { showGallery = false }
        )
    }

    if (showSettings) {
        SettingsSheet(
            uiState = uiState,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
            onJumpToLevel = { level ->
                showSettings = false
                onJumpToLevel(level)
            },
            onResetProgress = onResetProgress,
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun HarmonyProgressThread(
    progress: Float,
    isSolved: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalLumaPalette.current
    val animatedFill by animateFloatAsState(
        targetValue = if (isSolved) 1f else progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 260),
        label = "harmonyFill"
    )
    val fillColor by animateColorAsState(
        targetValue = if (isSolved) palette.pipeSolved else palette.pipeActive,
        animationSpec = tween(durationMillis = 320),
        label = "harmonyColor"
    )

    Box(
        modifier = modifier
            .height(3.dp)
            .clip(CircleShape)
            .background(palette.onBackground.copy(alpha = if (palette.isLight) 0.10f else 0.12f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedFill)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            fillColor.copy(alpha = 0.65f),
                            fillColor
                        )
                    )
                )
        )
    }
}

@Composable
private fun TopHudBar(
    uiState: GameUiState,
    onSelectMode: (GameMode) -> Unit,
    onStartDailyZen: () -> Unit,
    onOpenGallery: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLumaPalette.current
    val levelTitle = when {
        uiState.isDailyChallenge -> stringResource(
            R.string.daily_title_format,
            uiState.silhouette?.title ?: stringResource(R.string.badge_daily_zen)
        )
        uiState.silhouette != null -> stringResource(
            R.string.level_silhouette_title_format,
            uiState.levelNumber,
            uiState.silhouette.title
        )
        else -> stringResource(R.string.level_label_format, uiState.levelNumber)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            ) {
                Text(
                    text = levelTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("level_title_text")
                )
                if (uiState.isDailyChallenge || uiState.silhouette != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeLabel = if (uiState.isDailyChallenge) {
                            stringResource(R.string.badge_daily_zen)
                        } else {
                            stringResource(R.string.badge_silhouette)
                        }
                        Surface(
                            color = palette.pipeSolved.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.pipeSolved.copy(alpha = 0.42f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.isDailyChallenge) Icons.Rounded.WbSunny else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.pipeSolved,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.pipeSolved
                                )
                            }
                        }
                        if (uiState.isDailyChallenge && uiState.dailyStreak > 0) {
                            Text(
                                text = stringResource(R.string.badge_daily_streak_format, uiState.dailyStreak),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onBackgroundMuted
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Daily Zen Ritual Pill
                Surface(
                    shape = CircleShape,
                    color = if (uiState.isDailyChallenge) palette.accentChipBg else palette.surfaceGlass,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isDailyChallenge) palette.pipeSolved else palette.surfaceBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onStartDailyZen)
                        .testTag("daily_zen_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.dailyStreak > 0) Icons.Rounded.LocalFireDepartment else Icons.Rounded.WbSunny,
                            contentDescription = stringResource(R.string.cd_open_daily),
                            tint = if (uiState.dailyCompletedToday) palette.pipeSolved else palette.pipeActive,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (uiState.dailyStreak > 0) {
                                uiState.dailyStreak.toString()
                            } else {
                                stringResource(R.string.action_daily)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onBackground
                        )
                        if (!uiState.dailyCompletedToday) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.pipeSolved)
                            )
                        }
                    }
                }

                // Gallery Pill (X/10)
                Surface(
                    shape = CircleShape,
                    color = palette.surfaceGlass,
                    border = BorderStroke(1.dp, palette.surfaceBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenGallery)
                        .testTag("gallery_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = stringResource(R.string.cd_open_gallery),
                            tint = palette.pipeSolved,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.gallery_progress_format,
                                uiState.unlockedSilhouettes.size,
                                SilhouetteCatalog.milestones.size
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onBackground
                        )
                    }
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("sound_toggle_button")
                ) {
                    Icon(
                        imageVector = if (uiState.soundEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = stringResource(
                            if (uiState.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                        ),
                        tint = if (uiState.soundEnabled) palette.onBackground else palette.onBackgroundMuted
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = palette.onBackgroundMuted
                    )
                }
            }
        }

        // Mode Segmented Pill (Connect / Break)
        ModeTogglePill(
            activeMode = uiState.mode,
            isDailyActive = uiState.isDailyChallenge,
            onSelectMode = onSelectMode,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun ModeTogglePill(
    activeMode: GameMode,
    isDailyActive: Boolean,
    onSelectMode: (GameMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLumaPalette.current
    Surface(
        shape = CircleShape,
        color = palette.surfaceGlass,
        border = BorderStroke(1.dp, palette.surfaceBorder.copy(alpha = 0.65f)),
        modifier = modifier.testTag("mode_toggle_pill")
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeSegment(
                label = stringResource(R.string.mode_connect),
                icon = Icons.Rounded.Link,
                selected = !isDailyActive && activeMode == GameMode.CONNECT,
                onClick = { onSelectMode(GameMode.CONNECT) },
                testTagName = "mode_connect_button"
            )
            ModeSegment(
                label = stringResource(R.string.mode_break),
                icon = Icons.Rounded.LinkOff,
                selected = !isDailyActive && activeMode == GameMode.BREAK,
                onClick = { onSelectMode(GameMode.BREAK) },
                testTagName = "mode_break_button"
            )
        }
    }
}

@Composable
private fun ModeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTagName: String
) {
    val palette = LocalLumaPalette.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.pipeActive else Color.Transparent,
        animationSpec = tween(220),
        label = "modeBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else palette.onBackgroundMuted,
        animationSpec = tween(220),
        label = "modeContent"
    )

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .heightIn(min = 36.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag(testTagName),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor
        )
    }
}

@Composable
private fun BottomControlDeck(
    activeTheme: LumaThemeId,
    canUndo: Boolean,
    onSelectTheme: (LumaThemeId) -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onShuffle: () -> Unit,
    onSkip: () -> Unit
) {
    val palette = LocalLumaPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bottom_control_bar"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Horizontally scrollable 5-theme selector strip
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemeChip(
                label = stringResource(R.string.theme_neon),
                swatchColor = NeonPulsePalette.chipSwatch,
                selected = activeTheme == LumaThemeId.NEON,
                onClick = { onSelectTheme(LumaThemeId.NEON) },
                testTagName = "theme_chip_neon"
            )
            ThemeChip(
                label = stringResource(R.string.theme_circuit),
                swatchColor = CircuitHeartPalette.chipSwatch,
                selected = activeTheme == LumaThemeId.CIRCUIT,
                onClick = { onSelectTheme(LumaThemeId.CIRCUIT) },
                testTagName = "theme_chip_circuit"
            )
            ThemeChip(
                label = stringResource(R.string.theme_aurora),
                swatchColor = AuroraPalette.chipSwatch,
                selected = activeTheme == LumaThemeId.AURORA,
                onClick = { onSelectTheme(LumaThemeId.AURORA) },
                testTagName = "theme_chip_aurora"
            )
            ThemeChip(
                label = stringResource(R.string.theme_gold),
                swatchColor = ObsidianGoldPalette.chipSwatch,
                selected = activeTheme == LumaThemeId.GOLD,
                onClick = { onSelectTheme(LumaThemeId.GOLD) },
                testTagName = "theme_chip_gold"
            )
        }

        // Row 2: Tactile action dock (Undo, Hint, Shuffle, Skip)
        Surface(
            shape = CircleShape,
            color = palette.surfaceGlass,
            border = BorderStroke(1.dp, palette.surfaceBorder.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionDockButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = stringResource(R.string.action_undo),
                    contentDescription = stringResource(R.string.cd_undo),
                    tint = palette.onBackground,
                    enabled = canUndo,
                    onClick = onUndo,
                    testTagName = "undo_button"
                )
                ActionDockButton(
                    icon = Icons.Outlined.Lightbulb,
                    label = stringResource(R.string.action_hint),
                    contentDescription = stringResource(R.string.cd_hint),
                    tint = palette.pipeSolved,
                    enabled = true,
                    onClick = onHint,
                    testTagName = "hint_button"
                )
                ActionDockButton(
                    icon = Icons.Rounded.Shuffle,
                    label = stringResource(R.string.action_shuffle),
                    contentDescription = stringResource(R.string.cd_shuffle),
                    tint = palette.onBackground,
                    enabled = true,
                    onClick = onShuffle,
                    testTagName = "shuffle_button"
                )
                ActionDockButton(
                    icon = Icons.Rounded.SkipNext,
                    label = stringResource(R.string.action_skip),
                    contentDescription = stringResource(R.string.cd_skip),
                    tint = palette.onBackgroundMuted,
                    enabled = true,
                    onClick = onSkip,
                    testTagName = "skip_button"
                )
            }
        }
    }
}

@Composable
private fun ActionDockButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    testTagName: String
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .alpha(if (enabled) 1f else 0.36f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTagName),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun ThemeChip(
    label: String,
    swatchColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTagName: String
) {
    val palette = LocalLumaPalette.current
    Surface(
        shape = CircleShape,
        color = if (selected) palette.accentChipBg else palette.surfaceGlass.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) palette.pipeActive else palette.surfaceBorder.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) palette.onBackground else palette.onBackgroundMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SolvedOverlayCard(
    uiState: GameUiState,
    onNextLevel: () -> Unit
) {
    val palette = LocalLumaPalette.current
    val headline = when {
        uiState.isDailyChallenge -> stringResource(R.string.solved_daily_complete)
        uiState.silhouette != null -> stringResource(
            R.string.solved_silhouette_format,
            uiState.silhouette.title
        )
        uiState.mode == GameMode.BREAK -> stringResource(R.string.solved_break_complete)
        else -> stringResource(R.string.solved_harmony_restored)
    }
    val subtitle = when {
        uiState.isDailyChallenge -> stringResource(
            R.string.solved_subtitle_daily_format,
            uiState.dailyStreak.coerceAtLeast(1)
        )
        uiState.silhouette != null -> uiState.silhouette.subtitle
        uiState.mode == GameMode.BREAK -> stringResource(R.string.solved_subtitle_break)
        else -> stringResource(R.string.solved_subtitle_connect)
    }
    val ctaLabel = if (uiState.isDailyChallenge) {
        stringResource(R.string.action_return_journey)
    } else {
        stringResource(R.string.action_next_level)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surfaceGlassElevated,
        border = BorderStroke(1.2.dp, palette.pipeSolved.copy(alpha = 0.65f)),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("solved_overlay_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.pipeSolved,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onBackgroundMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onNextLevel,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.pipeSolved,
                    contentColor = if (palette.isLight) Color.White else Color(0xFF0A101A)
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("next_level_button")
            ) {
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ComboPraisePill(tier: PraiseTier) {
    val palette = LocalLumaPalette.current
    val isExcellent = tier == PraiseTier.EXCELLENT
    val accentColor = if (isExcellent) palette.pipeSolved else palette.pipeActive
    val label = stringResource(
        if (isExcellent) R.string.praise_excellent else R.string.praise_good
    )

    Surface(
        shape = CircleShape,
        color = palette.surfaceGlassElevated,
        border = BorderStroke(
            width = if (isExcellent) 1.6.dp else 1.2.dp,
            color = accentColor.copy(alpha = 0.85f)
        ),
        shadowElevation = if (isExcellent) 12.dp else 6.dp,
        modifier = Modifier.testTag(
            if (isExcellent) "praise_banner_excellent" else "praise_banner_good"
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isExcellent) Icons.Rounded.Stars else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(if (isExcellent) 20.dp else 18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = accentColor
            )
        }
    }
}
