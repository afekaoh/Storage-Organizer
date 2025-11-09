package com.adam.storageorganizer.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adam.storageorganizer.data.Game
import com.adam.storageorganizer.data.GamesRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val results: List<Game> = emptyList(),
    val error: String? = null
)

class SearchViewModel(
    private val repo: GamesRepository = GamesRepository()
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state

    init {
        viewModelScope.launch {
            query
                .debounce(300)
                .distinctUntilChanged()
                .collectLatest { q ->
                    if (q.isBlank()) {
                        _state.value = _state.value.copy(query = q, loading = false, results = emptyList(), error = null)
                    } else {
                        _state.value = _state.value.copy(query = q, loading = true, error = null)
                        runCatching { repo.searchByName(q) }
                            .onSuccess { _state.value = _state.value.copy(loading = false, results = it) }
                            .onFailure { e -> _state.value = _state.value.copy(loading = false, error = e.localizedMessage) }
                    }
                }
        }
    }

    fun setQuery(q: String) {
        query.value = q
        _state.value = _state.value.copy(query = q) // reflect immediately in UI
    }

    /** Keep the manual button working too (optional) */
    fun search() = viewModelScope.launch {
        val q = _state.value.query
        if (q.isBlank()) {
            _state.value = _state.value.copy(results = emptyList(), error = null)
            return@launch
        }
        _state.value = _state.value.copy(loading = true, error = null)
        runCatching { repo.searchByName(q) }
            .onSuccess { _state.value = _state.value.copy(loading = false, results = it) }
            .onFailure { e -> _state.value = _state.value.copy(loading = false, error = e.localizedMessage) }
    }

    /** Used by the scan flow */
    suspend fun findByBarcode(code: String): Game? =
        runCatching { repo.findByBarcode(code.trim()) }.getOrNull()
}

