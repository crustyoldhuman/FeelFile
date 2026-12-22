// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.common

import android.content.Context
import android.content.res.Resources
import android.graphics.BitmapFactory
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.ui.home.LocalSwirlPauseController
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private const val FLIGHT_DURATION_MS = 540f
private const val FLASH_DURATION_MS = 240f
private const val BASE_STAGGER_MS = 120f
private const val MIN_STAGGER_MS = 105f
private const val MIN_SPAWN_GAP_MS = 100f
private const val MAX_STAGGER_WINDOW_MS = 1650f
private const val START_SIZE_BUTTON_HEIGHT_RATIO = 1.45f
private const val END_SIZE_BUTTON_HEIGHT_RATIO = 0.50f
private const val MAX_FRAME_DELTA_MS = 50f
private const val FALLBACK_SPAWN_VIBRATION_DURATION_MS = 35L
private const val MIN_SPAWN_VIBRATION_DURATION_MS = 25L
private const val MIN_SPAWN_VIBRATION_OFF_GAP_MS = 65L
private const val FALLBACK_SPAWN_VIBRATION_AMPLITUDE = 255
private const val DEFAULT_PRIMITIVE_DURATION_MS = 12L
private const val MAX_COMPOSITION_DELAY_MS = 1000L

private val POSITIVE_FLASH_COLOR = Color(0xFF3EDB78)
private val NEUTRAL_FLASH_COLOR = Color(0xFF5BA4F5)
private val NEGATIVE_FLASH_COLOR = Color(0xFFF46066)

data class QueuedFeelingAnimationItem(
    val emotionId: String,
    @param:DrawableRes @get:DrawableRes val iconRes: Int,
    val category: EmotionCategory
)

data class PendingFiledFeelsAnimation(
    val id: Long,
    val items: List<QueuedFeelingAnimationItem>
)

object FiledEmoteBitmapCache {
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()
    private val pinnedForAnimation = ConcurrentHashMap.newKeySet<Int>()

    fun recommendedTargetSizePx(density: Float): Int {
        return (96f * density).roundToInt().coerceIn(128, 256)
    }

    fun get(resId: Int): ImageBitmap? = cache[resId]

    fun pinForAnimation(resIds: Collection<Int>) {
        pinnedForAnimation.clear()
        pinnedForAnimation.addAll(resIds)
    }

    fun releaseAnimationPin() {
        pinnedForAnimation.clear()
        cache.clear()
    }

    suspend fun syncSelection(
        resources: Resources,
        selectedResIds: Collection<Int>,
        targetSizePx: Int
    ) {
        val selectedSet = selectedResIds.toHashSet()
        for (key in cache.keys) {
            if (key !in selectedSet && key !in pinnedForAnimation) {
                cache.remove(key)
            }
        }
        preloadMissing(resources, selectedSet, targetSizePx)
    }

    suspend fun preloadMissing(
        resources: Resources,
        resIds: Collection<Int>,
        targetSizePx: Int
    ) {
        val missing = resIds.distinct().filter { !cache.containsKey(it) }
        if (missing.isEmpty()) return

        withContext(Dispatchers.IO) {
            for (resId in missing) {
                if (cache.containsKey(resId)) continue
                val decoded = decodeSampledBitmap(resources, resId, targetSizePx)
                if (decoded != null) {
                    cache.putIfAbsent(resId, decoded)
                }
            }
        }
    }

    private fun decodeSampledBitmap(
        resources: Resources,
        resId: Int,
        targetSizePx: Int
    ): ImageBitmap? {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeResource(resources, resId, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            return null
        }

        var sampleSize = 1
        val halfWidth = boundsOptions.outWidth / 2
        val halfHeight = boundsOptions.outHeight / 2
        while (halfWidth / sampleSize >= targetSizePx && halfHeight / sampleSize >= targetSizePx) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        return BitmapFactory.decodeResource(resources, resId, decodeOptions)?.asImageBitmap()
    }
}

