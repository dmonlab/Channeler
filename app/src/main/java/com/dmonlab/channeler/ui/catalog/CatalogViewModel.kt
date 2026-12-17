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
import com.dmonlab.channeler.data.settings.AppSettingsRepository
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
    private val settingsRepository: AppSettingsRepository,
    private val boardCode: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CatalogUiState(
            boardCode = boardCode,
            sort = CatalogSort.fromSetting(settingsRepository.settings.value.catalogSort),
            sortDescending = settingsRepository.settings.value.catalogSortDescending,
        ).derive(),
    )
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
        val descending = _uiState.value.sortDescending
        settingsRepository.setCatalogSort(sort.toSetting(), descending)
        _uiState.update { it.copy(sort = sort).derive() }
    }

    fun toggleSortDirection() {
        val state = _uiState.value
        val descending = !state.sortDescending
        settingsRepository.setCatalogSort(state.sort.toSetting(), descending)
        _uiState.update { it.copy(sortDescending = descending).derive() }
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
        loadCatalog(isRefresh = true, reportSuccess = true)
    }

    /** Refreshes after an action such as posting without pulsing the manual-refresh check. */
    fun refreshSilently() {
        loadCatalog(isRefresh = true, reportSuccess = false)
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

    private fun loadCatalog(isRefresh: Boolean, reportSuccess: Boolean = false) {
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
                    val refreshSucceeded = isRefresh && reportSuccess && (result.notModified || !result.servedFromCache)
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            threads = result.data,
                            error = null,
                            servedFromCache = result.servedFromCache,
                            notice = if (result.servedFromCache && !result.notModified) {
                                UiNotice.ShowingCached
                            } else {
                                null
                            },
                            loadCompletedVersion = state.loadCompletedVersion + 1,
                            refreshSuccessVersion = if (refreshSucceeded) {
                                state.refreshSuccessVersion + 1
                            } else {
                                state.refreshSuccessVersion
                            },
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
                    settingsRepository = application.container.settingsRepository,
                    boardCode = boardCode,
                )
            }
        }
    }
}
