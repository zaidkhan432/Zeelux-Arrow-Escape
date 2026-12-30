package com.example.arrowescape.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arrowescape.engine.LevelCatalog
import com.example.arrowescape.engine.LevelSpec
import com.example.arrowescape.ui.components.StarIcon
import com.example.arrowescape.ui.theme.DisplayFont
import com.example.arrowescape.ui.theme.EscapeColors
import com.example.arrowescape.ui.theme.MonoFont
import com.example.arrowescape.viewmodel.EscapeUiState

@Composable
fun LevelSelectScreen(
    state: EscapeUiState,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val prog = state.progress
    var selectedGroup by remember {
        mutableIntStateOf(LevelCatalog.groupIndexForLevel(prog.highestUnlockedLevel))
    }

    val groupRange = remember(selectedGroup) { LevelCatalog.groupRange(selectedGroup) }
    val groupSpecs = remember(groupRange) { groupRange.map { LevelCatalog.getSpec(it) } }
    val groupTier = remember(groupRange) { LevelCatalog.tierForLevel(groupRange.first) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EscapeColors.PureWhite)
            .windowInsetsPadding(WindowInsets.systemBars),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("levels_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = EscapeColors.InkNavy,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Levels (1–${LevelCatalog.TOTAL_LEVELS})",
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    color = EscapeColors.InkNavy,
                )
                Text(
                    text = "${prog.completedCount} cleared • Tier: $groupTier",
                    style = MaterialTheme.typography.labelSmall,
                    color = EscapeColors.InkMuted,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 14.dp),
            ) {
                StarIcon(earned = true, size = 18.dp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${prog.totalStars}",
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = EscapeColors.InkNavy,
                )
            }
        }

        LinearProgressIndicator(
            progress = { (prog.completedCount.toFloat() / LevelCatalog.TOTAL_LEVELS).coerceIn(0f, 1f) },
            color = EscapeColors.InkNavy,
            trackColor = EscapeColors.LineDivider,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 20 range chips (1–25, 26–50, ..., 476–500)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(LevelCatalog.TOTAL_GROUPS) { idx ->
                val isSelected = idx == selectedGroup
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedGroup = idx },
                    label = {
                        Text(
                            text = LevelCatalog.groupLabel(idx),
                            fontFamily = MonoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EscapeColors.InkNavy,
                        selectedLabelColor = Color.White,
                        containerColor = EscapeColors.SoftSurface,
                        labelColor = EscapeColors.InkSoft,
                    ),
                    modifier = Modifier.testTag("level_group_chip_$idx"),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(groupSpecs, key = { it.levelNumber }) { spec ->
                val unlocked = spec.levelNumber <= prog.highestUnlockedLevel
                val rec = prog.records[spec.levelNumber]
                LevelCard(
                    spec = spec,
                    unlocked = unlocked,
                    completed = (rec?.completedCount ?: 0) > 0,
                    stars = rec?.stars ?: 0,
                    onClick = { if (unlocked) onSelectLevel(spec.levelNumber) },
                )
            }
        }
    }
}

@Composable
private fun LevelCard(
    spec: LevelSpec,
    unlocked: Boolean,
    completed: Boolean,
    stars: Int,
    onClick: () -> Unit,
) {
    val accent = Color(spec.accentHex)
    val bg = if (!unlocked) EscapeColors.SoftSurface else EscapeColors.PureWhite

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        shadowElevation = if (unlocked) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (completed) 1.5.dp else 1.dp,
                color = if (completed) EscapeColors.SuccessEmerald.copy(alpha = 0.7f) else EscapeColors.LineDivider,
                shape = RoundedCornerShape(18.dp),
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("level_card_${spec.levelNumber}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (unlocked) accent else EscapeColors.InkMuted),
                    )
                    Text(
                        text = "#${spec.levelNumber}",
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (unlocked) EscapeColors.InkNavy else EscapeColors.InkMuted,
                    )
                }

                when {
                    !unlocked -> Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = EscapeColors.InkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                    completed -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Completed",
                        tint = EscapeColors.SuccessEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = spec.title,
                fontFamily = DisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = if (unlocked) EscapeColors.InkNavy else EscapeColors.InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${spec.silhouette.label} • ${spec.targetMinArrows}–${spec.targetMaxArrows} arrows",
                style = MaterialTheme.typography.labelSmall,
                color = EscapeColors.InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = spec.tierLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (unlocked) accent else EscapeColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (unlocked) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (i in 1..3) StarIcon(earned = i <= stars, size = 13.dp)
                    }
                }
            }
        }
    }
}
