package com.example.arrowescape.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arrowescape.engine.LevelCatalog
import com.example.arrowescape.engine.LevelMilestone
import com.example.arrowescape.ui.components.HeartsIndicatorRow
import com.example.arrowescape.ui.components.OfficialBrandLogo
import com.example.arrowescape.ui.theme.DisplayFont
import com.example.arrowescape.ui.theme.EscapeColors
import com.example.arrowescape.ui.theme.MonoFont
import com.example.arrowescape.viewmodel.EscapeUiState

@Composable
fun MainMenuScreen(
    state: EscapeUiState,
    onPlayContinue: () -> Unit,
    onStartDaily: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val prog = state.progress
    val nextNum = prog.highestUnlockedLevel.coerceIn(1, LevelCatalog.TOTAL_LEVELS)
    val nextSpec = LevelCatalog.getSpec(nextNum)
    val started = prog.completedCount > 0 || prog.totalEscapedArrows > 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EscapeColors.PureWhite),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val faint = EscapeColors.InkNavy.copy(alpha = 0.055f)

            val p1 = Path().apply {
                moveTo(w * 0.08f, h * 0.14f)
                lineTo(w * 0.34f, h * 0.14f)
                lineTo(w * 0.34f, h * 0.06f)
                lineTo(w * 0.72f, h * 0.06f)
            }
            val p2 = Path().apply {
                moveTo(w * 0.92f, h * 0.18f)
                lineTo(w * 0.92f, h * 0.30f)
                lineTo(w * 0.74f, h * 0.30f)
            }
            val p3 = Path().apply {
                moveTo(w * 0.10f, h * 0.84f)
                lineTo(w * 0.10f, h * 0.92f)
                lineTo(w * 0.42f, h * 0.92f)
                lineTo(w * 0.42f, h * 0.86f)
            }
            val p4 = Path().apply {
                moveTo(w * 0.88f, h * 0.78f)
                lineTo(w * 0.68f, h * 0.78f)
                lineTo(w * 0.68f, h * 0.91f)
            }
            drawPath(p1, faint, style = stroke)
            drawPath(p2, faint, style = stroke)
            drawPath(p3, faint, style = stroke)
            drawPath(p4, faint, style = stroke)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 480.dp)
                .align(Alignment.Center),
        ) {
            // Top coin pill
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(EscapeColors.SoftSurface)
                        .border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = "Coins",
                        tint = EscapeColors.StarGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${prog.coins}",
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EscapeColors.InkNavy,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            OfficialBrandLogo(size = 88.dp, cornerRadius = 22.dp, elevation = 8.dp)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "ZEELUX ARROW ESCAPE",
                fontFamily = DisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                letterSpacing = 0.6.sp,
                color = EscapeColors.InkNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            HeartsIndicatorRow(heartsLeft = 3, maxHearts = 3)

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Play / Continue card
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = EscapeColors.InkNavy,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (started) "CONTINUE • LEVEL $nextNum" else "LEVEL 1 • BEGIN",
                        fontFamily = MonoFont,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = nextSpec.title,
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        color = Color.White,
                    )
                    Text(
                        text = "${nextSpec.silhouette.label} • ${nextSpec.targetMinArrows}–${nextSpec.targetMaxArrows} arrows • ${nextSpec.tierLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onPlayContinue,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EscapeColors.HeartRed,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("menu_play_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (started) "Continue" else "Play",
                            fontFamily = DisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Daily Challenge card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (state.dailyCompletedToday) EscapeColors.SuccessEmeraldSoft.copy(alpha = 0.55f) else EscapeColors.AccentIndigoSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (state.dailyCompletedToday) EscapeColors.SuccessEmerald.copy(alpha = 0.5f) else EscapeColors.AccentIndigo.copy(alpha = 0.25f),
                        RoundedCornerShape(20.dp),
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onStartDaily)
                    .testTag("menu_daily_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Icon(
                        imageVector = if (state.dailyCompletedToday) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarToday,
                        contentDescription = "Daily Challenge",
                        tint = if (state.dailyCompletedToday) EscapeColors.SuccessEmerald else EscapeColors.AccentIndigo,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Challenge",
                            fontFamily = DisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = EscapeColors.InkNavy,
                        )
                        Text(
                            text = if (state.dailyCompletedToday) "Completed today — replay for practice" else "Fresh 200–280 arrow puzzle • +120 coins & +2 hints",
                            style = MaterialTheme.typography.labelSmall,
                            color = EscapeColors.InkSoft,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MenuTile(
                    title = "Levels",
                    subtitle = "${prog.completedCount}/${LevelCatalog.TOTAL_LEVELS}",
                    icon = Icons.Rounded.GridView,
                    onClick = onOpenLevels,
                    modifier = Modifier.weight(1f).testTag("menu_levels_button"),
                )
                MenuTile(
                    title = "Achievements",
                    subtitle = "${prog.unlockedMilestones.size}/${LevelMilestone.entries.size}",
                    icon = Icons.Rounded.EmojiEvents,
                    onClick = onOpenAchievements,
                    modifier = Modifier.weight(1f).testTag("menu_achievements_button"),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MenuTile(
                    title = "Statistics",
                    subtitle = "${prog.accuracyPercent}% accuracy",
                    icon = Icons.Rounded.BarChart,
                    onClick = onOpenStatistics,
                    modifier = Modifier.weight(1f).testTag("menu_statistics_button"),
                )
                MenuTile(
                    title = "Settings",
                    subtitle = "Audio & Themes",
                    icon = Icons.Rounded.Settings,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f).testTag("menu_settings_button"),
                )
            }
        }
    }
}

@Composable
private fun MenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EscapeColors.PureWhite,
        shadowElevation = 2.dp,
        modifier = modifier
            .border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Icon(icon, contentDescription = title, tint = EscapeColors.InkNavy, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = EscapeColors.InkNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = EscapeColors.InkMuted,
                    maxLines = 1,
                )
            }
        }
    }
}
