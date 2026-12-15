package com.dmonlab.channeler.data.comment

import java.util.Locale

/**
 * Lightweight, dependency-free parser for 4chan comment HTML (`com`).
 *
 * It handles the markup 4chan actually emits for comments:
 * - `<br>` line breaks
 * - `<span class="quote">&gt;greentext</span>` and raw `&gt;greentext` lines
 * - `<a class="quotelink">` same-board (`>>123`) and cross-board (`>>>/g/123`) quotes
 * - `<span class="deadlink">` dead quote links
 * - `<s>` / `<span class="spoiler">` spoilers, `<strong>`/`<b>`, `<em>`/`<i>`, `<u>`, `<pre>`
 * - Normal `<a href="...">` links and `<wbr>` inside long URLs
 * - HTML entities including numeric character references
 *
 * Unknown tags are ignored while their text content is preserved, so nothing is ever
 * rendered as raw HTML by Compose.
 */
object CommentParser {

    fun parse(html: String?): ParsedComment {
        if (html.isNullOrBlank()) return ParsedComment.Empty
        val parser = Parser()
        parser.feed(html)
        return parser.build()
    }
}

private val tagNameRegex = Regex("""^\s*/?\s*([a-zA-Z0-9]+)""")
private val attributeRegex =
    Regex("""([a-zA-Z_:][-a-zA-Z0-9_:.]*)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'>]+))""")
private val quoteHrefRegex = Regex("""#p(\d+)""")
private val quoteTextRegex = Regex("""(?:^|\s)>>(\d+)""")
private val digitsRegex = Regex("""(\d{3,})""")
private val boardHrefRegex = Regex("""(?:boards\.4chan\.org/|^/)([a-zA-Z0-9]+)/""")
private val boardTextRegex = Regex("""^>>>(?:/([a-zA-Z0-9]+)/)""")
private val whitespaceRegex = Regex("""\s+""")

private val breakTags = setOf("br", "p", "div", "li", "tr")
private val voidTags = setOf("br", "wbr", "img", "hr", "input", "meta", "link")

private data class StyleState(
    val greentext: Boolean = false,
    val deadlink: Boolean = false,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val spoiler: Boolean = false,
    val code: Boolean = false,
    val quoteLink: Boolean = false,
    val quotePostId: Long? = null,
    val quoteBoard: String? = null,
    val href: String? = null,
    val skip: Boolean = false,
)

private class Parser {
    private val rawLines = mutableListOf<MutableList<CommentSpan>>()
    private var currentLine = mutableListOf<CommentSpan>()
    private val textBuffer = StringBuilder()
    private var state = StyleState()
    private val stack = ArrayDeque<Pair<String, StyleState>>()
    private var justBrokeLine = false

    fun feed(html: String) {
        var index = 0
        val length = html.length
        while (index < length) {
            val char = html[index]
            if (char == '<') {
                val end = html.indexOf('>', index + 1)
                if (end == -1) {
                    appendText(html.substring(index))
                    break
                }
                flushText()
                handleTag(html.substring(index + 1, end))
                index = end + 1
            } else {
                val next = html.indexOf('<', index)
                if (next == -1) {
                    appendText(html.substring(index))
                    break
                }
                appendText(html.substring(index, next))
                index = next
            }
        }
        flushText()
        finishLine()
    }

    fun build(): ParsedComment {
        val normalizedLines = rawLines.map { line -> normalizeGreentext(line) }
        val trimmed = normalizedLines.trimWhileEmpty()
        val collapsed = mutableListOf<MutableList<CommentSpan>>()
        var previousEmpty = false
        trimmed.forEach { line ->
            val empty = isEmptyLine(line)
            if (!(empty && previousEmpty)) {
                collapsed.add(line)
            }
            previousEmpty = empty
        }
        val cleaned = collapsed
            .map { spans -> CommentLine(spans.filter { it.text.isNotEmpty() }) }

        if (cleaned.isEmpty()) return ParsedComment.Empty

        val plainText = cleaned
            .joinToString("\n") { line -> line.spans.joinToString("") { it.text } }
            .replace(whitespaceRegex, " ")
            .trim()

        return ParsedComment(lines = cleaned, plainText = plainText)
    }

    private fun appendText(raw: String) {
        if (state.skip) return
        textBuffer.append(raw)
    }

    private fun flushText() {
        if (textBuffer.isEmpty()) return
        val raw = textBuffer.toString()
        textBuffer.setLength(0)
        if (state.skip) return

        var decoded = HtmlEntities.decode(raw)
            .replace('\u00A0', ' ')
            .replace("\r\n", " ")
            .replace('\r', ' ')
            .replace('\n', ' ')
            .replace('\t', ' ')
        decoded = whitespaceRegex.replace(decoded, " ")
        if (justBrokeLine) {
            decoded = decoded.trimStart()
            if (decoded.isEmpty()) return
            justBrokeLine = false
        }
        if (decoded.isEmpty()) return

        val kind = when {
            state.quoteLink || state.quotePostId != null || state.quoteBoard != null ->
                CommentSpanKind.QUOTE_LINK

            state.deadlink -> CommentSpanKind.DEAD_LINK
            state.href != null -> CommentSpanKind.LINK
            state.greentext -> CommentSpanKind.GREENTEXT
            else -> CommentSpanKind.TEXT
        }

        val quote = if (kind == CommentSpanKind.QUOTE_LINK || kind == CommentSpanKind.DEAD_LINK) {
            parseQuoteReference(state.href, decoded)
        } else {
            null
        }

        val quotedKind = if (kind == CommentSpanKind.QUOTE_LINK && quote == null) {
            CommentSpanKind.TEXT
        } else {
            kind
        }

        val url = if (quotedKind == CommentSpanKind.LINK) normalizeUrl(state.href) else null
        val effectiveKind = if (quotedKind == CommentSpanKind.LINK && url == null) {
            CommentSpanKind.TEXT
        } else {
            quotedKind
        }

        currentLine.add(
            CommentSpan(
                text = decoded,
                kind = effectiveKind,
                quote = quote,
                url = url,
                isBold = state.bold,
                isItalic = state.italic,
                isUnderline = state.underline,
                isSpoiler = state.spoiler,
            ),
        )
    }

