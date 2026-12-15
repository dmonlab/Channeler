package com.dmonlab.channeler.data.model

/** Categories of read-only data errors surfaced by the repository layer. */
enum class DataErrorKind {
    NETWORK,
    NOT_FOUND,
    HTTP,
    RATE_LIMITED,
    PARSE,
    UNKNOWN,
}

/** User-presentable error plus machine-readable classification. */
data class DataError(
    val kind: DataErrorKind,
    val message: String,
    val httpCode: Int? = null,
    val cause: Throwable? = null,
)

/**
 * Result of a read-only repository request.
 *
 * [Success.notModified] is true when the server answered `304 Not Modified` and the
 * cached copy was reused. [Failure.cachedData] is populated for transient errors when a
 * previous successful response can still be shown.
 */
sealed interface FetchResult<out T> {
    data class Success<out T>(
        val data: T,
        val notModified: Boolean = false,
        val servedFromCache: Boolean = false,
    ) : FetchResult<T>

    data class Failure<out T>(
        val error: DataError,
        val cachedData: T? = null,
    ) : FetchResult<T> {
        val isNotFound: Boolean get() = error.kind == DataErrorKind.NOT_FOUND
    }
}
