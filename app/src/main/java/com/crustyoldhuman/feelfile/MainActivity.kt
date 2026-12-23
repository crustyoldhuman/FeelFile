// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import com.crustyoldhuman.feelfile.export.ExportFileFormat
import com.crustyoldhuman.feelfile.reminders.ReminderNotificationHelper
import com.crustyoldhuman.feelfile.reminders.ReminderScheduler
import com.crustyoldhuman.feelfile.ui.common.FiledEmoteBitmapCache
import com.crustyoldhuman.feelfile.ui.filefeels.FileFeelsScreen
import com.crustyoldhuman.feelfile.ui.filefeels.FileFeelsViewModel
import com.crustyoldhuman.feelfile.ui.history.HistoryScreen
import com.crustyoldhuman.feelfile.ui.history.HistoryStatusDialog
import com.crustyoldhuman.feelfile.ui.history.HistoryViewModel
import com.crustyoldhuman.feelfile.ui.home.HomeDestination
import com.crustyoldhuman.feelfile.ui.home.HomeScreen
import com.crustyoldhuman.feelfile.ui.home.HomeViewModel
import com.crustyoldhuman.feelfile.ui.reminders.RemindersScreen
import com.crustyoldhuman.feelfile.ui.reminders.RemindersViewModel
import com.crustyoldhuman.feelfile.ui.theme.FeelFileTheme

class MainActivity : ComponentActivity() {