private class EmoteFlightParticle(
    val bitmap: ImageBitmap?,
    val startX: Float,
    val startY: Float,
    val controlX: Float,
    val controlY: Float,
    val targetX: Float,
    val targetY: Float,
    val startTimeMs: Float,
    val flightDurationMs: Float,
    val impactTimeMs: Float,
    val flashColor: Color,
    val flashCoreColor: Color
)

private class SoundPlayerRef {
    var instance: FiledEmoteSoundPlayer? = null
}

@Composable
fun FiledFeelsAnimationOverlay(
    animation: PendingFiledFeelsAnimation,
    targetButtonRect: Rect,
    onAnimationComplete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (LocalInspectionMode.current) return

    val context = LocalContext.current
    val resources = LocalResources.current
    val density = LocalDensity.current
    val swirlPauseController = LocalSwirlPauseController.current
    val pauseToken = remember { Any() }

    var overlaySize by remember { mutableStateOf(IntSize.Zero) }
    var assetsReady by remember(animation.id) { mutableStateOf(false) }
    val elapsedMsState = remember(animation.id) { mutableFloatStateOf(0f) }
    val soundPlayerRef = remember(animation.id) { SoundPlayerRef() }
    val vibrator = remember(context) { resolveVibrator(context) }

    val targetBitmapPx = remember(density.density) {
        FiledEmoteBitmapCache.recommendedTargetSizePx(density.density)
    }
    val buttonCornerRadiusPx = with(density) { 12.dp.toPx() }
    val buttonFlashStroke = remember(density.density) {
        Stroke(width = with(density) { 1.75.dp.toPx() })
    }

    LaunchedEffect(animation.id) {
        val resIds = animation.items.map { it.iconRes }
        FiledEmoteBitmapCache.pinForAnimation(resIds)
        FiledEmoteBitmapCache.preloadMissing(
            resources = resources,
            resIds = resIds,
            targetSizePx = targetBitmapPx
        )
        val createdPlayer = FiledEmoteSoundPlayer.create(context)
        if (isActive) {
            soundPlayerRef.instance = createdPlayer
            assetsReady = true
        } else {
            createdPlayer?.release()
        }
    }

    DisposableEffect(swirlPauseController, animation.id) {
        swirlPauseController?.setPaused(pauseToken, true)
        onDispose {
            swirlPauseController?.setPaused(pauseToken, false)
            runCatching { vibrator?.cancel() }
            soundPlayerRef.instance?.release()
            soundPlayerRef.instance = null
            FiledEmoteBitmapCache.releaseAnimationPin()
        }
    }

    val isLayoutReady = assetsReady &&
            overlaySize.width > 0 &&
            overlaySize.height > 0 &&
            targetButtonRect != Rect.Zero &&
            targetButtonRect.width > 0f &&
            targetButtonRect.height > 0f

    val randomSeed = remember(animation.id) {
        System.nanoTime() xor (animation.id * -7046029254386353131L)
    }

    val particles = remember(animation.id, randomSeed, isLayoutReady, overlaySize, targetButtonRect) {
        if (!isLayoutReady) {
            emptyList()
        } else {
            buildParticles(
                items = animation.items,
                screenWidth = overlaySize.width.toFloat(),
                screenHeight = overlaySize.height.toFloat(),
                targetButtonRect = targetButtonRect,
                random = Random(randomSeed)
            )
        }
    }

    val startSizePx = targetButtonRect.height * START_SIZE_BUTTON_HEIGHT_RATIO
    val endSizePx = targetButtonRect.height * END_SIZE_BUTTON_HEIGHT_RATIO

    LaunchedEffect(animation.id, isLayoutReady) {
        if (!isLayoutReady) return@LaunchedEffect

        val itemCount = animation.items.size
        val toastMessage = if (itemCount == 1) {
            "1 Feeling Filed"
        } else {
            "$itemCount Feelings Filed"
        }

        val animatorScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)

        if (animatorScale <= 0f || particles.isEmpty()) {
            Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
            FiledEmoteBitmapCache.releaseAnimationPin()
            onAnimationComplete(animation.id)
            return@LaunchedEffect
        }

        val lastImpactTimeMs = particles.maxOf { it.impactTimeMs }
        val lastSpawnTimeMs = particles.maxOf { it.startTimeMs }
        val totalDurationMs = lastImpactTimeMs + FLASH_DURATION_MS
        val triggeredSpawn = BooleanArray(particles.size)
        val soundVolumeScale = if (particles.size <= 3) {
            1f
        } else {
            (1f / sqrt(particles.size / 3f)).coerceIn(0.55f, 1f)
        }
        var lastFrameNanos = 0L
        var elapsedMs = 0f
        var toastShown = false
        var vibrationStarted = false

        while (isActive && elapsedMs < totalDurationMs) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                } else {
                    val rawDeltaMs = ((frameNanos - lastFrameNanos) / 1_000_000f)
                        .coerceIn(0f, MAX_FRAME_DELTA_MS)
                    elapsedMs += rawDeltaMs * animatorScale
                    elapsedMsState.floatValue = elapsedMs
                    lastFrameNanos = frameNanos
                }
            }

            if (!vibrationStarted) {
                vibrationStarted = true
                triggerSpawnWaveformVibration(
                    vibrator = vibrator,
                    particles = particles,
                    animatorScale = animatorScale
                )
            }

            val player = soundPlayerRef.instance
            for (index in particles.indices) {
                if (!triggeredSpawn[index] && elapsedMs >= particles[index].startTimeMs) {
                    triggeredSpawn[index] = true
                    player?.play(volumeScale = soundVolumeScale)
                }
            }

            if (!toastShown && elapsedMs >= lastImpactTimeMs) {
                toastShown = true
                Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
            }
        }

        if (!toastShown) {
            Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
        }

        swirlPauseController?.setPaused(pauseToken, false)
        val visualTimeAfterLastSpawnMs = (totalDurationMs - lastSpawnTimeMs) / animatorScale
        val remainingAudioTailMs =
            (FiledEmoteSoundPlayer.CLIP_DURATION_MS - visualTimeAfterLastSpawnMs).roundToInt()
        if (soundPlayerRef.instance != null && remainingAudioTailMs > 0) {
            delay(remainingAudioTailMs.milliseconds)
        }

        soundPlayerRef.instance?.release()
        soundPlayerRef.instance = null
        FiledEmoteBitmapCache.releaseAnimationPin()
        onAnimationComplete(animation.id)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { overlaySize = it }
    ) {
        if (!isLayoutReady || particles.isEmpty()) return@Canvas

        val elapsedMs = elapsedMsState.floatValue
        val cornerRadius = CornerRadius(buttonCornerRadiusPx, buttonCornerRadiusPx)
        var maxButtonFlashFade = 0f
        var buttonFlashColor = Color.Transparent

        for (index in particles.indices) {
            val particle = particles[index]
            if (elapsedMs < particle.startTimeMs) continue

            if (elapsedMs < particle.impactTimeMs) {
                val rawT = ((elapsedMs - particle.startTimeMs) / particle.flightDurationMs)
                    .coerceIn(0f, 1f)
                val posT = 1f - (1f - rawT).pow(1.85f)
                val inv = 1f - posT

                val cx = inv * inv * particle.startX +
                        2f * inv * posT * particle.controlX +
                        posT * posT * particle.targetX
                val cy = inv * inv * particle.startY +
                        2f * inv * posT * particle.controlY +
                        posT * posT * particle.targetY

                val currentSizePx = startSizePx + (endSizePx - startSizePx) * posT
                val sizeInt = currentSizePx.roundToInt().coerceAtLeast(1)
                val halfSize = sizeInt * 0.5f

                val bitmap = particle.bitmap
                if (bitmap != null) {
                    drawImage(
                        image = bitmap,
                        dstOffset = IntOffset(
                            x = (cx - halfSize).roundToInt(),
                            y = (cy - halfSize).roundToInt()
                        ),
                        dstSize = IntSize(width = sizeInt, height = sizeInt),
                        filterQuality = FilterQuality.Low
                    )
                }
            } else {
                val flashElapsed = elapsedMs - particle.impactTimeMs
                if (flashElapsed <= FLASH_DURATION_MS) {
                    val flashT = (flashElapsed / FLASH_DURATION_MS).coerceIn(0f, 1f)
                    val invFlash = 1f - flashT
                    val fade = invFlash * invFlash

                    val center = Offset(particle.targetX, particle.targetY)
                    drawCircle(
                        color = particle.flashColor,
                        radius = endSizePx * (0.45f + 1.15f * flashT),
                        center = center,
                        alpha = 0.55f * fade
                    )
                    drawCircle(
                        color = particle.flashCoreColor,
                        radius = endSizePx * (0.25f + 0.60f * flashT),
                        center = center,
                        alpha = 0.90f * fade * invFlash
                    )

                    if (fade > maxButtonFlashFade) {
                        maxButtonFlashFade = fade
                        buttonFlashColor = particle.flashColor
                    }
                }
            }
        }

        if (maxButtonFlashFade > 0.001f) {
            drawRoundRect(
                color = buttonFlashColor,
                topLeft = targetButtonRect.topLeft,
                size = targetButtonRect.size,
                cornerRadius = cornerRadius,
                alpha = 0.36f * maxButtonFlashFade
            )
            drawRoundRect(
                color = buttonFlashColor,
                topLeft = targetButtonRect.topLeft,
                size = targetButtonRect.size,
                cornerRadius = cornerRadius,
                alpha = 0.85f * maxButtonFlashFade,
                style = buttonFlashStroke
            )
        }
    }
}

