/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class RimeLanguageStateMachineTest {

    @Test
    fun textChineseToEnglishAndBackReturnsToTextChinese() {
        val initial = RimeLanguageStateMachine.State(
            keyboard = RimeLanguageStateMachine.Keyboard.Text,
            returnTarget = RimeLanguageStateMachine.ReturnTarget.TextChinese
        )

        val english = RimeLanguageStateMachine.onToggleFromChinese(initial)
        val chinese = RimeLanguageStateMachine.onToggleFromEnglish(english)

        assertEquals(RimeLanguageStateMachine.Keyboard.Text, english.keyboard)
        assertEquals(RimeLanguageStateMachine.ReturnTarget.TextChinese, english.returnTarget)
        assertEquals(RimeLanguageStateMachine.Keyboard.Text, chinese.keyboard)
        assertEquals(RimeLanguageStateMachine.ReturnTarget.TextChinese, chinese.returnTarget)
    }

    @Test
    fun t9ChineseToEnglishAndBackReturnsToT9Chinese() {
        val initial = RimeLanguageStateMachine.State(
            keyboard = RimeLanguageStateMachine.Keyboard.T9,
            returnTarget = RimeLanguageStateMachine.ReturnTarget.TextChinese
        )

        val english = RimeLanguageStateMachine.onToggleFromChinese(initial)
        val chinese = RimeLanguageStateMachine.onToggleFromEnglish(english)

        assertEquals(RimeLanguageStateMachine.Keyboard.Text, english.keyboard)
        assertEquals(RimeLanguageStateMachine.ReturnTarget.T9Chinese, english.returnTarget)
        assertEquals(RimeLanguageStateMachine.Keyboard.T9, chinese.keyboard)
        assertEquals(RimeLanguageStateMachine.ReturnTarget.T9Chinese, chinese.returnTarget)
    }

    @Test
    fun nonT9SchemaResetsReturnTargetToTextChinese() {
        val state = RimeLanguageStateMachine.onSchemaChanged(
            current = RimeLanguageStateMachine.State(
                keyboard = RimeLanguageStateMachine.Keyboard.Text,
                returnTarget = RimeLanguageStateMachine.ReturnTarget.T9Chinese
            ),
            schemaId = "rime_ice"
        )

        assertEquals(RimeLanguageStateMachine.Keyboard.Text, state.keyboard)
        assertEquals(RimeLanguageStateMachine.ReturnTarget.TextChinese, state.returnTarget)
    }

    @Test
    fun t9SchemaMovesLayoutToT9WithoutLosingReturnPath() {
        val state = RimeLanguageStateMachine.onSchemaChanged(
            current = RimeLanguageStateMachine.State(
                keyboard = RimeLanguageStateMachine.Keyboard.Text,
                returnTarget = RimeLanguageStateMachine.ReturnTarget.T9Chinese
            ),
            schemaId = T9Keyboard.SchemaId
        )

        assertEquals(RimeLanguageStateMachine.Keyboard.T9, state.keyboard)
        assertEquals(RimeLanguageStateMachine.ReturnTarget.T9Chinese, state.returnTarget)
    }
}
