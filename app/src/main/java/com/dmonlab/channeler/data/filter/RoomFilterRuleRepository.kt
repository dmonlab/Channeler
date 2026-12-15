package com.dmonlab.channeler.data.filter

import com.dmonlab.channeler.data.repository.FilterRuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed [FilterRuleRepository]. All writes run off the main thread via Room. */
class RoomFilterRuleRepository(
    private val dao: FilterRuleDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : FilterRuleRepository {

    override val rules: Flow<List<FilterRule>> = dao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    override suspend fun getRules(): List<FilterRule> =
        dao.getAll().map { it.toDomain() }

    override suspend fun getEnabledRules(): List<FilterRule> =
        dao.getEnabled().map { it.toDomain() }

    override suspend fun saveRule(rule: FilterRule): FilterRule {
        val now = clock()
        return if (rule.id == 0L) {
            val entity = rule.toEntity(createdAtMillis = now, updatedAtMillis = now)
            val id = dao.insert(entity)
            entity.copy(id = id).toDomain()
        } else {
            val existing = dao.getById(rule.id)
            val createdAt = existing?.createdAtMillis
                ?: rule.createdAtMillis.takeIf { it > 0L }
                ?: now
            val entity = rule.toEntity(createdAtMillis = createdAt, updatedAtMillis = now)
            dao.update(entity)
            entity.toDomain()
        }
    }

    override suspend fun setRuleEnabled(id: Long, enabled: Boolean) {
        dao.setEnabled(id = id, isEnabled = enabled, updatedAtMillis = clock())
    }

    override suspend fun deleteRule(id: Long) {
        dao.deleteById(id)
    }
}
