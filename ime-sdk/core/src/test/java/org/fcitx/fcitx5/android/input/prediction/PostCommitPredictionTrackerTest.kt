/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.prediction

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostCommitPredictionTrackerTest {

    @Test
    fun supportedSchemaCommitWaitsForPredictionCandidates() {
        val tracker = PostCommitPredictionTracker()

        tracker.onCommit(schemaId = "rime_ice", committedText = "你好")

        assertEquals(PostCommitPredictionPhase.Pending, tracker.state.phase)
        assertFalse(tracker.state.active)

        tracker.onInputPanelPreeditChanged("")
        tracker.onCandidateVisibilityChanged(hasCandidates = true)

        assertEquals(PostCommitPredictionPhase.Active, tracker.state.phase)
        assertTrue(tracker.state.active)
        assertEquals("你好", tracker.state.lastCommittedText)
    }

    @Test
    fun nonEmptyPreeditCancelsPendingPrediction() {
        val tracker = PostCommitPredictionTracker()

        tracker.onCommit(schemaId = "t9", committedText = "北京")
        tracker.onInputPanelPreeditChanged("h")

        assertEquals(PostCommitPredictionPhase.Idle, tracker.state.phase)
        assertFalse(tracker.state.active)
    }

    @Test
    fun emptyCandidatesClearActivePrediction() {
        val tracker = PostCommitPredictionTracker()

        tracker.onCommit(schemaId = "rime_ice", committedText = "北京")
        tracker.onCandidateVisibilityChanged(hasCandidates = true)
        tracker.onCandidateVisibilityChanged(hasCandidates = false)

        assertEquals(PostCommitPredictionPhase.Idle, tracker.state.phase)
        assertFalse(tracker.state.active)
    }

    @Test
    fun unsupportedSchemaNeverEntersPrediction() {
        val tracker = PostCommitPredictionTracker()

        tracker.onCommit(schemaId = "luna_pinyin", committedText = "你好")
        tracker.onCandidateVisibilityChanged(hasCandidates = true)

        assertEquals(PostCommitPredictionPhase.Idle, tracker.state.phase)
        assertFalse(tracker.state.active)
    }

    @Test
    fun explicitResetClearsPendingAndActivePrediction() {
        val tracker = PostCommitPredictionTracker()

        tracker.onCommit(schemaId = "rime_ice", committedText = "你好")
        tracker.reset()
        assertEquals(PostCommitPredictionPhase.Idle, tracker.state.phase)

        tracker.onCommit(schemaId = "t9", committedText = "北京")
        tracker.onCandidateVisibilityChanged(hasCandidates = true)
        tracker.reset()

        assertEquals(PostCommitPredictionPhase.Idle, tracker.state.phase)
        assertFalse(tracker.state.active)
    }

    @Test
    fun deleteActionConsumesOnlyActivePrediction() {
        val tracker = PostCommitPredictionTracker()

        tracker.onCommit(schemaId = "rime_ice", committedText = "你好")
        assertFalse(tracker.consumeDeleteActionIfPredictionVisible())
        assertEquals(PostCommitPredictionPhase.Pending, tracker.state.phase)

        tracker.onCandidateVisibilityChanged(hasCandidates = true)
        assertTrue(tracker.consumeDeleteActionIfPredictionVisible())
        assertEquals(PostCommitPredictionPhase.Idle, tracker.state.phase)
        assertFalse(tracker.state.active)

        assertFalse(tracker.consumeDeleteActionIfPredictionVisible())
        assertEquals(PostCommitPredictionPhase.Idle, tracker.state.phase)
    }
}
