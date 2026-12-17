package com.dmonlab.channeler.ui.catalog

import androidx.annotation.StringRes
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.DataError
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.settings.CatalogSortMode
import com.dmonlab.channeler.domain.filter.CatalogFilterResolver
import com.dmonlab.channeler.domain.filter.FilteredCatalogThread
import com.dmonlab.channeler.ui.archives.ArchivesMessage
import com.dmonlab.channeler.ui.components.UiNotice

/** Sort modes for the catalog grid. [BUMP] preserves 4chan's default page order. */
enum class CatalogSort(@StringRes val labelRes: Int) {
    BUMP(R.string.catalog_sort_bump),
    LAST_REPLY(R.string.catalog_sort_last_reply),
    CREATION(R.string.catalog_sort_creation),
    REPLY_COUNT(R.string.catalog_sort_replies),
    IMAGE_COUNT(R.string.catalog_sort_images),
    ;

    fun toSetting(): CatalogSortMode = when (this) {
        BUMP -> CatalogSortMode.BUMP
        LAST_REPLY -> CatalogSortMode.LAST_REPLY
        CREATION -> CatalogSortMode.CREATED
        REPLY_COUNT -> CatalogSortMode.REPLIES
        IMAGE_COUNT -> CatalogSortMode.IMAGES
    }

    companion object {
        fun fromSetting(mode: CatalogSortMode): CatalogSort = when (mode) {
            CatalogSortMode.BUMP -> BUMP
            CatalogSortMode.LAST_REPLY -> LAST_REPLY
            CatalogSortMode.CREATED -> CREATION
            CatalogSortMode.REPLIES -> REPLY_COUNT
            CatalogSortMode.IMAGES -> IMAGE_COUNT
        }
    }
}

/** Immutable UI state rendered by the board catalog screen. */
data class CatalogUiState(
    val boardCode: String,
    val isNsfwBoard: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val threads: List<CatalogThread> = emptyList(),
    val query: String = "",
    val sort: CatalogSort = CatalogSort.BUMP,
    val sortDescending: Boolean = true,
    val error: DataError? = null,
    val servedFromCache: Boolean = false,
    val notice: UiNotice? = null,
    val loadCompletedVersion: Int = 0,
    val refreshSuccessVersion: Int = 0,
    val filterRules: List<FilterRule> = emptyList(),
    val revealedThreadIds: Set<Long> = emptySet(),
    val items: List<FilteredCatalogThread> = emptyList(),
    val hiddenThreadCount: Int = 0,
    val preFilterMatchedCount: Int = 0,
    val viewedThreadKeys: Set<String> = emptySet(),
    val watchedThreadKeys: Set<String> = emptySet(),
    val archivedThreadKeys: Set<String> = emptySet(),
    val actionMessage: ArchivesMessage? = null,
) {
    val isNotFound: Boolean get() = error?.kind == DataErrorKind.NOT_FOUND
    val hasContent: Boolean get() = threads.isNotEmpty()
    val hasActiveSearch: Boolean get() = query.isNotBlank()
    val hasActiveFilters: Boolean get() = filterRules.any { it.isEnabled }

    /** Threads remaining after quick search, sort and content filters (order preserved). */
    val visibleThreads: List<CatalogThread> get() = items.map { it.thread }

    val isSearchEmpty: Boolean
        get() = !isLoading && error == null && threads.isNotEmpty() && preFilterMatchedCount == 0

    val isFilterHiddenEmpty: Boolean
        get() = !isLoading && error == null && threads.isNotEmpty() &&
            preFilterMatchedCount > 0 && items.isEmpty()

    /**
     * Recomputes search/sort/filter results and hidden counts. Called by the ViewModel
     * whenever raw threads, query, sort, rules or reveal state change.
     */
    fun derive(): CatalogUiState {
        val normalizedQuery = query.trim()
        val searchMatches = if (normalizedQuery.isEmpty()) {
            threads
        } else {
            threads.filter { thread -> thread.matchesQuery(normalizedQuery) }
        }
        val comparator: Comparator<CatalogThread> = when (sort) {
            CatalogSort.BUMP -> compareBy<CatalogThread> { it.threadId }
            CatalogSort.LAST_REPLY -> compareBy<CatalogThread> { it.lastModifiedSeconds }
                .thenBy { it.threadId }
            CatalogSort.CREATION -> compareBy<CatalogThread> { it.createdAtSeconds }
                .thenBy { it.threadId }
            CatalogSort.REPLY_COUNT -> compareBy<CatalogThread> { it.replies }
                .thenBy { it.lastModifiedSeconds }
                .thenBy { it.threadId }
            CatalogSort.IMAGE_COUNT -> compareBy<CatalogThread> { it.images }
                .thenBy { it.replies }
                .thenBy { it.lastModifiedSeconds }
        }
        val sorted = when {
            // Bump order is the server order; its default direction keeps that order.
            sort == CatalogSort.BUMP -> if (sortDescending) searchMatches else searchMatches.reversed()
            else -> searchMatches.sortedWith(
                if (sortDescending) comparator.reversed() else comparator,
            )
        }
        val filterResult = CatalogFilterResolver.apply(
            threads = sorted,
            rules = filterRules,
            revealedThreadIds = revealedThreadIds,
        )
        return copy(
            items = filterResult.items,
            hiddenThreadCount = filterResult.hiddenCount,
            preFilterMatchedCount = searchMatches.size,
        )
    }
}

private fun CatalogThread.matchesQuery(query: String): Boolean =
    subject?.contains(query, ignoreCase = true) == true ||
        parsedComment.plainText.contains(query, ignoreCase = true) ||
        attachment?.fileName?.contains(query, ignoreCase = true) == true ||
        threadId.toString().contains(query)
