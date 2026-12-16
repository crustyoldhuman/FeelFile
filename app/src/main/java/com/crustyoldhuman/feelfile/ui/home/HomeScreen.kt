// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
@file:Suppress("SpellCheckingInspection")

package com.crustyoldhuman.feelfile.ui.home

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.crustyoldhuman.feelfile.BuildConfig
import com.crustyoldhuman.feelfile.R
import com.crustyoldhuman.feelfile.data.AppUpdateInfo
import com.crustyoldhuman.feelfile.ui.common.FiledFeelsAnimationOverlay
import com.crustyoldhuman.feelfile.ui.common.rememberStaggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.common.staggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.theme.FeelFileTheme
import kotlin.random.Random
import kotlinx.coroutines.isActive

private const val BUTTON_HUE_CYCLE_SECONDS = 36f
private const val BUTTON_MIN_FRAME_INTERVAL_NANOS = 40_000_000L
private val BUTTON_START_HUE_DEGREES: Float = Random.nextFloat() * 360f
private const val BUTTON_GRADIENT_HUE_SPREAD = 36f
private const val BUTTON_STAGGER_HUE_DEGREES = 22f

private const val LIGHT_BUTTON_SATURATION = 0.32f
private const val LIGHT_BUTTON_LIGHTNESS = 0.34f
private const val LIGHT_BUTTON_ALPHA = 1.0f

