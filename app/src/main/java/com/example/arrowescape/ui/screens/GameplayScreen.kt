package com.example.arrowescape.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arrowescape.engine.BackgroundPreset
import com.example.arrowescape.engine.LevelCatalog
import com.example.arrowescape.ui.components.CanvasViewport
import com.example.arrowescape.ui.components.CompletionStarsEmblem
import com.example.arrowescape.ui.components.ConfettiBurstLayer
import com.example.arrowescape.ui.components.EscapePraiseOverlay
import com.example.arrowescape.ui.components.HeartsIndicatorRow
import com.example.arrowescape.ui.components.MAX_ZOOM
import com.example.arrowescape.ui.components.MIN_ZOOM
import com.example.arrowescape.ui.components.OfficialBrandLogo
import com.example.arrowescape.ui.components.WindingArrowCanvas
import com.example.arrowescape.ui.theme.DisplayFont
import com.example.arrowescape.ui.theme.EscapeColors
import com.example.arrowescape.ui.theme.MonoFont
import com.example.arrowescape.viewmodel.CompletionSummary
import com.example.arrowescape.viewmodel.EscapeUiState
import com.example.arrowescape.viewmodel.GameOverlay
import java.io.File

@Composable
fun GameplayScreen(
    state: EscapeUiState,
    onBack: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHint: () -> Unit,
    onNextLevel: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onGoMenu: () -> Unit,
    onArrowPressDown: (Int) -> Unit,
    onArrowPressCancel: () -> Unit,
    onArrowTap: (Int) -> Unit,
) {
    var viewport by remember { mutableStateOf(CanvasViewport()) }

    LaunchedEffect(state.spec.levelNumber, state.isLoading) {
        if (state.isLoading) viewport = CanvasViewport()
    }

    val preset = state.progress.settings.backgroundPreset
    val customPath = state.progress.settings.customBgPath
    val customBitmap = remember(customPath, state.customBgVersion, preset) {
        if (preset == BackgroundPreset.CUSTOM_IMAGE && !customPath.isNullOrBlank()) {
            val file = File(customPath)
            if (file.exists()) {
                runCatching { BitmapFactory.decodeFile(customPath)?.asImageBitmap() }.getOrNull()
            } else {
                null
            }
        } else {
            null
        }
    }

    val isDarkBg = state.effectiveBgIsDark && (preset != BackgroundPreset.CUSTOM_IMAGE || customBitmap != null)
    val baseBgColor = remember(preset) { Color(preset.bgHex) }
    val hudInk = if (isDarkBg) Color(0xFFF8FAFC) else EscapeColors.InkNavy
    val hudMuted = if (isDarkBg) Color(0xFF94A3B8) else EscapeColors.InkMuted
    val toolBg = if (isDarkBg) Color(0xCC1E293B) else EscapeColors.SoftSurface.copy(alpha = 0.94f)
    val toolBorder = if (isDarkBg) Color(0xFF334155) else EscapeColors.LineDivider
    val accent = remember(state.spec.accentHex) { Color(state.spec.accentHex) }

    val animatedProgress by animateFloatAsState(
        targetValue = state.progressFraction,
        animationSpec = tween(220),
        label = "escape_prog",
    )

    // Root Box holds the FIXED background layer completely OUTSIDE WindingArrowCanvas zoom/pan transform
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseBgColor),
    ) {
        if (customBitmap != null && preset == BackgroundPreset.CUSTOM_IMAGE) {
            Image(
                bitmap = customBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle readability scrim so winding arrows pop crisply over any gallery photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDarkBg) Color(0x55000000) else Color(0x44FFFFFF)
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars),
        ) {
            // Minimalist top bar: Back + Level # | 3 centered Hearts | Remaining | Pause
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hud_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = hudInk)
                }

                Text(
                    text = if (state.spec.isDailyChallenge) "DAILY" else "LVL ${state.spec.levelNumber}",
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = hudInk,
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f),
                ) {
                    HeartsIndicatorRow(
                        heartsLeft = state.hearts,
                        maxHearts = 3,
                        pulseSeq = state.heartPulseSeq,
                        modifier = Modifier.testTag("hud_hearts_row"),
                    )
                }

                Text(
                    text = "${state.arrowsRemaining}",
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = hudMuted,
                )

                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hud_pause_button"),
                ) {
                    Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = hudInk)
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = accent,
                trackColor = (if (isDarkBg) Color(0xFF334155) else EscapeColors.LineDivider).copy(alpha = 0.72f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
            )

            // Full-space Winding Arrow Escape Board
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                if (state.isLoading) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OfficialBrandLogo(size = 76.dp, cornerRadius = 18.dp, elevation = 6.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        CircularProgressIndicator(color = hudInk, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (state.spec.isDailyChallenge) "Daily Challenge" else "Level ${state.spec.levelNumber} • ${state.spec.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = hudInk,
                        )
                        Text(
                            text = "${state.spec.silhouette.label} • ${state.spec.targetMinArrows}–${state.spec.targetMaxArrows} arrows",
                            style = MaterialTheme.typography.labelSmall,
                            color = hudMuted,
                        )
                    }
                } else {
                    WindingArrowCanvas(
                        cols = state.cols,
                        rows = state.rows,
                        maskCells = state.maskCells,
                        arrows = state.arrows,
                        animStates = state.animStates,
                        selectedArrowId = state.selectedArrowId,
                        hintArrowId = state.hintArrowId,
                        dottedTrails = state.dottedTrails,
                        particles = state.particles,
                        accentHex = state.spec.accentHex,
                        isDarkBackground = isDarkBg,
                        boardClockSec = state.boardClockSec,
                        viewport = viewport,
                        onViewportChange = { viewport = it },
                        onArrowPressDown = onArrowPressDown,
                        onArrowPressCancel = onArrowPressCancel,
                        onArrowTap = onArrowTap,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Praise / milestone achievement popup
                EscapePraiseOverlay(
                    event = state.praiseEvent,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                )

                // Clue / blocked-move explanation pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = !state.blockedClueText.isNullOrBlank() && state.praiseEvent == null,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    state.blockedClueText?.let { clue ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = EscapeColors.InkNavy.copy(alpha = 0.90f),
                            shadowElevation = 6.dp,
                        ) {
                            Text(
                                text = clue,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Bottom action dock: Hint (with count badge), Restart, Zoom -, Zoom +, Fit
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                BottomToolButton(
                    label = "Hint (${state.progress.hintsRemaining})",
                    icon = Icons.Rounded.Lightbulb,
                    enabled = state.arrowsRemaining > 0 && !state.isLoading,
                    bgColor = toolBg,
                    borderColor = toolBorder,
                    inkColor = hudInk,
                    mutedColor = hudMuted,
                    onClick = onHint,
                    tag = "action_hint_button",
                )
                BottomIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDesc = "Restart level",
                    enabled = !state.isLoading,
                    bgColor = toolBg,
                    borderColor = toolBorder,
                    inkColor = hudInk,
                    mutedColor = hudMuted,
                    onClick = onRestart,
                    tag = "action_restart_button",
                )
                BottomIconButton(
                    icon = Icons.Rounded.Remove,
                    contentDesc = "Zoom out",
                    enabled = viewport.zoom > MIN_ZOOM + 0.02f,
                    bgColor = toolBg,
                    borderColor = toolBorder,
                    inkColor = hudInk,
                    mutedColor = hudMuted,
                    onClick = {
                        val nz = (viewport.zoom - 0.5f).coerceIn(MIN_ZOOM, MAX_ZOOM)
                        viewport = if (nz <= 1.02f) CanvasViewport() else viewport.copy(zoom = nz)
                    },
                    tag = "action_zoom_out_button",
                )
                BottomIconButton(
                    icon = Icons.Rounded.Add,
                    contentDesc = "Zoom in",
                    enabled = viewport.zoom < MAX_ZOOM - 0.02f,
                    bgColor = toolBg,
                    borderColor = toolBorder,
                    inkColor = hudInk,
                    mutedColor = hudMuted,
                    onClick = {
                        val nz = (viewport.zoom + 0.5f).coerceIn(MIN_ZOOM, MAX_ZOOM)
                        viewport = viewport.copy(zoom = nz)
                    },
                    tag = "action_zoom_in_button",
                )
                if (viewport.isZoomed) {
                    BottomIconButton(
                        icon = Icons.Rounded.FitScreen,
                        contentDesc = "Fit board",
                        enabled = true,
                        bgColor = toolBg,
                        borderColor = toolBorder,
                        inkColor = hudInk,
                        mutedColor = hudMuted,
                        onClick = { viewport = CanvasViewport() },
                        tag = "action_fit_button",
                    )
                }
            }
        }

        // Confetti burst overlay
        ConfettiBurstLayer(burstId = state.confettiBurstId)

        // Pause Modal
        AnimatedVisibility(
            visible = state.overlay == GameOverlay.PAUSED,
            enter = fadeIn(tween(170)),
            exit = fadeOut(tween(140)),
        ) {
            PauseModal(
                levelNumber = state.spec.levelNumber,
                title = state.spec.title,
                onResume = onResume,
                onRestart = onRestart,
                onLevels = onOpenLevels,
                onAchievements = onOpenAchievements,
                onSettings = onOpenSettings,
                onMenu = onGoMenu,
            )
        }

        // Game Over Modal (0 hearts left)
        AnimatedVisibility(
            visible = state.overlay == GameOverlay.GAME_OVER,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220)),
            exit = fadeOut(tween(150)),
        ) {
            GameOverModal(
                levelNumber = state.spec.levelNumber,
                remaining = state.arrowsRemaining,
                onRetry = onRestart,
                onMainMenu = onGoMenu,
            )
        }

        // Level Completed Modal
        AnimatedVisibility(
            visible = state.overlay == GameOverlay.LEVEL_COMPLETE && state.completion != null,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.86f, animationSpec = tween(260)),
            exit = fadeOut(tween(150)),
        ) {
            state.completion?.let { summary ->
                LevelCompleteModal(
                    summary = summary,
                    onNextLevel = onNextLevel,
                    onReplay = onRestart,
                    onLevels = onOpenLevels,
                    onMenu = onGoMenu,
                )
            }
        }
    }
}