private fun buildParticles(
    items: List<QueuedFeelingAnimationItem>,
    screenWidth: Float,
    screenHeight: Float,
    targetButtonRect: Rect,
    random: Random
): List<EmoteFlightParticle> {
    val count = items.size
    if (count == 0) return emptyList()

    val staggerMs = if (count <= 1) {
        0f
    } else {
        (MAX_STAGGER_WINDOW_MS / (count - 1)).coerceIn(MIN_STAGGER_MS, BASE_STAGGER_MS)
    }
    val minStepMs = (staggerMs * 0.90f).coerceAtLeast(MIN_SPAWN_GAP_MS)
    val maxStepMs = (staggerMs * 1.10f).coerceAtLeast(minStepMs)
    val startSizePx = targetButtonRect.height * START_SIZE_BUTTON_HEIGHT_RATIO
    var currentStartTimeMs = 0f

    return items.mapIndexed { index, item ->
        val startX = screenWidth * random.nextFloatRange(0.10f, 0.90f)
        val startY = screenHeight + startSizePx * random.nextFloatRange(0.55f, 0.90f)
        val targetX = targetButtonRect.center.x +
                random.nextFloatRange(-0.34f, 0.34f) * targetButtonRect.width
        val targetY = targetButtonRect.center.y +
                random.nextFloatRange(-0.18f, 0.18f) * targetButtonRect.height
        val controlX = (startX + random.nextFloatRange(-0.32f, 0.32f) * screenWidth)
            .coerceIn(screenWidth * 0.04f, screenWidth * 0.96f)
        val controlY = startY + (targetY - startY) * random.nextFloatRange(0.28f, 0.68f)
        if (index > 0) {
            currentStartTimeMs += random.nextFloatRange(minStepMs, maxStepMs)
        }
        val startTimeMs = currentStartTimeMs
        val flightDurationMs = FLIGHT_DURATION_MS * random.nextFloatRange(0.86f, 1.16f)
        val flashColor = categoryFlashColor(item.category)

        EmoteFlightParticle(
            bitmap = FiledEmoteBitmapCache.get(item.iconRes),
            startX = startX,
            startY = startY,
            controlX = controlX,
            controlY = controlY,
            targetX = targetX,
            targetY = targetY,
            startTimeMs = startTimeMs,
            flightDurationMs = flightDurationMs,
            impactTimeMs = startTimeMs + flightDurationMs,
            flashColor = flashColor,
            flashCoreColor = lerp(flashColor, Color.White, 0.45f)
        )
    }
}

