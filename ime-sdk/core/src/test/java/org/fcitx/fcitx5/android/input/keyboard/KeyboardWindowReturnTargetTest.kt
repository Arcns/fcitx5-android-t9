/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardWindowReturnTargetTest {

    @Test
    fun returnsTextKeyboardForRegularRime() {
        assertEquals(TextKeyboard.Name, resolveInputMethodKeyboard(schemaId = "luna_pinyin", rimeAsciiModeEnabled = false))
    }

    @Test
    fun returnsT9KeyboardForChineseT9Schema() {
        assertEquals(T9Keyboard.Name, resolveInputMethodKeyboard(schemaId = T9Keyboard.SchemaId, rimeAsciiModeEnabled = false))
    }

    @Test
    fun returnsTextKeyboardForAsciiModeEvenInT9Schema() {
        assertEquals(TextKeyboard.Name, resolveInputMethodKeyboard(schemaId = T9Keyboard.SchemaId, rimeAsciiModeEnabled = true))
    }
}
