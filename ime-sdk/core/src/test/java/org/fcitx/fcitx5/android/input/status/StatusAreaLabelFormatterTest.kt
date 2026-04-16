/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.status

import org.junit.Assert.assertEquals
import org.junit.Test

class StatusAreaLabelFormatterTest {

    @Test
    fun normalizesRimeSwitcherLabels() {
        assertEquals("英文", StatusAreaLabelFormatter.normalize("Latin Mode"))
        assertEquals("英文", StatusAreaLabelFormatter.normalize("英文模式"))
        assertEquals("拼音26键", StatusAreaLabelFormatter.normalize("雾凇拼音"))
        assertEquals("拼音9键", StatusAreaLabelFormatter.normalize("中文九键"))
    }
}
