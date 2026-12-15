package com.dmonlab.channeler.data.filter

import com.dmonlab.channeler.data.media.MediaDownloadRequest
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.Post
import java.util.Locale

/** What happens when a filter rule matches a thread, post or media item. */
enum class FilterAction {
    HIDE,
    COLLAPSE,
    HIGHLIGHT,
}

/**
 * Which thread/post/attachment field a rule matches against.
 *
 * The fields mirror the 4chan API payload: `com` (comment), `sub` (subject), poster
 * metadata, and attachment metadata (`filename`, `ext`, `w`/`h`, `fsize`, media type).
 */
enum class FilterField {
    COMMENT,
    SUBJECT,
    AUTHOR,
    FILENAME,
    EXTENSION,
    MEDIA_TYPE,
    DIMENSIONS,
    FILE_SIZE,
    ANY,
}

/**
 * A persisted content filter rule.
 *
 * [boardCodes] is empty for "all boards"; otherwise it contains normalized board codes
 * such as `g` or `pol`. [pattern] is either a case-insensitive keyword or, when
 * [isRegex] is true, a case-insensitive regular expression.
 */
data class FilterRule(
    val id: Long = 0L,
    val name: String,
    val pattern: String,
    val isRegex: Boolean = false,
    val field: FilterField = FilterField.COMMENT,
    val action: FilterAction = FilterAction.HIDE,
    val boardCodes: Set<String> = emptySet(),
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    val appliesToAllBoards: Boolean get() = boardCodes.isEmpty()

    fun appliesToBoard(boardCode: String): Boolean {
        if (boardCodes.isEmpty()) return true
        val normalized = normalizeBoardCode(boardCode)
        if (normalized.isEmpty()) return false
        return boardCodes.any { normalizeBoardCode(it) == normalized }
    }
}

/** One matched rule attached to a [FilterVerdict]. */
data class FilterMatch(
    val ruleId: Long,
    val ruleName: String,
    val action: FilterAction,
    val field: FilterField,
)

/**
 * Result of evaluating all active rules against one target.
 *
 * Multiple rules may match; the effective action is the strongest one in the order
 * Hide > Collapse > Highlight. All matches are retained so the UI can explain why an
 * item was filtered.
 */
data class FilterVerdict(
    val matches: List<FilterMatch> = emptyList(),
) {
    val isEmpty: Boolean get() = matches.isEmpty()

    val effectiveAction: FilterAction?
        get() = when {
            matches.any { it.action == FilterAction.HIDE } -> FilterAction.HIDE
            matches.any { it.action == FilterAction.COLLAPSE } -> FilterAction.COLLAPSE
            matches.any { it.action == FilterAction.HIGHLIGHT } -> FilterAction.HIGHLIGHT
            else -> null
        }

    val isHidden: Boolean get() = effectiveAction == FilterAction.HIDE
    val isCollapsed: Boolean get() = effectiveAction == FilterAction.COLLAPSE
    val isHighlighted: Boolean get() = effectiveAction == FilterAction.HIGHLIGHT
    val matchedRuleNames: List<String> get() = matches.map { it.ruleName }.distinct()
    val matchedRuleIds: List<Long> get() = matches.map { it.ruleId }.distinct()

    companion object {
        val Empty = FilterVerdict()
    }
}

/**
 * Normalized view of a thread, post or media attachment used by the filter engine.
 *
 * Keeping this as a plain data class makes [com.dmonlab.channeler.domain.filter.FilterEngine]
 * deterministic and easy to test without Android or network dependencies.
 */
