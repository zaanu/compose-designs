/*
 * Copyright 2025 Kyriakos Georgiopoulos
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import android.annotation.SuppressLint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

@Composable
fun EasingShowcase() {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            t.animateTo(1f, tween(durationMillis = 1600, easing = LinearEasing))
            t.animateTo(0f, tween(durationMillis = 1600, easing = LinearEasing))
        }
    }

    val base = t.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1115))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TrackRow(
                label = "Linear",
                color = Color(0xFF9AA4AF),
                base = base,
                easing = LinearEasing
            )
            TrackRow(
                label = "FastOutSlowIn",
                color = Color(0xFF5B86E5),
                base = base,
                easing = FastOutSlowInEasing
            )
            TrackRow(
                label = "LinearOutSlowInEasing",
                color = Color(0xFF4799E9),
                base = base,
                easing = LinearOutSlowInEasing
            )
            TrackRow(
                label = "Bounce (custom)",
                color = Color(0xFF36D1DC),
                base = base,
                easing = BounceOutEasing
            )
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun TrackRow(
    label: String,
    color: Color,
    base: Float,
    easing: Easing
) {
    val ballSize = 20.dp
    val trackHeight = 48.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(trackHeight + 24.dp) // extra for label spacing
    ) {
        // Compute travel bounds safely
        val trackWidth = maxWidth
        val travel = (trackWidth - ballSize).coerceAtLeast(0.dp)

        // Warp time with the given easing
        val f = easing.transform(base)

        // Position
        val x = lerp(0.dp, travel, f)

        // Optional: subtle color shift to show same easing affects color, too
        val startColor = color.copy(alpha = 0.6f)
        val endColor = color.copy(alpha = 1f)
        val ballColor = colorLerp(startColor, endColor, f)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            // Label
            Text(
                text = label,
                color = Color(0xFFE6E6E6),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))

            // Track background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x18FFFFFF)),
                contentAlignment = Alignment.CenterStart
            ) {
                // Ball
                Box(
                    modifier = Modifier
                        .offset(x = x)
                        .size(ballSize)
                        .clip(CircleShape)
                        .background(ballColor)
                )
            }
        }
    }
}

/**
 * Simple "bounce-out" easing: starts fast, overshoots/oscillates near the end.
 * Piecewise polynomial approximation (common in easing libraries).
 */
private object BounceOutEasing : Easing {
    override fun transform(f: Float): Float {
        val n1 = 7.5625f
        val d1 = 2.75f
        var x = f
        return when {
            x < 1f / d1 -> n1 * x * x
            x < 2f / d1 -> {
                x -= 1.5f / d1
                n1 * x * x + 0.75f
            }

            x < 2.5f / d1 -> {
                x -= 2.25f / d1
                n1 * x * x + 0.9375f
            }

            else -> {
                x -= 2.625f / d1
                n1 * x * x + 0.984375f
            }
        }
    }
}