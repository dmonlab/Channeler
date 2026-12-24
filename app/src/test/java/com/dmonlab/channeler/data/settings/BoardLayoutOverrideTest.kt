package com.dmonlab.channeler.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardLayoutOverrideTest {

    @Test
    fun boardResolversFallBackToGlobalDefaults() {
        val defaults = AppSettings(cardLayout = CardLayout.COMPACT, replyLayout = ReplyLayout.FLAT)
        assertEquals(CardLayout.COMPACT, defaults.cardLayoutFor("g"))
        assertEquals(ReplyLayout.FLAT, defaults.replyLayoutFor("g"))
        assertFalse(defaults.hasBoardLayoutOverride("g"))
        assertEquals(BoardLayoutOverride(), defaults.boardLayoutOverrideFor("g"))
    }

    @Test
    fun boardOverridesUseNormalizedBoardCodesAndResolveIndependently() {
        val settings = AppSettings(
            cardLayout = CardLayout.CLASSIC,
            replyLayout = ReplyLayout.CARDS,
            boardLayoutOverrides = mapOf(
                " /G/ " to BoardLayoutOverride(
                    cardLayout = CardLayout.GALLERY,
                    replyLayout = ReplyLayout.MINIMAL,
                ),
                "pol" to BoardLayoutOverride(cardLayout = CardLayout.LIST),
            ),
        ).sanitize()

        assertEquals(CardLayout.GALLERY, settings.cardLayoutFor("g"))
        assertEquals(ReplyLayout.MINIMAL, settings.replyLayoutFor("G"))
        assertTrue(settings.hasBoardLayoutOverride("/g/"))
        assertEquals(ReplyLayout.CARDS, settings.replyLayoutFor("pol"))
        assertEquals(CardLayout.LIST, settings.cardLayoutFor("pol"))
        assertEquals(CardLayout.CLASSIC, settings.cardLayoutFor("a"))
        assertEquals(ReplyLayout.CARDS, settings.replyLayoutFor(null))
    }

    @Test
    fun sanitizeDropsEmptyOverrides() {
        val settings = AppSettings(
            boardLayoutOverrides = mapOf(
                "g" to BoardLayoutOverride(),
                "a" to BoardLayoutOverride(replyLayout = ReplyLayout.COMPACT),
            ),
        ).sanitize()
        assertEquals(
            mapOf("a" to BoardLayoutOverride(replyLayout = ReplyLayout.COMPACT)),
            settings.boardLayoutOverrides,
        )
    }

    @Test
    fun codecRoundTripsOverridesAndIgnoresMalformedEntries() {
        val overrides = mapOf(
            "g" to BoardLayoutOverride(
                cardLayout = CardLayout.GALLERY,
                replyLayout = ReplyLayout.FLAT,
            ),
            "pol" to BoardLayoutOverride(replyLayout = ReplyLayout.MINIMAL),
        )
        val encoded = BoardLayoutOverridesCodec.encode(overrides)
        assertEquals(overrides, BoardLayoutOverridesCodec.decode(encoded))

        assertEquals(emptyMap<String, BoardLayoutOverride>(), BoardLayoutOverridesCodec.decode(null))
        assertEquals(emptyMap<String, BoardLayoutOverride>(), BoardLayoutOverridesCodec.decode("broken"))
        assertEquals(
            mapOf("g" to BoardLayoutOverride(cardLayout = CardLayout.CLASSIC)),
            BoardLayoutOverridesCodec.decode("g,CLASSIC,"),
        )
        assertEquals(emptyMap<String, BoardLayoutOverride>(), BoardLayoutOverridesCodec.decode("g,,,,"))
    }
}
