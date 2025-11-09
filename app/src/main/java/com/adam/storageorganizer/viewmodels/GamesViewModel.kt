package com.adam.storageorganizer.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adam.storageorganizer.data.Game
import com.adam.storageorganizer.data.GamesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class GamesUiState(
    val loading: Boolean = true,
    val items: List<Game> = emptyList(),
    val error: String? = null
)

class GamesViewModel(
    private val repo: GamesRepository = GamesRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(GamesUiState())
    val state: StateFlow<GamesUiState> = _state

    private var listenJob: Job? = null

    fun start() {
        listenJob?.cancel()
        _state.value = _state.value.copy(loading = true, error = null)
        listenJob = viewModelScope.launch {
            try {
                repo.observeList().collect { list ->
                    _state.value = GamesUiState(loading = false, items = list, error = null)
                }
            } catch (t: Throwable) {
                _state.value = GamesUiState(loading = false, items = emptyList(), error = t.message)
            }
        }
    }

    fun refresh() = viewModelScope.launch {
        _state.value = _state.value.copy(loading = true, error = null)
        runCatching { repo.listOnce() }
            .onSuccess { _state.value = GamesUiState(loading = false, items = it, error = null) }
            .onFailure { _state.value = _state.value.copy(loading = false, error = it.message) }
    }
}
