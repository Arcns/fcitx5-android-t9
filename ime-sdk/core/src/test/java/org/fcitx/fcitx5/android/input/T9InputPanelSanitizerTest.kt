/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input

import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.core.FormattedText
import org.junit.Assert.assertEquals
import org.junit.Test

class T9InputPanelSanitizerTest {

    @Test
    fun clearsStalePreeditWhenRawInputHasAlreadyBeenReset() {
        val inputPanel = FcitxEvent.InputPanelEvent.Data(
            preedit = FormattedText(
                strings = arrayOf("23"),
                flags = intArrayOf(0),
                cursor = 2
            ),
            auxUp = FormattedText.Empty,
            auxDown = FormattedText.Empty
        )

        val sanitized = sanitizeT9InputPanel(rawInput = "", inputPanel = inputPanel)

        assertEquals(FormattedText.Empty, sanitized.preedit)
    }

    @Test
    fun keepsLivePreeditWhenRawInputStillExists() {
        val inputPanel = FcitxEvent.InputPanelEvent.Data(
            preedit = FormattedText(
                strings = arrayOf("23"),
                flags = intArrayOf(0),
                cursor = 2
            ),
            auxUp = FormattedText.Empty,
            auxDown = FormattedText.Empty
        )

        val sanitized = sanitizeT9InputPanel(rawInput = "23", inputPanel = inputPanel)

        assertEquals("23", sanitized.preedit.toString())
    }
}