    private lateinit var homeViewModel: HomeViewModel
    private lateinit var fileFeelsViewModel: FileFeelsViewModel
    private lateinit var historyViewModel: HistoryViewModel
    private lateinit var remindersViewModel: RemindersViewModel
    private lateinit var reminderScheduler: ReminderScheduler

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshReminderPermissions()
    }

    private val exportHtmlHistoryLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFileFormat.HTML.mimeType)
    ) { uri ->
        if (uri == null) {
            historyViewModel.onExportCancelled()
        } else {
            writePendingExport(uri)
        }
    }

    private val exportPdfHistoryLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFileFormat.PDF.mimeType)
    ) { uri ->
        if (uri == null) {
            historyViewModel.onExportCancelled()
        } else {
            writePendingExport(uri)
        }
    }

    private val importHistoryLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            historyViewModel.onImportCancelled()
        } else {
            readHtmlImport(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderNotificationHelper.ensureNotificationChannel(applicationContext)

        val repository = FeelLogRepository.getInstance(applicationContext)
        reminderScheduler = ReminderScheduler(applicationContext)

        homeViewModel = ViewModelProvider(
            this,
            HomeViewModel.factory(repository)
        )[HomeViewModel::class.java]
        fileFeelsViewModel = ViewModelProvider(
            this,
            FileFeelsViewModel.factory(repository)
        )[FileFeelsViewModel::class.java]
        historyViewModel = ViewModelProvider(
            this,
            HistoryViewModel.factory(repository)
        )[HistoryViewModel::class.java]
        remindersViewModel = ViewModelProvider(
            this,
            RemindersViewModel.factory(repository, reminderScheduler)
        )[RemindersViewModel::class.java]

        refreshReminderPermissions()
        if (savedInstanceState == null) {
            handleLaunchIntent(intent, fromNewIntent = false)
        }

        setContent {
            FeelFileTheme {
                val homeUiState by homeViewModel.uiState.collectAsState()
                val fileFeelsUiState by fileFeelsViewModel.uiState.collectAsState()
                val historyUiState by historyViewModel.uiState.collectAsState()
                val remindersUiState by remindersViewModel.uiState.collectAsState()

                LaunchedEffect(fileFeelsUiState.isSaved) {
                    if (fileFeelsUiState.isSaved) {
                        val savedAnimationItems = fileFeelsUiState.savedAnimationEmotions
                        FiledEmoteBitmapCache.pinForAnimation(
                            savedAnimationItems.map { it.iconRes }
                        )
                        fileFeelsViewModel.onSaveHandled()
                        homeViewModel.onNavigateHomeWithFiledAnimation(savedAnimationItems)
                    }
                }

                LaunchedEffect(historyUiState.pendingExport) {
                    val exportRequest = historyUiState.pendingExport ?: return@LaunchedEffect
                    historyViewModel.onExportPickerLaunched()
                    when (exportRequest.format) {
                        ExportFileFormat.HTML -> exportHtmlHistoryLauncher.launch(exportRequest.fileName)
                        ExportFileFormat.PDF -> exportPdfHistoryLauncher.launch(exportRequest.fileName)
                    }
                }

                LaunchedEffect(historyUiState.pendingImportPicker) {
                    if (!historyUiState.pendingImportPicker) return@LaunchedEffect
                    historyViewModel.onImportPickerLaunched()
                    importHistoryLauncher.launch(arrayOf("text/html", "application/xhtml+xml"))
                }

                BackHandler(enabled = homeUiState.activeDestination != HomeDestination.HOME) {
                    when (homeUiState.activeDestination) {
                        HomeDestination.FILE_FEELS -> {
                            fileFeelsViewModel.onMenuExpandedChanged(false)
                            fileFeelsViewModel.onDismissCustomEmotionMenu()
                            fileFeelsViewModel.onDismissAddFeelingDialog()
                        }
                        HomeDestination.HISTORY -> {
                            historyViewModel.onFinishEditing()
                        }
                        else -> Unit
                    }
                    homeViewModel.onNavigateHome()
                }

                HomeScreen(
                    uiState = homeUiState,
                    onInfoClick = homeViewModel::onOpenInfoDialog,
                    onDismissInfoDialog = homeViewModel::onDismissInfoDialog,
                    onOpenAppLicenseClick = ::openAppLicense,
                    onOpenEmojiLicenseClick = ::openEmojiLicense,
                    onDismissLicenseDialog = homeViewModel::onDismissLicenseDialog,
                    onDownloadUpdateClick = homeViewModel::onDownloadUpdateClicked,
                    onCancelUpdateClick = homeViewModel::onCancelUpdateDialog,
                    onDismissUpdateDialog = homeViewModel::onDismissUpdateDialog,
                    onFileFeelsClick = homeViewModel::onFileFeelsClicked,
                    onViewHistoryClick = {
                        historyViewModel.resetExpandedState()
                        homeViewModel.onViewHistoryClicked()
                    },
                    onSetRemindersClick = {
                        refreshReminderPermissions()
                        homeViewModel.onSetRemindersClicked()
                    },
                    onFiledAnimationCompleted = homeViewModel::onFiledAnimationCompleted,
                    fileFeelsContent = { contentModifier ->
                        FileFeelsScreen(
                            uiState = fileFeelsUiState,
                            onMenuExpandedChange = fileFeelsViewModel::onMenuExpandedChanged,
                            onToggleSortMode = fileFeelsViewModel::onSortModeToggled,
                            onAddNewFeelingClick = fileFeelsViewModel::onAddNewFeelingClicked,
                            onCustomEmotionLongPress = fileFeelsViewModel::onCustomEmotionLongPressed,
                            onDismissCustomEmotionMenu = fileFeelsViewModel::onDismissCustomEmotionMenu,
                            onEditCustomEmotionClick = fileFeelsViewModel::onEditCustomEmotionClicked,
                            onDeleteCustomEmotionClick = fileFeelsViewModel::onDeleteCustomEmotionClicked,
                            onDismissAddFeelingDialog = fileFeelsViewModel::onDismissAddFeelingDialog,
                            onNewFeelingNameChange = fileFeelsViewModel::onNewFeelingNameChanged,
                            onNewFeelingCategorySelect = fileFeelsViewModel::onNewFeelingCategorySelected,
                            onNewFeelingIconSelect = fileFeelsViewModel::onNewFeelingIconSelected,
                            onPickerCategoryToggle = fileFeelsViewModel::onPickerCategoryToggled,
                            onConfirmAddFeeling = fileFeelsViewModel::onConfirmAddFeeling,
                            onCategoryToggle = fileFeelsViewModel::onCategoryToggled,
                            onEmotionToggle = fileFeelsViewModel::onEmotionToggled,
                            onEntryNoteChange = fileFeelsViewModel::onEntryNoteChanged,
                            onClearSelection = fileFeelsViewModel::onClearSelection,
                            onSubmitFeels = fileFeelsViewModel::onSubmitFeels,
                            onBackClick = {
                                fileFeelsViewModel.onMenuExpandedChanged(false)
                                fileFeelsViewModel.onDismissCustomEmotionMenu()
                                fileFeelsViewModel.onDismissAddFeelingDialog()
                                homeViewModel.onNavigateHome()
                            },
                            modifier = contentModifier
                        )
                    },
                    historyContent = { contentModifier ->
                        HistoryScreen(
                            uiState = historyUiState,
                            onTabSelect = historyViewModel::onTabSelected,
                            onToggleMonthExpand = historyViewModel::onToggleMonthExpand,
                            onToggleExpand = historyViewModel::onToggleExpand,
                            onMenuExpandedChange = historyViewModel::onMenuExpandedChanged,
                            onEnterEditMode = historyViewModel::onEnterEditMode,
                            onFinishEditing = historyViewModel::onFinishEditing,
                            onRequestDeleteEntry = historyViewModel::onRequestDeleteEntry,
                            onDontAskDeleteAgainChange = historyViewModel::onDontAskDeleteAgainChanged,
                            onConfirmDeleteEntry = historyViewModel::onConfirmDeleteEntry,
                            onDismissDeleteDialog = historyViewModel::onDismissDeleteDialog,
                            onRequestDeleteMonth = historyViewModel::onRequestDeleteMonth,
                            onConfirmDeleteMonth = historyViewModel::onConfirmDeleteMonth,
                            onDismissDeleteMonthDialog = historyViewModel::onDismissDeleteMonthDialog,
                            onTrendsRangeModeSelect = historyViewModel::onTrendsRangeModeSelected,
                            onTrendsAmountTextChange = historyViewModel::onTrendsAmountTextChanged,
                            onTrendsAmountStep = historyViewModel::onTrendsAmountStepped,
                            onOpenTrendsDatePicker = historyViewModel::onOpenTrendsDatePicker,
                            onTrendsDateSelected = historyViewModel::onTrendsDateSelected,
                            onDismissTrendsDatePicker = historyViewModel::onDismissTrendsDatePicker,
                            onToggleTrendsRangeExpand = historyViewModel::onToggleTrendsRangeExpand,
                            onToggleTrendsActivityExpand = historyViewModel::onToggleTrendsActivityExpand,
                            onToggleTrendsEmotionFrequencyExpand = historyViewModel::onToggleTrendsEmotionFrequencyExpand,
                            onToggleTrendsUnfeltEmotionsExpand = historyViewModel::onToggleTrendsUnfeltEmotionsExpand,
                            onOpenExportDialog = historyViewModel::onOpenExportDialog,
                            onDismissExportDialog = historyViewModel::onDismissExportDialog,
                            onExportFormatSelect = historyViewModel::onExportFormatSelected,
                            onExportUnitSelect = historyViewModel::onExportUnitSelected,
                            onExportAmountTextChange = historyViewModel::onExportAmountTextChanged,
                            onExportAmountStep = historyViewModel::onExportAmountStepped,
                            onExportFileNameChange = historyViewModel::onExportFileNameChanged,
                            onConfirmExport = historyViewModel::onConfirmExport,
                            onRequestImport = historyViewModel::onRequestImport,
                            onConfirmImport = historyViewModel::onConfirmImport,
                            onDismissImportDialog = historyViewModel::onDismissImportDialog,
                            onBackClick = {
                                historyViewModel.onFinishEditing()
                                homeViewModel.onNavigateHome()
                            },
                            modifier = contentModifier
                        )
                    },
                    remindersContent = { contentModifier ->
                        RemindersScreen(
                            uiState = remindersUiState,
                            onDayToggle = remindersViewModel::onDayToggled,
                            onHourChange = remindersViewModel::onHourChanged,
                            onMinuteChange = remindersViewModel::onMinuteChanged,
                            onMinuteSelect = remindersViewModel::onMinuteSelected,
                            onAmPmSelect = remindersViewModel::onAmPmSelected,
                            onAddReminder = {
                                if (!remindersUiState.hasNotificationPermission) {
                                    requestNotificationPermission()
                                }
                                remindersViewModel.onAddReminder()
                            },
                            onToggleReminderEnabled = remindersViewModel::onToggleReminderEnabled,
                            onDeleteReminder = remindersViewModel::onDeleteReminder,
                            onRequestNotificationPermission = ::requestNotificationPermission,
                            onRequestExactAlarmPermission = ::requestExactAlarmPermission,
                            onBackClick = homeViewModel::onNavigateHome,
                            modifier = contentModifier
                        )
                    }
                )

                historyUiState.statusDialog?.let { status ->
                    HistoryStatusDialog(
                        status = status,
                        onDismiss = historyViewModel::onDismissStatusDialog
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent, fromNewIntent = true)
    }

    override fun onResume() {
        super.onResume()
        if (::remindersViewModel.isInitialized) {
            refreshReminderPermissions()
        }
        if (::homeViewModel.isInitialized) {
            homeViewModel.checkForUpdatesIfDue()
        }
    }

    private fun handleLaunchIntent(intent: Intent?, fromNewIntent: Boolean) {
        if (intent == null) return
        val launchedFromHistory =
            (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        if (launchedFromHistory) return

        if (intent.getBooleanExtra(ReminderNotificationHelper.EXTRA_OPEN_FILE_FEELS, false)) {
            intent.removeExtra(ReminderNotificationHelper.EXTRA_OPEN_FILE_FEELS)
            fileFeelsViewModel.onMenuExpandedChanged(false)
            fileFeelsViewModel.onDismissCustomEmotionMenu()
            fileFeelsViewModel.onDismissAddFeelingDialog()
            resetHistoryTransientUiState()
            homeViewModel.onFileFeelsClicked()
            return
        }

        val isLauncherIntent =
            intent.action == Intent.ACTION_MAIN &&
                    intent.hasCategory(Intent.CATEGORY_LAUNCHER)
        if (fromNewIntent && isLauncherIntent) {
            fileFeelsViewModel.onMenuExpandedChanged(false)
            fileFeelsViewModel.onDismissCustomEmotionMenu()
            fileFeelsViewModel.onDismissAddFeelingDialog()
            resetHistoryTransientUiState()
            homeViewModel.onResetToHome()
        }
    }

    private fun resetHistoryTransientUiState() {
        historyViewModel.onFinishEditing()
        historyViewModel.onMenuExpandedChanged(false)
        historyViewModel.onDismissDeleteDialog()
        historyViewModel.onDismissDeleteMonthDialog()
        historyViewModel.onDismissTrendsDatePicker()
        historyViewModel.onDismissExportDialog()
        historyViewModel.onDismissImportDialog()
    }

    private fun refreshReminderPermissions() {
        remindersViewModel.onPermissionsUpdated(
            hasNotificationPermission = ReminderNotificationHelper.hasNotificationPermission(this),
            canScheduleExactAlarms = reminderScheduler.canScheduleExactAlarms()
        )
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                "package:$packageName".toUri()
            )
            startActivity(intent)
        }
    }

    private fun openAppLicense() {
        openLicenseAsset(
            title = "GNU General Public License v3.0",
            assetFileName = "GPL_3_0_LICENSE.txt"
        )
    }

    private fun openEmojiLicense() {
        openLicenseAsset(
            title = "Microsoft Fluent 3D Emoji License",
            assetFileName = "FLUENT_EMOJI_LICENSE.txt"
        )
    }

    private fun openLicenseAsset(title: String, assetFileName: String) {
        lifecycleScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    assets.open(assetFileName)
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                }.getOrElse {
                    "Unable to load license file."
                }
            }
            homeViewModel.onLicenseLoaded(title = title, text = text)
        }
    }

    private fun writePendingExport(uri: Uri) {
        val payload = historyViewModel.consumeStagedExportPayload()
        if (payload == null) {
            historyViewModel.onExportCompleted(success = false, format = null)
            return
        }

        lifecycleScope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = try {
                        contentResolver.openOutputStream(uri, "wt")
                    } catch (_: Exception) {
                        contentResolver.openOutputStream(uri)
                    } ?: error("Unable to open destination file.")

                    when (payload) {
                        is HistoryViewModel.StagedExportPayload.Html -> {
                            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                                writer.write(payload.content)
                            }
                        }
                        is HistoryViewModel.StagedExportPayload.Pdf -> {
                            stream.use { output ->
                                output.write(payload.bytes)
                                output.flush()
                            }
                        }
                    }
                }.isSuccess
            }
            historyViewModel.onExportCompleted(success = success, format = payload.format)
        }
    }

    private fun readHtmlImport(uri: Uri) {
        lifecycleScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = contentResolver.openInputStream(uri)
                        ?: error("Unable to open selected file.")
                    stream.use { input ->
                        val buffer = ByteArray(8_192)
                        val output = ByteArrayOutputStream()
                        var totalBytes = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            totalBytes += read
                            if (totalBytes > MAX_IMPORT_FILE_BYTES) {
                                error("Selected HTML file is too large to import.")
                            }
                            output.write(buffer, 0, read)
                        }
                        output.toString(Charsets.UTF_8.name())
                    }
                }
            }
            readResult.fold(
                onSuccess = { html -> historyViewModel.onImportHtmlLoaded(html) },
                onFailure = { error ->
                    historyViewModel.onImportReadFailed(
                        error.message ?: "Unable to read the selected HTML file."
                    )
                }
            )
        }
    }

    companion object {
        private const val MAX_IMPORT_FILE_BYTES = 20 * 1024 * 1024
    }
}