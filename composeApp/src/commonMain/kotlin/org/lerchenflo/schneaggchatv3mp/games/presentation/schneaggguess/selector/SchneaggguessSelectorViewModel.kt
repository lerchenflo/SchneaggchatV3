package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.toUiText
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository

class SchneaggguessSelectorViewModel(
    private val repository: SchneaggguessRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SchneaggguessSelectorState())
    val state = _state.asStateFlow()

    init {
        loadRegions()
    }

    fun onAction(action: SchneaggguessSelectorAction) {
        when (action) {
            SchneaggguessSelectorAction.OnRetryClick -> loadRegions()
        }
    }

    private fun loadRegions() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            repository.getRegions()
                .onSuccess { regions ->
                    _state.update { it.copy(isLoading = false, regionsByLevel = regions.groupedByLevel()) }
                }
                .onError { error ->
                    _state.update { it.copy(isLoading = false, loadError = error.toUiText()) }
                }
        }
    }
}

private fun List<SchneaggguessRegion>.groupedByLevel() =
    sortedBy { it.level }.groupBy { it.level }
