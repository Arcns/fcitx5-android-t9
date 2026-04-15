/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.candidates.expanded

import org.fcitx.fcitx5.android.core.FcitxEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class CandidatesPagingSourceTest {

    @Test
    fun structuredFallbackCandidatesPreserveCommentWhenMappedToIndexedCandidates() {
        val fallback = arrayOf(
            FcitxEvent.Candidate("", "经济", "ke ji"),
            FcitxEvent.Candidate("", "记录", "ji lu")
        )

        val indexed = fallback.toIndexedCandidates(offset = 12)

        assertEquals(2, indexed.size)
        assertEquals(12, indexed[0].sourceIndex)
        assertEquals("经济", indexed[0].candidate.text)
        assertEquals("ke ji", indexed[0].candidate.comment)
        assertEquals(13, indexed[1].sourceIndex)
        assertEquals("记录", indexed[1].candidate.text)
        assertEquals("ji lu", indexed[1].candidate.comment)
    }
}
