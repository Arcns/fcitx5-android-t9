/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.fcitx.fcitx5.android.core.KeySym
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeyboardWindowT9DirectCommitTest {

    @Test
    fun numberKeyboardDigitsAndSymbolsCommitDirectlyInT9Schema() {
        assertEquals(
            "1",
            t9DirectCommitText(
                schemaId = T9Keyboard.SchemaId,
                keyboardName = NumberKeyboard.Name,
                action = KeyAction.SymAction(KeySym(0xffb1)),
                source = KeyActionListener.Source.Keyboard
            )
        )
        assertEquals(
            "+",
            t9DirectCommitText(
                schemaId = T9Keyboard.SchemaId,
                keyboardName = NumberKeyboard.Name,
                action = KeyAction.SymAction(KeySym(0xffab)),
                source = KeyActionListener.Source.Keyboard
            )
        )
    }

    @Test
    fun englishPopupDigitCommitsDirectlyEvenInLatinMode() {
        val popupCommitFromLatinMode = t9DirectCommitText(
            schemaId = "Latin Mode",
            keyboardName = TextKeyboard.Name,
            action = KeyAction.FcitxKeyAction("1"),
            source = KeyActionListener.Source.Popup
        )
        val popupCommitFromT9Schema = t9DirectCommitText(
            schemaId = T9Keyboard.SchemaId,
            keyboardName = TextKeyboard.Name,
            action = KeyAction.FcitxKeyAction("1"),
            source = KeyActionListener.Source.Popup
        )
        val keyboardFlow = t9DirectCommitText(
            schemaId = T9Keyboard.SchemaId,
            keyboardName = TextKeyboard.Name,
            action = KeyAction.FcitxKeyAction("1"),
            source = KeyActionListener.Source.Keyboard
        )

        assertEquals("1", popupCommitFromLatinMode)
        assertEquals("1", popupCommitFromT9Schema)
        assertNull(keyboardFlow)
    }

    @Test
    fun t9PopupSelectionsCommitSingleCharactersDirectly() {
        assertEquals(
            "a",
            t9DirectCommitText(
                schemaId = T9Keyboard.SchemaId,
                keyboardName = T9Keyboard.Name,
                action = KeyAction.FcitxKeyAction("a"),
                source = KeyActionListener.Source.Popup
            )
        )
        assertEquals(
            "2",
            t9DirectCommitText(
                schemaId = T9Keyboard.SchemaId,
                keyboardName = T9Keyboard.Name,
                action = KeyAction.FcitxKeyAction("2"),
                source = KeyActionListener.Source.Popup
            )
        )
    }

    @Test
    fun nonT9SchemaDoesNotForceT9PopupLettersToDirectCommit() {
        assertNull(
            t9DirectCommitText(
                schemaId = "luna_pinyin",
                keyboardName = T9Keyboard.Name,
                action = KeyAction.FcitxKeyAction("a"),
                source = KeyActionListener.Source.Popup
            )
        )
    }
}
