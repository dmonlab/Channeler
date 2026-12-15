package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.dmonlab.channeler.data.comment.CommentSpanKind
import com.dmonlab.channeler.data.comment.ParsedComment
import com.dmonlab.channeler.data.comment.QuoteReference

private const val QUOTE_TAG = "quote"
private const val LINK_TAG = "link"
private const val SPOILER_TAG = "spoiler"

/**
 * Renders a [ParsedComment] as safe Compose text with greentext, quote links and
 * external links. Nothing from the raw 4chan HTML is rendered directly.
 *
 * @param onQuoteClick invoked when a `>>123` / `>>>/board/123` span is tapped.
 */
@Composable
fun CommentText(
    comment: ParsedComment,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    onQuoteClick: (QuoteReference) -> Unit = {},
) {
    if (comment.lines.isEmpty()) return

    val uriHandler = LocalUriHandler.current
    val colorScheme = MaterialTheme.colorScheme
    val isDarkTheme = colorScheme.onSurface.luminance() > 0.5f
    val quoteColor = colorScheme.primary
    val quoteBackground = colorScheme.primary.copy(alpha = if (isDarkTheme) 0.18f else 0.10f)
    val linkColor = colorScheme.tertiary
    // High-contrast greentext tuned for the active light/dark surface.
    val greentextColor = if (isDarkTheme) Color(0xFFA6D96A) else Color(0xFF3F6A12)
    val deadLinkColor = colorScheme.onSurfaceVariant
    val baseColor = colorScheme.onSurface
    var revealedSpoilers by remember(comment) { mutableStateOf(emptySet<String>()) }

    val annotatedText = remember(
        comment,
        quoteColor,
        quoteBackground,
        linkColor,
        greentextColor,
        deadLinkColor,
        baseColor,
        revealedSpoilers,
    ) {
        buildAnnotatedString {
            comment.lines.forEachIndexed { lineIndex, line ->
                if (lineIndex > 0) append("\n")
                line.spans.forEachIndexed { spanIndex, span ->
                    val spoilerId = "spoiler:$lineIndex:$spanIndex"
                    val spoilerRevealed = spoilerId in revealedSpoilers

                    var color = baseColor
                    var fontWeight: FontWeight? = null
                    var fontStyle: FontStyle? = null
                    var decoration: TextDecoration? = null
                    when (span.kind) {
                        CommentSpanKind.GREENTEXT -> color = greentextColor
                        CommentSpanKind.QUOTE_LINK -> {
                            color = quoteColor
                            fontWeight = FontWeight.SemiBold
                            decoration = TextDecoration.Underline
                        }

                        CommentSpanKind.DEAD_LINK -> {
                            color = deadLinkColor
                            decoration = TextDecoration.LineThrough
                        }

                        CommentSpanKind.LINK -> {
                            color = linkColor
                            decoration = TextDecoration.Underline
                        }

                        CommentSpanKind.TEXT -> Unit
                    }
                    if (span.isBold) fontWeight = FontWeight.Bold
                    if (span.isItalic) fontStyle = FontStyle.Italic
                    if (span.isUnderline) decoration = TextDecoration.Underline

                    val spanBackground = when {
                        span.isSpoiler && !spoilerRevealed -> Color.Black
                        span.kind == CommentSpanKind.QUOTE_LINK -> quoteBackground
                        else -> Color.Unspecified
                    }
                    val spanStyle = SpanStyle(
                        color = if (span.isSpoiler && !spoilerRevealed) Color.Transparent else color,
                        background = spanBackground,
                        fontWeight = fontWeight,
                        fontStyle = fontStyle,
                        textDecoration = decoration,
                    )

                    when (span.kind) {
                        CommentSpanKind.QUOTE_LINK, CommentSpanKind.DEAD_LINK -> {
                            val quote = span.quote
                            if (quote != null) {
                                val value = "${quote.boardCode.orEmpty()}|${quote.postId}"
                                pushStringAnnotation(QUOTE_TAG, value)
                                withStyle(spanStyle) { append(span.text) }
                                pop()
                            } else {
                                withStyle(spanStyle) { append(span.text) }
                            }
                        }

                        CommentSpanKind.LINK -> {
                            val url = span.url
                            if (url != null) {
                                pushStringAnnotation(LINK_TAG, url)
                                withStyle(spanStyle) { append(span.text) }
                                pop()
                            } else {
                                withStyle(spanStyle) { append(span.text) }
                            }
                        }

                        else -> {
                            if (span.isSpoiler) {
                                pushStringAnnotation(SPOILER_TAG, spoilerId)
                                withStyle(spanStyle) { append(span.text) }
                                pop()
                            } else {
                                withStyle(spanStyle) { append(span.text) }
                            }
                        }
                    }
                }
            }
        }
    }

    ClickableText(
        text = annotatedText,
        modifier = modifier,
        style = style,
        onClick = { offset ->
            val quoteAnnotation = annotatedText
                .getStringAnnotations(QUOTE_TAG, offset, offset)
                .firstOrNull()
            if (quoteAnnotation != null) {
                val parts = quoteAnnotation.item.split("|")
                val board = parts.getOrNull(0)?.takeIf { it.isNotEmpty() }
                val postId = parts.getOrNull(1)?.toLongOrNull()
                if (postId != null) {
                    onQuoteClick(QuoteReference(postId = postId, boardCode = board))
                }
                return@ClickableText
            }

            val linkAnnotation = annotatedText
                .getStringAnnotations(LINK_TAG, offset, offset)
                .firstOrNull()
            if (linkAnnotation != null) {
                uriHandler.openUri(linkAnnotation.item)
                return@ClickableText
            }

            val spoilerAnnotation = annotatedText
                .getStringAnnotations(SPOILER_TAG, offset, offset)
                .firstOrNull()
            if (spoilerAnnotation != null) {
                val id = spoilerAnnotation.item
                revealedSpoilers = if (id in revealedSpoilers) {
                    revealedSpoilers - id
                } else {
                    revealedSpoilers + id
                }
            }
        },
    )
}