data class FilterTarget(
    val boardCode: String,
    val commentText: String = "",
    val subject: String = "",
    val authorName: String? = null,
    val tripcode: String? = null,
    val capcode: String? = null,
    val countryCode: String? = null,
    val countryName: String? = null,
    val attachment: AttachmentMetadata? = null,
) {
    companion object {
        fun fromCatalogThread(thread: CatalogThread): FilterTarget = FilterTarget(
            boardCode = thread.boardCode,
            commentText = thread.parsedComment.plainText,
            subject = thread.subject.orEmpty(),
            authorName = thread.authorName,
            capcode = thread.capcode,
            countryCode = thread.countryCode,
            attachment = thread.attachment,
        )

        fun fromPost(post: Post, fallbackBoardCode: String = ""): FilterTarget = FilterTarget(
            boardCode = post.boardCode.ifBlank { fallbackBoardCode },
            commentText = post.parsedComment.plainText,
            subject = post.subject.orEmpty(),
            authorName = post.authorName,
            tripcode = post.tripcode,
            capcode = post.capcode,
            countryCode = post.countryCode,
            countryName = post.countryName,
            attachment = post.attachment,
        )

        fun fromAttachment(boardCode: String, attachment: AttachmentMetadata?): FilterTarget = FilterTarget(
            boardCode = boardCode,
            attachment = attachment,
        )

        fun fromMedia(request: MediaDownloadRequest): FilterTarget = FilterTarget(
            boardCode = request.boardCode,
            attachment = request.attachment,
        )
    }
}

enum class FilterValidationError {
    NAME_REQUIRED,
    PATTERN_REQUIRED,
    INVALID_REGEX,
    BOARDS_REQUIRED,
    INVALID_BOARD_CODE,
}

data class FilterEditorValidation(
    val nameError: FilterValidationError? = null,
    val patternError: FilterValidationError? = null,
    val boardError: FilterValidationError? = null,
) {
    val isValid: Boolean
        get() = nameError == null && patternError == null && boardError == null
}

/** Pure validation helpers shared by the filter editor and tests. */
object FilterRuleValidator {

    /** Normalizes `"/g/"`, `" G "` and `"g"` to `"g"`. */
    fun normalizeBoardCode(raw: String): String =
        raw.trim().trim('/').trim().lowercase(Locale.US)

    fun splitBoardTokens(raw: String): List<String> =
        raw.split(',', ';', ' ', '\n', '\t')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    fun parseBoardCodes(raw: String): Set<String> =
        splitBoardTokens(raw)
            .map(::normalizeBoardCode)
            .filter { it.isNotEmpty() }
            .toSet()

    fun boardCodesToInput(codes: Set<String>): String =
        codes.map(::normalizeBoardCode)
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .joinToString(", ")

    fun isValidRegex(pattern: String): Boolean = try {
        Regex(pattern)
        true
    } catch (_: IllegalArgumentException) {
        false
    }

    fun validateBoardInput(raw: String): FilterValidationError? {
        val tokens = splitBoardTokens(raw)
        if (tokens.isEmpty()) return FilterValidationError.BOARDS_REQUIRED
        val normalized = tokens.map(::normalizeBoardCode)
        val invalid = normalized.any { code ->
            code.isEmpty() || code.length > 16 || code.any { !it.isLetterOrDigit() }
        }
        return if (invalid) FilterValidationError.INVALID_BOARD_CODE else null
    }

    fun validate(
        name: String,
        pattern: String,
        isRegex: Boolean,
        allBoards: Boolean,
        boardCodesInput: String,
    ): FilterEditorValidation {
        val trimmedName = name.trim()
        val trimmedPattern = pattern.trim()
        val nameError = if (trimmedName.isEmpty()) FilterValidationError.NAME_REQUIRED else null
        val patternError = when {
            trimmedPattern.isEmpty() -> FilterValidationError.PATTERN_REQUIRED
            isRegex && !isValidRegex(trimmedPattern) -> FilterValidationError.INVALID_REGEX
            else -> null
        }
        val boardError = if (allBoards) null else validateBoardInput(boardCodesInput)
        return FilterEditorValidation(
            nameError = nameError,
            patternError = patternError,
            boardError = boardError,
        )
    }
}

internal fun normalizeBoardCode(raw: String): String = FilterRuleValidator.normalizeBoardCode(raw)
