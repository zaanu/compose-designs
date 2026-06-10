/*
 * Copyright 2026 Kyriakos Georgiopoulos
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

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DEG_TO_RAD = (PI / 180.0).toFloat()
private const val DIAL_MIN_TEMP = 10f
private const val DIAL_MAX_TEMP = 35f
private const val DIAL_START_ANGLE = 100f
private const val DIAL_SWEEP_ANGLE = 160f
private const val TICK_SPACING = 3f

val DarkBackground = Color(0xFF121214)
val TextGray = Color(0xFFA0A0A0)
val DialTrackColor = Color(0xFF2A2A2E)

val NeonRed = Color(0xFFFF2A5F)
val NeonBlue = Color(0xFF00E5FF)
val NeonPurple = Color(0xFFD500F9)

/**
 * Available HVAC operating modes, each with its own icon, accent color,
 * and allowed temperature range in Celsius.
 */
enum class HvacMode(
    val icon: ImageVector,
    val color: Color,
    val minTemp: Float,
    val maxTemp: Float
) {
    COLD(Icons.Default.AcUnit, NeonBlue, 16f, 30f),
    DRY(Icons.Default.WaterDrop, NeonPurple, 18f, 28f),
    HEAT(Icons.Default.WbSunny, NeonRed, 10f, 30f)
}

/**
 * Full-screen thermostat control UI.
 *
 * Presents a large temperature display, an animated dial, HVAC mode selectors,
 * a fan speed slider, and a hold-to-power-off button. The entire UI dims and
 * scales down with a sliding overlay when powered off.
 *
 * Temperature and fan speed are persisted per-mode via [mutableStateMapOf] to
 * avoid map allocations during drag gestures. The dial responds to vertical
 * drag input and the theme color cross-fades when switching modes.
 */
