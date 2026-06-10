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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.lerp as dpLerp

@Composable
fun LerpBasicsDemo() {
    val t = remember { Animatable(0f) }
    var toggled by remember { mutableStateOf(false) }

    LaunchedEffect(toggled) {
        t.animateTo(
            targetValue = if (toggled) 1f else 0f,
            animationSpec = tween(
                durationMillis = 1000,
                easing = { it * it * (3 - 2 * it) })
        )
    }

    val fraction = t.value

    val startPos = Offset(36f, 100f)
    val endPos = Offset(684f, 1880f)
    val startSize = 72.dp
    val endSize = 140.dp
    val startRadius = 8.dp
    val endRadius = 32.dp
    val startColor = Color(0xFF5B86E5)
    val endColor = Color(0xFF36D1DC)

    val size = dpLerp(startSize, endSize, fraction)
    val radius = dpLerp(startRadius, endRadius, fraction)
    val color = colorLerp(startColor, endColor, fraction)

    val density = LocalDensity.current
    val offsetPx = lerp(startPos, endPos, fraction)
    val xDp = with(density) { offsetPx.x.toDp() }
    val yDp = with(density) { offsetPx.y.toDp() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1115))
            .clickable { toggled = !toggled },
        contentAlignment = Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = xDp, y = yDp)
                .size(size)
                .clip(RoundedCornerShape(radius))
                .background(color)
        )
    }
}
