// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.home

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

private data class SwirlOrb(
    val primaryColor: Color,
    val secondaryColor: Color,
    val maxAlpha: Float,
    val anchorX: Float,
    val anchorY: Float,
    val amplitudeX: Float,
    val amplitudeY: Float,
    val xFreq: Int,
    val yFreq: Int,
    val phaseX: Float,
    val phaseY: Float,
    val colorFreq: Int,
    val colorPhase: Float,
    val radiusFraction: Float
)

private const val CYCLE_SECONDS = 120f
private const val MIN_FRAME_INTERVAL_NANOS = 40_000_000L
private const val TWO_PI = (2.0 * PI).toFloat()

private val SWIRL_START_ELAPSED_SECONDS: Float = Random.nextFloat() * CYCLE_SECONDS
private val SWIRL_START_HUE_SHIFT_DEGREES: Float = Random.nextFloat() * 360f

private const val LIGHT_BASE_BRIGHTNESS = 0.97f
private const val LIGHT_ORB_BRIGHTNESS = 0.84f
private const val LIGHT_ORB_CONTRAST = 1.15f
private const val LIGHT_ORB_SATURATION = 1.45f
private const val LIGHT_ORB_ALPHA_SCALE = 1.55f
private const val LIGHT_MID_STOP_FACTOR = 0.58f
private const val DARK_MID_STOP_FACTOR = 0.42f

private val LightBaseColor = Color(0xFFF0F1F4)
private val DarkBaseColor = Color(0xFF14171C)

private val LightOrbs = listOf(
    SwirlOrb(
        primaryColor = Color(0xFF6BB5A2),
        secondaryColor = Color(0xFF6DA6C9),
        maxAlpha = 0.36f,
        anchorX = 0.30f,
        anchorY = 0.25f,
        amplitudeX = 0.24f,
        amplitudeY = 0.18f,
        xFreq = 3,
        yFreq = 4,
        phaseX = 2.1f,
        phaseY = -0.5f,
        colorFreq = 2,
        colorPhase = 0.2f,
        radiusFraction = 0.64f
    ),
    SwirlOrb(
        primaryColor = Color(0xFF9F84C7),
        secondaryColor = Color(0xFFC98BA3),
        maxAlpha = 0.34f,
        anchorX = 0.72f,
        anchorY = 0.32f,
        amplitudeX = 0.22f,
        amplitudeY = 0.20f,
        xFreq = 4,
        yFreq = 3,
        phaseX = 0.5f,
        phaseY = 0.4f,
        colorFreq = 3,
        colorPhase = 1.6f,
        radiusFraction = 0.60f
    ),
    SwirlOrb(
        primaryColor = Color(0xFFD6A484),
        secondaryColor = Color(0xFF82BA8D),
        maxAlpha = 0.36f,
        anchorX = 0.32f,
        anchorY = 0.74f,
        amplitudeX = 0.24f,
        amplitudeY = 0.18f,
        xFreq = 5,
        yFreq = 3,
        phaseX = 2.5f,
        phaseY = 0.3f,
        colorFreq = 2,
        colorPhase = 3.1f,
        radiusFraction = 0.66f
    ),
    SwirlOrb(
        primaryColor = Color(0xFF799AC7),
        secondaryColor = Color(0xFFB48DC7),
        maxAlpha = 0.32f,
        anchorX = 0.68f,
        anchorY = 0.72f,
        amplitudeX = 0.24f,
        amplitudeY = 0.20f,
        xFreq = 2,
        yFreq = 5,
        phaseX = 0.8f,
        phaseY = 0.7f,
        colorFreq = 3,
        colorPhase = 4.5f,
        radiusFraction = 0.58f
    )
)

private val SWIRL_ORB_COLOR_ORDER: List<Int> = LightOrbs.indices.shuffled()
private val SWIRL_ORB_PHASE_X_OFFSETS: List<Float> = List(LightOrbs.size) { Random.nextFloat() * TWO_PI }
private val SWIRL_ORB_PHASE_Y_OFFSETS: List<Float> = List(LightOrbs.size) { Random.nextFloat() * TWO_PI }
private val SWIRL_ORB_COLOR_PHASE_OFFSETS: List<Float> = List(LightOrbs.size) { Random.nextFloat() * TWO_PI }