private const val DARK_BUTTON_SATURATION = 0.28f
private const val DARK_BUTTON_LIGHTNESS = 0.38f
private const val DARK_BUTTON_ALPHA = 1.0f

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onInfoClick: () -> Unit,
    onDismissInfoDialog: () -> Unit,
    onOpenAppLicenseClick: () -> Unit,
    onOpenEmojiLicenseClick: () -> Unit,
    onDismissLicenseDialog: () -> Unit,
    onDownloadUpdateClick: () -> Unit,
    onCancelUpdateClick: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onFileFeelsClick: () -> Unit,
    onViewHistoryClick: () -> Unit,
    onSetRemindersClick: () -> Unit,
    onFiledAnimationCompleted: (Long) -> Unit,
    fileFeelsContent: @Composable (Modifier) -> Unit,
    historyContent: @Composable (Modifier) -> Unit,
    remindersContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    val swirlPauseController = remember { SwirlPauseController() }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    var feelFileButtonBoundsInOverlay by remember { mutableStateOf(Rect.Zero) }

    CompositionLocalProvider(LocalSwirlPauseController provides swirlPauseController) {
        Box(modifier = modifier.fillMaxSize()) {
            SwirlBackground(modifier = Modifier.fillMaxSize())

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground
            ) { innerPadding ->
                val contentInsetOffset = with(density) {
                    Offset(
                        x = innerPadding.calculateLeftPadding(layoutDirection).toPx(),
                        y = innerPadding.calculateTopPadding().toPx()
                    )
                }
                AnimatedContent(
                targetState = uiState.activeDestination,
                transitionSpec = {
                    val transition = when {
                        initialState == HomeDestination.HOME && targetState != HomeDestination.HOME -> {
                            (slideInHorizontally(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                initialOffsetX = { (it * 0.16f).toInt() }
                            ) + fadeIn(tween(260, easing = FastOutSlowInEasing))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                                        targetOffsetX = { -(it * 0.08f).toInt() }
                                    ) + fadeOut(tween(180)))
                        }
                        targetState == HomeDestination.HOME && initialState != HomeDestination.HOME -> {
                            (slideInHorizontally(
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                initialOffsetX = { -(it * 0.10f).toInt() }
                            ) + fadeIn(tween(240, easing = FastOutSlowInEasing))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                                        targetOffsetX = { (it * 0.16f).toInt() }
                                    ) + fadeOut(tween(180)))
                        }
                        else -> {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        }
                    }
                    transition.using(SizeTransform(clip = false))
                },
                label = "HomeDestinationTransition"
            ) { destination ->
                when (destination) {
                    HomeDestination.HOME -> {
                        HomeContent(
                            title = uiState.title,
                            onInfoClick = onInfoClick,
                            onFileFeelsClick = onFileFeelsClick,
                            onViewHistoryClick = onViewHistoryClick,
                            onSetRemindersClick = onSetRemindersClick,
                            onFeelFileButtonBoundsChanged = { boundsInHome ->
                                feelFileButtonBoundsInOverlay =
                                    boundsInHome.translate(contentInsetOffset)
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                    HomeDestination.FILE_FEELS -> {
                        fileFeelsContent(Modifier.padding(innerPadding))
                    }
                    HomeDestination.HISTORY -> {
                        historyContent(Modifier.padding(innerPadding))
                    }
                    HomeDestination.REMINDERS -> {
                        remindersContent(Modifier.padding(innerPadding))
                    }
                }
                }
            }

            val pendingFiledAnimation = uiState.pendingFiledAnimation
            if (uiState.activeDestination == HomeDestination.HOME && pendingFiledAnimation != null) {
                FiledFeelsAnimationOverlay(
                    animation = pendingFiledAnimation,
                    targetButtonRect = feelFileButtonBoundsInOverlay,
                    onAnimationComplete = onFiledAnimationCompleted
                )
            }

            val availableUpdate = uiState.availableUpdate
            if (uiState.isUpdateDialogVisible && availableUpdate != null) {
                UpdateAvailableDialog(
                    releaseUrl = availableUpdate.releaseUrl,
                    onDownloadClick = onDownloadUpdateClick,
                    onCancelClick = onCancelUpdateClick,
                    onDismiss = onDismissUpdateDialog
                )
            }

            if (uiState.isInfoDialogVisible) {
                FeelFileInfoDialog(
                    availableUpdate = availableUpdate,
                    onOpenAppLicenseClick = onOpenAppLicenseClick,
                    onOpenEmojiLicenseClick = onOpenEmojiLicenseClick,
                    onDismiss = onDismissInfoDialog
                )
            }

            if (uiState.isLicenseDialogVisible) {
                LicenseDialog(
                    title = uiState.licenseDialogTitle,
                    licenseText = uiState.licenseText,
                    onDismiss = onDismissLicenseDialog
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    title: String,
    onInfoClick: () -> Unit,
    onFileFeelsClick: () -> Unit,
    onViewHistoryClick: () -> Unit,
    onSetRemindersClick: () -> Unit,
    onFeelFileButtonBoundsChanged: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val context = LocalContext.current
    val isPaused = LocalSwirlPauseController.current?.isPaused == true
    val hueProgress = remember { mutableFloatStateOf(0f) }
    var homeBoxCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var feelFileButtonCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val entranceState = rememberStaggeredRiseEntrance(
        maxStaggerIndex = 2,
        staggerStepMs = 70f,
        itemDurationMs = 340f
    )

    fun reportFeelFileButtonBounds() {
        val root = homeBoxCoordinates?.takeIf { it.isAttached } ?: return
        val button = feelFileButtonCoordinates?.takeIf { it.isAttached } ?: return
        val size = button.size
        if (size.width <= 0 || size.height <= 0) return
        val topLeft = root.localPositionOf(button, Offset.Zero)
        onFeelFileButtonBoundsChanged(
            Rect(
                left = topLeft.x,
                top = topLeft.y,
                right = topLeft.x + size.width,
                bottom = topLeft.y + size.height
            )
        )
    }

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
                    if (deltaNanos >= BUTTON_MIN_FRAME_INTERVAL_NANOS) {
                        val deltaSeconds = (deltaNanos / 1_000_000_000f).coerceAtMost(0.1f)
                        val deltaProgress = (deltaSeconds * animatorScale) / BUTTON_HUE_CYCLE_SECONDS
                        hueProgress.floatValue = (hueProgress.floatValue + deltaProgress) % 1f
                        lastRenderNanos = frameNanos
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onPlaced { coordinates ->
                homeBoxCoordinates = coordinates
                reportFeelFileButtonBounds()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = if (darkTheme) Color.White else Color.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(48.dp))

            HueShiftingButton(
                label = "File your Feels",
                iconRes = R.drawable.ic_file_cabinet,
                darkTheme = darkTheme,
                hueOffsetDegrees = 0f,
                progressProvider = { hueProgress.floatValue },
                onClick = onFileFeelsClick,
                modifier = Modifier.staggeredRiseEntrance(entranceState, 0)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onPlaced { coordinates ->
                        feelFileButtonCoordinates = coordinates
                        reportFeelFileButtonBounds()
                    }
            ) {
                HueShiftingButton(
                    label = "Your FeelFile",
                    iconRes = R.drawable.ic_folder_search,
                    darkTheme = darkTheme,
                    hueOffsetDegrees = BUTTON_STAGGER_HUE_DEGREES,
                    progressProvider = { hueProgress.floatValue },
                    onClick = onViewHistoryClick,
                    modifier = Modifier.staggeredRiseEntrance(entranceState, 1)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            HueShiftingButton(
                label = "Set Reminders",
                iconRes = R.drawable.ic_alarm_clock,
                darkTheme = darkTheme,
                hueOffsetDegrees = BUTTON_STAGGER_HUE_DEGREES * 2f,
                progressProvider = { hueProgress.floatValue },
                onClick = onSetRemindersClick,
                modifier = Modifier.staggeredRiseEntrance(entranceState, 2)
            )
        }

        Text(
            text = "FeelFile Info",
            style = MaterialTheme.typography.labelLarge,
            color = if (darkTheme) Color(0xFFB0B0B0) else Color(0xFF555555),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onInfoClick
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun HueShiftingButton(
    label: String,
    @DrawableRes iconRes: Int,
    darkTheme: Boolean,
    hueOffsetDegrees: Float,
    progressProvider: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonShape = RoundedCornerShape(12.dp)
    val buttonTextStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp)
    val saturation = if (darkTheme) DARK_BUTTON_SATURATION else LIGHT_BUTTON_SATURATION
    val lightness = if (darkTheme) DARK_BUTTON_LIGHTNESS else LIGHT_BUTTON_LIGHTNESS
    val alpha = if (darkTheme) DARK_BUTTON_ALPHA else LIGHT_BUTTON_ALPHA

    Button(
        onClick = onClick,
        shape = buttonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White
        ),
        border = BorderStroke(
            width = 1.dp,
            color = Color.White.copy(alpha = if (darkTheme) 0.22f else 0.16f)
        ),
        elevation = null,
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(buttonShape)
            .drawBehind {
                val baseHue = BUTTON_START_HUE_DEGREES + progressProvider() * 360f + hueOffsetDegrees
                val startColor = hslColor(baseHue, saturation, lightness, alpha)
                val endColor = hslColor(baseHue + BUTTON_GRADIENT_HUE_SPREAD, saturation, lightness, alpha)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(startColor, endColor),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
            }
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = buttonTextStyle
        )
    }
}

private fun hslColor(
    hueDegrees: Float,
    saturation: Float,
    lightness: Float,
    alpha: Float
): Color {
    val wrappedHue = ((hueDegrees % 360f) + 360f) % 360f
    return Color.hsl(
        hue = wrappedHue,
        saturation = saturation.coerceIn(0f, 1f),
        lightness = lightness.coerceIn(0f, 1f),
        alpha = alpha.coerceIn(0f, 1f)
    )
}

@Composable
private fun FeelFileInfoDialog(
    availableUpdate: AppUpdateInfo?,
    onOpenAppLicenseClick: () -> Unit,
    onOpenEmojiLicenseClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val openUrl: (String) -> Unit = { url ->
        runCatching { uriHandler.openUri(url) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f),
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "FeelFile v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Created with love on 11/29/2026",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "by crustyoldhuman",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    InfoLinkText(
                        label = "FeelFile GitHub Page (Help & Info)",
                        onClick = {
                            openUrl("https://github.com/crustyoldhuman/FeelFile")
                        }
                    )
                }

                if (availableUpdate != null) {
                    UpdateAvailableInfoLine(
                        releaseUrl = availableUpdate.releaseUrl,
                        onOpenUrl = openUrl
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Copyright (C) 2026 Kevin Stanislawski",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Licensed under GNU GPL v3.0. This program comes with ABSOLUTELY NO WARRANTY.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                    InfoLinkText(
                        label = "GNU GPL v3.0 license",
                        onClick = onOpenAppLicenseClick
                    )
                    InfoLinkText(
                        label = "Microsoft Fluent 3D Emoji license",
                        onClick = onOpenEmojiLicenseClick
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Like weird video games? Check out crusty below:",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    InfoLinkText(
                        label = "https://www.twitch.tv/crustyoldhuman",
                        onClick = { openUrl("https://www.twitch.tv/crustyoldhuman") }
                    )
                    InfoLinkText(
                        label = "https://www.youtube.com/@crustyoldhuman",
                        onClick = { openUrl("https://www.youtube.com/@crustyoldhuman") }
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Check out my other programs on GitHub or the Microsoft store:",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    InfoLinkText(
                        label = "Microsoft Store Apps",
                        onClick = {
                            openUrl("https://apps.microsoft.com/search/publisher?name=crustyoldhuman")
                        }
                    )
                    InfoLinkText(
                        label = "GitHub projects",
                        onClick = { openUrl("https://github.com/crustyoldhuman") }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Close")
            }
        }
    )
}

@Composable
private fun InfoLinkText(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium.copy(
            textDecoration = TextDecoration.Underline
        ),
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun LicenseDialog(
    title: String,
    licenseText: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f),
        title = {
            Text(
                text = title,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = licenseText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Close")
            }
        }
    )
}

@Composable
private fun UpdateAvailableDialog(
    releaseUrl: String,
    onDownloadClick: () -> Unit,
    onCancelClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.92f),
        title = {
            Text(
                text = "Update available",
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(
                text = "FeelFile has a new version out! Click \"Download Page\" below to be taken to the update page, or \"Cancel\" to do it later. To find the download page later, click \"FeelFile Info\" on the home page.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDownloadClick()
                    runCatching { uriHandler.openUri(releaseUrl) }
                }
            ) {
                Text(text = "Download Page")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelClick) {
                Text(text = "Cancel")
            }
        }
    )
}

@Composable
private fun UpdateAvailableInfoLine(
    releaseUrl: String,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val animationsEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f) != 0f
    }

    val pulseAlpha = if (animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "UpdateAvailablePulse")
        val animatedAlpha by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "UpdateAvailablePulseAlpha"
        )
        animatedAlpha
    } else {
        1f
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "Update Available!",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic
            ),
            color = MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha),
            textAlign = TextAlign.Center
        )
        InfoLinkText(
            label = "Click here to go to the update page now.",
            onClick = { onOpenUrl(releaseUrl) }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    FeelFileTheme {
        HomeScreen(
            uiState = HomeUiState(),
            onInfoClick = {},
            onDismissInfoDialog = {},
            onOpenAppLicenseClick = {},
            onOpenEmojiLicenseClick = {},
            onDismissLicenseDialog = {},
            onDownloadUpdateClick = {},
            onCancelUpdateClick = {},
            onDismissUpdateDialog = {},
            onFileFeelsClick = {},
            onViewHistoryClick = {},
            onSetRemindersClick = {},
            onFiledAnimationCompleted = {},
            fileFeelsContent = {},
            historyContent = {},
            remindersContent = {}
        )
    }
}