package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.FetchResult

/** Read-only source of `/{board}/catalog.json` thread listings. */
interface CatalogRepository {

    /**
     * Loads a board catalog.
     *
     * A `304 Not Modified` response is returned as a successful result with
     * `notModified = true` and the cached list. Missing/archived boards surface as a
     * `NOT_FOUND` failure. An existing but empty board returns an empty list.
     */
    suspend fun getCatalog(boardCode: String): FetchResult<List<CatalogThread>>
}
