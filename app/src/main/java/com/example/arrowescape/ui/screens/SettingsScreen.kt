package com.example.arrowescape.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arrowescape.data.EscapeAudioSettings
import com.example.arrowescape.engine.BackgroundPreset
import com.example.arrowescape.engine.LevelCatalog
import com.example.arrowescape.ui.components.OfficialBrandLogo
import com.example.arrowescape.ui.theme.DisplayFont
import com.example.arrowescape.ui.theme.EscapeColors
import com.example.arrowescape.ui.theme.MonoFont
import com.example.arrowescape.viewmodel.EscapeUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: EscapeUiState,
    onUpdateSettings: ((EscapeAudioSettings) -> EscapeAudioSettings) -> Unit,
    onSelectBackgroundPreset: (BackgroundPreset) -> Unit,
    onPickCustomBackground: (Uri) -> Unit,
    onTestAudio: () -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
) {
    val s = state.progress.settings
    var showReset by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for custom fixed gameplay background
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) onPickCustomBackground(uri)
    }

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
                    .testTag("settings_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = EscapeColors.InkNavy)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text("Settings", fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = EscapeColors.InkNavy)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(bottom = 28.dp),
            ) {
                // Fixed Background & Unlockable Themes (Settings ONLY)
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                ) {
                    Text("THEMES & BACKGROUND", style = MaterialTheme.typography.labelMedium, color = EscapeColors.InkMuted)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = "Coins", tint = EscapeColors.StarGold, modifier = Modifier.size(15.dp))
                        Text("${state.progress.coins}", fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EscapeColors.InkNavy)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EscapeColors.SoftSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(20.dp)),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Fixed to screen — stays still while zooming or panning. Unlock themes with coins or cleared levels.",
                            style = MaterialTheme.typography.labelSmall,
                            color = EscapeColors.InkSoft,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val colorPresets = remember {
                            BackgroundPreset.entries.filter { it != BackgroundPreset.CUSTOM_IMAGE }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            colorPresets.forEach { preset ->
                                val unlocked = preset.isUnlocked(state.progress.unlockedThemes, state.progress.completedCount)
                                val selected = s.backgroundPreset == preset
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (unlocked) EscapeColors.PureWhite else EscapeColors.SoftSurface)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) EscapeColors.InkNavy else EscapeColors.LineDivider,
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .clickable { onSelectBackgroundPreset(preset) }
                                        .padding(horizontal = 12.dp)
                                        .testTag("bg_preset_${preset.name.lowercase()}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.bgHex))
                                            .border(1.dp, Color(0x33000000), CircleShape),
                                    ) {
                                        when {
                                            selected -> Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = if (preset.isDark) Color.White else EscapeColors.InkNavy,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            !unlocked -> Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Locked",
                                                tint = if (preset.isDark) Color.White else EscapeColors.InkSoft,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (unlocked) EscapeColors.InkNavy else EscapeColors.InkSoft,
                                        )
                                        if (!unlocked) {
                                            Text(
                                                text = "${preset.coinCost} coins • or Lvl ${preset.unlockAtLevels}",
                                                fontSize = 10.sp,
                                                color = EscapeColors.InkMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_pick_gallery_bg_button"),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (s.backgroundPreset == BackgroundPreset.CUSTOM_IMAGE && !s.customBgPath.isNullOrBlank())
                                    "Change Gallery Background"
                                else
                                    "Choose Gallery Image"
                            )
                        }
                    }
                }

                // Audio section
                Text("AUDIO", style = MaterialTheme.typography.labelMedium, color = EscapeColors.InkMuted, modifier = Modifier.padding(start = 6.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EscapeColors.SoftSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(20.dp)),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        ToggleRow(
                            icon = Icons.Rounded.MusicNote,
                            title = "Background Music",
                            subtitle = "Separate menu, gameplay & victory tracks",
                            checked = s.musicEnabled,
                            onChange = { on -> onUpdateSettings { it.copy(musicEnabled = on) } },
                            tag = "settings_music_toggle",
                        )
                        if (s.musicEnabled) {
                            VolumeRow("Music", s.musicVolume, { v -> onUpdateSettings { it.copy(musicVolume = v) } }, "settings_music_slider")
                        }
                        HorizontalDivider(color = EscapeColors.LineDivider, modifier = Modifier.padding(vertical = 12.dp))
                        ToggleRow(
                            icon = Icons.Rounded.VolumeUp,
                            title = "Sound Effects",
                            subtitle = "Select, snake swoosh, escape, blocked, hint & win",
                            checked = s.sfxEnabled,
                            onChange = { on -> onUpdateSettings { it.copy(sfxEnabled = on) } },
                            tag = "settings_sfx_toggle",
                        )
                        if (s.sfxEnabled) {
                            VolumeRow("SFX", s.sfxVolume, { v -> onUpdateSettings { it.copy(sfxVolume = v) } }, "settings_sfx_slider")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onTestAudio,
                            enabled = s.sfxEnabled && s.sfxVolume > 0.01f,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_test_audio_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Preview Sound Effects")
                        }
                    }
                }

                // Controls & Data
                Text("CONTROLS & DATA", style = MaterialTheme.typography.labelMedium, color = EscapeColors.InkMuted, modifier = Modifier.padding(start = 6.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EscapeColors.SoftSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(20.dp)),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        ToggleRow(
                            icon = Icons.Rounded.Grain,
                            title = "Dotted Exit Trail",
                            subtitle = "Show fading dots along escaped arrow paths",
                            checked = s.dottedTrailEnabled,
                            onChange = { on -> onUpdateSettings { it.copy(dottedTrailEnabled = on) } },
                            tag = "settings_trail_toggle",
                        )
                        HorizontalDivider(color = EscapeColors.LineDivider, modifier = Modifier.padding(vertical = 12.dp))
                        ToggleRow(
                            icon = Icons.Rounded.Vibration,
                            title = "Haptic Feedback",
                            subtitle = "Subtle vibration on taps & heart loss",
                            checked = s.vibrationEnabled,
                            onChange = { on -> onUpdateSettings { it.copy(vibrationEnabled = on) } },
                            tag = "settings_haptics_toggle",
                        )
                        HorizontalDivider(color = EscapeColors.LineDivider, modifier = Modifier.padding(vertical = 12.dp))
                        OutlinedButton(
                            onClick = { showReset = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EscapeColors.ErrorRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_reset_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Level Progress")
                        }
                    }
                }

                // About section with Official Logo
                Text("ABOUT", style = MaterialTheme.typography.labelMedium, color = EscapeColors.InkMuted, modifier = Modifier.padding(start = 6.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EscapeColors.SoftSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EscapeColors.LineDivider, RoundedCornerShape(20.dp)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp),
                    ) {
                        OfficialBrandLogo(size = 58.dp, cornerRadius = 15.dp, elevation = 4.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "ZEELUX ARROW ESCAPE",
                                fontFamily = DisplayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = EscapeColors.InkNavy,
                            )
                            Text(
                                text = "${LevelCatalog.TOTAL_LEVELS} handcrafted winding-arrow escape puzzles across 11 difficulty tiers.",
                                style = MaterialTheme.typography.labelSmall,
                                color = EscapeColors.InkSoft,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            containerColor = EscapeColors.PureWhite,
            title = { Text("Reset progress?", fontFamily = DisplayFont, fontWeight = FontWeight.Bold, color = EscapeColors.InkNavy) },
            text = { Text("Completed levels, milestones, and stars will reset on this device. Audio and background preferences stay saved.") },
            confirmButton = {
                Button(
                    onClick = {
                        showReset = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EscapeColors.ErrorRed),
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) { Text("Cancel", color = EscapeColors.InkSoft) }
            },
        )
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, tint = EscapeColors.InkNavy, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = EscapeColors.InkNavy)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = EscapeColors.InkMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EscapeColors.InkNavy),
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun VolumeRow(label: String, value: Float, onChange: (Float) -> Unit, tag: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 34.dp, top = 4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = EscapeColors.InkSoft, modifier = Modifier.width(52.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            colors = SliderDefaults.colors(thumbColor = EscapeColors.InkNavy, activeTrackColor = EscapeColors.InkNavy),
            modifier = Modifier
                .weight(1f)
                .testTag(tag),
        )
        Text("${(value * 100).roundToInt()}%", fontFamily = MonoFont, fontSize = 12.sp, color = EscapeColors.InkMuted, modifier = Modifier.width(38.dp))
    }
}