private fun Color.withLaunchHueShift(): Color {
    val maxChannel = maxOf(red, green, blue)
    val minChannel = minOf(red, green, blue)
    val delta = maxChannel - minChannel
    val lightness = (maxChannel + minChannel) * 0.5f

    if (delta <= 1e-6f) return this

    val saturation = delta / (1f - abs(2f * lightness - 1f))
    val rawHue = when (maxChannel) {
        red -> ((green - blue) / delta) % 6f
        green -> ((blue - red) / delta) + 2f
        else -> ((red - green) / delta) + 4f
    } * 60f

    val shiftedHue = (((rawHue + SWIRL_START_HUE_SHIFT_DEGREES) % 360f) + 360f) % 360f
    return Color.hsl(
        hue = shiftedHue,
        saturation = saturation.coerceIn(0f, 1f),
        lightness = lightness.coerceIn(0f, 1f),
        alpha = alpha
    )
}

private fun List<SwirlOrb>.withLaunchRandomization(): List<SwirlOrb> =
    mapIndexed { index, orb ->
        val colorSource = this[SWIRL_ORB_COLOR_ORDER[index]]
        orb.copy(
            primaryColor = colorSource.primaryColor.withLaunchHueShift(),
            secondaryColor = colorSource.secondaryColor.withLaunchHueShift(),
            phaseX = orb.phaseX + SWIRL_ORB_PHASE_X_OFFSETS[index],
            phaseY = orb.phaseY + SWIRL_ORB_PHASE_Y_OFFSETS[index],
            colorPhase = orb.colorPhase + SWIRL_ORB_COLOR_PHASE_OFFSETS[index]
        )
    }

private fun Color.adjustLightTheme(
    brightness: Float,
    contrast: Float,
    saturation: Float
): Color {
    val luma = 0.2126f * red + 0.7152f * green + 0.0722f * blue
    val satR = luma + (red - luma) * saturation
    val satG = luma + (green - luma) * saturation
    val satB = luma + (blue - luma) * saturation

    val conR = ((satR - 0.5f) * contrast + 0.5f) * brightness
    val conG = ((satG - 0.5f) * contrast + 0.5f) * brightness
    val conB = ((satB - 0.5f) * contrast + 0.5f) * brightness

    return Color(
        red = conR.coerceIn(0f, 1f),
        green = conG.coerceIn(0f, 1f),
        blue = conB.coerceIn(0f, 1f),
        alpha = alpha
    )
}

private val TunedLightBaseColor = LightBaseColor.adjustLightTheme(
    brightness = LIGHT_BASE_BRIGHTNESS,
    contrast = 1f,
    saturation = 1f
)

private val TunedLightOrbs = LightOrbs
    .withLaunchRandomization()
    .map { orb ->
        orb.copy(
            primaryColor = orb.primaryColor.adjustLightTheme(
                brightness = LIGHT_ORB_BRIGHTNESS,
                contrast = LIGHT_ORB_CONTRAST,
                saturation = LIGHT_ORB_SATURATION
            ),
            secondaryColor = orb.secondaryColor.adjustLightTheme(
                brightness = LIGHT_ORB_BRIGHTNESS,
                contrast = LIGHT_ORB_CONTRAST,
                saturation = LIGHT_ORB_SATURATION
            ),
            maxAlpha = (orb.maxAlpha * LIGHT_ORB_ALPHA_SCALE).coerceIn(0f, 1f)
        )
    }

