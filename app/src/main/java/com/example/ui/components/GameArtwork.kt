package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GameEntry
import com.example.data.model.HomebrewType
import com.example.ui.theme.LocalPpssppTheme

@Composable
fun GameCoverArt(
    game: GameEntry,
    modifier: Modifier = Modifier
) {
    val palette = LocalPpssppTheme.current
    val drawableRes = when (HomebrewType.fromId(game.homebrewId)) {
        HomebrewType.VECTOR_BREAKOUT -> R.drawable.img_game_vector_breakout_1797725289435
        HomebrewType.STARFIELD_DRIFT -> R.drawable.img_game_starfield_drift_1797725291010
        HomebrewType.VOXEL_CUBE -> R.drawable.img_game_voxel_cube_1797725290618
        HomebrewType.RETRO_SNAKE -> R.drawable.img_game_retro_snake_1797725290157
        null -> null
    }

    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "${game.title} cover art",
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else {
        // Stylized UMD disc visual for user-imported ISO/CSO/PBP/ELF images
        val hash = game.discId.hashCode()
        val accentHue = when (Math.abs(hash) % 4) {
            0 -> palette.wavePrimary
            1 -> palette.goldHighlight
            2 -> Color(0xFF34D399)
            else -> Color(0xFFC084FC)
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A1628),
                            accentHue.copy(alpha = 0.28f),
                            Color(0xFF06101F)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.48f)
                val r = minOf(size.width, size.height) * 0.36f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.26f),
                            accentHue.copy(alpha = 0.32f),
                            Color(0xFF0B192E).copy(alpha = 0.7f)
                        ),
                        center = c,
                        radius = r
                    ),
                    radius = r,
                    center = c
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f),
                    radius = r,
                    center = c,
                    style = Stroke(width = 2.5f)
                )
                drawCircle(
                    color = accentHue.copy(alpha = 0.75f),
                    radius = r * 0.62f,
                    center = c,
                    style = Stroke(width = 1.5f)
                )
                drawCircle(
                    color = Color(0xFF06101E),
                    radius = r * 0.24f,
                    center = c
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f),
                    radius = r * 0.24f,
                    center = c,
                    style = Stroke(width = 2f)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(
                    text = game.format,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Text(
                    text = game.discId,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
