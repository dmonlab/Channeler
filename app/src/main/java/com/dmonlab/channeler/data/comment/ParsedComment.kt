package com.dmonlab.channeler.data.comment

/** A post reference produced by parsing `>>123456` or `>>>/g/123456`. */
data class QuoteReference(
    val postId: Long,
    val boardCode: String? = null,
)

enum class CommentSpanKind {
    TEXT,
    GREENTEXT,
    QUOTE_LINK,
    DEAD_LINK,
    LINK,
}

/** One inline run of comment text with its semantic/styling metadata. */
data class CommentSpan(
    val text: String,
    val kind: CommentSpanKind = CommentSpanKind.TEXT,
    val quote: QuoteReference? = null,
    val url: String? = null,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isSpoiler: Boolean = false,
)

/** A single logical comment line. */
data class CommentLine(val spans: List<CommentSpan>)

/**
 * Safe, structured representation of a 4chan `com` HTML payload.
 *
 * It never exposes raw HTML to Compose; rendering happens from [lines] and search /
 * catalog excerpts use [plainText].
 */
data class ParsedComment(
    val lines: List<CommentLine>,
    val plainText: String,
) {
    val isEmpty: Boolean get() = plainText.isBlank()

    companion object {
        val Empty = ParsedComment(emptyList(), "")
    }
}
