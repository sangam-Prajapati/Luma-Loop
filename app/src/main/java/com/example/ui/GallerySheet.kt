package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.SilhouetteCatalog
import com.example.engine.SilhouetteMilestone
import com.example.ui.theme.LocalLumaPalette
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GallerySheet(
    unlockedIds: Set<String>,
    onSelectMilestone: (SilhouetteMilestone) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalLumaPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val milestones = SilhouetteCatalog.milestones
    val unlockedCount = milestones.count { it.id in unlockedIds }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceGlassElevated,
        contentColor = palette.onBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("gallery_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.gallery_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.onBackground
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            color = palette.pipeSolved.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.pipeSolved.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.gallery_progress_format,
                                    unlockedCount,
                                    milestones.size
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.pipeSolved,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.gallery_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onBackgroundMuted
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("gallery_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.onBackgroundMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gallery_grid")
            ) {
                items(milestones, key = { it.id }) { milestone ->
                    val isUnlocked = milestone.id in unlockedIds
                    SilhouetteGalleryCard(
                        milestone = milestone,
                        isUnlocked = isUnlocked,
                        onClick = { onSelectMilestone(milestone) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SilhouetteGalleryCard(
    milestone: SilhouetteMilestone,
    isUnlocked: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalLumaPalette.current
    val borderColor = if (isUnlocked) {
        palette.pipeSolved.copy(alpha = 0.65f)
    } else {
        palette.surfaceBorder.copy(alpha = 0.35f)
    }

    val cardBrush = if (isUnlocked) {
        Brush.verticalGradient(
            listOf(
                palette.pipeSolved.copy(alpha = if (palette.isLight) 0.14f else 0.18f),
                palette.bgBottom.copy(alpha = if (palette.isLight) 0.45f else 0.72f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                palette.surfaceGlass,
                palette.bgBottom.copy(alpha = if (palette.isLight) 0.35f else 0.55f)
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, borderColor),
        color = palette.surfaceGlass,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("gallery_card_${milestone.id}")
    ) {
        Column(
            modifier = Modifier
                .background(cardBrush)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dot-matrix silhouette preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.22f)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                SilhouetteDotMatrixPreview(
                    activeMask = milestone.activeMask,
                    isUnlocked = isUnlocked,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = milestone.title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = CircleShape,
                color = if (isUnlocked) {
                    palette.pipeSolved.copy(alpha = 0.18f)
                } else {
                    palette.accentChipBg.copy(alpha = 0.55f)
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isUnlocked) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isUnlocked) palette.pipeSolved else palette.onBackground,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isUnlocked) {
                            stringResource(R.string.gallery_collected_replay)
                        } else {
                            stringResource(R.string.gallery_level_play_format, milestone.milestoneLevel)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUnlocked) palette.pipeSolved else palette.onBackground,
                        maxLines = 1
                    )
                    if (isUnlocked) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.pipeSolved,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SilhouetteDotMatrixPreview(
    activeMask: List<List<Boolean>>,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalLumaPalette.current

    Canvas(modifier = modifier.aspectRatio(1.15f)) {
        val rows = activeMask.size
        if (rows == 0) return@Canvas
        val cols = activeMask[0].size
        val step = min(size.width / cols, size.height / rows)
        val gridW = step * cols
        val gridH = step * rows
        val startX = (size.width - gridW) * 0.5f
        val startY = (size.height - gridH) * 0.5f

        val dotRadius = step * 0.31f
        val activeColor = if (isUnlocked) palette.pipeSolved else palette.onBackgroundMuted.copy(alpha = 0.48f)
        val inactiveColor = palette.onBackground.copy(alpha = 0.08f)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cx = startX + (c + 0.5f) * step
                val cy = startY + (r + 0.5f) * step
                val active = activeMask[r][c]
                if (active) {
                    if (isUnlocked) {
                        drawCircle(
                            color = activeColor.copy(alpha = 0.25f),
                            radius = dotRadius * 1.85f,
                            center = Offset(cx, cy)
                        )
                    }
                    drawCircle(
                        color = activeColor,
                        radius = dotRadius,
                        center = Offset(cx, cy)
                    )
                } else {
                    drawCircle(
                        color = inactiveColor,
                        radius = dotRadius * 0.42f,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}