    private fun finishLine() {
        flushText()
        rawLines.add(currentLine)
        currentLine = mutableListOf()
        justBrokeLine = true
    }

    private fun handleTag(rawTag: String) {
        val trimmed = rawTag.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("!")) return

        val closing = trimmed.startsWith("/")
        val name = tagNameRegex.find(trimmed)?.groupValues?.get(1)?.lowercase(Locale.US) ?: return

        if (name in breakTags) {
            finishLine()
            return
        }
        if (name in voidTags) return

        if (closing) {
            onEndTag(name)
        } else {
            if (trimmed.endsWith("/")) return
            val attributes = parseAttributes(trimmed)
            stack.addLast(name to state)
            state = onStartTag(name, attributes, state)
        }
    }

    private fun onStartTag(
        name: String,
        attributes: Map<String, String>,
        current: StyleState,
    ): StyleState {
        val classes = attributes["class"]?.lowercase(Locale.US).orEmpty()
        return when (name) {
            "span" -> when {
                classes.contains("quote") -> current.copy(greentext = true)
                classes.contains("deadlink") -> current.copy(deadlink = true)
                classes.contains("spoiler") -> current.copy(spoiler = true)
                else -> current
            }

            "s" -> current.copy(spoiler = true)
            "strong", "b" -> current.copy(bold = true)
            "em", "i" -> current.copy(italic = true)
            "u" -> current.copy(underline = true)
            "pre" -> current.copy(code = true)
            "script", "style" -> current.copy(skip = true)
            "a" -> onAnchorStart(attributes, current)
            else -> current
        }
    }

    private fun onAnchorStart(
        attributes: Map<String, String>,
        current: StyleState,
    ): StyleState {
        val href = attributes["href"]?.trim()
        val classes = attributes["class"]?.lowercase(Locale.US).orEmpty()
        val isQuoteLink = classes.contains("quotelink") ||
            href?.startsWith("#p") == true

        if (!isQuoteLink) {
            return current.copy(href = href)
        }

        val reference = parseQuoteReference(href, "")
        return current.copy(
            quoteLink = true,
            quotePostId = reference?.postId,
            quoteBoard = reference?.boardCode,
            href = href,
        )
    }

    private fun onEndTag(name: String) {
        if (stack.isEmpty()) return
        val matchIndex = stack.indexOfLast { it.first == name }
        if (matchIndex < 0) return
        while (stack.size > matchIndex) {
            val (_, previous) = stack.removeLast()
            state = previous
        }
    }

    private fun normalizeGreentext(spans: MutableList<CommentSpan>): MutableList<CommentSpan> {
        val firstTextual = spans.firstOrNull { it.text.isNotBlank() } ?: return spans
        val isGreentext = when (firstTextual.kind) {
            CommentSpanKind.GREENTEXT -> true
            CommentSpanKind.TEXT -> {
                val trimmed = firstTextual.text.trimStart()
                trimmed.startsWith(">") && !trimmed.startsWith(">>")
            }
            else -> false
        }
        if (!isGreentext) return spans
        return spans.map { span ->
            if (span.kind == CommentSpanKind.TEXT) span.copy(kind = CommentSpanKind.GREENTEXT) else span
        }.toMutableList()
    }

    private fun parseAttributes(rawTag: String): Map<String, String> {
        val attributes = mutableMapOf<String, String>()
        attributeRegex.findAll(rawTag).forEach { match ->
            val name = match.groupValues[1].lowercase(Locale.US)
            val value = match.groupValues.drop(2).firstOrNull { it.isNotEmpty() }.orEmpty()
            attributes[name] = value
        }
        return attributes
    }
}

private fun parseQuoteReference(href: String?, text: String): QuoteReference? {
    val hrefValue = href.orEmpty()
    val postId = quoteHrefRegex.find(hrefValue)?.groupValues?.get(1)?.toLongOrNull()
        ?: quoteTextRegex.find(text)?.groupValues?.get(1)?.toLongOrNull()
        ?: digitsRegex.find(text)?.groupValues?.get(1)?.toLongOrNull()
        ?: return null

    val board = boardHrefRegex.find(hrefValue)?.groupValues?.get(1)?.lowercase(Locale.US)
        ?: boardTextRegex.find(text.trim())?.groupValues?.get(1)?.lowercase(Locale.US)

    return QuoteReference(postId = postId, boardCode = board)
}

private fun normalizeUrl(href: String?): String? {
    val trimmed = href?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    return when {
        trimmed.startsWith("//") -> "https:$trimmed"
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.startsWith("/") -> "https://boards.4chan.org$trimmed"
        else -> "https://$trimmed"
    }
}

private fun List<MutableList<CommentSpan>>.trimWhileEmpty(): List<MutableList<CommentSpan>> {
    var start = 0
    var end = size
    while (start < end && isEmptyLine(this[start])) start++
    while (end > start && isEmptyLine(this[end - 1])) end--
    return subList(start, end).toList()
}

private fun isEmptyLine(line: List<CommentSpan>): Boolean =
    line.isEmpty() || line.all { it.text.isBlank() }
