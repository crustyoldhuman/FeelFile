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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import com.crustyoldhuman.feelfile.reminders.ReminderNotificationHelper
import com.crustyoldhuman.feelfile.reminders.ReminderScheduler
import com.crustyoldhuman.feelfile.ui.filefeels.FileFeelsScreen
import com.crustyoldhuman.feelfile.ui.filefeels.FileFeelsViewModel
import com.crustyoldhuman.feelfile.ui.history.HistoryScreen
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

    private val exportHistoryLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri == null) {
            historyViewModel.onExportCancelled()
        } else {
            writeHtmlExport(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderNotificationHelper.ensureNotificationChannel(applicationContext)

        val repository = FeelLogRepository.getInstance(applicationContext)
        reminderScheduler = ReminderScheduler(applicationContext)

        homeViewModel = ViewModelProvider(this)[HomeViewModel::class.java]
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
            handleLaunchIntent(intent)
        }

        setContent {
            FeelFileTheme {
                val homeUiState by homeViewModel.uiState.collectAsState()
                val fileFeelsUiState by fileFeelsViewModel.uiState.collectAsState()
                val historyUiState by historyViewModel.uiState.collectAsState()
                val remindersUiState by remindersViewModel.uiState.collectAsState()

                LaunchedEffect(fileFeelsUiState.isSaved) {
                    if (fileFeelsUiState.isSaved) {
                        fileFeelsViewModel.onSaveHandled()
                        homeViewModel.onNavigateHome()
                    }
                }

                LaunchedEffect(historyUiState.pendingExportFileName) {
                    val fileName = historyUiState.pendingExportFileName ?: return@LaunchedEffect
                    historyViewModel.onExportPickerLaunched()
                    exportHistoryLauncher.launch(fileName)
                }

                BackHandler(enabled = homeUiState.activeDestination != HomeDestination.HOME) {
                    if (homeUiState.activeDestination == HomeDestination.HISTORY) {
                        historyViewModel.onFinishEditing()
                    }
                    homeViewModel.onNavigateHome()
                }

                HomeScreen(
                    uiState = homeUiState,
                    onInfoClick = homeViewModel::onOpenInfoDialog,
                    onDismissInfoDialog = homeViewModel::onDismissInfoDialog,
                    onOpenEmojiLicenseClick = ::openEmojiLicense,
                    onDismissLicenseDialog = homeViewModel::onDismissLicenseDialog,
                    onFileFeelsClick = homeViewModel::onFileFeelsClicked,
                    onViewHistoryClick = homeViewModel::onViewHistoryClicked,
                    onSetRemindersClick = {
                        refreshReminderPermissions()
                        homeViewModel.onSetRemindersClicked()
                    },
                    fileFeelsContent = { contentModifier ->
                        FileFeelsScreen(
                            uiState = fileFeelsUiState,
                            onToggleSortMode = fileFeelsViewModel::onSortModeToggled,
                            onCategoryToggle = fileFeelsViewModel::onCategoryToggled,
                            onEmotionToggle = fileFeelsViewModel::onEmotionToggled,
                            onClearSelection = fileFeelsViewModel::onClearSelection,
                            onSubmitFeels = fileFeelsViewModel::onSubmitFeels,
                            onBackClick = homeViewModel::onNavigateHome,
                            modifier = contentModifier
                        )
                    },
                    historyContent = { contentModifier ->
                        HistoryScreen(
                            uiState = historyUiState,
                            onTabSelect = historyViewModel::onTabSelected,
                            onToggleExpand = historyViewModel::onToggleExpand,
                            onMenuExpandedChange = historyViewModel::onMenuExpandedChanged,
                            onEnterEditMode = historyViewModel::onEnterEditMode,
                            onFinishEditing = historyViewModel::onFinishEditing,
                            onRequestDeleteEntry = historyViewModel::onRequestDeleteEntry,
                            onDontAskDeleteAgainChange = historyViewModel::onDontAskDeleteAgainChanged,
                            onConfirmDeleteEntry = historyViewModel::onConfirmDeleteEntry,
                            onDismissDeleteDialog = historyViewModel::onDismissDeleteDialog,
                            onTrendsUnitSelect = historyViewModel::onTrendsUnitSelected,
                            onTrendsAmountTextChange = historyViewModel::onTrendsAmountTextChanged,
                            onTrendsAmountStep = historyViewModel::onTrendsAmountStepped,
                            onOpenExportDialog = historyViewModel::onOpenExportDialog,
                            onDismissExportDialog = historyViewModel::onDismissExportDialog,
                            onExportUnitSelect = historyViewModel::onExportUnitSelected,
                            onExportAmountTextChange = historyViewModel::onExportAmountTextChanged,
                            onExportAmountStep = historyViewModel::onExportAmountStepped,
                            onExportFileNameChange = historyViewModel::onExportFileNameChanged,
                            onConfirmExport = historyViewModel::onConfirmExport,
                            onDismissExportStatus = historyViewModel::onDismissExportStatus,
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
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (::remindersViewModel.isInitialized) {
            refreshReminderPermissions()
        }
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val launchedFromHistory =
            (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        if (!launchedFromHistory &&
            intent.getBooleanExtra(ReminderNotificationHelper.EXTRA_OPEN_FILE_FEELS, false)
        ) {
            intent.removeExtra(ReminderNotificationHelper.EXTRA_OPEN_FILE_FEELS)
            historyViewModel.onFinishEditing()
            homeViewModel.onFileFeelsClicked()
        }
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

    private fun openEmojiLicense() {
        lifecycleScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    assets.open("FLUENT_EMOJI_LICENSE.txt")
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                }.getOrElse {
                    "Unable to load license file."
                }
            }
            homeViewModel.onLicenseLoaded(text)
        }
    }

    private fun writeHtmlExport(uri: Uri) {
        val html = historyViewModel.consumeStagedExportHtml()
        if (html == null) {
            historyViewModel.onExportCompleted(success = false)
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

                    stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                        writer.write(html)
                    }
                }.isSuccess
            }
            historyViewModel.onExportCompleted(success)
        }
    }
}