private val DarkOrbs = listOf(
    SwirlOrb(
        primaryColor = Color(0xFF267D6C),
        secondaryColor = Color(0xFF29668A),
        maxAlpha = 0.46f,
        anchorX = 0.30f,
        anchorY = 0.25f,
        amplitudeX = 0.24f,
        amplitudeY = 0.18f,
        xFreq = 3,
        yFreq = 4,
        phaseX = 2.1f,
        phaseY = -0.5f,
        colorFreq = 2,
        colorPhase = 0.2f,
        radiusFraction = 0.64f
    ),
    SwirlOrb(
        primaryColor = Color(0xFF6B4D96),
        secondaryColor = Color(0xFF8F4A65),
        maxAlpha = 0.44f,
        anchorX = 0.72f,
        anchorY = 0.32f,
        amplitudeX = 0.22f,
        amplitudeY = 0.20f,
        xFreq = 4,
        yFreq = 3,
        phaseX = 0.5f,
        phaseY = 0.4f,
        colorFreq = 3,
        colorPhase = 1.6f,
        radiusFraction = 0.60f
    ),
    SwirlOrb(
        primaryColor = Color(0xFF965E42),
        secondaryColor = Color(0xFF3D7A56),
        maxAlpha = 0.42f,
        anchorX = 0.32f,
        anchorY = 0.74f,
        amplitudeX = 0.24f,
        amplitudeY = 0.18f,
        xFreq = 5,
        yFreq = 3,
        phaseX = 2.5f,
        phaseY = 0.3f,
        colorFreq = 2,
        colorPhase = 3.1f,
        radiusFraction = 0.66f
    ),
    SwirlOrb(
        primaryColor = Color(0xFF3B6299),
        secondaryColor = Color(0xFF734C8A),
        maxAlpha = 0.44f,
        anchorX = 0.68f,
        anchorY = 0.72f,
        amplitudeX = 0.24f,
        amplitudeY = 0.20f,
        xFreq = 2,
        yFreq = 5,
        phaseX = 0.8f,
        phaseY = 0.7f,
        colorFreq = 3,
        colorPhase = 4.5f,
        radiusFraction = 0.58f
    )
)

private val RandomizedDarkOrbs = DarkOrbs.withLaunchRandomization()

@Stable
class SwirlPauseController {
    private val activePauseTokens = mutableStateOf<Set<Any>>(emptySet())
    val isPaused: Boolean
        get() = activePauseTokens.value.isNotEmpty()

    fun setPaused(token: Any, paused: Boolean) {
        val current = activePauseTokens.value
        val updated = if (paused) current + token else current - token
        if (updated != current) {
            activePauseTokens.value = updated
        }
    }
}

val LocalSwirlPauseController = staticCompositionLocalOf<SwirlPauseController?> { null }

@Composable
fun SwirlBackground(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val context = LocalContext.current
    val elapsedSeconds = remember { mutableFloatStateOf(SWIRL_START_ELAPSED_SECONDS) }
    val isPaused = LocalSwirlPauseController.current?.isPaused == true

    LaunchedEffect(context, isPaused) {
        if (isPaused) return@LaunchedEffect

        val animatorScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        if (animatorScale == 0f) return@LaunchedEffect

        var lastRenderNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastRenderNanos == 0L) {
                    lastRenderNanos = frameNanos
                } else {
                    val deltaNanos = frameNanos - lastRenderNanos
                    if (deltaNanos >= MIN_FRAME_INTERVAL_NANOS) {
                        val deltaSeconds = (deltaNanos / 1_000_000_000f).coerceAtMost(0.1f)
                        elapsedSeconds.floatValue =
                            (elapsedSeconds.floatValue + deltaSeconds * animatorScale) % CYCLE_SECONDS
                        lastRenderNanos = frameNanos
                    }
                }
            }
        }
    }

    val baseColor = if (darkTheme) DarkBaseColor else TunedLightBaseColor
    val orbs = if (darkTheme) RandomizedDarkOrbs else TunedLightOrbs
    val midStopFactor = if (darkTheme) DARK_MID_STOP_FACTOR else LIGHT_MID_STOP_FACTOR

    Spacer(
        modifier = modifier
            .graphicsLayer()
            .drawBehind {
            drawRect(color = baseColor)
            if (size.width <= 0f || size.height <= 0f) return@drawBehind

            val baseAngle = (elapsedSeconds.floatValue / CYCLE_SECONDS) * TWO_PI
            val maxDim = max(size.width, size.height)

            orbs.forEach { orb ->
                val cx = size.width * (
                        orb.anchorX + orb.amplitudeX * cos(baseAngle * orb.xFreq + orb.phaseX)
                        )
                val cy = size.height * (
                        orb.anchorY + orb.amplitudeY * sin(baseAngle * orb.yFreq + orb.phaseY)
                        )
                val colorMix = 0.5f + 0.5f * sin(baseAngle * orb.colorFreq + orb.colorPhase)
                val radiusScale = 0.92f + 0.08f * cos(baseAngle * orb.colorFreq + orb.phaseX)
                val radius = maxDim * orb.radiusFraction * radiusScale
                val orbColor = lerp(orb.primaryColor, orb.secondaryColor, colorMix)

                val center = Offset(cx, cy)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to orbColor.copy(alpha = orb.maxAlpha),
                        0.55f to orbColor.copy(alpha = orb.maxAlpha * midStopFactor),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }
    )
}