/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import splitties.views.imageResource

private class T9DigitKey(
    digit: String,
    letters: String,
    longPressText: String,
    percentWidth: Float
) : KeyDef(
    appearance = KeyDef.Appearance.AltText(
        displayText = digit,
        altText = letters,
        textSize = 30f,
        percentWidth = percentWidth
    ),
    behaviors = setOf(
        KeyDef.Behavior.Press(KeyAction.FcitxKeyAction(digit)),
        KeyDef.Behavior.LongPress(KeyAction.CommitAction(longPressText))
    ),
    popup = arrayOf(
        KeyDef.Popup.AltPreview(digit, letters),
        KeyDef.Popup.Preview(digit)
    )
)

private class T9DigitKey0(percentWidth: Float) : KeyDef(
    appearance = KeyDef.Appearance.AltText(
        displayText = "0",
        altText = "0",
        textSize = 30f,
        percentWidth = percentWidth
    ),
    behaviors = setOf(
        KeyDef.Behavior.Press(KeyAction.FcitxKeyAction("0")),
        KeyDef.Behavior.LongPress(KeyAction.CommitAction("0"))
    ),
    popup = arrayOf(
        KeyDef.Popup.Preview("0"),
        KeyDef.Popup.Preview("0")
    )
)

@SuppressLint("ViewConstructor")
class T9Keyboard(
    context: Context,
    theme: Theme,
) : BaseKeyboard(context, theme, Layout) {

    companion object {
        const val Name = "T9"
        const val SchemaId = "t9"

        val Layout: List<List<KeyDef>> = listOf(
            listOf(
                T9DigitKey("1", "'", "'", 0f),
                T9DigitKey("2", "ABC", "a", 0f),
                T9DigitKey("3", "DEF", "d", 0f)
            ),
            listOf(
                T9DigitKey("4", "GHI", "g", 0f),
                T9DigitKey("5", "JKL", "j", 0f),
                T9DigitKey("6", "MNO", "m", 0f)
            ),
            listOf(
                T9DigitKey("7", "PQRS", "p", 0f),
                T9DigitKey("8", "TUV", "t", 0f),
                T9DigitKey("9", "WXYZ", "w", 0f)
            ),
            listOf(
                LayoutSwitchKey("ABC", TextKeyboard.Name, 0.15f),
                SymbolKey("@", 0.1f, KeyDef.Appearance.Variant.Alternative),
                T9DigitKey0(0.2f),
                SymbolKey("#", 0.1f, KeyDef.Appearance.Variant.Alternative),
                BackspaceKey(),
                ReturnKey()
            )
        )
    }

    val backspace: ImageKeyView by lazy { findViewById(R.id.button_backspace) }
    val `return`: ImageKeyView by lazy { findViewById(R.id.button_return) }

    override fun onReturnDrawableUpdate(returnDrawable: Int) {
        `return`.img.imageResource = returnDrawable
    }
}
