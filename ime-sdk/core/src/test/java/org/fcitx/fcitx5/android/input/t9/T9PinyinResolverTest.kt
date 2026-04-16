/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.t9

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class T9PinyinResolverTest {

    private val resolver = T9PinyinResolver()

    @Test
    fun replacementWindowTracksCurrentDelimitedSegment() {
        val result = resolver.resolve(
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni'hao"
        )

        assertEquals(T9ReplacementWindow(start = 3, end = 6), result.replacementWindow)
        assertEquals("gan", result.sideRailEntries.first().text)
        assertTrue(result.sideRailEntries.any { it.text == "hao" })
        assertTrue(result.sideRailEntries.none { it.selected })
        assertTrue(result.sideRailEntries.none { it.text == "gam" })
    }

    @Test
    fun mixedRepresentativeAndLiteralRawInputKeepsLiteralSegmentAddressable() {
        val result = resolver.resolve(
            rawInput = "ni'gam",
            caret = 1,
            preedit = "ni'hao"
        )

        assertEquals(T9ReplacementWindow(start = 0, end = 2), result.replacementWindow)
        assertEquals("mi", result.sideRailEntries.first().text)
        assertTrue(result.sideRailEntries.any { it.text == "ni" })
        assertTrue(result.sideRailEntries.none { it.selected })
    }

    @Test
    fun confirmedPrefixKeepsFirstEditableSyllableAddressableBeforeLaterTailSegments() {
        val result = resolver.resolve(
            rawInput = "北京agmmgpgmg'gtmagd",
            caret = 24,
            preedit = "北京agmmg pgmg'gtm agd"
        )

        assertEquals(T9ReplacementWindow(start = 2, end = 7), result.replacementWindow)
        assertTrue(result.sideRailEntries.any { it.text == "chong" })
        assertTrue(result.sideRailEntries.none { it.text == "agmmg" })
    }

    @Test
    fun afterFixingFirstSyllableRailAdvancesToNextEditableSyllable() {
        val result = resolver.resolve(
            rawInput = "北京chongpgmg'gtmagd",
            caret = 24,
            preedit = "北京chong pgmg'gtm agd"
        )

        assertEquals(T9ReplacementWindow(start = 7, end = 11), result.replacementWindow)
        assertTrue(result.sideRailEntries.any { it.text == "qing" })
        assertTrue(result.sideRailEntries.none { it.text == "pgmg" })
    }

    @Test
    fun resolverTreatsCurlyQuoteDelimiterAsApostropheForSegmentation() {
        val result = resolver.resolve(
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni‘hao"
        )

        assertEquals(T9ReplacementWindow(start = 3, end = 6), result.replacementWindow)
        assertTrue(result.sideRailEntries.any { it.text == "hao" })
    }

    @Test
    fun digitInput2ResolvesToABC() {
        val result = resolver.resolve(
            rawInput = "2",
            caret = 1,
            preedit = "2"
        )

        assertEquals(T9ReplacementWindow(start = 0, end = 1), result.replacementWindow)
        assertEquals(listOf("a", "b", "c", "2"), result.sideRailEntries.take(4).map { it.text })
    }

    @Test
    fun digitInput22ResolvesToBaCaAndShortCandidates() {
        val result = resolver.resolve(
            rawInput = "22",
            caret = 2,
            preedit = "22"
        )

        assertEquals(T9ReplacementWindow(start = 0, end = 2), result.replacementWindow)
        assertTrue(result.sideRailEntries.any { it.text == "ba" })
        assertTrue(result.sideRailEntries.any { it.text == "ca" })
        assertEquals(listOf("ba", "ca", "a", "b", "c", "2"), result.sideRailEntries.take(6).map { it.text })
    }

    @Test
    fun digit23UsesHamsterRailOrderWithCurrentSyllableAheadOfSingleLetterBucket() {
        val result = resolver.resolve(
            rawInput = "23",
            caret = 2,
            preedit = "23"
        )

        assertEquals(T9ReplacementWindow(start = 0, end = 2), result.replacementWindow)
        assertEquals("ce", result.sideRailEntries.first().text)
        assertTrue(result.sideRailEntries.map { it.text }.containsAll(listOf("a", "b", "c")))
    }

    @Test
    fun selectingAFrom23AdvancesRailToRemainingDigitBucket() {
        val result = resolver.resolve(
            rawInput = "a3",
            caret = 2,
            preedit = "a3"
        )

        assertEquals(T9ReplacementWindow(start = 1, end = 2), result.replacementWindow)
        assertEquals(listOf("d", "e", "f"), result.sideRailEntries.take(3).map { it.text })
        assertTrue(result.sideRailEntries.none { it.selected })
    }

    @Test
    fun selectingBFrom23AlsoAdvancesRailToRemainingDigitBucket() {
        val result = resolver.resolve(
            rawInput = "b3",
            caret = 2,
            preedit = "b3"
        )

        assertEquals(T9ReplacementWindow(start = 1, end = 2), result.replacementWindow)
        assertEquals(listOf("d", "e", "f"), result.sideRailEntries.take(3).map { it.text })
        assertTrue(result.sideRailEntries.none { it.selected })
    }

    @Test
    fun fullyFixedAfKeepsLastBucketAddressableForFurtherHamsterStyleCorrection() {
        val result = resolver.resolve(
            rawInput = "af",
            caret = 2,
            preedit = "af"
        )

        assertEquals(T9ReplacementWindow(start = 1, end = 2), result.replacementWindow)
        assertEquals(listOf("d", "e", "f"), result.sideRailEntries.take(3).map { it.text })
    }

    @Test
    fun fullyFixedAfWithDelimitedPreeditStillKeepsLastBucketAddressable() {
        val result = resolver.resolve(
            rawInput = "af",
            caret = 2,
            preedit = "a'f"
        )

        assertEquals(T9ReplacementWindow(start = 1, end = 2), result.replacementWindow)
        assertEquals(listOf("d", "e", "f"), result.sideRailEntries.take(3).map { it.text })
    }

    @Test
    fun fullyFixedBfAlsoKeepsLastBucketAddressableForFurtherCorrection() {
        val result = resolver.resolve(
            rawInput = "bf",
            caret = 2,
            preedit = "bf"
        )

        assertEquals(T9ReplacementWindow(start = 1, end = 2), result.replacementWindow)
        assertEquals(listOf("d", "e", "f"), result.sideRailEntries.take(3).map { it.text })
    }

    @Test
    fun fullyFixedBfWithDelimitedPreeditStillKeepsLastBucketAddressable() {
        val result = resolver.resolve(
            rawInput = "bf",
            caret = 2,
            preedit = "b'f"
        )

        assertEquals(T9ReplacementWindow(start = 1, end = 2), result.replacementWindow)
        assertEquals(listOf("d", "e", "f"), result.sideRailEntries.take(3).map { it.text })
    }

    @Test
    fun appendingDigitsAfterFullyFixedBfTreatsNewTailAsMultiDigitUnresolvedSequence() {
        val result = resolver.resolve(
            rawInput = "bf23",
            caret = 4,
            preedit = "b'f23"
        )

        assertEquals(T9ReplacementWindow(start = 2, end = 4), result.replacementWindow)
        assertEquals("ce", result.sideRailEntries.first().text)
        assertTrue(result.sideRailEntries.map { it.text }.containsAll(listOf("a", "b", "c")))
    }

    @Test
    fun appendingDigitsAfterFullyFixedBfAlsoTreatsSpacedLivePreeditTailAsMultiDigitSequence() {
        val result = resolver.resolve(
            rawInput = "bf23",
            caret = 4,
            preedit = "b f2 3"
        )

        assertEquals(T9ReplacementWindow(start = 2, end = 4), result.replacementWindow)
        assertEquals("ce", result.sideRailEntries.first().text)
        assertTrue(result.sideRailEntries.map { it.text }.containsAll(listOf("a", "b", "c")))
    }

    @Test
    fun delimiterThenDigitDoesNotStealFocusFromEarlierUnresolvedDigitSegment() {
        val result = resolver.resolve(
            rawInput = "23'4",
            caret = 4,
            preedit = "23 4"
        )

        assertEquals(T9ReplacementWindow(start = 0, end = 2), result.replacementWindow)
        assertEquals("ce", result.sideRailEntries.first().text)
        assertTrue(result.sideRailEntries.map { it.text }.containsAll(listOf("a", "b", "c")))
    }
}
