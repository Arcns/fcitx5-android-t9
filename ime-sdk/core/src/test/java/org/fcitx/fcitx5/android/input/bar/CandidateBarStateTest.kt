/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.bar

import org.fcitx.fcitx5.android.core.FcitxEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidateBarStateTest {

    @Test
    fun nonEmptyPagedCandidatesAreNotTreatedAsEmpty() {
        val paged = FcitxEvent.PagedCandidateEvent.Data(
            candidates = arrayOf(FcitxEvent.Candidate("1", "我国", "wo guo")),
            cursorIndex = 0,
            layoutHint = FcitxEvent.PagedCandidateEvent.LayoutHint.NotSet,
            hasPrev = false,
            hasNext = false
        )

        assertFalse(CandidateBarState.isEmpty(paged))
    }

    @Test
    fun pagedCandidatesMatchListCandidateEmptinessRule() {
        val paged = FcitxEvent.PagedCandidateEvent.Data(
            candidates = arrayOf(FcitxEvent.Candidate("1", "我国", "wo guo")),
            cursorIndex = 0,
            layoutHint = FcitxEvent.PagedCandidateEvent.LayoutHint.NotSet,
            hasPrev = false,
            hasNext = false
        )
        val listed = FcitxEvent.CandidateListEvent.Data(
            total = 1,
            candidates = arrayOf("我国")
        )

        assertEquals(CandidateBarState.isEmpty(listed), CandidateBarState.isEmpty(paged))
    }

    @Test
    fun emptyPagedCandidatesStayEmpty() {
        assertTrue(CandidateBarState.isEmpty(FcitxEvent.PagedCandidateEvent.Data.Empty))
    }
}
