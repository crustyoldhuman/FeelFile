package com.example.feelfile.ui.home

enum class HomeDestination {
    HOME,
    FILE_FEELS,
    HISTORY,
    REMINDERS
}

data class HomeUiState(
    val title: String = "What did you feel lately?",
    val activeDestination: HomeDestination = HomeDestination.HOME
)