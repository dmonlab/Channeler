package com.dmonlab.channeler.data.settings

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Compact persistence codec for per-board layout overrides.
 * Each entry is `board,cardOverride,replyOverride`; empty fields mean "use default".
 */
object BoardLayoutOverridesCodec {

    fun encode(overrides: Map<String, BoardLayoutOverride>): String =
        overrides.entries
            .sortedBy { it.key }
            .joinToString(";") { (board, override) ->
                listOf(
                    URLEncoder.encode(board, Charsets.UTF_8.name()),
                    override.cardLayout?.name.orEmpty(),
                    override.replyLayout?.name.orEmpty(),
                ).joinToString(",")
            }

    fun decode(raw: String?): Map<String, BoardLayoutOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(';').mapNotNull { entry ->
            val fields = entry.split(',')
            if (fields.size != 3) return@mapNotNull null
            val board = runCatching {
                URLDecoder.decode(fields[0], Charsets.UTF_8.name())
            }.getOrNull()?.let { AppSettings.normalizeBoardCode(it) } ?: return@mapNotNull null
            val cardLayout = CardLayout.entries.firstOrNull { it.name == fields[1] }
            val replyLayout = ReplyLayout.entries.firstOrNull { it.name == fields[2] }
            val override = BoardLayoutOverride(
                cardLayout = cardLayout,
                replyLayout = replyLayout,
            )
            override.takeUnless { it.isEmpty }?.let { board to it }
        }.toMap()
    }
}
