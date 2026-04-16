/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.fcitx.fcitx5.android.core.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RimeAsciiModeTest {

    @Test
    fun detectAsciiModeFromRimeStatusAndMenuAction() {
        val actions = arrayOf(
            action(
                id = 1,
                name = "fcitx-rime-im",
                shortText = "A",
                longText = "朙月拼音",
                menu = arrayOf(
                    action(id = 11, name = "latin-mode", shortText = "英文模式")
                )
            )
        )

        val status = RimeAsciiMode.fromStatusArea(actions)

        assertTrue(status.enabled)
        assertEquals(11, status.toggleActionId)
    }

    @Test
    fun detectChineseModeFromSchemaLabel() {
        val actions = arrayOf(
            action(
                id = 1,
                name = "fcitx-rime-im",
                shortText = "中州韵",
                longText = "中州韵",
                menu = arrayOf(
                    action(id = 12, name = "latin-mode", shortText = "Latin Mode")
                )
            )
        )

        val status = RimeAsciiMode.fromStatusArea(actions)

        assertFalse(status.enabled)
        assertEquals(12, status.toggleActionId)
    }

    @Test
    fun returnMissingToggleWhenMenuDoesNotExposeLatinMode() {
        val actions = arrayOf(
            action(
                id = 1,
                name = "fcitx-rime-im",
                shortText = "中",
                longText = "中州韵",
                menu = arrayOf(
                    action(id = 21, name = "schema", shortText = "朙月拼音")
                )
            )
        )

        val status = RimeAsciiMode.fromStatusArea(actions)

        assertFalse(status.enabled)
        assertNull(status.toggleActionId)
    }

    private fun action(
        id: Int,
        name: String,
        shortText: String,
        longText: String = "",
        menu: Array<Action>? = null
    ) = Action(
        id = id,
        isSeparator = false,
        isCheckable = false,
        isChecked = false,
        name = name,
        icon = "",
        shortText = shortText,
        longText = longText,
        menu = menu
    )
}
