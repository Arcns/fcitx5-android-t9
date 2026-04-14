/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.t9

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class T9SessionBridgeTest {

    @Test
    fun blankInputFallsBackToMappedPunctuationRail() {
        val bridge = T9SessionBridge()

        bridge.updatePunctuationMapping(mapOf("," to "、", "." to "。"))
        val state = bridge.sync(rawInput = "", caret = 0, preedit = "")

        assertEquals(T9SideRailComponent.Mode.Punctuation, state.mode)
        assertEquals("、", state.items.first().text)
        assertEquals(",", state.items.first().hint)
        assertFalse(state.items.first().selected)
        assertNull(state.items.first().entry)
    }

    @Test
    fun syncBuildsSelectableCandidateRailFromCoordinatorState() {
        val bridge = T9SessionBridge()

        val state = bridge.sync(
            rawInput = "ni'gam",
            caret = 1,
            preedit = "ni'hao"
        )

        assertEquals(T9SideRailComponent.Mode.Candidate, state.mode)
        assertEquals("mi", state.items.first().text)
        assertFalse(state.items.first().selected)
        assertTrue(state.items.any { it.text == "ni" })
        assertNotNull(state.items.first().entry)
        assertEquals(T9ReplacementWindow(start = 0, end = 2), state.items.first().entry?.replacementWindow)
    }

    @Test
    fun clickingRailCandidateReturnsReplaceInputCommand() {
        val bridge = T9SessionBridge()
        val state = bridge.sync(
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni'hao"
        )
        val item = state.items.first { it.text == "hao" }

        val command = bridge.onRailItemClick(item)

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 3, end = 6),
                replacement = "hao",
                caret = 6
            ),
            command
        )
    }

    @Test
    fun retypeResetsSpellingAreaWithoutFallingThroughToBackspace() {
        val bridge = T9SessionBridge()
        val state = bridge.sync(
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni'hao"
        )
        bridge.onRailItemClick(state.items.first { it.text == "hao" })

        val reset = bridge.onRetype()
        val fallback = bridge.onRetype()

        assertEquals(T9SessionCommand.ResetSpellingArea, reset)
        assertNull(fallback)
    }

    @Test
    fun clickingExistingRailCandidateWithoutSelectedStateStillReturnsReplaceInputCommand() {
        val bridge = T9SessionBridge()
        val state = bridge.sync(
            rawInput = "ni'hao",
            caret = 6,
            preedit = "ni'hao"
        )
        val item = state.items.first { it.text == "hao" }

        val command = bridge.onRailItemClick(item)

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 3, end = 6),
                replacement = "hao",
                caret = 6
            ),
            command
        )
    }

    @Test
    fun backspaceRestoresCheckpointThenDeletesRemainingComposingInput() {
        val bridge = T9SessionBridge()
        val state = bridge.sync(
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni'hao"
        )
        bridge.onRailItemClick(state.items.first { it.text == "hao" })

        val restore = bridge.onBackspace()
        val fallback = bridge.onBackspace()

        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "mg'gam", caret = 4),
            restore
        )
        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "mg'am", caret = 3),
            fallback
        )
    }

    @Test
    fun singleDigitRailKeepsNumericOptionAsDirectCommitItem() {
        val bridge = T9SessionBridge()

        val state = bridge.sync(
            rawInput = "2",
            caret = 1,
            preedit = "2"
        )

        val digitItem = state.items.first { it.text == "2" }

        assertEquals(T9SideRailComponent.Mode.Candidate, state.mode)
        assertEquals(T9SideRailComponent.Kind.DirectCommit, digitItem.kind)
        assertNull(digitItem.entry)
        assertFalse(digitItem.selected)
    }

    @Test
    fun clickingSingleDigitRailDirectCommitItemDoesNotEmitReplaceInputCommand() {
        val bridge = T9SessionBridge()
        val state = bridge.sync(
            rawInput = "2",
            caret = 1,
            preedit = "2"
        )
        val digitItem = state.items.first { it.text == "2" }

        val command = bridge.onRailItemClick(digitItem)

        assertNull(command)
    }
}
