package com.adam.storageorganizer.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adam.storageorganizer.data.Game
import com.adam.storageorganizer.data.GamesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class GameDetailUiState(
    val loading: Boolean = true,
    val game: Game? = null,
    val error: String? = null,
    val saving: Boolean = false
)

class GameDetailViewModel(
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val repo: GamesRepository = GamesRepository()

    val gameId: String = checkNotNull(savedState["gameId"])  // comes from NavArgs

    private val _state = MutableStateFlow(GameDetailUiState())
    val state: StateFlow<GameDetailUiState> = _state

    init {
        viewModelScope.launch {
            _state.value = GameDetailUiState(loading = true)
            try {
                repo.observe(gameId).collectLatest { g ->
                    _state.value = _state.value.copy(
                        loading = false,
                        game = g,
                        error = if (g == null) "Game not found" else null
                    )
                }
            } catch (t: Throwable) {
                _state.value = GameDetailUiState(loading = false, error = t.message)
            }
        }
    }

    fun updateStatus(newStatus: String, onDone: (() -> Unit)? = null) {
        _state.value.game ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null)
            runCatching {
                repo.update(gameId, mapOf("status" to newStatus))
            }.onSuccess {
                _state.value = _state.value.copy(saving = false)
                onDone?.invoke()
            }.onFailure { e ->
                _state.value = _state.value.copy(saving = false, error = e.localizedMessage)
            }
        }
    }
}
