package com.dmonlab.channeler.data.comment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentParserTest {

    @Test
    fun emptyInputReturnsEmptyComment() {
        val parsed = CommentParser.parse(null)
        assertTrue(parsed.isEmpty)
        assertTrue(parsed.lines.isEmpty())
        assertEquals("", parsed.plainText)
    }

    @Test
    fun parsesRawGreentextLinesAndBreaks() {
        val parsed = CommentParser.parse("&gt;be me<br>&gt;do thing")
        assertEquals(2, parsed.lines.size)
        assertEquals(CommentSpanKind.GREENTEXT, parsed.lines[0].spans.first().kind)
        assertEquals(">be me", parsed.lines[0].spans.first().text)
        assertEquals(CommentSpanKind.GREENTEXT, parsed.lines[1].spans.first().kind)
        assertEquals(">be me >do thing", parsed.plainText)
    }

    @Test
    fun parsesSpanWrappedGreentextAndEntities() {
        val parsed = CommentParser.parse(
            """<span class="quote">&gt;UPGRADE &amp; BUILD ADVICE</span><br>Post build list""",
        )
        assertEquals(2, parsed.lines.size)
        assertEquals(CommentSpanKind.GREENTEXT, parsed.lines[0].spans.first().kind)
        assertEquals(">UPGRADE & BUILD ADVICE", parsed.lines[0].spans.first().text)
        assertEquals("Post build list", parsed.lines[1].spans.first().text)
    }

    @Test
    fun parsesSameBoardQuoteLink() {
        val parsed = CommentParser.parse(
            """<a href="#p123456" class="quotelink">&gt;&gt;123456</a> hello""",
        )
        val quote = parsed.lines.single().spans.first { it.kind == CommentSpanKind.QUOTE_LINK }
        assertEquals(123456L, quote.quote?.postId)
        assertNull(quote.quote?.boardCode)
        assertTrue(parsed.plainText.contains("hello"))
    }

    @Test
    fun parsesCrossBoardQuoteLink() {
        val parsed = CommentParser.parse(
            """<a href="//boards.4chan.org/g/thread/1#p42" class="quotelink">&gt;&gt;&gt;/g/42</a>""",
        )
        val quote = parsed.lines.single().spans.first { it.kind == CommentSpanKind.QUOTE_LINK }
        assertEquals(42L, quote.quote?.postId)
        assertEquals("g", quote.quote?.boardCode)
    }

    @Test
    fun parsesDeadLinks() {
        val parsed = CommentParser.parse("""<span class="deadlink">&gt;&gt;999</span>""")
        val span = parsed.lines.single().spans.single()
        assertEquals(CommentSpanKind.DEAD_LINK, span.kind)
        assertEquals(999L, span.quote?.postId)
    }

    @Test
    fun decodesHtmlEntitiesAndKeepsEscapedTagsAsText() {
        val parsed = CommentParser.parse(
            "A &lt;b&gt;test&lt;/b&gt; &quot;quoted&quot; &#x1F600; &amp; done",
        )
        assertEquals("A <b>test</b> \"quoted\" 😀 & done", parsed.plainText)
    }

    @Test
    fun parsesNormalLinksAndIgnoresWbr() {
        val parsed = CommentParser.parse(
            """<a href="https://example.com/a">https://example.com/a</a><wbr>tail""",
        )
        val link = parsed.lines.single().spans.first { it.kind == CommentSpanKind.LINK }
        assertEquals("https://example.com/a", link.url)
        assertEquals("https://example.com/atail", parsed.plainText)
    }

    @Test
    fun parsesFormattingAndSpoilers() {
        val parsed = CommentParser.parse(
            """<strong>bold</strong> <em>italic</em> <s>secret</s> <u>under</u>""",
        )
        val spans = parsed.lines.single().spans
        assertTrue(spans.any { it.isBold && it.text.contains("bold") })
        assertTrue(spans.any { it.isItalic && it.text.contains("italic") })
        assertTrue(spans.any { it.isSpoiler && it.text.contains("secret") })
        assertTrue(spans.any { it.isUnderline && it.text.contains("under") })
    }

    @Test
    fun preservesParagraphBreaksButCollapsesExtraBlankLines() {
        val parsed = CommentParser.parse("first<br><br><br><br>second")
        assertEquals(3, parsed.lines.size)
        assertEquals("first second", parsed.plainText)
    }
}
