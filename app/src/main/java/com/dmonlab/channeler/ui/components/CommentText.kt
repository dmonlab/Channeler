package com.dmonlab.channeler.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import com.dmonlab.channeler.data.comment.CommentSpanKind
import com.dmonlab.channeler.data.comment.ParsedComment
import com.dmonlab.channeler.data.comment.QuoteReference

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
    val quoteColor = colorScheme.primary
    val quoteBackground = colorScheme.secondaryContainer
    val linkColor = colorScheme.tertiary
    val greentextColor = colorScheme.secondary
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
                        span.isSpoiler && !spoilerRevealed -> colorScheme.onSurface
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
                                val link = LinkAnnotation.Clickable(
                                    tag = "quote:${quote.boardCode.orEmpty()}|${quote.postId}",
                                    styles = TextLinkStyles(style = spanStyle),
                                    linkInteractionListener = LinkInteractionListener {
                                        onQuoteClick(
                                            QuoteReference(
                                                postId = quote.postId,
                                                boardCode = quote.boardCode,
                                            ),
                                        )
                                    },
                                )
                                withLink(link) { append(span.text) }
                            } else {
                                withStyle(spanStyle) { append(span.text) }
                            }
                        }

                        CommentSpanKind.LINK -> {
                            val url = span.url
                            if (url != null) {
                                val link = LinkAnnotation.Url(
                                    url = url,
                                    styles = TextLinkStyles(style = spanStyle),
                                    linkInteractionListener = LinkInteractionListener {
                                        uriHandler.openUri(url)
                                    },
                                )
                                withLink(link) { append(span.text) }
                            } else {
                                withStyle(spanStyle) { append(span.text) }
                            }
                        }

                        else -> {
                            if (span.isSpoiler) {
                                val link = LinkAnnotation.Clickable(
                                    tag = spoilerId,
                                    styles = TextLinkStyles(style = spanStyle),
                                    linkInteractionListener = LinkInteractionListener {
                                        revealedSpoilers = if (spoilerId in revealedSpoilers) {
                                            revealedSpoilers - spoilerId
                                        } else {
                                            revealedSpoilers + spoilerId
                                        }
                                    },
                                )
                                withLink(link) { append(span.text) }
                            } else {
                                withStyle(spanStyle) { append(span.text) }
                            }
                        }
                    }
                }
            }
        }
    }

    Text(
        text = annotatedText,
        modifier = modifier,
        style = style,
    )
}
