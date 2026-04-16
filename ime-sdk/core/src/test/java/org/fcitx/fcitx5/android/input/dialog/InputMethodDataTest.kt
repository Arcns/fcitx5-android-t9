/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.dialog

import org.fcitx.fcitx5.android.core.RimeInputMethodEntries
import org.junit.Assert.assertEquals
import org.junit.Test

class InputMethodDataTest {

    @Test
    fun pickerLabelsUseUserFacingNames() {
        assertEquals("英文", InputMethodData.normalizePickerName("Latin Mode"))
        assertEquals("英文", InputMethodData.normalizePickerName("英文模式"))
        assertEquals(
            RimeInputMethodEntries.RimeDisplayName,
            InputMethodData.normalizePickerName("雾凇拼音")
        )
        assertEquals(
            RimeInputMethodEntries.T9DisplayName,
            InputMethodData.normalizePickerName("中文九键")
        )
    }
}