@Composable
fun ThermostatScreen() {
    var isCelsius by remember { mutableStateOf(false) }
    var currentMode by remember { mutableStateOf(HvacMode.HEAT) }
    var isPoweredOn by remember { mutableStateOf(true) }

    val targetTemps = remember {
        mutableStateMapOf(HvacMode.COLD to 20f, HvacMode.DRY to 24f, HvacMode.HEAT to 22f)
    }
    val fanSpeeds = remember {
        mutableStateMapOf(HvacMode.COLD to 0.8f, HvacMode.DRY to 0.3f, HvacMode.HEAT to 0.6f)
    }

    val currentTargetTemp = targetTemps[currentMode] ?: 22f
    val currentFanSpeed = fanSpeeds[currentMode] ?: 0.5f

    val updatedMode by rememberUpdatedState(currentMode)

    val themeColor by animateColorAsState(
        targetValue = currentMode.color,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "theme_color"
    )

    val animatedTempCelsius by animateFloatAsState(
        targetValue = currentTargetTemp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "temperature_animation"
    )

    val disabledUiAlpha by animateFloatAsState(
        targetValue = if (isPoweredOn) 1f else 0.2f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "disabled_ui_alpha"
    )
    val globalUiScale by animateFloatAsState(
        targetValue = if (isPoweredOn) 1f else 0.85f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 150f),
        label = "global_scale"
    )

    val spatialFloatSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 150f)
    val spatialDpSpring = spring<Dp>(dampingRatio = 0.9f, stiffness = 150f)

    val buttonVerticalBias by animateFloatAsState(
        targetValue = if (isPoweredOn) 1f else 0f,
        animationSpec = spatialFloatSpring,
        label = "button_bias"
    )

    val buttonYOffset by animateDpAsState(
        targetValue = if (isPoweredOn) (-48).dp else 0.dp,
        animationSpec = spatialDpSpring,
        label = "button_offset"
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = disabledUiAlpha
                    scaleX = globalUiScale
                    scaleY = globalUiScale
                }
        ) {
            IconButton(
                onClick = { },
                modifier = Modifier
                    .padding(top = 48.dp, start = 16.dp)
                    .align(Alignment.TopStart)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.55f)
                    .padding(start = 32.dp, top = 40.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = isPoweredOn) { isCelsius = !isCelsius }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "TEMPERATURE, ",
                        color = TextGray,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    AnimatedContent(
                        targetState = isCelsius,
                        transitionSpec = {
                            val duration = 500
                            val easing = FastOutSlowInEasing
                            if (targetState) {
                                (slideInVertically(
                                    tween(
                                        duration,
                                        easing = easing
                                    )
                                ) { -it } + fadeIn(tween(duration))) togetherWith
                                        (slideOutVertically(
                                            tween(
                                                duration,
                                                easing = easing
                                            )
                                        ) { it } + fadeOut(tween(duration)))
                            } else {
                                (slideInVertically(
                                    tween(
                                        duration,
                                        easing = easing
                                    )
                                ) { it } + fadeIn(tween(duration))) togetherWith
                                        (slideOutVertically(
                                            tween(
                                                duration,
                                                easing = easing
                                            )
                                        ) { -it } + fadeOut(tween(duration)))
                            }
                        },
                        label = "unit_label_animation"
                    ) { isC ->
                        Text(
                            if (isC) "°C" else "°F",
                            color = TextGray,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    }
                }

                AnimatedContent(
                    targetState = isCelsius,
                    transitionSpec = {
                        val duration = 500
                        val easing = FastOutSlowInEasing
                        if (targetState) {
                            (slideInVertically(tween(duration, easing = easing)) { -it } + fadeIn(
                                tween(duration)
                            )) togetherWith
                                    (slideOutVertically(
                                        tween(
                                            duration,
                                            easing = easing
                                        )
                                    ) { it } + fadeOut(tween(duration)))
                        } else {
                            (slideInVertically(tween(duration, easing = easing)) { it } + fadeIn(
                                tween(duration)
                            )) togetherWith
                                    (slideOutVertically(
                                        tween(
                                            duration,
                                            easing = easing
                                        )
                                    ) { -it } + fadeOut(tween(duration)))
                        }
                    },
                    label = "big_number_animation"
                ) { isC ->
                    val displayTemp =
                        if (isC) animatedTempCelsius else (animatedTempCelsius * 9 / 5) + 32
                    Text(
                        text = displayTemp.roundToInt().toString(),
                        color = Color.White,
                        fontSize = 150.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.offset(x = (-8).dp)
                    )
                }

                Spacer(modifier = Modifier.height(100.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = "Schedule",
                        tint = TextGray,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set smart schedule", color = themeColor, fontSize = 15.sp)
                }

                Spacer(modifier = Modifier.height(32.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    HvacMode.entries.forEach { mode ->
                        ModeButton(
                            icon = mode.icon,
                            isActive = currentMode == mode,
                            activeColor = themeColor,
                            onClick = { if (isPoweredOn) currentMode = mode }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedFanIcon(
                        speedProgress = currentFanSpeed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    CustomFanSlider(
                        progress = currentFanSpeed,
                        onProgressChange = { newProgress ->
                            if (isPoweredOn) fanSpeeds[updatedMode] = newProgress
                        },
                        themeColor = themeColor,
                        modifier = Modifier.width(165.dp)
                    )
                }
            }

            AnimatedDial(
                currentTempCelsius = animatedTempCelsius,
                themeColor = themeColor,
                modifier = Modifier
                    .fillMaxHeight(0.7f)
                    .fillMaxWidth(0.4f)
                    .align(Alignment.CenterEnd)
                    .pointerInput(isPoweredOn) {
                        detectVerticalDragGestures { change, dragAmount ->
                            if (!isPoweredOn) return@detectVerticalDragGestures
                            change.consume()
                            val sensitivity = 0.05f
                            val activeMode = updatedMode
                            val currentVal = targetTemps[activeMode] ?: 22f
                            val newTemp = currentVal + (dragAmount * sensitivity)
                            targetTemps[activeMode] =
                                newTemp.coerceIn(activeMode.minTemp, activeMode.maxTemp)
                        }
                    }
            )
        }

        AnimatedVisibility(
            visible = !isPoweredOn,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 150f)
            ) + fadeIn(tween(400)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 150f)
            ) + fadeOut(tween(400)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f))
                    .pointerInput(Unit) { detectTapGestures { } }
            )
        }

        InteractivePowerButton(
            isPoweredOn = isPoweredOn,
            themeColor = themeColor,
            onPowerToggled = { isPoweredOn = it },
            modifier = Modifier
                .align(
                    BiasAlignment(
                        horizontalBias = 0f,
                        verticalBias = buttonVerticalBias
                    )
                )
                .offset(y = buttonYOffset)
        )
    }
}

