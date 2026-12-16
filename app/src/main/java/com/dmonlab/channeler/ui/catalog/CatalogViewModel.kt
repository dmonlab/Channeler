package com.dmonlab.channeler.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.reading.ReadingHistoryRepository
import com.dmonlab.channeler.data.repository.CatalogRepository
import com.dmonlab.channeler.data.repository.FilterRuleRepository
import com.dmonlab.channeler.ui.components.UiNotice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CatalogViewModel(
    private val catalogRepository: CatalogRepository,
    private val filterRuleRepository: FilterRuleRepository,
    private val readingHistoryRepository: ReadingHistoryRepository,
    private val boardCode: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogUiState(boardCode = boardCode).derive())
    val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

    init {
        observeFilterRules()
        observeViewedThreads()
        loadCatalog(isRefresh = false)
    }

    private fun observeViewedThreads() {
        viewModelScope.launch {
            try {
                readingHistoryRepository.viewedThreads.collect { keys ->
                    _uiState.update { it.copy(viewedThreadKeys = keys) }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Viewed-state observation failures leave the catalog unmarked.
            }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query).derive() }
    }

    fun onSortSelected(sort: CatalogSort) {
        _uiState.update { it.copy(sort = sort).derive() }
    }

    fun clearSearch() {
        _uiState.update { it.copy(query = "").derive() }
    }

    fun onNoticeShown() {
        _uiState.update { it.copy(notice = null) }
    }

    fun revealThread(threadId: Long) {
        _uiState.update { state ->
            if (threadId in state.revealedThreadIds) {
                state
            } else {
                state.copy(revealedThreadIds = state.revealedThreadIds + threadId).derive()
            }
        }
    }

    fun refresh() {
        loadCatalog(isRefresh = true)
    }

    fun retry() {
        loadCatalog(isRefresh = false)
    }

    private fun observeFilterRules() {
        viewModelScope.launch {
            try {
                filterRuleRepository.rules.collect { rules ->
                    _uiState.update { it.copy(filterRules = rules).derive() }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Filter loading failures leave the catalog unfiltered rather than broken.
            }
        }
    }

    private fun loadCatalog(isRefresh: Boolean) {
        val current = _uiState.value
        if (current.isRefreshing) return
        if (isRefresh && current.isLoading) return

        if (isRefresh) {
            _uiState.update { it.copy(isRefreshing = true, notice = null) }
        } else {
            _uiState.update { it.copy(isLoading = true, error = null, notice = null) }
        }

        viewModelScope.launch {
            when (val result = catalogRepository.getCatalog(boardCode)) {
                is FetchResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            threads = result.data,
                            error = null,
                            servedFromCache = result.servedFromCache,
                            notice = when {
                                result.notModified -> UiNotice.UpToDate
                                result.servedFromCache -> UiNotice.ShowingCached
                                else -> null
                            },
                            loadCompletedVersion = state.loadCompletedVersion + 1,
                        ).derive()
                    }
                }

                is FetchResult.Failure -> {
                    _uiState.update { state ->
                        val cached = result.cachedData
                        when {
                            result.error.kind == DataErrorKind.NOT_FOUND -> state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                threads = emptyList(),
                                error = result.error,
                                servedFromCache = false,
                                notice = null,
                                loadCompletedVersion = state.loadCompletedVersion + 1,
                            ).derive()

                            cached != null -> state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                threads = cached,
                                error = null,
                                servedFromCache = true,
                                notice = UiNotice.RefreshFailed(result.error.message),
                                loadCompletedVersion = state.loadCompletedVersion + 1,
                            ).derive()

                            state.threads.isNotEmpty() -> state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = null,
                                servedFromCache = true,
                                notice = UiNotice.RefreshFailed(result.error.message),
                                loadCompletedVersion = state.loadCompletedVersion + 1,
                            ).derive()

                            else -> state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                threads = emptyList(),
                                error = result.error,
                                notice = null,
                                loadCompletedVersion = state.loadCompletedVersion + 1,
                            ).derive()
                        }
                    }
                }
            }
        }
    }

    companion object {
        fun factory(boardCode: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                CatalogViewModel(
                    catalogRepository = application.container.catalogRepository,
                    filterRuleRepository = application.container.filterRuleRepository,
                    readingHistoryRepository = application.container.readingHistoryRepository,
                    boardCode = boardCode,
                )
            }
        }
    }
}
