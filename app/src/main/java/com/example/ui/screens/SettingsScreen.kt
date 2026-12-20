package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EmulatorSettings
import com.example.data.model.GraphicsBackend
import com.example.data.model.PostShader
import com.example.data.model.PspModel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalPpssppTheme
import com.example.ui.theme.PpssppThemePreset
import com.example.ui.theme.StatusBad
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: EmulatorSettings,
    onUpdateSettings: ((EmulatorSettings) -> EmulatorSettings) -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onResetDefaults: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalPpssppTheme.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = TextPrimary)
            }
            Text(
                text = "PPSSPP Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Theme & UI
            item {
                SettingsSection(icon = Icons.Filled.Palette, title = "UI Theme & Atmosphere") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PpssppThemePreset.entries.forEach { preset ->
                            val selected = preset.id == settings.themeId
                            Surface(
                                onClick = { onUpdateSettings { it.copy(themeId = preset.id) } },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) preset.accent.copy(alpha = 0.22f) else GlassSurface,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) Color.White else GlassBorder
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("theme_${preset.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(preset.accent)
                                            .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preset.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    }
                                    if (selected) {
                                        Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = preset.accentBright, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        SettingSwitchRow(
                            title = "Animated Silk Wave Background",
                            subtitle = "Disable to reduce GPU usage on idle",
                            checked = settings.animateBackground,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(animateBackground = v) } }
                        )
                    }
                }
            }

            // Graphics
            item {
                SettingsSection(icon = Icons.Filled.Tv, title = "Graphics") {
                    Text("Backend", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsBackend.entries.forEach { b ->
                            FilterChip(
                                selected = settings.backend == b,
                                onClick = { onUpdateSettings { it.copy(backend = b) } },
                                label = { Text(b.label) },
                                colors = settingChipColors(palette.accent)
                            )
                        }
                    }

                    Text(
                        text = "Rendering Resolution: ${settings.renderingResolution}x PSP (${480 * settings.renderingResolution}×${272 * settings.renderingResolution})",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Slider(
                        value = settings.renderingResolution.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(renderingResolution = v.toInt().coerceIn(1, 5)) } },
                        valueRange = 1f..5f,
                        steps = 3,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                    )

                    Text(
                        text = "Frame Skipping: ${if (settings.frameSkipping == 0) "Off" else "${settings.frameSkipping} frames"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Slider(
                        value = settings.frameSkipping.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(frameSkipping = v.toInt().coerceIn(0, 4)) } },
                        valueRange = 0f..4f,
                        steps = 3,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                    )

                    Text("Post-Processing Shader", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PostShader.OFF, PostShader.CRT_SCANLINE, PostShader.VIGNETTE, PostShader.FXAA).forEach { sh ->
                            FilterChip(
                                selected = settings.postShader == sh,
                                onClick = { onUpdateSettings { it.copy(postShader = sh) } },
                                label = { Text(sh.label.substringBefore(' '), maxLines = 1) },
                                colors = settingChipColors(palette.accent)
                            )
                        }
                    }

                    SettingSwitchRow(
                        title = "Auto Frameskip",
                        subtitle = "Keep audio speed steady on heavy scenes",
                        checked = settings.autoFrameSkip,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoFrameSkip = v) } }
                    )
                    SettingSwitchRow(
                        title = "Show FPS & Speed Counter",
                        subtitle = "Displays live FPS, speed %, and resolution",
                        checked = settings.showFpsCounter,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showFpsCounter = v) } }
                    )
                }
            }

            // Audio
            item {
                SettingsSection(icon = Icons.Filled.GraphicEq, title = "Audio") {
                    SettingSwitchRow(
                        title = "Enable Sound Effects",
                        subtitle = "Synthesized console ticks & arcade audio",
                        checked = settings.soundEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
                    )
                    Text(
                        text = "Master Volume: ${(settings.masterVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Slider(
                        value = settings.masterVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } },
                        enabled = settings.soundEnabled,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                    )
                    Text("Audio Latency", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(16, 24, 48).forEach { ms ->
                            FilterChip(
                                selected = settings.audioLatencyMs == ms,
                                onClick = { onUpdateSettings { it.copy(audioLatencyMs = ms) } },
                                label = { Text("${ms} ms") },
                                colors = settingChipColors(palette.accent)
                            )
                        }
                    }
                }
            }

            // Controls
            item {
                SettingsSection(icon = Icons.Filled.TouchApp, title = "Controls") {
                    SettingSwitchRow(
                        title = "On-Screen Touch Controls",
                        subtitle = "Show virtual PSP gamepad during play",
                        checked = settings.showTouchControls,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showTouchControls = v) } }
                    )
                    SettingSwitchRow(
                        title = "Show Analog Stick Nub",
                        subtitle = "Toggle draggable thumbstick below D-pad",
                        checked = settings.showAnalogStick,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showAnalogStick = v) } }
                    )
                    SettingSwitchRow(
                        title = "Haptic Vibration Feedback",
                        subtitle = "Subtle vibration pulse on button press",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedback = v) } }
                    )
                    Text(
                        text = "Button Opacity: ${(settings.touchOpacity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Slider(
                        value = settings.touchOpacity,
                        onValueChange = { v -> onUpdateSettings { it.copy(touchOpacity = v) } },
                        valueRange = 0.25f..1f,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                    )
                    Text(
                        text = "Button Scale: ${(settings.touchScale * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Slider(
                        value = settings.touchScale,
                        onValueChange = { v -> onUpdateSettings { it.copy(touchScale = v) } },
                        valueRange = 0.8f..1.25f,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                    )
                    Button(
                        onClick = onOpenLayoutEditor,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041428)),
                        modifier = Modifier.fillMaxWidth().testTag("edit_layout_button")
                    ) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_edit_layout), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // System
            item {
                SettingsSection(icon = Icons.Filled.Memory, title = "System") {
                    Text("PSP Model", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PspModel.entries.forEach { m ->
                            FilterChip(
                                selected = settings.pspModel == m,
                                onClick = { onUpdateSettings { it.copy(pspModel = m) } },
                                label = { Text(m.label.substringBefore(' ')) },
                                colors = settingChipColors(palette.accent)
                            )
                        }
                    }

                    Text("Emulated CPU Clock", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(222, 333, 444, 600).forEach { mhz ->
                            FilterChip(
                                selected = settings.cpuClockMhz == mhz,
                                onClick = { onUpdateSettings { it.copy(cpuClockMhz = mhz) } },
                                label = { Text("$mhz MHz") },
                                colors = settingChipColors(palette.accent)
                            )
                        }
                    }

                    SettingSwitchRow(
                        title = "Fast Memory (Unstable)",
                        subtitle = "Skip strict memory bounds checks",
                        checked = settings.fastMemory,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(fastMemory = v) } }
                    )
                    SettingSwitchRow(
                        title = "Auto-Save Slot 1 on Exit",
                        subtitle = "Automatically snapshot progress when exiting a game",
                        checked = settings.autoSaveOnExit,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoSaveOnExit = v) } }
                    )

                    Spacer(Modifier.height(4.dp))
                    Surface(
                        onClick = onResetDefaults,
                        shape = RoundedCornerShape(10.dp),
                        color = StatusBad.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, StatusBad.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("reset_defaults_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = StatusBad, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Restore Default PPSSPP Settings", style = MaterialTheme.typography.labelLarge, color = StatusBad)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalPpssppTheme.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x70061A33),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(20.dp))
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalPpssppTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF041428),
                checkedTrackColor = palette.accent
            )
        )
    }
}

@Composable
private fun settingChipColors(accent: Color) = FilterChipDefaults.filterChipColors(
    selectedContainerColor = accent.copy(alpha = 0.28f),
    selectedLabelColor = Color.White,
    containerColor = GlassSurface,
    labelColor = TextSecondary
)
