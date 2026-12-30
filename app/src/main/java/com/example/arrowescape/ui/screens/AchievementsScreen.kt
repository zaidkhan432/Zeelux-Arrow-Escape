package com.example.arrowescape.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arrowescape.engine.LevelMilestone
import com.example.arrowescape.engine.PraiseTier
import com.example.arrowescape.ui.components.OfficialBrandLogo
import com.example.arrowescape.ui.theme.DisplayFont
import com.example.arrowescape.ui.theme.EscapeColors
import com.example.arrowescape.ui.theme.MonoFont
import com.example.arrowescape.viewmodel.EscapeUiState

@Composable
fun AchievementsScreen(
    state: EscapeUiState,
    onBack: () -> Unit,
) {
    val prog = state.progress
    val completed = prog.completedCount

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
                    .testTag("achievements_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = EscapeColors.InkNavy)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Achievements",
                fontFamily = DisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = EscapeColors.InkNavy,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(bottom = 24.dp),
            ) {
                // Header card with Official Brand Logo
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = EscapeColors.InkNavy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp),
                    ) {
                        OfficialBrandLogo(size = 56.dp, cornerRadius = 14.dp, elevation = 0.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ZEELUX ARROW ESCAPE",
                                fontFamily = DisplayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White,
                            )
                            Text(
                                text = "${prog.unlockedMilestones.size}/${LevelMilestone.entries.size} milestones • ${prog.completedCount}/500 levels",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        }
                    }
                }

                // Quick stat row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AchStatCard("${prog.totalEscapedArrows}", "Escaped", Modifier.weight(1f))
                    AchStatCard("${prog.bestStreak}x", "Best Streak", Modifier.weight(1f))
                    AchStatCard("${prog.hintsRemaining}", "Hints", Modifier.weight(1f))
                }

                Text(
                    text = "LEVEL MILESTONES",
                    style = MaterialTheme.typography.labelMedium,
                    color = EscapeColors.InkMuted,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                )

                LevelMilestone.entries.forEach { milestone ->
                    val unlocked = milestone.requiredLevels in prog.unlockedMilestones || completed >= milestone.requiredLevels
                    val ratio = (completed.toFloat() / milestone.requiredLevels).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (unlocked) EscapeColors.SuccessEmeraldSoft.copy(alpha = 0.45f) else EscapeColors.SoftSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (unlocked) EscapeColors.SuccessEmerald.copy(alpha = 0.55f) else EscapeColors.LineDivider,
                                RoundedCornerShape(18.dp),
                            ),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (unlocked) EscapeColors.SuccessEmerald else EscapeColors.LineDivider),
                                ) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                                        contentDescription = milestone.title,
                                        tint = if (unlocked) Color.White else EscapeColors.InkSoft,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = milestone.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EscapeColors.InkNavy,
                                    )
                                    Text(
                                        text = "${minOf(completed, milestone.requiredLevels)} / ${milestone.requiredLevels} levels",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EscapeColors.InkSoft,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(EscapeColors.PureWhite)
                                        .border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = EscapeColors.StarGold,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "+${milestone.rewardHints}",
                                        fontFamily = MonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = EscapeColors.InkNavy,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = if (unlocked) EscapeColors.SuccessEmerald else EscapeColors.InkNavy,
                                trackColor = EscapeColors.LineDivider,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                            )
                        }
                    }
                }

                Text(
                    text = "STREAK PRAISE TIERS",
                    style = MaterialTheme.typography.labelMedium,
                    color = EscapeColors.InkMuted,
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EscapeColors.SoftSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        PraiseTier.entries.forEach { tier ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = tier.headline,
                                    fontFamily = DisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = EscapeColors.InkNavy,
                                )
                                Text(
                                    text = tier.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EscapeColors.InkMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchStatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EscapeColors.SoftSurface,
        modifier = modifier.border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(16.dp)),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp),
        ) {
            Text(value, fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = EscapeColors.InkNavy)
            Text(label, style = MaterialTheme.typography.labelSmall, color = EscapeColors.InkMuted)
        }
    }
}
