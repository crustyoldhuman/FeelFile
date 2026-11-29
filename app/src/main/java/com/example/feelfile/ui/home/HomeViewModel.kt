package com.example.feelfile.ui.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun onFileFeelsClicked() {
        _uiState.update { it.copy(activeDestination = HomeDestination.FILE_FEELS) }
    }

    fun onViewHistoryClicked() {
        _uiState.update { it.copy(activeDestination = HomeDestination.HISTORY) }
    }

    fun onSetRemindersClicked() {
        _uiState.update { it.copy(activeDestination = HomeDestination.REMINDERS) }
    }

    fun onNavigateHome() {
        _uiState.update { it.copy(activeDestination = HomeDestination.HOME) }
    }
}