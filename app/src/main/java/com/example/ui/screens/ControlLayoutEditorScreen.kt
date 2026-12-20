package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ControlLayoutConfig
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalPpssppTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.roundToInt

@Composable
fun ControlLayoutEditorScreen(
    initialLayout: ControlLayoutConfig,
    onSave: (ControlLayoutConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalPpssppTheme.current
    var draft by remember(initialLayout) { mutableStateOf(initialLayout) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040D1B))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 16:9 guide frame in center
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .align(Alignment.Center)
                .border(1.5.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Drag controls to reposition", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("PSP 16:9 Safe Viewport", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }

        // Top toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = TextPrimary)
            }
            Text("Edit Layout", style = MaterialTheme.typography.titleLarge, color = TextPrimary, modifier = Modifier.weight(1f))
            IconButton(onClick = { draft = ControlLayoutConfig() }, modifier = Modifier.testTag("layout_reset_btn")) {
                Icon(Icons.Filled.RestartAlt, contentDescription = "Reset layout", tint = palette.goldHighlight)
            }
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = {
                    onSave(draft)
                    onBack()
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041428)),
                modifier = Modifier.testTag("layout_save_btn")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save", fontWeight = FontWeight.Bold)
            }
        }

        // Draggable Shoulders
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                .offset { IntOffset(0, draft.shouldersOffsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        draft = draft.copy(shouldersOffsetY = (draft.shouldersOffsetY + drag.y).coerceIn(-20f, 320f))
                    }
                },
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DragChip("L", palette.accent)
            DragChip("R", palette.accent)
        }

        // Draggable D-pad handle
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.accent.copy(alpha = 0.25f),
            border = BorderStroke(1.5.dp, Color.White),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 104.dp)
                .offset { IntOffset(draft.dpadOffsetX.roundToInt(), draft.dpadOffsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        draft = draft.copy(
                            dpadOffsetX = (draft.dpadOffsetX + drag.x).coerceIn(-20f, 220f),
                            dpadOffsetY = (draft.dpadOffsetY + drag.y).coerceIn(-360f, 90f)
                        )
                    }
                }
        ) {
            Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                Text("D-PAD", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        // Draggable Analog handle
        Surface(
            shape = CircleShape,
            color = palette.goldHighlight.copy(alpha = 0.25f),
            border = BorderStroke(1.5.dp, palette.goldHighlight),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 40.dp, bottom = 24.dp)
                .offset { IntOffset(draft.analogOffsetX.roundToInt(), draft.analogOffsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        draft = draft.copy(
                            analogOffsetX = (draft.analogOffsetX + drag.x).coerceIn(-30f, 240f),
                            analogOffsetY = (draft.analogOffsetY + drag.y).coerceIn(-260f, 20f)
                        )
                    }
                }
        ) {
            Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                Text("STICK", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        // Draggable Action Buttons handle
        Surface(
            shape = CircleShape,
            color = palette.accent.copy(alpha = 0.25f),
            border = BorderStroke(1.5.dp, Color.White),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 36.dp)
                .offset { IntOffset(draft.buttonsOffsetX.roundToInt(), draft.buttonsOffsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        draft = draft.copy(
                            buttonsOffsetX = (draft.buttonsOffsetX + drag.x).coerceIn(-220f, 20f),
                            buttonsOffsetY = (draft.buttonsOffsetY + drag.y).coerceIn(-360f, 20f)
                        )
                    }
                }
        ) {
            Box(modifier = Modifier.size(124.dp), contentAlignment = Alignment.Center) {
                Text("△ ○ ✕ □", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        // Draggable Center bar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0x44FFFFFF),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
                .offset { IntOffset(0, draft.centerBarOffsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        draft = draft.copy(centerBarOffsetY = (draft.centerBarOffsetY + drag.y).coerceIn(-300f, 16f))
                    }
                }
        ) {
            Text(
                text = "SELECT   START",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun DragChip(label: String, accent: Color) {
    Box(
        modifier = Modifier
            .width(84.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(accent.copy(alpha = 0.28f))
            .border(1.5.dp, Color.White, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
    }
}
