package com.example.arrowescape.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import com.example.arrowescape.engine.LevelCatalog
import com.example.arrowescape.ui.components.OfficialBrandLogo
import com.example.arrowescape.ui.theme.DisplayFont
import com.example.arrowescape.ui.theme.EscapeColors
import com.example.arrowescape.ui.theme.MonoFont
import com.example.arrowescape.viewmodel.EscapeUiState

@Composable
fun StatisticsScreen(
    state: EscapeUiState,
    onBack: () -> Unit,
) {
    val p = state.progress
    val avgTimeSec = if (p.completedCount > 0) p.totalPlayTimeSec / p.completedCount else 0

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
                    .testTag("statistics_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = EscapeColors.InkNavy)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Statistics",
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(bottom = 28.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = EscapeColors.InkNavy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OfficialBrandLogo(size = 52.dp, cornerRadius = 14.dp, elevation = 0.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ZEELUX ARROW ESCAPE",
                                    fontFamily = DisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                )
                                Text(
                                    text = "${p.completedCount} / ${LevelCatalog.TOTAL_LEVELS} levels completed",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.72f),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { (p.completedCount.toFloat() / LevelCatalog.TOTAL_LEVELS).coerceIn(0f, 1f) },
                            color = EscapeColors.HeartRed,
                            trackColor = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatGridTile("${p.totalEscapedArrows}", "Arrows Escaped", Modifier.weight(1f))
                    StatGridTile("${p.accuracyPercent}%", "Accuracy", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatGridTile("${p.totalStars} / ${LevelCatalog.TOTAL_LEVELS * 3}", "Total Stars", Modifier.weight(1f))
                    StatGridTile("${p.totalMistakes}", "Mistakes Made", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatGridTile("${p.bestStreak}x", "Best Streak", Modifier.weight(1f))
                    StatGridTile("${p.coins}", "Coins Balance", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatGridTile(formatDuration(p.totalPlayTimeSec), "Total Play Time", Modifier.weight(1f))
                    StatGridTile(formatDuration(avgTimeSec), "Avg / Level", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatGridTile("${p.dailyCompletedCount}", "Daily Challenges", Modifier.weight(1f))
                    StatGridTile("${p.hintsRemaining}", "Hints Available", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatGridTile(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EscapeColors.SoftSurface,
        modifier = modifier.border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(18.dp)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = value,
                fontFamily = MonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = EscapeColors.InkNavy,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = EscapeColors.InkMuted,
            )
        }
    }
}

private fun formatDuration(sec: Int): String {
    if (sec < 60) return "${sec}s"
    val m = sec / 60
    val s = sec % 60
    if (m < 60) return "${m}m ${s}s"
    val h = m / 60
    return "${h}h ${m % 60}m"
}
