package com.adam.storageorganizer.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adam.storageorganizer.data.GamesRepository
import com.adam.storageorganizer.utils.getBarcode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AddGameUiState(
    val saving: Boolean = false,
    val error: String? = null,
)

class AddGameViewModel(
    private val repo: GamesRepository = GamesRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(AddGameUiState())
    val state: StateFlow<AddGameUiState> = _state

    fun addGame(
        name: String,
        status: String,
        onSuccess: (newId: String) -> Unit,
    ) {
        if (name.isBlank()) {
            _state.value = _state.value.copy(error = "Name cannot be empty")
            return
        }
        viewModelScope.launch {
            _state.value = AddGameUiState(saving = true, error = null)
            runCatching {
                val barcode = getBarcode(name)
                repo.add(name.trim(), status, barcode)
            }.onSuccess { id ->
                _state.value = AddGameUiState(saving = false, error = null)
                onSuccess(id)
            }.onFailure { e ->
                _state.value = AddGameUiState(saving = false, error = e.localizedMessage)
            }
        }
    }
}
