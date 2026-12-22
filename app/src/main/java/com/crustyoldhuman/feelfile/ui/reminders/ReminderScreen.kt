// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.reminders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.crustyoldhuman.feelfile.ui.common.rememberStaggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.common.staggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.home.LocalSwirlPauseController
import com.crustyoldhuman.feelfile.ui.theme.FeelFileCardDefaults
import com.crustyoldhuman.feelfile.ui.theme.FeelFileTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.DayOfWeek

@Composable
fun RemindersScreen(
    uiState: RemindersUiState,
    onDayToggle: (DayOfWeek) -> Unit,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onMinuteSelect: (Int) -> Unit,
    onAmPmSelect: (Boolean) -> Unit,
    onAddReminder: () -> Unit,
    onToggleReminderEnabled: (Long, Boolean) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val swirlPauseController = LocalSwirlPauseController.current
    val scrollPauseToken = remember { Any() }
    val entranceState = rememberStaggeredRiseEntrance(
        maxStaggerIndex = 8,
        staggerStepMs = 42f,
        itemDurationMs = 330f
    )
    val firstAnimatedIndex = remember { listState.firstVisibleItemIndex }

    LaunchedEffect(swirlPauseController, listState) {
        if (swirlPauseController != null) {
            snapshotFlow { listState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { paused ->
                    swirlPauseController.setPaused(scrollPauseToken, paused)
                }
        }
    }

    DisposableEffect(swirlPauseController) {
        onDispose {
            swirlPauseController?.setPaused(scrollPauseToken, false)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                BackArrowIcon()
            }

            Text(
                text = "Set Reminders",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        HorizontalDivider()

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val hasNotificationBanner = !uiState.hasNotificationPermission
            val hasExactAlarmBanner = !uiState.canScheduleExactAlarms
            val exactAlarmBannerIndex = if (hasNotificationBanner) 1 else 0
            val creatorIndex = exactAlarmBannerIndex + if (hasExactAlarmBanner) 1 else 0
            val headerIndex = creatorIndex + 1
            val listStartIndex = headerIndex + 1

            if (hasNotificationBanner) {
                item(key = "notification_permission_banner") {
                    PermissionBanner(
                        message = "Notification permission is required for reminders to appear.",
                        buttonLabel = "Allow Notifications",
                        onActionClick = onRequestNotificationPermission,
                        modifier = Modifier.staggeredRiseEntrance(
                            state = entranceState,
                            staggerIndex = -firstAnimatedIndex
                        )
                    )
                }
            }

            if (hasExactAlarmBanner) {
                item(key = "exact_alarm_permission_banner") {
                    PermissionBanner(
                        message = "Alarms & reminders access is required for reminders to fire on time.",
                        buttonLabel = "Allow Exact Alarms",
                        onActionClick = onRequestExactAlarmPermission,
                        modifier = Modifier.staggeredRiseEntrance(
                            state = entranceState,
                            staggerIndex = exactAlarmBannerIndex - firstAnimatedIndex
                        )
                    )
                }
            }

            item(key = "reminder_creator") {
                ReminderCreatorCard(
                    selectedDays = uiState.selectedDays,
                    hour12 = uiState.hour12,
                    minute = uiState.minute,
                    isPm = uiState.isPm,
                    errorMessage = uiState.errorMessage,
                    onDayToggle = onDayToggle,
                    onHourChange = onHourChange,
                    onMinuteChange = onMinuteChange,
                    onMinuteSelect = onMinuteSelect,
                    onAmPmSelect = onAmPmSelect,
                    onAddReminder = onAddReminder,
                    modifier = Modifier.staggeredRiseEntrance(
                        state = entranceState,
                        staggerIndex = creatorIndex - firstAnimatedIndex
                    )
                )
            }

            item(key = "scheduled_header") {
                Text(
                    text = "Scheduled Reminders",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .staggeredRiseEntrance(
                            state = entranceState,
                            staggerIndex = headerIndex - firstAnimatedIndex
                        )
                        .padding(top = 8.dp)
                )
            }

            if (uiState.reminders.isEmpty()) {
                item(key = "empty_reminders") {
                    Text(
                        text = "No reminders set yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .staggeredRiseEntrance(
                                state = entranceState,
                                staggerIndex = listStartIndex - firstAnimatedIndex
                            )
                            .padding(vertical = 8.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = uiState.reminders,
                    key = { _, reminder -> reminder.id }
                ) { index, reminder ->
                    ReminderItemCard(
                        reminder = reminder,
                        onToggleEnabled = { enabled ->
                            onToggleReminderEnabled(reminder.id, enabled)
                        },
                        onDelete = { onDeleteReminder(reminder.id) },
                        modifier = Modifier.staggeredRiseEntrance(
                            state = entranceState,
                            staggerIndex = listStartIndex + index - firstAnimatedIndex
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionBanner(
    message: String,
    buttonLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        colors = FeelFileCardDefaults.outlinedCardColors(),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Button(onClick = onActionClick) {
                Text(text = buttonLabel)
            }
        }
    }
}

@Composable
private fun ReminderCreatorCard(
    selectedDays: Set<DayOfWeek>,
    hour12: Int,
    minute: Int,
    isPm: Boolean,
    errorMessage: String?,
    onDayToggle: (DayOfWeek) -> Unit,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onMinuteSelect: (Int) -> Unit,
    onAmPmSelect: (Boolean) -> Unit,
    onAddReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        colors = FeelFileCardDefaults.accentOutlinedCardColors(),
        border = FeelFileCardDefaults.accentCardBorder(),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RemindersViewModel.DAYS_SUNDAY_TO_SATURDAY.forEach { day ->
                    val isSelected = day in selectedDays
                    DaySelectorChip(
                        label = RemindersViewModel.shortDayLabel(day),
                        isSelected = isSelected,
                        onClick = { onDayToggle(day) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeUnitStepper(
                    value = hour12.toString().padStart(2, '0'),
                    onIncrement = { onHourChange(1) },
                    onDecrement = { onHourChange(-1) }
                )

                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                TimeUnitStepper(
                    value = minute.toString().padStart(2, '0'),
                    onIncrement = { onMinuteChange(1) },
                    onDecrement = { onMinuteChange(-1) }
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AmPmChip(
                        label = "AM",
                        isSelected = !isPm,
                        onClick = { onAmPmSelect(false) }
                    )
                    AmPmChip(
                        label = "PM",
                        isSelected = isPm,
                        onClick = { onAmPmSelect(true) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                listOf(0, 15, 30, 45).forEach { presetMinute ->
                    val isSelected = minute == presetMinute
                    Surface(
                        onClick = { onMinuteSelect(presetMinute) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            FeelFileCardDefaults.accentControlContainerColor()
                        },
                        contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(
                                1.dp,
                                FeelFileCardDefaults.accentControlBorderColor().copy(alpha = 0.55f)
                            )
                        }
                    ) {
                        Text(
                            text = ":${presetMinute.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = onAddReminder,
                enabled = selectedDays.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(text = "Add Reminder")
            }
        }
    }
}

@Composable
private fun DaySelectorChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        FeelFileCardDefaults.accentControlContainerColor()
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
    }
    val border = if (isSelected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, FeelFileCardDefaults.accentControlBorderColor().copy(alpha = 0.55f))
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        )
    }
}

@Composable
private fun TimeUnitStepper(
    value: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonColors = ButtonDefaults.outlinedButtonColors(
        containerColor = FeelFileCardDefaults.accentControlContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface
    )
    val buttonBorder = BorderStroke(1.dp, FeelFileCardDefaults.accentControlBorderColor())

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedButton(
            onClick = onIncrement,
            colors = buttonColors,
            border = buttonBorder,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text(text = "▲")
        }

        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        OutlinedButton(
            onClick = onDecrement,
            colors = buttonColors,
            border = buttonBorder,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text(text = "▼")
        }
    }
}

@Composable
private fun AmPmChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            FeelFileCardDefaults.accentControlContainerColor()
        },
        contentColor = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
        },
        border = if (isSelected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, FeelFileCardDefaults.accentControlBorderColor().copy(alpha = 0.55f))
        },
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ReminderItemCard(
    reminder: ReminderListItem,
    onToggleEnabled: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        colors = FeelFileCardDefaults.outlinedCardColors(),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.formattedTime,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = reminder.formattedDays,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = reminder.isEnabled,
                onCheckedChange = onToggleEnabled
            )

            Spacer(modifier = Modifier.width(4.dp))

            TextButton(onClick = onDelete) {
                Text(text = "Delete")
            }
        }
    }
}

@Composable
private fun BackArrowIcon(modifier: Modifier = Modifier) {
    val iconColor = LocalContentColor.current
    Canvas(
        modifier = modifier
            .size(28.dp)
            .semantics { contentDescription = "Back" }
    ) {
        val strokeWidth = 2.5.dp.toPx()
        val cy = size.height / 2f
        val leftX = size.width * 0.18f
        val rightX = size.width * 0.82f
        val wingX = size.width * 0.44f
        val topY = size.height * 0.24f
        val bottomY = size.height * 0.76f

        val path = Path().apply {
            moveTo(rightX, cy)
            lineTo(leftX, cy)
            moveTo(wingX, topY)
            lineTo(leftX, cy)
            lineTo(wingX, bottomY)
        }
        drawPath(
            path = path,
            color = iconColor,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RemindersScreenPreview() {
    FeelFileTheme {
        RemindersScreen(
            uiState = RemindersUiState(
                reminders = listOf(
                    ReminderListItem(
                        id = 1L,
                        formattedTime = "9:00 AM",
                        formattedDays = "Sun, Wed, Fri",
                        isEnabled = true
                    ),
                    ReminderListItem(
                        id = 2L,
                        formattedTime = "8:30 PM",
                        formattedDays = "Every day",
                        isEnabled = false
                    )
                ),
                selectedDays = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
            ),
            onDayToggle = {},
            onHourChange = {},
            onMinuteChange = {},
            onMinuteSelect = {},
            onAmPmSelect = {},
            onAddReminder = {},
            onToggleReminderEnabled = { _, _ -> },
            onDeleteReminder = {},
            onRequestNotificationPermission = {},
            onRequestExactAlarmPermission = {},
            onBackClick = {}
        )
    }
}