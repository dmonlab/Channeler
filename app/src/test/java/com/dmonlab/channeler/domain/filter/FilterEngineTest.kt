package com.dmonlab.channeler.domain.filter

import com.dmonlab.channeler.data.comment.CommentParser
import com.dmonlab.channeler.data.filter.FilterAction
import com.dmonlab.channeler.data.filter.FilterField
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.filter.FilterRuleValidator
import com.dmonlab.channeler.data.filter.FilterTarget
import com.dmonlab.channeler.data.filter.FilterValidationError
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.Post
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterEngineTest {

    private fun post(
        postId: Long = 100L,
        boardCode: String = "g",
        commentHtml: String = "hello world",
        subject: String? = null,
        authorName: String? = "Anonymous",
        tripcode: String? = null,
        capcode: String? = null,
        countryCode: String? = null,
        attachment: AttachmentMetadata? = null,
        isOp: Boolean = false,
    ): Post = Post(
        boardCode = boardCode,
        postId = postId,
        threadId = 1L,
        isOp = isOp,
        authorName = authorName,
        subject = subject,
        rawComment = commentHtml,
        parsedComment = CommentParser.parse(commentHtml),
        attachment = attachment,
        tripcode = tripcode,
        capcode = capcode,
        countryCode = countryCode,
    )

    private fun attachment(
        ext: String = ".png",
        width: Int? = 1920,
        height: Int? = 1080,
        fileSizeBytes: Long? = 2L * 1024L * 1024L,
        filename: String? = "holiday-photo",
        isSpoiler: Boolean = false,
    ) = AttachmentMetadata(
        tim = 1234L,
        ext = ext,
        width = width,
        height = height,
        fileSizeBytes = fileSizeBytes,
        originalFilename = filename,
        isSpoiler = isSpoiler,
    )

    private fun rule(
        id: Long = 1L,
        name: String = "rule-$id",
        pattern: String,
        isRegex: Boolean = false,
        field: FilterField = FilterField.COMMENT,
        action: FilterAction = FilterAction.HIDE,
        boardCodes: Set<String> = emptySet(),
        isEnabled: Boolean = true,
    ) = FilterRule(
        id = id,
        name = name,
        pattern = pattern,
        isRegex = isRegex,
        field = field,
        action = action,
        boardCodes = boardCodes,
        isEnabled = isEnabled,
    )

    @Test
    fun keywordMatchingIsCaseInsensitiveAcrossCommentSubjectAndAuthor() {
        val threadPost = post(
            commentHtml = "Buy CHEAP watches now",
            subject = "PCB Building &amp; General",
            authorName = "Trip Anon",
            tripcode = "!secretTrip",
            capcode = "Admin",
            countryCode = "US",
        )

        assertTrue(FilterEngine(listOf(rule(pattern = "cheap watches"))).evaluatePost(threadPost).isHidden)
        assertTrue(
            FilterEngine(listOf(rule(pattern = "pcb building", field = FilterField.SUBJECT)))
                .evaluatePost(threadPost).isHidden,
        )
        assertTrue(
            FilterEngine(listOf(rule(pattern = "secrettrip", field = FilterField.AUTHOR)))
                .evaluatePost(threadPost).isHidden,
        )
        assertTrue(
            FilterEngine(listOf(rule(pattern = "admin", field = FilterField.AUTHOR)))
                .evaluatePost(threadPost).isHidden,
        )
        assertTrue(
            FilterEngine(listOf(rule(pattern = "us", field = FilterField.AUTHOR)))
                .evaluatePost(threadPost).isHidden,
        )
        assertTrue(FilterEngine(listOf(rule(pattern = "missing"))).evaluatePost(threadPost).isEmpty)
    }

    @Test
    fun regexMatchingWorksAndInvalidRegexNeverCrashes() {
        val threadPost = post(commentHtml = "totally legit spam message")

        val valid = FilterEngine(
            listOf(
                rule(
                    id = 7L,
                    name = "spam words",
                    pattern = """\b(SPAM|SCAM)\b""",
                    isRegex = true,
                ),
            ),
        )
        val verdict = valid.evaluatePost(threadPost)
        assertTrue(verdict.isHidden)
        assertEquals(listOf("spam words"), verdict.matchedRuleNames)
        assertTrue(valid.invalidRuleIds.isEmpty())

        val invalid = FilterEngine(
            listOf(
                rule(id = 9L, name = "broken", pattern = "[unclosed", isRegex = true),
                rule(id = 10L, name = "also broken", pattern = "(", isRegex = true),
            ),
        )
        assertTrue(invalid.evaluatePost(threadPost).isEmpty)
        assertTrue(invalid.evaluatePost(post(commentHtml = "anything")).isEmpty)
        assertEquals(setOf(9L, 10L), invalid.invalidRuleIds)
    }

    @Test
    fun boardScopeNormalizesCodesAndEmptyScopeMatchesAllBoards() {
        val gPost = post(boardCode = "g")
        val polPost = post(boardCode = "pol")

        val gOnly = FilterEngine(
            listOf(rule(pattern = "hello", boardCodes = setOf("/G/"))),
        )
        assertTrue(gOnly.evaluatePost(gPost).isHidden)
        assertTrue(gOnly.evaluatePost(polPost).isEmpty)

        val allBoards = FilterEngine(listOf(rule(pattern = "hello")))
        assertTrue(allBoards.evaluatePost(gPost).isHidden)
        assertTrue(allBoards.evaluatePost(polPost).isHidden)

        assertEquals(
            setOf("g", "pol", "b"),
            FilterRuleValidator.parseBoardCodes("/g/, pol ; /b/"),
        )
    }

    @Test
    fun attachmentMetadataFieldsCanBeMatched() {
        val mediaPost = post(
            attachment = attachment(
                ext = ".webm",
                width = 1920,
                height = 1080,
                fileSizeBytes = 8L * 1024L * 1024L,
                filename = "secret-clip",
            ),
        )

        fun matches(field: FilterField, pattern: String, isRegex: Boolean = false): Boolean =
            FilterEngine(listOf(rule(pattern = pattern, field = field, isRegex = isRegex)))
                .evaluatePost(mediaPost)
                .isHidden

        assertTrue(matches(FilterField.FILENAME, "secret-clip"))
        assertTrue(matches(FilterField.FILENAME, "secret-clip.webm"))
        assertTrue(matches(FilterField.EXTENSION, "webm"))
        assertTrue(matches(FilterField.EXTENSION, """^\.webm$""", isRegex = true))
        assertTrue(matches(FilterField.MEDIA_TYPE, "video"))
        assertTrue(matches(FilterField.MEDIA_TYPE, "webm"))
        assertFalse(matches(FilterField.MEDIA_TYPE, "image"))
        assertTrue(matches(FilterField.DIMENSIONS, "1920x1080"))
        assertTrue(matches(FilterField.DIMENSIONS, "1080"))
        assertTrue(matches(FilterField.FILE_SIZE, ">5mb"))
        assertTrue(matches(FilterField.FILE_SIZE, ">=8388608"))
        assertFalse(matches(FilterField.FILE_SIZE, "<1mb"))
        assertTrue(matches(FilterField.ANY, "secret-clip"))
        assertTrue(matches(FilterField.ANY, "hello"))
    }

    @Test
    fun mediaTypeCanMatchImageGifSpoilerAndNoMedia() {
        val png = post(attachment = attachment(ext = ".png"))
        val gif = post(attachment = attachment(ext = ".gif"))
        val spoiler = post(attachment = attachment(ext = ".jpg", isSpoiler = true))
        val textOnly = post(attachment = null)

        fun hiddenFor(post: Post, pattern: String): Boolean =
            FilterEngine(listOf(rule(pattern = pattern, field = FilterField.MEDIA_TYPE)))
                .evaluatePost(post)
                .isHidden

        assertTrue(hiddenFor(png, "image"))
        assertTrue(hiddenFor(png, "png"))
        assertTrue(hiddenFor(gif, "gif"))
        assertTrue(hiddenFor(gif, "image"))
        assertTrue(hiddenFor(spoiler, "spoiler"))
        assertFalse(hiddenFor(png, "spoiler"))
        assertTrue(hiddenFor(textOnly, "none"))
        assertTrue(hiddenFor(textOnly, "text"))
        assertFalse(hiddenFor(textOnly, "video"))
    }

    @Test
    fun actionPriorityIsHideThenCollapseThenHighlightAndDisabledRulesAreIgnored() {
        val target = FilterTarget(
            boardCode = "g",
            commentText = "match me",
        )

        val highlighted = FilterEngine(listOf(rule(pattern = "match", action = FilterAction.HIGHLIGHT)))
            .evaluate(target)
        assertTrue(highlighted.isHighlighted)
        assertFalse(highlighted.isHidden)
        assertFalse(highlighted.isCollapsed)

        val collapsedAndHighlighted = FilterEngine(
            listOf(
                rule(id = 1L, pattern = "match", action = FilterAction.HIGHLIGHT),
                rule(id = 2L, pattern = "match", action = FilterAction.COLLAPSE),
            ),
        ).evaluate(target)
        assertTrue(collapsedAndHighlighted.isCollapsed)
        assertFalse(collapsedAndHighlighted.isHighlighted)
        assertEquals(2, collapsedAndHighlighted.matches.size)

        val allThree = FilterEngine(
            listOf(
                rule(id = 1L, pattern = "match", action = FilterAction.HIGHLIGHT),
                rule(id = 2L, pattern = "match", action = FilterAction.COLLAPSE),
                rule(id = 3L, name = "hard hide", pattern = "match", action = FilterAction.HIDE),
            ),
        ).evaluate(target)
        assertTrue(allThree.isHidden)
        assertEquals(3, allThree.matches.size)
        assertEquals(listOf(1L, 2L, 3L), allThree.matchedRuleIds)
        assertEquals(listOf("rule-1", "rule-2", "hard hide"), allThree.matchedRuleNames)

        val disabled = FilterEngine(
            listOf(rule(pattern = "match", isEnabled = false)),
        ).evaluate(target)
        assertTrue(disabled.isEmpty)

        val blankPattern = FilterEngine(listOf(rule(pattern = "   "))).evaluate(target)
        assertTrue(blankPattern.isEmpty)
    }

    @Test
    fun fileSizeKeywordModeAlsoMatchesFormattedValues() {
        val video = post(
            attachment = attachment(
                ext = ".webm",
                fileSizeBytes = 6L * 1024L * 1024L,
            ),
        )
        val verdict = FilterEngine(
            listOf(rule(pattern = "6.00 MB", field = FilterField.FILE_SIZE)),
        ).evaluatePost(video)
        assertTrue(verdict.isHidden)

        val small = post(
            attachment = attachment(
                ext = ".png",
                fileSizeBytes = 512L * 1024L,
            ),
        )
        val smallVerdict = FilterEngine(
            listOf(rule(pattern = "<= 512kb", field = FilterField.FILE_SIZE)),
        ).evaluatePost(small)
        assertTrue(smallVerdict.isHidden)
    }

    @Test
    fun validatorRejectsMissingFieldsInvalidRegexAndInvalidBoards() {
        val missing = FilterRuleValidator.validate(
            name = " ",
            pattern = "",
            isRegex = false,
            allBoards = false,
            boardCodesInput = " ",
        )
        assertEquals(FilterValidationError.NAME_REQUIRED, missing.nameError)
        assertEquals(FilterValidationError.PATTERN_REQUIRED, missing.patternError)
        assertEquals(FilterValidationError.BOARDS_REQUIRED, missing.boardError)
        assertFalse(missing.isValid)

        val invalidRegex = FilterRuleValidator.validate(
            name = "bad regex",
            pattern = "[unclosed",
            isRegex = true,
            allBoards = true,
            boardCodesInput = "",
        )
        assertEquals(FilterValidationError.INVALID_REGEX, invalidRegex.patternError)
        assertFalse(invalidRegex.isValid)

        // The same malformed text is fine as a literal keyword.
        val keyword = FilterRuleValidator.validate(
            name = "literal bracket",
            pattern = "[unclosed",
            isRegex = false,
            allBoards = true,
            boardCodesInput = "",
        )
        assertTrue(keyword.isValid)

        val invalidBoard = FilterRuleValidator.validate(
            name = "board rule",
            pattern = "x",
            isRegex = false,
            allBoards = false,
            boardCodesInput = "g, bad!code",
        )
        assertEquals(FilterValidationError.INVALID_BOARD_CODE, invalidBoard.boardError)

        val valid = FilterRuleValidator.validate(
            name = "valid",
            pattern = "spam",
            isRegex = false,
            allBoards = false,
            boardCodesInput = "/g/, pol",
        )
        assertTrue(valid.isValid)
        assertFalse(FilterRuleValidator.isValidRegex("[unclosed"))
        assertTrue(FilterRuleValidator.isValidRegex("""\b(spam|scam)\b"""))
    }
}
