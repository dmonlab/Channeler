package com.dmonlab.channeler.domain.filter

import com.dmonlab.channeler.data.filter.FilterAction
import com.dmonlab.channeler.data.filter.FilterField
import com.dmonlab.channeler.data.filter.FilterMatch
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.filter.FilterTarget
import com.dmonlab.channeler.data.filter.FilterVerdict
import com.dmonlab.channeler.data.media.MediaDownloadRequest
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.model.Post
import java.util.Locale

/**
 * Deterministic, pure-Kotlin evaluator for content filter rules.
 *
 * - Disabled rules and blank patterns never match.
 * - Keywords are case-insensitive substring checks.
 * - Regex rules are compiled once (case-insensitive) and malformed patterns are treated
 *   as non-matching instead of throwing, so a bad rule can never crash the UI.
 * - Board scope compares normalized board codes; an empty scope matches every board.
 * - When multiple rules match, every match is reported and [FilterVerdict.effectiveAction]
 *   resolves priorities as Hide > Collapse > Highlight.
 */
class FilterEngine(rules: List<FilterRule>) {

    private val compiledRules: List<CompiledRule> = rules.asSequence()
        .filter { it.isEnabled && it.pattern.isNotBlank() }
        .map(::CompiledRule)
        .toList()

    /** IDs of enabled regex rules whose pattern failed to compile. */
    val invalidRuleIds: Set<Long> = compiledRules
        .filter { it.isInvalidRegex }
        .map { it.rule.id }
        .toSet()

    fun evaluateThread(thread: CatalogThread): FilterVerdict =
        evaluate(FilterTarget.fromCatalogThread(thread))

    fun evaluatePost(post: Post, fallbackBoardCode: String = ""): FilterVerdict =
        evaluate(FilterTarget.fromPost(post, fallbackBoardCode))

    fun evaluateAttachment(boardCode: String, attachment: AttachmentMetadata?): FilterVerdict =
        evaluate(FilterTarget.fromAttachment(boardCode, attachment))

    fun evaluateMedia(request: MediaDownloadRequest): FilterVerdict =
        evaluate(FilterTarget.fromMedia(request))

    fun evaluate(target: FilterTarget): FilterVerdict {
        if (compiledRules.isEmpty()) return FilterVerdict.Empty
        val matches = mutableListOf<FilterMatch>()
        for (compiled in compiledRules) {
            val rule = compiled.rule
            if (!rule.appliesToBoard(target.boardCode)) continue
            if (!compiled.matches(target)) continue
            matches += FilterMatch(
                ruleId = rule.id,
                ruleName = rule.name,
                action = rule.action,
                field = rule.field,
            )
        }
        return if (matches.isEmpty()) FilterVerdict.Empty else FilterVerdict(matches)
    }
}

private class CompiledRule(val rule: FilterRule) {

    private val regex: Regex? = if (rule.isRegex) compileRegex(rule.pattern) else null
    private val keyword: String = if (rule.isRegex) "" else rule.pattern.trim()

    val isInvalidRegex: Boolean get() = rule.isRegex && regex == null

    fun matches(target: FilterTarget): Boolean {
        if (rule.isRegex) {
            val compiled = regex ?: return false
            val candidates = candidates(target)
            if (candidates.isEmpty()) return false
            return candidates.any { candidate -> compiled.containsMatchIn(candidate) }
        }

        if (keyword.isEmpty()) return false

        // File size supports explicit comparisons such as `>5mb` or `<=500kb` in keyword mode.
        if (rule.field == FilterField.FILE_SIZE) {
            val comparison = compareFileSize(target.attachment?.fileSizeBytes, keyword)
            if (comparison != null) return comparison
        }

        val candidates = candidates(target)
        if (candidates.isEmpty()) return false
        return candidates.any { candidate -> candidate.contains(keyword, ignoreCase = true) }
    }

    private fun candidates(target: FilterTarget): List<String> = candidatesFor(rule.field, target)
}