@Composable
private fun BottomToolButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    bgColor: Color,
    borderColor: Color,
    inkColor: Color,
    mutedColor: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) inkColor else mutedColor,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 13.sp,
            color = if (enabled) inkColor else mutedColor,
        )
    }
}

@Composable
private fun BottomIconButton(
    icon: ImageVector,
    contentDesc: String,
    enabled: Boolean,
    bgColor: Color,
    borderColor: Color,
    inkColor: Color,
    mutedColor: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (enabled) inkColor else mutedColor.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun PauseModal(
    levelNumber: Int,
    title: String,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onLevels: () -> Unit,
    onAchievements: () -> Unit,
    onSettings: () -> Unit,
    onMenu: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x660F172A))
            .padding(24.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = EscapeColors.PureWhite,
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text("Paused", fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = EscapeColors.InkNavy)
                Text("Level $levelNumber • $title", style = MaterialTheme.typography.bodyMedium, color = EscapeColors.InkMuted)
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = EscapeColors.InkNavy),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pause_resume_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resume")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRestart,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_restart_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restart")
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onLevels, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Rounded.GridView, contentDescription = "Levels", modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(onClick = onAchievements, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Achievements", modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(onClick = onSettings, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(onClick = onMenu, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Rounded.Home, contentDescription = "Main Menu", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GameOverModal(
    levelNumber: Int,
    remaining: Int,
    onRetry: () -> Unit,
    onMainMenu: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x770F172A))
            .padding(24.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = EscapeColors.PureWhite,
            shadowElevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(26.dp)) {
                HeartsIndicatorRow(heartsLeft = 0, maxHearts = 3)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "LEVEL FAILED",
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = EscapeColors.ErrorRed,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Level $levelNumber • $remaining arrows left",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EscapeColors.InkSoft,
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = EscapeColors.HeartRed),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("gameover_retry_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry Level", fontFamily = DisplayFont, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onMainMenu,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gameover_menu_button"),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Return to Menu", fontFamily = DisplayFont, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LevelCompleteModal(
    summary: CompletionSummary,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onLevels: () -> Unit,
    onMenu: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x770F172A))
            .padding(24.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = EscapeColors.PureWhite,
            shadowElevation = 22.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 390.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                CompletionStarsEmblem(stars = summary.stars)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "LEVEL COMPLETED!",
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp,
                    color = EscapeColors.InkNavy,
                )
                Text(
                    text = if (summary.isDailyChallenge) "Daily Challenge" else "Level ${summary.levelNumber} • ${summary.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EscapeColors.InkSoft,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text("+${summary.coinsEarned} COINS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                    }
                    if (summary.hintsEarned > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(EscapeColors.AccentIndigoSoft)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text("+${summary.hintsEarned} HINT${if (summary.hintsEarned == 1) "" else "S"}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EscapeColors.AccentIndigo)
                        }
                    }
                    if (summary.isNewBest) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(EscapeColors.SuccessEmeraldSoft)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text("BEST", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EscapeColors.SuccessEmerald)
                        }
                    }
                }
                if (summary.newMilestones.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Badge Unlocked: ${summary.newMilestones.joinToString { it.title }}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EscapeColors.StarGold,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EscapeColors.SoftSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                    ) {
                        SummaryStat("${summary.arrowsTotal}", "Cleared")
                        SummaryStat("${summary.mistakes}", "Mistakes")
                        SummaryStat("${summary.heartsLeft}/3", "Lives")
                        SummaryStat(formatSec(summary.elapsedSec), "Time")
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                if (summary.hasNextLevel) {
                    Button(
                        onClick = onNextLevel,
                        colors = ButtonDefaults.buttonColors(containerColor = EscapeColors.InkNavy),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("complete_next_button"),
                    ) {
                        Text("Next Level", fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = onLevels,
                        colors = ButtonDefaults.buttonColors(containerColor = EscapeColors.SuccessEmerald),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text("All ${LevelCatalog.TOTAL_LEVELS} Levels Completed!", fontFamily = DisplayFont, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onReplay, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Replay")
                    }
                    OutlinedButton(onClick = onMenu, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Menu")
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EscapeColors.InkNavy)
        Text(label, style = MaterialTheme.typography.labelSmall, color = EscapeColors.InkMuted)
    }
}

private fun formatSec(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)