private fun Random.nextFloatRange(min: Float, max: Float): Float {
    return min + nextFloat() * (max - min)
}

private fun resolveVibrator(context: Context): Vibrator? {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }
    return vibrator?.takeIf { it.hasVibrator() }
}

private fun triggerSpawnWaveformVibration(
    vibrator: Vibrator?,
    particles: List<EmoteFlightParticle>,
    animatorScale: Float
) {
    if (vibrator == null || particles.isEmpty() || animatorScale <= 0f) return

    val sortedStartTimesMs = particles
        .map { (it.startTimeMs / animatorScale).roundToLong().coerceAtLeast(0L) }
        .sorted()

    val effect = buildPrimitiveCompositionEffect(vibrator, sortedStartTimesMs)
        ?: buildWaveformFallbackEffect(vibrator, sortedStartTimesMs, animatorScale)

    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attributes = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA)
            vibrator.vibrate(effect, attributes)
        } else {
            vibrator.vibrate(effect)
        }
    }
}

private fun buildPrimitiveCompositionEffect(
    vibrator: Vibrator,
    sortedStartTimesMs: List<Long>
): VibrationEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null

    val primitiveId = VibrationEffect.Composition.PRIMITIVE_CLICK
    if (!vibrator.areAllPrimitivesSupported(primitiveId)) return null

    val primitiveDurationMs = vibrator.getPrimitiveDurations(primitiveId)
        .firstOrNull()
        ?.takeIf { it > 0 }
        ?.toLong()
        ?: DEFAULT_PRIMITIVE_DURATION_MS

    val composition = VibrationEffect.startComposition()
    var cursorMs = 0L
    for (index in sortedStartTimesMs.indices) {
        val targetStartMs = sortedStartTimesMs[index]
        val offMs = if (index == 0) {
            targetStartMs.coerceIn(0L, MAX_COMPOSITION_DELAY_MS)
        } else {
            (targetStartMs - cursorMs)
                .coerceIn(MIN_SPAWN_VIBRATION_OFF_GAP_MS, MAX_COMPOSITION_DELAY_MS)
        }
        composition.addPrimitive(primitiveId, 1.0f, offMs.toInt())
        cursorMs += offMs + primitiveDurationMs
    }

    return composition.compose()
}

