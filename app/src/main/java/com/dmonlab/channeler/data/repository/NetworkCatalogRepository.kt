package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.mapper.CatalogMapper
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.remote.ConditionalResponseCache
import com.dmonlab.channeler.data.remote.FourChanApi
import com.dmonlab.channeler.data.remote.conditionalFetch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Retrofit-backed, conditional-cached implementation of [CatalogRepository]. */
class NetworkCatalogRepository(
    private val api: FourChanApi,
    private val cache: ConditionalResponseCache,
    private val mapper: CatalogMapper = CatalogMapper(),
) : CatalogRepository {

    override suspend fun getCatalog(boardCode: String): FetchResult<List<CatalogThread>> =
        withContext(Dispatchers.IO) {
            val code = boardCode.trim().lowercase(Locale.US)
            conditionalFetch(
                key = "catalog:$code",
                cache = cache,
                notFoundMessage = "Board /$code/ wasn't found. It may not exist or may be archived.",
                request = { ifModifiedSince -> api.getCatalog(code, ifModifiedSince) },
                map = { pages ->
                    pages.flatMap { page -> page.threads }
                        .filter { it.no > 0L }
                        .map { thread -> mapper.toDomain(code, thread) }
                },
            )
        }
}
