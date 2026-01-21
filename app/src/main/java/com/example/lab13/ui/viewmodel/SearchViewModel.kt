package com.example.lab13.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lab13.data.model.SearchItem
import com.example.lab13.data.repository.SearchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchRepository: SearchRepository
) : ViewModel() {

    // StateFlow for UI state (always has a value)
    private val _searchState = MutableStateFlow(SearchState())
    val searchState: StateFlow<SearchState> = _searchState.asStateFlow()

    // SharedFlow for events (one-time events)
    private val _searchEvents = MutableSharedFlow<SearchEvent>(
        replay = 0,
        extraBufferCapacity = 64
    )
    val searchEvents: SharedFlow<SearchEvent> = _searchEvents.asSharedFlow()

    // Flow for user input
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        setupSearch()
        setupConnectionMonitoring()
        watchMultipleDataSources()
    }

    /**
     * Setup live search
     */
    private fun setupSearch() {
        viewModelScope.launch {
            searchRepository.liveSearch(_searchQuery)
                .collect { result ->
                    _searchState.update { currentState ->
                        currentState.copy(
                            query = result.query,
                            localResults = result.localResults,
                            remoteResults = result.remoteResults,
                            searchHistory = result.searchHistory,
                            isLoading = result.isLoading,
                            error = result.error
                        )
                    }
                }
        }
    }

    /**
     * Monitor connection state
     */
    private fun setupConnectionMonitoring() {
        viewModelScope.launch {
            searchRepository.watchConnectionState()
                .distinctUntilChanged()
                .collect { connectionState ->
                    when (connectionState) {
                        is SearchRepository.ConnectionState.CONNECTED -> {
                            _searchEvents.emit(SearchEvent.NetworkRestored)
                        }
                        is SearchRepository.ConnectionState.DISCONNECTED -> {
                            _searchEvents.emit(SearchEvent.NetworkLost)
                        }
                        is SearchRepository.ConnectionState.ERROR -> {
                            _searchEvents.emit(
                                SearchEvent.Error("Connection error: ${connectionState.message}")
                            )
                        }
                    }
                }
        }
    }

    /**
     * Update search query
     */
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * Clear search
     */
    fun clearSearch() {
        _searchQuery.value = ""
        _searchState.update {
            it.copy(
                query = "",
                localResults = emptyList(),
                remoteResults = emptyList(),
                error = null
            )
        }
    }

    /**
     * Load more results (pagination)
     */
    fun loadMoreResults() {
        viewModelScope.launch {
            // Use flatMapLatest to cancel previous load if new one starts
            flow { emit(_searchState.value.query) }
                .filter { it.isNotEmpty() }
                .flatMapLatest { query ->
                    searchRepository.loadMoreResults(query, _searchState.value.remoteResults.size)
                }
                .collect { additionalResults ->
                    _searchState.update { currentState ->
                        currentState.copy(
                            remoteResults = currentState.remoteResults + additionalResults
                        )
                    }
                    _searchEvents.emit(SearchEvent.SearchComplete(additionalResults.size))
                }
        }
    }

    /**
     * Complex example with combine
     */
    private fun watchMultipleDataSources() {
        viewModelScope.launch {
            searchRepository.watchMultipleDataSources()
                .combine(_searchQuery) { combinedData, query ->
                    // Filter data based on current query
                    combinedData.filterByQuery(query)
                }
                .debounce(200L) // Protection against rapid updates
                .collect { filteredData ->
                    _searchState.update {
                        it.copy(combinedData = filteredData)
                    }
                }
        }
    }

    data class SearchState(
        val query: String = "",
        val localResults: List<SearchItem> = emptyList(),
        val remoteResults: List<SearchItem> = emptyList(),
        val searchHistory: List<String> = emptyList(),
        val combinedData: SearchRepository.CombinedData? = null,
        val isLoading: Boolean = false,
        val error: String? = null
    )

    sealed class SearchEvent {
        object NetworkRestored : SearchEvent()
        object NetworkLost : SearchEvent()
        data class Error(val message: String) : SearchEvent()
        data class SearchComplete(val count: Int) : SearchEvent()
    }
}
