/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.t9

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class T9SessionReducerTest {

    private val resolver = T9PinyinResolver()

    @Test
    fun sideRailSelectionProducesReplaceCommandAndCheckpoint() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni'hao",
            resolver = resolver
        )
        val entry = synced.sideRailEntries.first { it.text == "hao" }

        val mutation = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = entry,
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 3, end = 6),
                replacement = "hao",
                caret = 6
            ),
            mutation.command
        )
        assertEquals("mg'hao", mutation.state.rawInput)
        assertEquals(6, mutation.state.caret)
        assertEquals("mg'gam", mutation.state.interventionCheckpoint?.rawInput)
        assertEquals(4, mutation.state.interventionCheckpoint?.caret)
        assertEquals("gam", mutation.state.interventionCheckpoint?.replacedText)
        assertEquals("hao", mutation.state.interventionCheckpoint?.replacementText)
    }

    @Test
    fun backspaceRestoresLatestInterventionBeforeFallingThrough() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni'hao",
            resolver = resolver
        )
        val applied = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = synced.sideRailEntries.first { it.text == "hao" },
            resolver = resolver
        ).state

        val reverted = T9SessionReducer.onBackspace(
            state = applied,
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "mg'gam", caret = 4),
            reverted.command
        )
        assertEquals("mg'gam", reverted.state.rawInput)
        assertEquals(4, reverted.state.caret)
        assertNull(reverted.state.interventionCheckpoint)

        val fallback = T9SessionReducer.onBackspace(
            state = reverted.state,
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "mg'am", caret = 3),
            fallback.command
        )
    }

    @Test
    fun restoreHistoryKeepsEarlierTailSnapshotsBehindLatestSideRailCheckpoint() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "ni'gam",
            caret = 1,
            preedit = "ni'hao",
            resolver = resolver
        )
        val withTailSnapshot = T9SessionReducer.pushRestorePoint(synced)
        val tailSynced = T9SessionReducer.syncFromEngine(
            state = withTailSnapshot.copy(rawInput = "ni'hao", caret = 5),
            rawInput = "ni'hao",
            caret = 5,
            preedit = "ni'hao",
            resolver = resolver
        )
        val entry = tailSynced.sideRailEntries.first { it.text == "hao" }
        val applied = T9SessionReducer.applySideRailEntry(
            state = tailSynced,
            entry = entry,
            resolver = resolver
        ).state

        assertEquals(2, applied.undoStack.size)
        assertEquals("ni'hao", applied.undoStack.last().rawInput)
        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "ni'hao", caret = 5),
            T9SessionReducer.onBackspace(applied, resolver).command
        )
        val restoredTail = T9SessionReducer.onBackspace(
            T9SessionReducer.onBackspace(applied, resolver).state,
            resolver
        )
        assertEquals("ni'gam", restoredTail.state.rawInput)
        assertEquals(1, restoredTail.state.caret)
        assertNull(restoredTail.state.interventionCheckpoint)
    }

    @Test
    fun candidateConfirmationSnapshotSurvivesTailContinuationAndLaterSideRailUndo() {
        val coordinator = T9Coordinator(resolver)
        coordinator.sync(
            rawInput = "ni'gam",
            caret = 1,
            preedit = "ni'hao"
        )
        coordinator.rememberRestorePoint()

        val tailState = coordinator.sync(
            rawInput = "ni'hao",
            caret = 5,
            preedit = "ni'hao"
        )
        val entry = tailState.sideRailEntries.first { it.text == "hao" }

        val command = coordinator.selectSideRail(entry)

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 3, end = 6),
                replacement = "hao",
                caret = 6
            ),
            command
        )
        assertEquals("ni'hao", coordinator.state.rawInput)
        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "ni'hao", caret = 5),
            coordinator.onBackspace()
        )
        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "ni'gam", caret = 1),
            coordinator.onBackspace()
        )
        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "i'gam", caret = 0),
            coordinator.onBackspace()
        )
    }

    @Test
    fun backspaceRestoresCheckpointPreeditInsteadOfLatestEnginePreedit() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni'hao",
            resolver = resolver
        )
        val applied = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = synced.sideRailEntries.first { it.text == "hao" },
            resolver = resolver
        ).state
        val laterSync = T9SessionReducer.syncFromEngine(
            state = applied.copy(preedit = "ni'hao-tail"),
            rawInput = "mg'hao",
            caret = 6,
            preedit = "ni'hao-tail",
            resolver = resolver
        )

        val reverted = T9SessionReducer.onBackspace(
            state = laterSync,
            resolver = resolver
        )

        assertEquals("ni'hao", reverted.state.preedit)
        assertEquals("mg'gam", reverted.state.rawInput)
        assertEquals(4, reverted.state.caret)
    }

    @Test
    fun backspaceRollsBackCommittedChinesePrefixBeforeDeletingTail() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "ping",
            caret = 4,
            preedit = "北京ping",
            resolver = resolver
        )

        val reverted = T9SessionReducer.onBackspace(
            state = synced,
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "ping", caret = 4),
            reverted.command
        )
        assertEquals("ping", reverted.state.rawInput)
        assertEquals(4, reverted.state.caret)
        assertEquals("ping", reverted.state.preedit)
    }

    @Test
    fun backspaceDeletesHostTextWhenNoComposableTailRemains() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "",
            caret = 0,
            preedit = "北京",
            resolver = resolver
        )

        val reverted = T9SessionReducer.onBackspace(
            state = synced,
            resolver = resolver
        )

        assertEquals(T9SessionCommand.DeleteHostTextBackward, reverted.command)
        assertEquals("北京", reverted.state.preedit)
        assertEquals("", reverted.state.engineInput)
    }

    @Test
    fun coordinatorKeepsUiIndependentCommandApi() {
        val coordinator = T9Coordinator(resolver)
        val synced = coordinator.sync(
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni'hao"
        )

        val command = coordinator.selectSideRail(
            synced.sideRailEntries.first { it.text == "hao" }
        )

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 3, end = 6),
                replacement = "hao",
                caret = 6
            ),
            command
        )
        assertEquals("mg'hao", coordinator.state.rawInput)
        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "mg'gam", caret = 4),
            coordinator.onBackspace()
        )
    }

    @Test
    fun syncFromEngineKeepsWholeFixedPrefixAfterRepeatedBaSelections() {
        val coordinator = T9Coordinator(resolver)
        var state = coordinator.sync(
            rawInput = "2222222222",
            caret = 10,
            preedit = "2222222222"
        )

        repeat(5) {
            val entry = state.sideRailEntries.first { it.text == "ba" }
            coordinator.selectSideRail(entry)
            state = coordinator.sync(
                rawInput = coordinator.state.rawInput,
                caret = coordinator.state.caret,
                preedit = coordinator.state.preedit
            )
        }

        assertEquals("bababababa", state.rawInput)
        assertEquals(
            "Expected the whole resolved chain to remain fixed after the service-style resync",
            state.rawInput.length,
            state.fixedPrefixLength
        )
    }

    @Test
    fun selectingBFromFullyResolvedBaChainReopensOnlyTheLastTail() {
        val coordinator = T9Coordinator(resolver)
        var state = coordinator.sync(
            rawInput = "2222222222",
            caret = 10,
            preedit = "2222222222"
        )

        repeat(5) {
            coordinator.selectSideRail(state.sideRailEntries.first { entry -> entry.text == "ba" })
            state = coordinator.sync(
                rawInput = coordinator.state.rawInput,
                caret = coordinator.state.caret,
                preedit = coordinator.state.preedit
            )
        }

        val command = coordinator.selectSideRail(
            coordinator.state.sideRailEntries.first { entry -> entry.text == "b" }
        )
        state = coordinator.sync(
            rawInput = coordinator.state.rawInput,
            caret = coordinator.state.caret,
            preedit = coordinator.state.preedit
        )

        assertNull(command)
        assertEquals("bababababa", state.rawInput)
        assertEquals(9, state.fixedPrefixLength)
        assertEquals(T9ReplacementWindow(start = 9, end = 10), state.replacementWindow)
        assertEquals(T9ReplacementWindow(start = 9, end = 10), state.manualActiveWindow)
        assertEquals(listOf("a", "b", "c", "2"), state.sideRailEntries.take(4).map { it.text })
    }

    @Test
    fun selectingBAgainAfterReopeningResolvedBaTailChangesOnlyTheLastCharacter() {
        val coordinator = T9Coordinator(resolver)
        var state = coordinator.sync(
            rawInput = "2222222222",
            caret = 10,
            preedit = "2222222222"
        )

        repeat(5) {
            coordinator.selectSideRail(state.sideRailEntries.first { entry -> entry.text == "ba" })
            state = coordinator.sync(
                rawInput = coordinator.state.rawInput,
                caret = coordinator.state.caret,
                preedit = coordinator.state.preedit
            )
        }

        coordinator.selectSideRail(coordinator.state.sideRailEntries.first { entry -> entry.text == "b" })
        state = coordinator.sync(
            rawInput = coordinator.state.rawInput,
            caret = coordinator.state.caret,
            preedit = coordinator.state.preedit
        )

        val command = coordinator.selectSideRail(
            coordinator.state.sideRailEntries.first { entry -> entry.text == "b" }
        )
        state = coordinator.sync(
            rawInput = coordinator.state.rawInput,
            caret = coordinator.state.caret,
            preedit = coordinator.state.preedit
        )

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 9, end = 10),
                replacement = "b",
                caret = 10
            ),
            command
        )
        assertEquals("bababababb", state.rawInput)
        assertEquals(10, state.fixedPrefixLength)
        assertEquals(T9ReplacementWindow(start = 9, end = 10), state.replacementWindow)
        assertEquals(T9ReplacementWindow(start = 9, end = 10), state.manualActiveWindow)
        assertEquals(listOf("a", "b", "c", "2"), state.sideRailEntries.take(4).map { it.text })
    }

    @Test
    fun syncFromEngineDerivesTailOnlyWritableInputFromConfirmedPrefixPreedit() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "",
            caret = 0,
            preedit = "北京agmmgpgmg'gtmagd",
            resolver = resolver
        )

        assertEquals("北京agmmgpgmg'gtmagd", synced.rawInput)
        assertEquals("agmmgpgmg'gtmagd", synced.engineInput)
        assertEquals(2, synced.engineInputOffset)
        assertEquals(synced.rawInput.length, synced.caret)
        assertEquals(synced.engineInput.length, synced.engineCaret)
    }

    @Test
    fun prefixedDisplayInputRewritesTailWithoutWritingConfirmedPrefixBackToEngine() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "",
            caret = 0,
            preedit = "北京agmmgpgmg'gtmagd",
            resolver = resolver
        )
        val entry = synced.sideRailEntries.first { it.text == "chong" }

        val mutation = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = entry,
            resolver = resolver
        )

        assertEquals("北京chongpgmg'gtmagd", mutation.state.rawInput)
        assertEquals("chongpgmg'gtmagd", mutation.state.engineInput)
        assertEquals(2, mutation.state.engineInputOffset)
        assertEquals(mutation.state.engineInput.length, mutation.state.engineCaret)
    }

    @Test
    fun confirmedChinesePrefixInPreeditKeepsTailWindowOnUnresolvedDigits() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "349436924",
            caret = 9,
            preedit = "地震924",
            resolver = resolver
        )

        assertEquals(T9ReplacementWindow(start = 6, end = 9), synced.replacementWindow)
        assertTrue(synced.sideRailEntries.any { it.text == "zai" })

        val mutation = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = synced.sideRailEntries.first { it.text == "zai" },
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 6, end = 9),
                replacement = "zai",
                caret = 9
            ),
            mutation.command
        )
        assertEquals("349436zai", mutation.state.rawInput)
        assertTrue(mutation.state.rawInput.startsWith("349436"))
    }

    @Test
    fun blankDaemonRawInputStillUsesCaretToFocusNextEditableToken() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "",
            caret = 5,
            preedit = "chong pgmg'gtm agd",
            resolver = resolver
        )

        assertEquals("chongpgmg'gtmagd", synced.rawInput)
        assertEquals("chongpgmg'gtmagd", synced.engineInput)
        assertEquals(5, synced.caret)
        assertEquals(5, synced.engineCaret)
        assertEquals(T9ReplacementWindow(start = 5, end = 9), synced.replacementWindow)
        assertEquals("ping", synced.sideRailEntries.first().text)
        assertEquals(
            listOf("ping", "qing", "pin"),
            synced.sideRailEntries.take(3).map { it.text }
        )
    }

    @Test
    fun syncFromEngineClearsUndoStackWhenCompositionBecomesEmpty() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "mg'gam",
            caret = 4,
            preedit = "ni'hao",
            resolver = resolver
        )
        val applied = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = synced.sideRailEntries.first { it.text == "hao" },
            resolver = resolver
        ).state

        val cleared = T9SessionReducer.syncFromEngine(
            state = applied,
            rawInput = "",
            caret = 0,
            preedit = "",
            resolver = resolver
        )

        assertEquals(T9UiState.Empty, cleared)
        assertNull(cleared.interventionCheckpoint)
        assertTrue(cleared.undoStack.isEmpty())
    }

    @Test
    fun selectingAFrom23KeepsTailAliveForNextRailRound() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "23",
            caret = 2,
            preedit = "23",
            resolver = resolver
        )
        val entry = synced.sideRailEntries.first { it.text == "a" }

        val mutation = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = entry,
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 0, end = 1),
                replacement = "a",
                caret = 2
            ),
            mutation.command
        )
        assertEquals("a3", mutation.state.rawInput)
        assertEquals("a3", mutation.state.preedit)
        assertEquals(T9ReplacementWindow(start = 1, end = 2), mutation.state.replacementWindow)
        assertEquals(listOf("d", "e", "f"), mutation.state.sideRailEntries.take(3).map { it.text })
        assertTrue(mutation.state.sideRailEntries.none { it.selected })
    }

    @Test
    fun selectingFOnA3FixesSecondBucketAndKeepsLastBucketAddressable() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "a3",
            caret = 1,
            preedit = "a3",
            resolver = resolver
        )
        val entry = synced.sideRailEntries.first { it.text == "f" }

        val mutation = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = entry,
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 1, end = 2),
                replacement = "f",
                caret = 2
            ),
            mutation.command
        )
        assertEquals("af", mutation.state.rawInput)
        assertEquals("af", mutation.state.preedit)
        assertEquals(T9ReplacementWindow(start = 1, end = 2), mutation.state.replacementWindow)
        assertEquals(listOf("d", "e", "f"), mutation.state.sideRailEntries.take(3).map { it.text })
    }

    @Test
    fun selectingFOnB3FixesSecondBucketAndKeepsChosenBPrefix() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "b3",
            caret = 2,
            preedit = "b3",
            resolver = resolver
        )
        val entry = synced.sideRailEntries.first { it.text == "f" }

        val mutation = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = entry,
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 1, end = 2),
                replacement = "f",
                caret = 2
            ),
            mutation.command
        )
        assertEquals("bf", mutation.state.rawInput)
        assertEquals("bf", mutation.state.preedit)
        assertEquals("bf", mutation.state.engineInput)
        assertEquals(listOf("d", "e", "f"), mutation.state.sideRailEntries.take(3).map { it.text })
    }

    @Test
    fun reselectingSameLastBucketOverwritesCheckpointInsteadOfStacking() {
        val firstSync = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "a3",
            caret = 2,
            preedit = "a3",
            resolver = resolver
        )
        val firstMutation = T9SessionReducer.applySideRailEntry(
            state = firstSync,
            entry = firstSync.sideRailEntries.first { it.text == "f" },
            resolver = resolver
        )
        val reselectionSync = T9SessionReducer.syncFromEngine(
            state = firstMutation.state,
            rawInput = "af",
            caret = 2,
            preedit = "a'f",
            resolver = resolver
        )

        val reselection = T9SessionReducer.applySideRailEntry(
            state = reselectionSync,
            entry = reselectionSync.sideRailEntries.first { it.text == "e" },
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.ReplaceInputRange(
                replacementWindow = T9ReplacementWindow(start = 1, end = 2),
                replacement = "e",
                caret = 2
            ),
            reselection.command
        )
        assertEquals("ae", reselection.state.rawInput)
        assertEquals(1, reselection.state.undoStack.size)
        assertEquals("a3", reselection.state.interventionCheckpoint?.rawInput)
        assertEquals("3", reselection.state.interventionCheckpoint?.replacedText)
        assertEquals("e", reselection.state.interventionCheckpoint?.replacementText)
    }

    @Test
    fun backspaceAfterReselectingSameLastBucketRestoresOriginalTailDigits() {
        val firstSync = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "a3",
            caret = 2,
            preedit = "a3",
            resolver = resolver
        )
        val firstMutation = T9SessionReducer.applySideRailEntry(
            state = firstSync,
            entry = firstSync.sideRailEntries.first { it.text == "f" },
            resolver = resolver
        )
        val reselectionSync = T9SessionReducer.syncFromEngine(
            state = firstMutation.state,
            rawInput = "af",
            caret = 2,
            preedit = "a'f",
            resolver = resolver
        )
        val reselection = T9SessionReducer.applySideRailEntry(
            state = reselectionSync,
            entry = reselectionSync.sideRailEntries.first { it.text == "e" },
            resolver = resolver
        )

        val reverted = T9SessionReducer.onBackspace(
            state = reselection.state,
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "a3", caret = 2),
            reverted.command
        )
        assertEquals("a3", reverted.state.rawInput)
        assertEquals(T9ReplacementWindow(start = 1, end = 2), reverted.state.replacementWindow)
        assertEquals(listOf("d", "e", "f"), reverted.state.sideRailEntries.take(3).map { it.text })
    }

    @Test
    fun reselectingWholeResolvedSyllableCollapsesEarlierBucketHistoryLikeHamster() {
        val initial = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "32",
            caret = 2,
            preedit = "32",
            resolver = resolver
        )
        val pickD = T9SessionReducer.applySideRailEntry(
            state = initial,
            entry = initial.sideRailEntries.first { it.text == "d" },
            resolver = resolver
        ).state
        val pickA = T9SessionReducer.applySideRailEntry(
            state = pickD,
            entry = pickD.sideRailEntries.first { it.text == "a" },
            resolver = resolver
        ).state

        assertEquals("da", pickA.rawInput)
        assertEquals(2, pickA.undoStack.size)

        val pickDa = T9SessionReducer.applySideRailEntry(
            state = pickA,
            entry = pickA.sideRailEntries.first { it.text == "da" },
            resolver = resolver
        ).state
        val pickFa = T9SessionReducer.applySideRailEntry(
            state = pickDa,
            entry = pickDa.sideRailEntries.first { it.text == "fa" },
            resolver = resolver
        ).state

        assertEquals("fa", pickFa.rawInput)
        assertEquals(1, pickFa.undoStack.size)
        assertEquals("32", pickFa.interventionCheckpoint?.rawInput)
        assertEquals("32", pickFa.interventionCheckpoint?.replacedText)
        assertEquals("fa", pickFa.interventionCheckpoint?.replacementText)
    }

    @Test
    fun backspaceAfterReselectingWholeResolvedSyllableRestoresOriginalDigits() {
        val initial = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "32",
            caret = 2,
            preedit = "32",
            resolver = resolver
        )
        val pickD = T9SessionReducer.applySideRailEntry(
            state = initial,
            entry = initial.sideRailEntries.first { it.text == "d" },
            resolver = resolver
        ).state
        val pickA = T9SessionReducer.applySideRailEntry(
            state = pickD,
            entry = pickD.sideRailEntries.first { it.text == "a" },
            resolver = resolver
        ).state
        val pickDa = T9SessionReducer.applySideRailEntry(
            state = pickA,
            entry = pickA.sideRailEntries.first { it.text == "da" },
            resolver = resolver
        ).state
        val pickFa = T9SessionReducer.applySideRailEntry(
            state = pickDa,
            entry = pickDa.sideRailEntries.first { it.text == "fa" },
            resolver = resolver
        ).state

        val reverted = T9SessionReducer.onBackspace(
            state = pickFa,
            resolver = resolver
        )

        assertEquals(
            T9SessionCommand.RestoreSnapshot(rawInput = "32", caret = 2),
            reverted.command
        )
        assertEquals("32", reverted.state.rawInput)
        assertTrue(reverted.state.undoStack.isEmpty())
    }

    @Test
    fun syncFromEngineAfterFullyFixedBfAndNewDigitsKeepsNewTailAsHamsterStyleDigitSequence() {
        val state = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "b'f23",
            caret = 5,
            preedit = "b'f23",
            resolver = resolver
        )

        assertEquals("b'f23", state.engineInput)
        assertEquals(T9ReplacementWindow(start = 2, end = 4), state.replacementWindow)
        assertEquals("ce", state.sideRailEntries.first().text)
        assertTrue(state.sideRailEntries.map { it.text }.containsAll(listOf("a", "b", "c")))
    }

    @Test
    fun syncFromEngineKeepsEarlierUnresolvedDigitSegmentActiveAcrossDelimiterAndNewDigit() {
        val state = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "23'4",
            caret = 4,
            preedit = "23 4",
            resolver = resolver
        )

        assertEquals("23'4", state.rawInput)
        assertEquals(T9ReplacementWindow(start = 0, end = 2), state.replacementWindow)
        assertEquals("ce", state.sideRailEntries.first().text)
        assertTrue(state.sideRailEntries.map { it.text }.containsAll(listOf("a", "b", "c")))
    }

    @Test
    fun syncFromEngineNormalizesDelimitedSingleLetterDigitTailBackToDisplayInput() {
        val state = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "a'3",
            caret = 3,
            preedit = "a'd",
            resolver = resolver
        )

        assertEquals("a3", state.rawInput)
        assertEquals(2, state.caret)
        assertEquals("a'3", state.engineInput)
        assertEquals(3, state.engineCaret)
        assertEquals(listOf("d", "e", "f"), state.sideRailEntries.take(3).map { it.text })
    }

    @Test
    fun selectingAFrom23KeepsEngineInputOnHamsterStyleA3InsteadOfMaterializingDelimiter() {
        val synced = T9SessionReducer.syncFromEngine(
            state = T9UiState.Empty,
            rawInput = "23",
            caret = 2,
            preedit = "23",
            resolver = resolver
        )

        val mutation = T9SessionReducer.applySideRailEntry(
            state = synced,
            entry = synced.sideRailEntries.first { it.text == "a" },
            resolver = resolver
        )

        assertEquals("a3", mutation.state.engineInput)
        assertEquals(2, mutation.state.engineCaret)
    }
}
