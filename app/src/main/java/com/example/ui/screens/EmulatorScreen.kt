package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ConsoleFeedback
import com.example.data.model.ControlLayoutConfig
import com.example.data.model.EmulatorSettings
import com.example.data.model.GameEntry
import com.example.data.model.HomebrewType
import com.example.data.model.PostShader
import com.example.data.model.SaveStateSlot
import com.example.data.parser.PspRomParser
import com.example.ui.emulator.CircuitSerpentEngine
import com.example.ui.emulator.HomebrewEngine
import com.example.ui.emulator.PpssppGamepadOverlay
import com.example.ui.emulator.PspInputState
import com.example.ui.emulator.StarfieldDriftEngine
import com.example.ui.emulator.VectorBreakoutEngine
import com.example.ui.emulator.VoxelCubeBenchEngine
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalPpssppTheme
import com.example.ui.theme.StatusGood
import com.example.ui.theme.StatusWarn
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EmulatorScreen(
    game: GameEntry,
    settings: EmulatorSettings,
    layout: ControlLayoutConfig,
    saveStates: List<SaveStateSlot>,
    feedback: ConsoleFeedback,
    onSaveState: (slot: Int, json: String, score: Int, level: Int, label: String) -> Unit,
    onRecordSession: (deltaSeconds: Long, score: Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onExit: () -> Unit
) {
    val palette = LocalPpssppTheme.current
    val homebrewType = remember(game.homebrewId) { HomebrewType.fromId(game.homebrewId) }

    if (homebrewType == null) {
        // Real SAF ISO/CSO/PBP/ELF Binary Inspector & Header Preview Screen
        ImportedDiscInspectorScreen(
            game = game,
            settings = settings,
            onBack = onExit,
            onOpenSettings = onOpenSettings
        )
        return
    }

    val engine: HomebrewEngine = remember(game.id, homebrewType) {
        when (homebrewType) {
            HomebrewType.VECTOR_BREAKOUT -> VectorBreakoutEngine()
            HomebrewType.STARFIELD_DRIFT -> StarfieldDriftEngine()
            HomebrewType.VOXEL_CUBE -> VoxelCubeBenchEngine()
            HomebrewType.RETRO_SNAKE -> CircuitSerpentEngine()
        }
    }

    var input by remember { mutableStateOf(PspInputState()) }
    var isPaused by remember { mutableStateOf(false) }
    var fastForward by remember { mutableStateOf(false) }
    var frameTick by remember { mutableIntStateOf(0) }
    var fps by remember { mutableFloatStateOf(60f) }
    var toastText by remember { mutableStateOf<String?>(null) }
    var startTimeMs by remember { mutableStateOf(System.currentTimeMillis()) }

    val effectiveBackend = game.customBackend ?: settings.backend.id
    val effectiveRes = game.customResolution ?: settings.renderingResolution
    val effectiveShader = PostShader.fromId(game.customShader ?: settings.postShader.id)

    BackHandler {
        isPaused = !isPaused
    }

    DisposableEffect(game.id) {
        startTimeMs = System.currentTimeMillis()
        onDispose {
            val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).coerceAtLeast(1L)
            onRecordSession(elapsedSec, engine.score)
            if (settings.autoSaveOnExit) {
                onSaveState(1, engine.serializeState(), engine.score, engine.level, "Auto Save")
            }
        }
    }

    // 60 FPS game loop
    LaunchedEffect(isPaused, fastForward, engine) {
        var lastNanos = 0L
        var accTime = 0f
        var accFrames = 0
        while (!isPaused) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val rawDt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                val stepDt = rawDt * (if (fastForward) 2f else 1f)
                engine.step(stepDt, input) { freq ->
                    feedback.playTone(settings.soundEnabled, settings.masterVolume, freq, 42)
                }
                if (input.start) {
                    isPaused = true
                    input = input.copy(start = false)
                }
                accTime += rawDt
                accFrames++
                if (accTime >= 0.45f) {
                    fps = (accFrames / accTime).coerceIn(1f, 120f)
                    accTime = 0f
                    accFrames = 0
                }
                frameTick++
            }
        }
    }

    LaunchedEffect(toastText) {
        if (toastText != null) {
            kotlinx.coroutines.delay(1800L)
            toastText = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF02060F))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Centered 16:9 PSP Display Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .align(Alignment.Center)
                .clip(RoundedCornerShape(8.dp))
                .border(1.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Force redraw on each frameTick
                val _tick = frameTick
                engine.draw(this, palette.accent, palette.goldHighlight)

                // Post-processing shader overlay
                when (effectiveShader) {
                    PostShader.CRT_SCANLINE -> {
                        var y = 0f
                        while (y < size.height) {
                            drawLine(Color.Black.copy(alpha = 0.22f), Offset(0f, y), Offset(size.width, y), 1.5f)
                            y += 4f
                        }
                    }
                    PostShader.VIGNETTE -> {
                        var x = 0f
                        while (x < size.width) {
                            drawLine(Color.Black.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), 1f)
                            x += 5f
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(Color.Black.copy(alpha = 0.14f), Offset(0f, y), Offset(size.width, y), 1f)
                            y += 5f
                        }
                    }
                    else -> Unit
                }
            }

            // In-viewport HUD strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x66000000))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SCORE ${engine.score}  •  ${engine.statusLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (settings.showFpsCounter) {
                    val speedPct = if (fastForward) 200 else ((fps / 60f) * 100f).toInt().coerceIn(50, 100)
                    Text(
                        text = "${fps.toInt()} FPS • ${speedPct}% • ${effectiveRes}x ${effectiveBackend.uppercase(Locale.ROOT).take(2)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (fastForward) palette.goldHighlight else StatusGood
                    )
                }
            }

            // Brief toast inside viewport for Save/Load confirmations
            AnimatedVisibility(
                visible = toastText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xCC041428),
                    border = BorderStroke(1.dp, palette.accent)
                ) {
                    Text(
                        text = toastText.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Virtual PPSSPP Gamepad Overlay
        if (settings.showTouchControls) {
            PpssppGamepadOverlay(
                input = input,
                layout = layout,
                opacity = settings.touchOpacity,
                scale = settings.touchScale,
                showAnalog = settings.showAnalogStick,
                fastForward = fastForward,
                onInputChange = { transform -> input = transform(input) },
                onToggleFastForward = {
                    fastForward = !fastForward
                    feedback.tapHaptic(settings.hapticFeedback)
                },
                onPause = {
                    isPaused = true
                    feedback.tapHaptic(settings.hapticFeedback)
                },
                onHaptic = { feedback.tapHaptic(settings.hapticFeedback) }
            )
        } else {
            IconButton(
                onClick = { isPaused = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .testTag("btn_pause_menu")
            ) {
                Text("MENU", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }

        // Iconic PPSSPP Pause Menu Overlay
        AnimatedVisibility(
            visible = isPaused,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PauseMenuOverlay(
                game = game,
                score = engine.score,
                level = engine.level,
                saveStates = saveStates,
                onResume = { isPaused = false },
                onReset = {
                    engine.reset()
                    isPaused = false
                    toastText = "Reset completed"
                },
                onSaveSlot = { slot ->
                    onSaveState(slot, engine.serializeState(), engine.score, engine.level, engine.statusLabel)
                    toastText = "Saved Slot $slot"
                    isPaused = false
                },
                onLoadSlot = { slotData ->
                    if (engine.restoreState(slotData.stateJson)) {
                        toastText = "Loaded Slot ${slotData.slotNumber}"
                        frameTick++
                    } else {
                        toastText = "State data invalid"
                    }
                    isPaused = false
                },
                onEditLayout = {
                    isPaused = false
                    onOpenLayoutEditor()
                },
                onOpenSettings = {
                    isPaused = false
                    onOpenSettings()
                },
                onExit = onExit
            )
        }
    }
}

@Composable
private fun PauseMenuOverlay(
    game: GameEntry,
    score: Int,
    level: Int,
    saveStates: List<SaveStateSlot>,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (SaveStateSlot) -> Unit,
    onEditLayout: () -> Unit,
    onOpenSettings: () -> Unit,
    onExit: () -> Unit
) {
    val palette = LocalPpssppTheme.current
    var selectedSlot by remember { mutableIntStateOf(1) }
    val slotMap = remember(saveStates) { saveStates.associateBy { it.slotNumber } }
    val dateFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8041226))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xEE082245),
            border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${game.discId} • Score $score • Lv $level",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentBright
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.goldHighlight
                    ) {
                        Text(
                            text = "PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF041428),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Slot selector 1..5
                Text("State Slot", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..5).forEach { slot ->
                        val occupied = slotMap.containsKey(slot)
                        val active = slot == selectedSlot
                        Surface(
                            onClick = { selectedSlot = slot },
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                active -> palette.accent.copy(alpha = 0.35f)
                                occupied -> Color(0x3334D399)
                                else -> GlassSurface
                            },
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) Color.White else GlassBorder
                            ),
                            modifier = Modifier.weight(1f).testTag("state_slot_$slot")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$slot",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (occupied) "FULL" else "EMPTY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.sp,
                                    color = if (occupied) StatusGood else TextMuted
                                )
                            }
                        }
                    }
                }

                val currentSlotInfo = slotMap[selectedSlot]
                if (currentSlotInfo != null) {
                    Text(
                        text = "Slot $selectedSlot: Score ${currentSlotInfo.score} • Lv ${currentSlotInfo.level} • ${dateFmt.format(Date(currentSlotInfo.savedAtMs))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusGood
                    )
                }

                // Save / Load row
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSaveSlot(selectedSlot) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041428)),
                        modifier = Modifier.weight(1f).testTag("save_state_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_save_state), maxLines = 1)
                    }
                    Button(
                        onClick = { currentSlotInfo?.let(onLoadSlot) },
                        enabled = currentSlotInfo != null,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GlassSurface, contentColor = TextPrimary),
                        modifier = Modifier.weight(1f).testTag("load_state_button")
                    ) {
                        Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_load_state), maxLines = 1)
                    }
                }

                // Action buttons grid
                PauseActionRow(Icons.Filled.PlayArrow, stringResource(R.string.action_resume), onResume, primary = true)
                PauseActionRow(Icons.Filled.Refresh, stringResource(R.string.action_reset_game), onReset)
                PauseActionRow(Icons.Filled.TouchApp, stringResource(R.string.action_edit_layout), onEditLayout)
                PauseActionRow(Icons.Filled.Settings, stringResource(R.string.action_settings), onOpenSettings)
                PauseActionRow(Icons.AutoMirrored.Filled.ExitToApp, stringResource(R.string.action_exit_game), onExit)
            }
        }
    }
}

