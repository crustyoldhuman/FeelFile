package com.crustyoldhuman.feelfile.ui.home

enum class HomeDestination {
    HOME,
    FILE_FEELS,
    HISTORY,
    REMINDERS
}

data class HomeUiState(
    val title: String = "What did you feel lately?",
    val activeDestination: HomeDestination = HomeDestination.HOME,
    val isInfoDialogVisible: Boolean = false,
    val isLicenseDialogVisible: Boolean = false,
    val licenseText: String = ""
)