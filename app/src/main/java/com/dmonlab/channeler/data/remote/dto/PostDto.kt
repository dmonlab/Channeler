package com.dmonlab.channeler.data.remote.dto

import com.squareup.moshi.Json

/**
 * Shared DTO for 4chan posts and catalog thread entries.
 *
 * Every field except `no` is optional because catalog and thread payloads omit fields
 * for text-only posts, replies, and archived boards. Moshi ignores the remaining
 * metadata fields the client does not need yet.
 */
data class PostDto(
    val no: Long = 0L,
    val resto: Long? = null,
    val now: String? = null,
    val name: String? = null,
    val sub: String? = null,
    val com: String? = null,
    val filename: String? = null,
    val ext: String? = null,
    val tim: Long? = null,
    val time: Long? = null,
    val fsize: Long? = null,
    val w: Int? = null,
    val h: Int? = null,
    @Json(name = "tn_w") val tnW: Int? = null,
    @Json(name = "tn_h") val tnH: Int? = null,
    val spoiler: Int? = null,
    val sticky: Int? = null,
    val closed: Int? = null,
    val archived: Int? = null,
    val replies: Int? = null,
    val images: Int? = null,
    @Json(name = "last_modified") val lastModified: Long? = null,
    val capcode: String? = null,
    val tripcode: String? = null,
    val country: String? = null,
    @Json(name = "country_name") val countryName: String? = null,
)