private fun candidatesFor(field: FilterField, target: FilterTarget): List<String> {
    val attachment = target.attachment
    return when (field) {
        FilterField.COMMENT -> listOfNotNull(target.commentText.takeIf { it.isNotBlank() })

        FilterField.SUBJECT -> listOfNotNull(target.subject.takeIf { it.isNotBlank() })

        FilterField.AUTHOR -> listOfNotNull(
            target.authorName,
            target.tripcode,
            target.capcode,
            target.countryCode,
            target.countryName,
        ).filter { it.isNotBlank() }

        FilterField.FILENAME -> if (attachment == null) {
            emptyList()
        } else {
            listOfNotNull(
                attachment.originalFilename,
                attachment.fileName,
                "${attachment.tim}${attachment.ext}",
            ).filter { it.isNotBlank() }
        }

        FilterField.EXTENSION -> extensionCandidates(attachment)

        FilterField.MEDIA_TYPE -> mediaTypeCandidates(attachment)

        FilterField.DIMENSIONS -> dimensionCandidates(attachment)

        FilterField.FILE_SIZE -> fileSizeCandidates(attachment)

        FilterField.ANY -> buildList {
            addAll(candidatesFor(FilterField.COMMENT, target))
            addAll(candidatesFor(FilterField.SUBJECT, target))
            addAll(candidatesFor(FilterField.AUTHOR, target))
            addAll(candidatesFor(FilterField.FILENAME, target))
            addAll(candidatesFor(FilterField.EXTENSION, target))
            addAll(candidatesFor(FilterField.MEDIA_TYPE, target))
            addAll(candidatesFor(FilterField.DIMENSIONS, target))
            addAll(candidatesFor(FilterField.FILE_SIZE, target))
        }
    }
}

private fun extensionCandidates(attachment: AttachmentMetadata?): List<String> {
    if (attachment == null) return emptyList()
    val raw = attachment.ext.trim().lowercase(Locale.US)
    if (raw.isEmpty()) return emptyList()
    val normalized = if (raw.startsWith(".")) raw else ".$raw"
    val bare = normalized.removePrefix(".")
    return listOfNotNull(
        normalized.takeIf { it.isNotBlank() && it != "." },
        bare.takeIf { it.isNotBlank() },
    ).distinct()
}

private fun mediaTypeCandidates(attachment: AttachmentMetadata?): List<String> {
    if (attachment == null) return listOf("none", "no_media", "text")
    val normalizedExt = attachment.ext.trim().lowercase(Locale.US)
        .let { if (it.startsWith(".")) it else ".$it" }
    val bareExt = normalizedExt.removePrefix(".")
    val kind = when {
        attachment.isVideo -> "video"
        attachment.isGif -> "gif"
        else -> "image"
    }
    return buildList {
        add(kind)
        if (kind != "image" && !attachment.isVideo) add("image")
        if (attachment.isVideo) add("video")
        if (attachment.isSpoiler) add("spoiler")
        add("media")
        if (normalizedExt.isNotBlank() && normalizedExt != ".") add(normalizedExt)
        if (bareExt.isNotBlank()) add(bareExt)
    }.distinct()
}

private fun dimensionCandidates(attachment: AttachmentMetadata?): List<String> {
    if (attachment == null) return emptyList()
    val width = attachment.width
    val height = attachment.height
    return buildList {
        if (width != null && height != null) {
            add("${width}x$height")
            add("${width}×$height")
        }
        if (width != null) add(width.toString())
        if (height != null) add(height.toString())
    }.distinct()
}

private fun fileSizeCandidates(attachment: AttachmentMetadata?): List<String> {
    val bytes = attachment?.fileSizeBytes ?: return emptyList()
    return listOf(
        bytes.toString(),
        formatByteSize(bytes),
        formatByteSizeShort(bytes),
    ).distinct()
}

private fun formatByteSize(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}

private fun formatByteSizeShort(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}

private val fileSizeComparisonRegex = Regex(
    """^\s*(>=|<=|>|<)\s*(\d+(?:\.\d+)?)\s*(b|kb|mb|gb)?\s*$""",
    RegexOption.IGNORE_CASE,
)

/** Returns null when [pattern] is not a numeric comparison expression. */
private fun compareFileSize(bytes: Long?, pattern: String): Boolean? {
    val match = fileSizeComparisonRegex.matchEntire(pattern.trim()) ?: return null
    if (bytes == null) return false
    val operator = match.groupValues[1]
    val number = match.groupValues[2].toDoubleOrNull() ?: return null
    val multiplier = when (match.groupValues[3].lowercase(Locale.US)) {
        "", "b" -> 1.0
        "kb" -> 1024.0
        "mb" -> 1024.0 * 1024.0
        "gb" -> 1024.0 * 1024.0 * 1024.0
        else -> return null
    }
    val threshold = number * multiplier
    val value = bytes.toDouble()
    return when (operator) {
        ">" -> value > threshold
        ">=" -> value >= threshold
        "<" -> value < threshold
        "<=" -> value <= threshold
        else -> null
    }
}

private fun compileRegex(pattern: String): Regex? = try {
    Regex(pattern.trim(), RegexOption.IGNORE_CASE)
} catch (_: IllegalArgumentException) {
    // Malformed regex rules are inert instead of crashing filtering.
    null
}
