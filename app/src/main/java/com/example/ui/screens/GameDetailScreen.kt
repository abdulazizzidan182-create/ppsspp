package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EmulatorSettings
import com.example.data.model.GameEntry
import com.example.data.model.GraphicsBackend
import com.example.data.model.PostShader
import com.example.data.model.SaveStateSlot
import com.example.data.parser.PspRomParser
import com.example.ui.components.GameCoverArt
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalPpssppTheme
import com.example.ui.theme.StatusBad
import com.example.ui.theme.StatusGood
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GameDetailScreen(
    game: GameEntry,
    globalSettings: EmulatorSettings,
    saveStates: List<SaveStateSlot>,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteGame: () -> Unit,
    onSaveOverrides: (backend: String?, resolution: Int?, frameSkip: Int?, shader: String?) -> Unit,
    onDeleteSaveState: (Int) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalPpssppTheme.current
    var backendOverride by remember(game.id, game.customBackend) { mutableStateOf(game.customBackend) }
    var resOverride by remember(game.id, game.customResolution) { mutableStateOf(game.customResolution) }
    var skipOverride by remember(game.id, game.customFrameSkip) { mutableStateOf(game.customFrameSkip) }
    var shaderOverride by remember(game.id, game.customShader) { mutableStateOf(game.customShader) }
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = TextPrimary)
            }
            Text(
                text = "Game Config",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (game.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(R.string.action_favorite),
                    tint = if (game.isFavorite) palette.goldHighlight else TextPrimary
                )
            }
            if (!game.isHomebrew) {
                IconButton(onClick = onDeleteGame, modifier = Modifier.testTag("delete_game_button")) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = StatusBad
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Hero banner card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0x88061A33),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        GameCoverArt(game = game)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color(0xE604101F)),
                                        startY = 80f
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (game.isHomebrew) palette.accent else palette.goldHighlight
                                ) {
                                    Text(
                                        text = game.format,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF041428),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = game.discId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentBright
                                )
                                if (game.headerVerified) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified header",
                                        tint = StatusGood,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${game.genre} • Region: ${game.region}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            item {
                // Play CTA button
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = Color(0xFF041428)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("detail_play_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (game.isHomebrew) "Launch Homebrew" else "Open in PSP Player",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item {
                // Stats strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetaStatCard("Size", PspRomParser.formatFileSize(game.fileSizeBytes), Modifier.weight(1f))
                    MetaStatCard("Play Time", PspRomParser.formatPlayTime(game.totalPlaySeconds), Modifier.weight(1f))
                    MetaStatCard("Best", if (game.highScore > 0) "${game.highScore}" else "—", Modifier.weight(1f))
                }
            }

            item {
                // Per-Game Graphics Overrides
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x66061A33),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Per-Game Configuration",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Override global rendering settings only for this title.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )

                        Text("Backend", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = backendOverride == null,
                                onClick = { backendOverride = null },
                                label = { Text("Global (${globalSettings.backend.label.substringBefore(' ')})") },
                                colors = chipColors(palette.accent)
                            )
                            GraphicsBackend.entries.forEach { b ->
                                FilterChip(
                                    selected = backendOverride == b.id,
                                    onClick = { backendOverride = b.id },
                                    label = { Text(b.label.substringBefore(' ')) },
                                    colors = chipColors(palette.accent)
                                )
                            }
                        }

                        Text("Rendering Resolution", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(null, 1, 2, 3, 4).forEach { r ->
                                FilterChip(
                                    selected = resOverride == r,
                                    onClick = { resOverride = r },
                                    label = { Text(if (r == null) "Auto" else "${r}x") },
                                    colors = chipColors(palette.accent)
                                )
                            }
                        }

                        Text("Post-Processing Shader", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(PostShader.OFF, PostShader.CRT_SCANLINE, PostShader.FXAA, PostShader.VIGNETTE).forEach { sh ->
                                FilterChip(
                                    selected = (shaderOverride ?: globalSettings.postShader.id) == sh.id,
                                    onClick = { shaderOverride = sh.id },
                                    label = { Text(sh.label.substringBefore(' '), maxLines = 1) },
                                    colors = chipColors(palette.accent)
                                )
                            }
                        }

                        Button(
                            onClick = { onSaveOverrides(backendOverride, resOverride, skipOverride, shaderOverride) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GlassSurface,
                                contentColor = TextPrimary
                            ),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Save Game Config")
                        }
                    }
                }
            }

            item {
                // Save States
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x66061A33),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Save State Slots",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        if (saveStates.isEmpty()) {
                            Text(
                                text = "No saved states yet. Open the in-game pause menu while playing to write to Slots 1–5.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            saveStates.forEach { slot ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = GlassSurface,
                                    border = BorderStroke(1.dp, GlassBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Slot ${slot.slotNumber} • ${slot.label}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "Score ${slot.score} • Lv ${slot.level} • ${dateFmt.format(Date(slot.savedAtMs))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSaveState(slot.slotNumber) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete slot ${slot.slotNumber}",
                                                tint = StatusBad,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x66061A33),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label.uppercase(Locale.ROOT),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun chipColors(accent: Color) = FilterChipDefaults.filterChipColors(
    selectedContainerColor = accent.copy(alpha = 0.25f),
    selectedLabelColor = Color.White,
    containerColor = GlassSurface,
    labelColor = TextSecondary
)
