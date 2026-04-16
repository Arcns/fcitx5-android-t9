/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.candidates.horizontal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HorizontalCandidateComponentTest {

    @Test
    fun pagedCandidatesKeepUnknownTotalWhenMorePagesExist() {
        assertEquals(
            -1,
            HorizontalCandidateComponent.resolvePagedCandidateTotal(
                previousTotal = -1,
                visibleCount = 5,
                hasPrev = false,
                hasNext = true
            )
        )
    }

    @Test
    fun pagedCandidatesReuseKnownTotalWhenCandidateListAlreadyProvidedIt() {
        assertEquals(
            18,
            HorizontalCandidateComponent.resolvePagedCandidateTotal(
                previousTotal = 18,
                visibleCount = 5,
                hasPrev = false,
                hasNext = true
            )
        )
    }

    @Test
    fun pagedCandidatesFallBackToVisibleCountWhenOnlyOnePageExists() {
        assertEquals(
            5,
            HorizontalCandidateComponent.resolvePagedCandidateTotal(
                previousTotal = -1,
                visibleCount = 5,
                hasPrev = false,
                hasNext = false
            )
        )
    }

    @Test
    fun pagedModeTurnsOffWhenT9ContextIsInactive() {
        assertFalse(
            HorizontalCandidateComponent.shouldUsePagedCandidates(
                usePagedCandidates = true,
                isT9ModeActive = false
            )
        )
    }

    @Test
    fun pagedModeStaysOnWhenT9ContextIsActive() {
        assertTrue(
            HorizontalCandidateComponent.shouldUsePagedCandidates(
                usePagedCandidates = true,
                isT9ModeActive = true
            )
        )
    }
}
