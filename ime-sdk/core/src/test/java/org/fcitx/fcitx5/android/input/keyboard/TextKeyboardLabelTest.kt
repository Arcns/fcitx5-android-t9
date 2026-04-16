/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.core.InputMethodSubMode
import org.junit.Assert.assertEquals
import org.junit.Test

class TextKeyboardLabelTest {

    @Test
    fun rimeSpaceLabelIsBlankInChineseAndAsciiModes() {
        assertEquals(" ", TextKeyboard.spaceLabelFor(rimeEntry(subModeLabel = "雾")))
        assertEquals(" ", TextKeyboard.spaceLabelFor(rimeEntry(subModeLabel = "A")))
    }

    @Test
    fun nonRimeSpaceLabelStillShowsInputMethodAndSubtype() {
        val ime = InputMethodEntry(
            uniqueName = "pinyin",
            name = "拼音",
            icon = "",
            nativeName = "拼音",
            label = "",
            languageCode = "",
            addon = "pinyin",
            isConfigurable = true,
            subMode = InputMethodSubMode(name = "full", label = "全", icon = "")
        )

        assertEquals("拼音 (全)", TextKeyboard.spaceLabelFor(ime))
    }

    private fun rimeEntry(subModeLabel: String) = InputMethodEntry(
        uniqueName = "rime",
        name = "拼音26键",
        icon = "",
        nativeName = "拼音26键",
        label = "",
        languageCode = "",
        addon = "rime",
        isConfigurable = true,
        subMode = InputMethodSubMode(name = subModeLabel, label = subModeLabel, icon = "")
    )
}
