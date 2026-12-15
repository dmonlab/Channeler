package com.dmonlab.channeler.data.comment

import java.util.Locale

/** Minimal safe decoder for the HTML entities that appear in 4chan payloads. */
object HtmlEntities {

    private val entityRegex = Regex("&(#x?[0-9a-fA-F]+|[a-zA-Z][a-zA-Z0-9]+);")

    private val named: Map<String, String> = mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to "\u00A0",
        "hellip" to "…",
        "mdash" to "—",
        "ndash" to "–",
        "lsquo" to "‘",
        "rsquo" to "’",
        "ldquo" to "“",
        "rdquo" to "”",
        "laquo" to "«",
        "raquo" to "»",
        "copy" to "©",
        "reg" to "®",
        "trade" to "™",
        "deg" to "°",
        "plusmn" to "±",
        "times" to "×",
        "divide" to "÷",
        "frac12" to "½",
        "frac14" to "¼",
        "frac34" to "¾",
        "sup2" to "²",
        "sup3" to "³",
        "micro" to "µ",
        "para" to "¶",
        "sect" to "§",
        "middot" to "·",
        "bull" to "•",
        "dagger" to "†",
        "euro" to "€",
        "pound" to "£",
        "yen" to "¥",
        "cent" to "¢",
        "larr" to "←",
        "rarr" to "→",
        "uarr" to "↑",
        "darr" to "↓",
        "harr" to "↔",
        "infin" to "∞",
        "ne" to "≠",
        "le" to "≤",
        "ge" to "≥",
    )

    fun decode(input: String?): String {
        if (input.isNullOrEmpty()) return ""
        if ('&' !in input) return input
        return entityRegex.replace(input) { match ->
            val token = match.groupValues[1]
            decodeToken(token) ?: match.value
        }
    }

    private fun decodeToken(token: String): String? {
        return when {
            token.startsWith("#x", ignoreCase = true) -> codePoint(token.substring(2).toIntOrNull(16))
            token.startsWith("#") -> codePoint(token.substring(1).toIntOrNull())
            else -> named[token] ?: named[token.lowercase(Locale.US)]
        }
    }

    private fun codePoint(codePoint: Int?): String? {
        if (codePoint == null) return null
        if (codePoint !in 1..0x10FFFF) return null
        if (codePoint in 0xD800..0xDFFF) return null
        return String(Character.toChars(codePoint))
    }
}
