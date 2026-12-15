package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.filter.FilterRule
import kotlinx.coroutines.flow.Flow

/**
 * Persistence boundary for content filter rules.
 *
 * [rules] emits every persisted rule (enabled and disabled) for management UI and
 * filtering; [getEnabledRules] is used by the download filter hook before network I/O.
 */
interface FilterRuleRepository {

    val rules: Flow<List<FilterRule>>

    suspend fun getRules(): List<FilterRule>

    suspend fun getEnabledRules(): List<FilterRule>

    /** Inserts a new rule (`id == 0`) or updates an existing one, returning the saved rule. */
    suspend fun saveRule(rule: FilterRule): FilterRule

    suspend fun setRuleEnabled(id: Long, enabled: Boolean)

    suspend fun deleteRule(id: Long)
}
