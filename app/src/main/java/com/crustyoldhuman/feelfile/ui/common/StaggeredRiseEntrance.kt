// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import com.crustyoldhuman.feelfile.ui.home.LocalSwirlPauseController
import kotlinx.coroutines.flow.distinctUntilChanged

private val RISE_DISTANCE = 120.dp
private const val RISE_OVERSHOOT = 1.15f

@Stable
class StaggeredRiseEntranceState(
    internal val progressAnimatable: Animatable<Float, AnimationVector1D>,
    val maxStaggerIndex: Int,
    internal val staggerStepMs: Float,
    internal val itemDurationMs: Float,
    initiallyFinished: Boolean
) {
    private val _isFinished = mutableStateOf(initiallyFinished)
    val isFinished: Boolean
        get() = _isFinished.value

    val totalDurationMs: Int = (itemDurationMs + maxStaggerIndex.coerceAtLeast(0) * staggerStepMs)
        .toInt()
        .coerceAtLeast(1)

    internal suspend fun run() {
        progressAnimatable.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = totalDurationMs,
                easing = LinearEasing
            )
        )
        _isFinished.value = true
    }
}

@Composable
fun rememberStaggeredRiseEntrance(
    key: Any? = Unit,
    maxStaggerIndex: Int,
    staggerStepMs: Float,
    itemDurationMs: Float = 330f,
    shouldStart: Boolean = true
): StaggeredRiseEntranceState {
    val isInspection = LocalInspectionMode.current
    val swirlPauseController = LocalSwirlPauseController.current
    val pauseToken = remember { Any() }

    val state = remember(key, isInspection, maxStaggerIndex, staggerStepMs, itemDurationMs) {
        StaggeredRiseEntranceState(
            progressAnimatable = Animatable(if (isInspection) 1f else 0f),
            maxStaggerIndex = maxStaggerIndex,
            staggerStepMs = staggerStepMs,
            itemDurationMs = itemDurationMs,
            initiallyFinished = isInspection
        )
    }

    LaunchedEffect(swirlPauseController, state, shouldStart) {
        if (swirlPauseController != null) {
            if (!shouldStart) {
                swirlPauseController.setPaused(pauseToken, false)
                return@LaunchedEffect
            }
            snapshotFlow { !state.isFinished }
                .distinctUntilChanged()
                .collect { paused ->
                    swirlPauseController.setPaused(pauseToken, paused)
                }
        }
    }

    DisposableEffect(swirlPauseController) {
        onDispose {
            swirlPauseController?.setPaused(pauseToken, false)
        }
    }

    if (!isInspection && shouldStart) {
        LaunchedEffect(state) {
            if (!state.isFinished) {
                state.run()
            }
        }
    }

    return state
}

fun Modifier.staggeredRiseEntrance(
    state: StaggeredRiseEntranceState,
    staggerIndex: Int,
    animateVerticalScale: Boolean = true
): Modifier {
    if (state.isFinished || staggerIndex !in 0..state.maxStaggerIndex) {
        return this
    }
    val totalDurationMs = state.totalDurationMs.toFloat()
    val staggerStepMs = state.staggerStepMs
    val itemDurationMs = state.itemDurationMs
    return graphicsLayer {
        val progress = state.progressAnimatable.value
        if (progress >= 1f) return@graphicsLayer

        val elapsedMs = progress * totalDurationMs
        val startMs = staggerIndex * staggerStepMs
        val rawT = ((elapsedMs - startMs) / itemDurationMs).coerceIn(0f, 1f)

        val shifted = rawT - 1f
        val eased = 1f +
                (RISE_OVERSHOOT + 1f) * shifted * shifted * shifted +
                RISE_OVERSHOOT * shifted * shifted

        translationY = RISE_DISTANCE.toPx() * (1f - eased)
        alpha = (rawT * 1.8f).coerceIn(0f, 1f)
        val scale = 0.9f + 0.1f * eased
        scaleX = scale
        scaleY = if (animateVerticalScale) scale else 1f
    }
}