/**
 * A hero power button that supports tap-to-turn-on and hold-to-turn-off.
 *
 * When powered on, a circular progress arc fills during a long-press to confirm
 * shutdown. When powered off, a pulsing icon invites the user to tap.
 *
 * @param isPoweredOn Current power state.
 * @param themeColor Accent color for the progress ring and icon highlight.
 * @param onPowerToggled Callback invoked with the new power state.
 * @param modifier Modifier applied to the root layout.
 */
@Composable
fun InteractivePowerButton(
    isPoweredOn: Boolean,
    themeColor: Color,
    onPowerToggled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val holdProgress = remember { Animatable(0f) }
    val currentIsPoweredOn by rememberUpdatedState(isPoweredOn)

    val infiniteTransition = rememberInfiniteTransition(label = "power_pulse")
    val pulseTargetAlpha = if (isPoweredOn) 1f else 0.4f
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = pulseTargetAlpha,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha_$isPoweredOn"
    )

    val targetBaseScale = if (isPoweredOn) 1f else 1.5f

    val buttonScale by animateFloatAsState(
        targetValue = if (holdProgress.value > 0f) targetBaseScale * 0.9f else targetBaseScale,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
        label = "power_button_scale"
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = buttonScale
                scaleY = buttonScale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (currentIsPoweredOn) {
                            try {
                                holdProgress.animateTo(
                                    1f,
                                    animationSpec = tween(1000, easing = LinearEasing)
                                )
                                if (holdProgress.value >= 0.99f) {
                                    onPowerToggled(false)
                                }
                            } finally {
                                scope.launch {
                                    holdProgress.animateTo(0f, animationSpec = tween(300))
                                }
                            }
                        } else {
                            onPowerToggled(true)
                        }
                    }
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(56.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 3.dp.toPx()
                if (holdProgress.value > 0f) {
                    drawCircle(
                        color = themeColor.copy(alpha = 0.2f),
                        style = Stroke(strokeWidth)
                    )
                    drawArc(
                        color = themeColor,
                        startAngle = -90f,
                        sweepAngle = 360f * holdProgress.value,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.PowerSettingsNew,
                contentDescription = "Power",
                tint = if (isPoweredOn) themeColor else TextGray.copy(alpha = pulseAlpha),
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        AnimatedContent(
            targetState = isPoweredOn,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            label = "power_text_fade"
        ) { powered ->
            Text(
                text = if (powered) "Hold to turn off" else "Tap to turn on",
                color = if (powered) TextGray else Color.White.copy(alpha = pulseAlpha),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * A circular HVAC mode selector button with spring-driven press and fill animations.
 *
 * Renders a stroked circle outline that fills with [activeColor] when selected,
 * and applies a bouncy scale-down on press.
 *
 * @param icon The [ImageVector] to display inside the button.
 * @param isActive Whether this mode is currently selected.
 * @param activeColor The fill and highlight color when active.
 * @param onClick Callback invoked on tap release.
 */
@Composable
fun ModeButton(
    icon: ImageVector,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "button_physics_scale"
    )

    val fillScale by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow),
        label = "fill_scale_animation"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (isPressed) 0.8f else if (isActive) 1.1f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
        label = "icon_scale_animation"
    )

    val iconTint by animateColorAsState(
        targetValue = if (isActive) Color.White else TextGray,
        animationSpec = tween(durationMillis = 200),
        label = "icon_tint_animation"
    )

    Box(
        modifier = Modifier
            .size(56.dp)
            .graphicsLayer {
                scaleX = buttonScale
                scaleY = buttonScale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                        onClick()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val baseRadius = (size.minDimension / 2) - 1.dp.toPx()

            drawCircle(
                color = TextGray.copy(alpha = 0.3f),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            if (fillScale > 0f) {
                drawCircle(
                    color = activeColor,
                    radius = (baseRadius + 1.5.dp.toPx()) * fillScale,
                    center = center
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
    }
}

/**
 * A semi-circular temperature dial rendered via [drawWithCache].
 *
 * Displays three layered arcs (outer glow, mid-ring, inner line) and a rotating
 * ruler of tick marks whose position is driven by [currentTempCelsius]. Stroke
 * objects and tick geometry constants are cached and only recomputed on size or
 * color changes.
 *
 * @param currentTempCelsius The animated temperature value in Celsius.
 * @param themeColor The accent color for the arc layers.
 * @param modifier Modifier applied to the underlying [Spacer].
 */
@Composable
fun AnimatedDial(
    currentTempCelsius: Float,
    themeColor: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val radius = size.height * 0.55f
            val centerPoint = Offset(size.width + (radius * 0.55f), size.height / 2)
            val arcTopLeft = Offset(centerPoint.x - radius, centerPoint.y - radius)
            val arcSize = Size(radius * 2, radius * 2)

            val outerStroke = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
            val midStroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            val innerStroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)

            val gap = 24.dp.toPx()
            val majorTickLength = 16.dp.toPx()
            val minorTickLength = 8.dp.toPx()
            val majorTickWidth = 2.dp.toPx()
            val minorTickWidth = 1.dp.toPx()
            val tickBaseRadius = radius - gap
            val majorTickColor = Color.White.copy(alpha = 0.9f)
            val minorTickColor = TextGray.copy(alpha = 0.5f)
            val visibleStart = DIAL_START_ANGLE - 2f
            val visibleEnd = DIAL_START_ANGLE + DIAL_SWEEP_ANGLE + 2f

            onDrawBehind {
                val arcAlpha15 = themeColor.copy(alpha = 0.15f)
                val arcAlpha30 = themeColor.copy(alpha = 0.3f)

                drawArc(
                    arcAlpha15,
                    DIAL_START_ANGLE,
                    DIAL_SWEEP_ANGLE,
                    false,
                    arcTopLeft,
                    arcSize,
                    style = outerStroke
                )
                drawArc(
                    arcAlpha30,
                    DIAL_START_ANGLE,
                    DIAL_SWEEP_ANGLE,
                    false,
                    arcTopLeft,
                    arcSize,
                    style = midStroke
                )
                drawArc(
                    themeColor,
                    DIAL_START_ANGLE,
                    DIAL_SWEEP_ANGLE,
                    false,
                    arcTopLeft,
                    arcSize,
                    style = innerStroke
                )

                val progress =
                    (currentTempCelsius - DIAL_MIN_TEMP) / (DIAL_MAX_TEMP - DIAL_MIN_TEMP)
                val dialRotationOffset = progress * -80f
                val firstTickIndex =
                    ((visibleStart - dialRotationOffset) / TICK_SPACING).toInt() - 1
                val lastTickIndex = ((visibleEnd - dialRotationOffset) / TICK_SPACING).toInt() + 1

                for (i in firstTickIndex..lastTickIndex) {
                    val animatedAngle = dialRotationOffset + (i * TICK_SPACING)
                    if (animatedAngle in visibleStart..visibleEnd) {
                        val isMajor = abs(i) % 5 == 0
                        val tickLength = if (isMajor) majorTickLength else minorTickLength
                        val angleRad = animatedAngle * DEG_TO_RAD
                        val cosA = cos(angleRad)
                        val sinA = sin(angleRad)
                        val startX = centerPoint.x + tickBaseRadius * cosA
                        val startY = centerPoint.y + tickBaseRadius * sinA
                        val endX = centerPoint.x + (tickBaseRadius - tickLength) * cosA
                        val endY = centerPoint.y + (tickBaseRadius - tickLength) * sinA
                        drawLine(
                            color = if (isMajor) majorTickColor else minorTickColor,
                            start = Offset(startX, startY),
                            end = Offset(endX, endY),
                            strokeWidth = if (isMajor) majorTickWidth else minorTickWidth,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    )
}

/**
 * A custom horizontal fan speed slider rendered via [drawWithCache].
 *
 * The track [Path] is cached and only rebuilt when the composable's size changes.
 * During drag, only the active fill clip region, colored overlay, and thumb
 * position are redrawn without new path allocations per frame.
 *
 * @param progress Current fan speed as a 0..1 fraction.
 * @param onProgressChange Callback with the updated 0..1 value during drag or tap.
 * @param themeColor Accent color for the active portion of the track.
 * @param modifier Modifier applied to the underlying [Spacer].
 */
@Composable
fun CustomFanSlider(
    progress: Float,
    onProgressChange: (Float) -> Unit,
    themeColor: Color,
    modifier: Modifier = Modifier
) {
    var sliderWidth by remember { mutableFloatStateOf(1f) }
    val currentProgress by rememberUpdatedState(progress)

    Spacer(
        modifier = modifier
            .height(32.dp)
            .pointerInput(sliderWidth) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        onProgressChange((offset.x / sliderWidth).coerceIn(0f, 1f))
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val currentX = currentProgress * sliderWidth
                    val newX = currentX + dragAmount
                    onProgressChange((newX / sliderWidth).coerceIn(0f, 1f))
                }
            }
            .pointerInput(sliderWidth) {
                detectTapGestures { offset ->
                    onProgressChange((offset.x / sliderWidth).coerceIn(0f, 1f))
                }
            }
            .drawWithCache {
                sliderWidth = size.width

                val centerY = size.height / 2
                val leftTrackRadius = 2.dp.toPx()
                val rightTrackRadius = 8.dp.toPx()
                val w = size.width

                val trackPath = Path().apply {
                    arcTo(
                        Rect(
                            0f,
                            centerY - leftTrackRadius,
                            leftTrackRadius * 2,
                            centerY + leftTrackRadius
                        ),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false
                    )
                    lineTo(w - rightTrackRadius, centerY - rightTrackRadius)
                    arcTo(
                        Rect(
                            w - rightTrackRadius * 2,
                            centerY - rightTrackRadius,
                            w,
                            centerY + rightTrackRadius
                        ),
                        startAngleDegrees = -90f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false
                    )
                    lineTo(leftTrackRadius, centerY + leftTrackRadius)
                    close()
                }

                onDrawBehind {
                    val activeWidth = progress * w
                    drawPath(path = trackPath, color = DialTrackColor)
                    clipRect(right = activeWidth) {
                        drawPath(path = trackPath, color = themeColor)
                    }
                    val dynamicThumbRadius = 6.dp.toPx() + (progress * 5.dp.toPx())
                    drawCircle(
                        color = Color.White,
                        radius = dynamicThumbRadius,
                        center = Offset(
                            activeWidth.coerceIn(leftTrackRadius, w - rightTrackRadius),
                            centerY
                        )
                    )
                }
            }
    )
}

/**
 * A four-blade fan icon that spins continuously at a speed proportional to [speedProgress].
 *
 * Rotation is driven by [withFrameNanos] tied to the choreographer, with the angle
 * stored in a [MutableFloatState] and read exclusively inside a [graphicsLayer]
 * lambda. This avoids recomposition entirely and updates only the RenderNode transform.
 *
 * @param speedProgress Fan speed as a 0..1 fraction. Values below 0.05 stop rotation.
 * @param modifier Modifier applied to the [Canvas].
 */
@Composable
fun AnimatedFanIcon(speedProgress: Float, modifier: Modifier = Modifier) {
    val speed by rememberUpdatedState(speedProgress)
    val rotation = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastFrameTime = withFrameNanos { it }
        while (isActive) {
            lastFrameTime = withFrameNanos { frameTime ->
                val dtMs = (frameTime - lastFrameTime) / 1_000_000f
                val currentSpeed = speed
                if (currentSpeed > 0.05f) {
                    rotation.floatValue += (2f + currentSpeed * 15f) * (dtMs / 16f)
                }
                frameTime
            }
        }
    }

    Canvas(
        modifier = modifier.graphicsLayer { rotationZ = rotation.floatValue }
    ) {
        val center = Offset(size.width / 2, size.height / 2)
        val r = size.width / 2
        val strokeW = 4.dp.toPx()
        val dotRadius = 2.5.dp.toPx()
        for (i in 0 until 4) {
            rotate(i * 90f) {
                drawLine(
                    color = TextGray,
                    start = center,
                    end = Offset(center.x, center.y - r),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }
        drawCircle(color = TextGray, radius = dotRadius, center = center)
    }
}