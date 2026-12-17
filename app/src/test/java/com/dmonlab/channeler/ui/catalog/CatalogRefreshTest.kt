package com.dmonlab.channeler.ui.catalog

import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.DataError
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.reading.SharedPreferencesReadingHistoryRepository
import com.dmonlab.channeler.data.repository.CatalogRepository
import com.dmonlab.channeler.data.repository.FilterRuleRepository
import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import com.dmonlab.channeler.data.settings.SharedPreferencesAppSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogRefreshTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeCatalogRepository(var next: FetchResult<List<CatalogThread>>) : CatalogRepository {
        override suspend fun getCatalog(boardCode: String): FetchResult<List<CatalogThread>> = next
    }

    private class EmptyFilterRules : FilterRuleRepository {
        override val rules: Flow<List<FilterRule>> = MutableStateFlow(emptyList())
        override suspend fun getRules() = emptyList<FilterRule>()
        override suspend fun getEnabledRules() = emptyList<FilterRule>()
        override suspend fun saveRule(rule: FilterRule) = rule
        override suspend fun setRuleEnabled(id: Long, enabled: Boolean) = Unit
        override suspend fun deleteRule(id: Long) = Unit
    }

    @Test
    fun upToDateRefreshShowsCheckmarkSignalInsteadOfNotice() = runTest {
        val thread = CatalogThread(boardCode = "g", threadId = 1L)
        val repository = FakeCatalogRepository(FetchResult.Success(listOf(thread)))
        val viewModel = CatalogViewModel(
            catalogRepository = repository,
            filterRuleRepository = EmptyFilterRules(),
            readingHistoryRepository = SharedPreferencesReadingHistoryRepository(InMemorySettingsKeyValueStore()),
            settingsRepository = SharedPreferencesAppSettingsRepository(InMemorySettingsKeyValueStore()),
            boardCode = "g",
        )
        assertEquals(0, viewModel.uiState.value.refreshSuccessVersion)

        repository.next = FetchResult.Success(
            data = listOf(thread),
            notModified = true,
            servedFromCache = true,
        )
        viewModel.refresh()

        val state = viewModel.uiState.value
        assertNull(state.notice)
        assertEquals(1, state.refreshSuccessVersion)
        assertEquals(false, state.isRefreshing)
    }

    @Test
    fun failureWithCachedContentStillReportsProblemAndDoesNotPulseSuccess() = runTest {
        val thread = CatalogThread(boardCode = "g", threadId = 1L)
        val repository = FakeCatalogRepository(FetchResult.Success(listOf(thread)))
        val viewModel = CatalogViewModel(
            catalogRepository = repository,
            filterRuleRepository = EmptyFilterRules(),
            readingHistoryRepository = SharedPreferencesReadingHistoryRepository(InMemorySettingsKeyValueStore()),
            settingsRepository = SharedPreferencesAppSettingsRepository(InMemorySettingsKeyValueStore()),
            boardCode = "g",
        )
        repository.next = FetchResult.Failure(
            error = DataError(DataErrorKind.NETWORK, "offline"),
            cachedData = listOf(thread),
        )
        viewModel.refresh()

        val state = viewModel.uiState.value
        assertTrue(state.notice != null)
        assertEquals(0, state.refreshSuccessVersion)
    }
}