private fun buildWaveformFallbackEffect(
    vibrator: Vibrator,
    sortedStartTimesMs: List<Long>,
    animatorScale: Float
): VibrationEffect {
    val pulseDurationMs = (FALLBACK_SPAWN_VIBRATION_DURATION_MS / animatorScale.coerceAtLeast(1f))
        .roundToLong()
        .coerceIn(MIN_SPAWN_VIBRATION_DURATION_MS, FALLBACK_SPAWN_VIBRATION_DURATION_MS)
    val onAmplitude = if (vibrator.hasAmplitudeControl()) {
        FALLBACK_SPAWN_VIBRATION_AMPLITUDE
    } else {
        VibrationEffect.DEFAULT_AMPLITUDE
    }

    val timings = ArrayList<Long>(sortedStartTimesMs.size * 2 + 1)
    val amplitudes = ArrayList<Int>(sortedStartTimesMs.size * 2 + 1)
    var cursorMs = 0L

    for (index in sortedStartTimesMs.indices) {
        val targetStartMs = sortedStartTimesMs[index]
        val offMs = if (index == 0) {
            targetStartMs
        } else {
            (targetStartMs - cursorMs).coerceAtLeast(MIN_SPAWN_VIBRATION_OFF_GAP_MS)
        }
        if (offMs > 0L) {
            timings.add(offMs)
            amplitudes.add(0)
        }
        timings.add(pulseDurationMs)
        amplitudes.add(onAmplitude)
        cursorMs += offMs + pulseDurationMs
    }

    timings.add(1L)
    amplitudes.add(0)

    return VibrationEffect.createWaveform(
        timings.toLongArray(),
        amplitudes.toIntArray(),
        -1
    )
}

private fun categoryFlashColor(category: EmotionCategory): Color {
    return when (category) {
        EmotionCategory.POSITIVE -> POSITIVE_FLASH_COLOR
        EmotionCategory.NEUTRAL -> NEUTRAL_FLASH_COLOR
        EmotionCategory.NEGATIVE -> NEGATIVE_FLASH_COLOR
    }
}