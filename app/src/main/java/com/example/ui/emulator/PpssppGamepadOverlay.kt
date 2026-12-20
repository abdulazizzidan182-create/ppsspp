package com.example.ui.emulator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ControlLayoutConfig
import com.example.ui.theme.LocalPpssppTheme
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun PpssppGamepadOverlay(
    input: PspInputState,
    layout: ControlLayoutConfig,
    opacity: Float,
    scale: Float,
    showAnalog: Boolean,
    fastForward: Boolean,
    onInputChange: ((PspInputState) -> PspInputState) -> Unit,
    onToggleFastForward: () -> Unit,
    onPause: () -> Unit,
    onHaptic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPpssppTheme.current
    val btnScale = scale.coerceIn(0.75f, 1.35f)

    Box(modifier = modifier.fillMaxSize().alpha(opacity.coerceIn(0.25f, 1f))) {
        // Top Shoulders: L and R triggers + center Pause/FF controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .offset { IntOffset(0, layout.shouldersOffsetY.roundToInt()) },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShoulderPill(
                label = "L",
                pressed = input.lTrigger,
                onPress = { down ->
                    if (down) onHaptic()
                    onInputChange { it.copy(lTrigger = down) }
                },
                modifier = Modifier.testTag("btn_l_trigger")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onToggleFastForward,
                    shape = CircleShape,
                    color = if (fastForward) palette.goldHighlight.copy(alpha = 0.85f) else Color(0x66061A33),
                    modifier = Modifier.testTag("btn_fast_forward")
                ) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.FastForward,
                            contentDescription = "Fast forward",
                            tint = if (fastForward) Color(0xFF041428) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x66061A33))
                        .testTag("btn_pause_menu")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Pause emulator menu",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            ShoulderPill(
                label = "R",
                pressed = input.rTrigger,
                onPress = { down ->
                    if (down) onHaptic()
                    onInputChange { it.copy(rTrigger = down) }
                },
                modifier = Modifier.testTag("btn_r_trigger")
            )
        }

        // Left side: D-Pad + optional Analog nub
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 28.dp)
                .offset { IntOffset(layout.dpadOffsetX.roundToInt(), layout.dpadOffsetY.roundToInt()) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DpadCluster(
                input = input,
                sizeDp = (132f * btnScale).dp,
                onInputChange = onInputChange,
                onHaptic = onHaptic
            )
            if (showAnalog) {
                Box(
                    modifier = Modifier.offset {
                        IntOffset(layout.analogOffsetX.roundToInt(), layout.analogOffsetY.roundToInt())
                    }
                ) {
                    AnalogStickNub(
                        sizeDp = (68f * btnScale).dp,
                        onAnalogChange = { ax, ay ->
                            onInputChange { it.copy(analogX = ax, analogY = ay) }
                        }
                    )
                }
            }
        }

        // Right side: Face Buttons (Triangle, Circle, Cross, Square)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 36.dp)
                .offset { IntOffset(layout.buttonsOffsetX.roundToInt(), layout.buttonsOffsetY.roundToInt()) }
        ) {
            FaceButtonDiamond(
                input = input,
                sizeDp = (146f * btnScale).dp,
                onInputChange = onInputChange,
                onHaptic = onHaptic
            )
        }

        // Bottom Center: SELECT / START pills
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
                .offset { IntOffset(0, layout.centerBarOffsetY.roundToInt()) },
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CenterPill(
                label = "SELECT",
                pressed = input.select,
                onPress = { down ->
                    if (down) onHaptic()
                    onInputChange { it.copy(select = down) }
                }
            )
            CenterPill(
                label = "START",
                pressed = input.start,
                onPress = { down ->
                    if (down) onHaptic()
                    onInputChange { it.copy(start = down) }
                }
            )
        }
    }
}

