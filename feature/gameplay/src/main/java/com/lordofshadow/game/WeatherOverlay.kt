package com.lordofshadow.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

@Composable
fun WeatherOverlay(type: WeatherType, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "weather")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (type == WeatherType.STORM) 650 else 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainPhase"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        when (type) {
            WeatherType.RAIN, WeatherType.STORM -> {
                val count = if (type == WeatherType.STORM) 190 else 115
                for (i in 0 until count) {
                    val x = (i * 83f) % size.width
                    val y = (i * 127f + phase * size.height * 1.4f) % size.height
                    drawLine(
                        color = Color(0xFFB8C9D8).copy(alpha = if (type == WeatherType.STORM) 0.30f else 0.20f),
                        start = Offset(x, y),
                        end = Offset(x - 8f, y + 24f),
                        strokeWidth = if (type == WeatherType.STORM) 1.35f else 0.9f
                    )
                }
                if (type == WeatherType.STORM && phase > 0.92f) {
                    drawRect(Color.White.copy(alpha = 0.07f))
                }
            }
            WeatherType.FOG, WeatherType.FOREST_MIST -> {
                drawRect(Color(0xFFB9C5D0).copy(alpha = if (type == WeatherType.FOG) 0.08f else 0.11f))
            }
            WeatherType.SNOW -> {
                for (i in 0 until 95) {
                    val x = (i * 97f + phase * 35f) % size.width
                    val y = (i * 131f + phase * size.height) % size.height
                    drawCircle(Color.White.copy(alpha = 0.38f), radius = 1.8f, center = Offset(x, y))
                }
            }
            WeatherType.ASH -> {
                for (i in 0 until 80) {
                    val x = (i * 61f + phase * 20f) % size.width
                    val y = (i * 149f + phase * size.height * 0.45f) % size.height
                    drawCircle(Color(0xFFD8A27B).copy(alpha = 0.23f), radius = 2.2f, center = Offset(x, y))
                }
            }
            WeatherType.CLEAR -> Unit
        }
    }
}
