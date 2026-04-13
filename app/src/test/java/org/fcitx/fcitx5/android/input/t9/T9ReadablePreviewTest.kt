/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.t9

import org.junit.Assert.assertEquals
import org.junit.Test

class T9ReadablePreviewTest {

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
}
