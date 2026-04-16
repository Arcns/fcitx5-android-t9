/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.t9

import org.fcitx.fcitx5.android.core.TextFormatFlag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class T9ReadablePreviewTest {

    private val resolver = T9PinyinResolver()

    @Test
    fun highlightedCommentDrivesReadablePreviewLikeHamster() {
        assertEquals("ce", T9ReadablePreview.render(livePreedit = "23", highlightedComment = "ce"))
    }

    @Test
    fun blankCommentFallsBackToRepresentativeDigitPreview() {
        assertEquals("ad", T9ReadablePreview.render(livePreedit = "23", highlightedComment = ""))
    }

    @Test
    fun literalPreviewPassesThroughWhenNoDigitsRemain() {
        assertEquals("af", T9ReadablePreview.render(livePreedit = "af", highlightedComment = "a fu"))
    }

    @Test
    fun fixedPrefixBeforeActiveTailUsesUnderlineFlag() {
        val formatted = T9ReadablePreview.renderFormatted(
            state = T9UiState(
                rawInput = "a3",
                preedit = "a3",
                fixedPrefixLength = 1,
                replacementWindow = T9ReplacementWindow(start = 1, end = 2)
            ),
            livePreedit = "a3",
            highlightedComment = ""
        )

        assertArrayEquals(arrayOf("a", "d"), formatted.strings)
        assertArrayEquals(
            intArrayOf(
                TextFormatFlag.Underline.flag,
                TextFormatFlag.NoFlag.flag
            ),
            formatted.flags
        )
    }

    @Test
    fun onlyConfirmedPrefixBeforeActiveSyllableIsUnderlined() {
        val formatted = T9ReadablePreview.renderFormatted(
            state = T9UiState(
                rawInput = "ni'zai'nali",
                preedit = "ni'zai'nali",
                fixedPrefixLength = 3,
                replacementWindow = T9ReplacementWindow(start = 3, end = 6)
            ),
            livePreedit = "ni'zai'nali",
            highlightedComment = ""
        )

        assertArrayEquals(arrayOf("ni'", "zai'nali"), formatted.strings)
        assertArrayEquals(
            intArrayOf(
                TextFormatFlag.Underline.flag,
                TextFormatFlag.NoFlag.flag
            ),
            formatted.flags
        )
    }

    @Test
    fun finalResolvedTailAlsoTurnsUnderlinedWhenNoDigitsRemain() {
        val formatted = T9ReadablePreview.renderFormatted(
            state = T9UiState(
                rawInput = "bababababa",
                preedit = "bababababa",
                fixedPrefixLength = 10,
                replacementWindow = T9ReplacementWindow(start = 8, end = 10)
            ),
            livePreedit = "bababababa",
            highlightedComment = ""
        )

        assertArrayEquals(arrayOf("bababababa"), formatted.strings)
        assertArrayEquals(
            intArrayOf(TextFormatFlag.Underline.flag),
            formatted.flags
        )
    }

    @Test
    fun repeatedBaSelectionsUnderlineEntirePreviewAfterWholeChainResolves() {
        val coordinator = T9Coordinator(resolver)
        var state = coordinator.sync(
            rawInput = "2222222222",
            caret = 10,
            preedit = "2222222222"
        )

        repeat(5) {
            val entry = state.sideRailEntries.first { it.text == "ba" }
            coordinator.selectSideRail(entry)
            state = coordinator.state
        }

        val formatted = T9ReadablePreview.renderFormatted(
            state = state,
            livePreedit = state.preedit,
            highlightedComment = ""
        )

        assertEquals("bababababa", formatted.toString())
        assertArrayEquals(arrayOf("bababababa"), formatted.strings)
        assertArrayEquals(
            intArrayOf(TextFormatFlag.Underline.flag),
            formatted.flags
        )
    }

    @Test
    fun fixedPrefixUnderlineUsesRawInputMappingInsteadOfSpacedLivePreeditLength() {
        val formatted = T9ReadablePreview.renderFormatted(
            state = T9UiState(
                rawInput = "bababababa",
                preedit = "ba ba ba ba ba",
                fixedPrefixLength = 10,
                replacementWindow = T9ReplacementWindow(start = 8, end = 10)
            ),
            livePreedit = "ba ba ba ba ba",
            highlightedComment = ""
        )

        assertArrayEquals(arrayOf("ba ba ba ba ba"), formatted.strings)
        assertArrayEquals(
            intArrayOf(TextFormatFlag.Underline.flag),
            formatted.flags
        )
    }

    @Test
    fun reopeningLastBaTailLeavesFinalVisibleAOutsideUnderlinedPrefix() {
        val formatted = T9ReadablePreview.renderFormatted(
            state = T9UiState(
                rawInput = "bababababa",
                preedit = "ba'ba'ba'ba'ba",
                fixedPrefixLength = 9,
                replacementWindow = T9ReplacementWindow(start = 9, end = 10),
                manualActiveWindow = T9ReplacementWindow(start = 9, end = 10)
            ),
            livePreedit = "ba'ba'ba'ba'ba",
            highlightedComment = ""
        )

        assertArrayEquals(arrayOf("ba'ba'ba'ba'b", "a"), formatted.strings)
        assertArrayEquals(
            intArrayOf(
                TextFormatFlag.Underline.flag,
                TextFormatFlag.NoFlag.flag
            ),
            formatted.flags
        )
    }
}