@Composable
private fun PauseActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    primary: Boolean = false
) {
    val palette = LocalPpssppTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (primary) palette.accent.copy(alpha = 0.25f) else GlassSurface,
        border = BorderStroke(1.dp, if (primary) Color.White.copy(alpha = 0.7f) else GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (primary) palette.accentBright else TextPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
    }
}

@Composable
private fun ImportedDiscInspectorScreen(
    game: GameEntry,
    settings: EmulatorSettings,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val palette = LocalPpssppTheme.current
    var hexPreview by remember { mutableStateOf("Reading disc header bytes…") }

    LaunchedEffect(game.uriString) {
        hexPreview = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(game.uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val buf = ByteArray(128)
                    val read = stream.read(buf)
                    if (read <= 0) return@use "Empty file stream."
                    buildString {
                        for (i in 0 until read step 8) {
                            append(String.format(Locale.US, "%04X: ", i))
                            val end = minOf(i + 8, read)
                            for (j in i until end) {
                                append(String.format(Locale.US, "%02X ", buf[j]))
                            }
                            append(" | ")
                            for (j in i until end) {
                                val c = buf[j].toInt() and 0xFF
                                append(if (c in 32..126) c.toChar() else '.')
                            }
                            append('\n')
                        }
                    }.trimEnd()
                } ?: "Unable to open SAF URI stream."
            }.getOrElse { "Stream permission expired — re-import this file via Import ISO / CSO." }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = TextPrimary)
            }
            Text(text = "PSP Disc Inspector", style = MaterialTheme.typography.titleLarge, color = TextPrimary, modifier = Modifier.weight(1f))
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.action_settings), tint = TextPrimary)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0x88061A33),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(game.format, style = MaterialTheme.typography.labelLarge, color = palette.goldHighlight)
                        Text("• ${game.discId}", style = MaterialTheme.typography.labelSmall, color = palette.accentBright)
                        if (game.headerVerified) {
                            Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = StatusGood, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(game.title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(
                        text = "Size: ${PspRomParser.formatFileSize(game.fileSizeBytes)}  •  Region: ${game.region}  •  Target: ${settings.backend.label} ${settings.renderingResolution}x",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0x33FBBF24),
                border = BorderStroke(1.dp, StatusWarn.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = StatusWarn, modifier = Modifier.size(20.dp))
                    Text(
                        text = "This Kotlin/Compose build includes full ISO/CSO/PBP/ELF header inspection and a playable 60 FPS homebrew engine. Running commercial Allegrex MIPS PSP binaries requires compiling the native C++ libppsspp core via Android NDK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xCC030B18),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
                        Text("Live Header Hex Dump (First 128 Bytes)", style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
                    }
                    Text(
                        text = hexPreview,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }

            Button(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041428)),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Return to Library", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
