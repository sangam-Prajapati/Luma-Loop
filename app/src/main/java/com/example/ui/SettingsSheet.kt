package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.GameMode
import com.example.engine.SilhouetteCatalog
import com.example.ui.theme.LocalLumaPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    uiState: GameUiState,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onJumpToLevel: (Int) -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalLumaPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showResetDialog by remember { mutableStateOf(false) }

    val maxUnlockedInMode = when (uiState.mode) {
        GameMode.CONNECT -> uiState.connectLevel
        GameMode.BREAK -> uiState.breakLevel
    }
    var selectedReplayLevel by remember(maxUnlockedInMode, uiState.levelNumber) {
        mutableIntStateOf(uiState.levelNumber.coerceIn(1, maxUnlockedInMode))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceGlassElevated,
        contentColor = palette.onBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("settings_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onBackgroundMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("settings_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.onBackgroundMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            PreferenceToggleRow(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.settings_sound_title),
                description = stringResource(R.string.settings_sound_desc),
                checked = uiState.soundEnabled,
                onCheckedChange = { onToggleSound() },
                testTagName = "settings_sound_switch"
            )

            Spacer(modifier = Modifier.height(10.dp))

            PreferenceToggleRow(
                icon = Icons.Rounded.Vibration,
                title = stringResource(R.string.settings_haptics_title),
                description = stringResource(R.string.settings_haptics_desc),
                checked = uiState.hapticsEnabled,
                onCheckedChange = { onToggleHaptics() },
                testTagName = "settings_haptics_switch"
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = palette.surfaceBorder.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.settings_stats_title),
                style = MaterialTheme.typography.titleMedium,
                color = palette.onBackground
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPill(
                    label = stringResource(R.string.settings_stat_solved),
                    value = uiState.totalSolved.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    label = stringResource(R.string.settings_stat_streak),
                    value = uiState.dailyStreak.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    label = stringResource(R.string.settings_stat_silhouettes),
                    value = "${uiState.unlockedSilhouettes.size}/${SilhouetteCatalog.milestones.size}",
                    modifier = Modifier.weight(1f)
                )
            }

            if (maxUnlockedInMode > 1) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfaceGlass,
                    border = BorderStroke(1.dp, palette.surfaceBorder.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.settings_replay_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.onBackgroundMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (selectedReplayLevel > 1) selectedReplayLevel--
                                    },
                                    enabled = selectedReplayLevel > 1,
                                    modifier = Modifier.testTag("replay_level_minus")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = stringResource(R.string.cd_prev_level),
                                        tint = palette.onBackground
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.level_label_format, selectedReplayLevel),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.pipeSolved
                                )
                                IconButton(
                                    onClick = {
                                        if (selectedReplayLevel < maxUnlockedInMode) selectedReplayLevel++
                                    },
                                    enabled = selectedReplayLevel < maxUnlockedInMode,
                                    modifier = Modifier.testTag("replay_level_plus")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.cd_next_level_step),
                                        tint = palette.onBackground
                                    )
                                }
                            }

                            Button(
                                onClick = { onJumpToLevel(selectedReplayLevel) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.pipeActive,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("replay_level_go_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.settings_replay_play, selectedReplayLevel),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = { showResetDialog = true },
                border = BorderStroke(1.dp, palette.surfaceBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = palette.onBackgroundMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_reset_button),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onBackground
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = palette.surfaceGlassElevated,
            titleContentColor = palette.onBackground,
            textContentColor = palette.onBackgroundMuted,
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("settings_reset_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset_confirm),
                        color = palette.pipeActive
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(
                        text = stringResource(R.string.settings_cancel),
                        color = palette.onBackgroundMuted
                    )
                }
            }
        )
    }
}

@Composable
private fun PreferenceToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTagName: String
) {
    val palette = LocalLumaPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceGlass,
        border = BorderStroke(1.dp, palette.surfaceBorder.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) palette.pipeSolved else palette.onBackgroundMuted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onBackgroundMuted
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.bgBottom,
                    checkedTrackColor = palette.pipeSolved,
                    uncheckedThumbColor = palette.onBackgroundMuted,
                    uncheckedTrackColor = palette.surfaceGlass
                ),
                modifier = Modifier.testTag(testTagName)
            )
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalLumaPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceGlass,
        border = BorderStroke(1.dp, palette.surfaceBorder.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = palette.pipeSolved
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted,
                maxLines = 1
            )
        }
    }
}