@Composable
private fun ShoulderPill(
    label: String,
    pressed: Boolean,
    onPress: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (pressed) Color.White.copy(alpha = 0.45f) else Color(0x55081E38)
    Box(
        modifier = modifier
            .width(86.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .border(1.5.dp, Color.White.copy(alpha = if (pressed) 0.95f else 0.55f), RoundedCornerShape(24.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress(true)
                        tryAwaitRelease()
                        onPress(false)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CenterPill(
    label: String,
    pressed: Boolean,
    onPress: (Boolean) -> Unit
) {
    val bg = if (pressed) Color.White.copy(alpha = 0.4f) else Color(0x55081E38)
    Box(
        modifier = Modifier
            .width(74.dp)
            .height(48.dp)
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.2.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress(true)
                        tryAwaitRelease()
                        onPress(false)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DpadCluster(
    input: PspInputState,
    sizeDp: androidx.compose.ui.unit.Dp,
    onInputChange: ((PspInputState) -> PspInputState) -> Unit,
    onHaptic: () -> Unit
) {
    val btnSize = sizeDp / 3f
    Column(
        modifier = Modifier.size(sizeDp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DpadKey("▲", input.up, btnSize) { d -> if (d) onHaptic(); onInputChange { it.copy(up = d) } }
        Row {
            DpadKey("◀", input.left, btnSize) { d -> if (d) onHaptic(); onInputChange { it.copy(left = d) } }
            Spacer(Modifier.size(btnSize))
            DpadKey("▶", input.right, btnSize) { d -> if (d) onHaptic(); onInputChange { it.copy(right = d) } }
        }
        DpadKey("▼", input.down, btnSize) { d -> if (d) onHaptic(); onInputChange { it.copy(down = d) } }
    }
}

@Composable
private fun DpadKey(
    symbol: String,
    pressed: Boolean,
    btnSize: androidx.compose.ui.unit.Dp,
    onPress: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .size(btnSize.coerceAtLeast(48.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(if (pressed) Color.White.copy(alpha = 0.45f) else Color(0x55081E38))
            .border(1.4.dp, Color.White.copy(alpha = if (pressed) 0.95f else 0.55f), RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress(true)
                        tryAwaitRelease()
                        onPress(false)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = symbol, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun FaceButtonDiamond(
    input: PspInputState,
    sizeDp: androidx.compose.ui.unit.Dp,
    onInputChange: ((PspInputState) -> PspInputState) -> Unit,
    onHaptic: () -> Unit
) {
    val btnSize = (sizeDp / 3f).coerceAtLeast(48.dp)
    Column(
        modifier = Modifier.size(btnSize * 3f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FaceBtn("△", Color(0xFF34D399), input.triangle, btnSize) { d -> if (d) onHaptic(); onInputChange { it.copy(triangle = d) } }
        Row {
            FaceBtn("□", Color(0xFFC084FC), input.square, btnSize) { d -> if (d) onHaptic(); onInputChange { it.copy(square = d) } }
            Spacer(Modifier.size(btnSize))
            FaceBtn("○", Color(0xFFFB7185), input.circle, btnSize) { d -> if (d) onHaptic(); onInputChange { it.copy(circle = d) } }
        }
        FaceBtn("✕", Color(0xFF38BDF8), input.cross, btnSize) { d -> if (d) onHaptic(); onInputChange { it.copy(cross = d) } }
    }
}

@Composable
private fun FaceBtn(
    symbol: String,
    tint: Color,
    pressed: Boolean,
    btnSize: androidx.compose.ui.unit.Dp,
    onPress: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .size(btnSize)
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (pressed) tint.copy(alpha = 0.55f) else Color(0x55081E38))
            .border(1.8.dp, tint.copy(alpha = if (pressed) 1f else 0.78f), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress(true)
                        tryAwaitRelease()
                        onPress(false)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = symbol, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AnalogStickNub(
    sizeDp: androidx.compose.ui.unit.Dp,
    onAnalogChange: (Float, Float) -> Unit
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val safeSize = sizeDp.coerceAtLeast(56.dp)
    Box(
        modifier = Modifier
            .size(safeSize)
            .pointerInput(Unit) {
                val maxR = size.width * 0.36f
                detectDragGestures(
                    onDragEnd = {
                        knob = Offset.Zero
                        onAnalogChange(0f, 0f)
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onAnalogChange(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knob + dragAmount
                        val dist = hypot(next.x, next.y)
                        knob = if (dist > maxR && dist > 0f) next * (maxR / dist) else next
                        onAnalogChange(
                            (knob.x / maxR).coerceIn(-1f, 1f),
                            (knob.y / maxR).coerceIn(-1f, 1f)
                        )
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = minOf(size.width, size.height) * 0.46f
            drawCircle(Color(0x55081E38), r, c)
            drawCircle(Color.White.copy(alpha = 0.5f), r, c, style = Stroke(width = 2f))
            drawCircle(Color.White.copy(alpha = 0.72f), r * 0.48f, c + knob)
        }
    }
}
