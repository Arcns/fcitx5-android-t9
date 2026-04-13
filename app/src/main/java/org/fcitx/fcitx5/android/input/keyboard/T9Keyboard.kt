/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams
import androidx.annotation.DrawableRes
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.InputFeedbacks
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.popup.PopupActionListener
import org.fcitx.fcitx5.android.input.t9.T9SideRailComponent
import org.fcitx.fcitx5.android.input.t9.T9SideRailEntry
import org.fcitx.fcitx5.android.input.t9.T9SideRailUi
import splitties.views.imageResource

private class T9DigitKey(
    displayText: String,
    inputAct: String,
    letters: String,
    longPressText: String = letters.lowercase(),
    percentWidth: Float = 0f,
) : KeyDef(
    appearance = KeyDef.Appearance.AltText(
        displayText = displayText,
        altText = letters,
        textSize = 30f,
        percentWidth = percentWidth
    ),
    behaviors = setOf(
        KeyDef.Behavior.Press(KeyAction.FcitxKeyAction(inputAct)),
        KeyDef.Behavior.LongPress(KeyAction.CommitAction(longPressText))
    ),
    popup = arrayOf(
        KeyDef.Popup.AltPreview(displayText, letters),
        KeyDef.Popup.Preview(displayText)
    )
)

private class T9RetypeKey : KeyDef(
    appearance = KeyDef.Appearance.ImageText(
        displayText = "重输",
        textSize = 14f,
        src = R.drawable.ic_baseline_redo_24,
        percentWidth = 0.18f,
        variant = KeyDef.Appearance.Variant.Alternative
    ),
    behaviors = setOf(
        KeyDef.Behavior.Press(KeyAction.LayoutSwitchAction(T9Keyboard.RetypeAction))
    ),
    popup = arrayOf(
        KeyDef.Popup.Menu(
            arrayOf(
                KeyDef.Popup.Menu.Item(
                    "重输",
                    R.drawable.ic_baseline_redo_24,
                    KeyAction.LayoutSwitchAction(T9Keyboard.RetypeAction)
                )
            )
        )
    )
)

private class T9BackspaceKey(
    percentWidth: Float = 0.15f,
) : KeyDef(
    appearance = KeyDef.Appearance.Image(
        src = R.drawable.ic_baseline_backspace_24,
        percentWidth = percentWidth,
        variant = KeyDef.Appearance.Variant.Alternative,
        viewId = R.id.button_backspace,
        soundEffect = InputFeedbacks.SoundEffect.Delete
    ),
    behaviors = setOf(
        KeyDef.Behavior.Press(KeyAction.LayoutSwitchAction(T9Keyboard.BackspaceAction)),
        KeyDef.Behavior.Repeat(KeyAction.LayoutSwitchAction(T9Keyboard.BackspaceAction))
    )
)

@SuppressLint("ViewConstructor")
private class T9MainKeyboard(
    context: Context,
    theme: Theme,
) : BaseKeyboard(context, theme, Layout) {

    companion object {
        val Layout: List<List<KeyDef>> = listOf(
            listOf(
                T9DigitKey("1", "'", "'", longPressText = "'"),
                T9DigitKey("2", "2", "ABC"),
                T9DigitKey("3", "3", "DEF"),
                T9BackspaceKey(0.18f)
            ),
            listOf(
                T9DigitKey("4", "4", "GHI", longPressText = "g"),
                T9DigitKey("5", "5", "JKL", longPressText = "j"),
                T9DigitKey("6", "6", "MNO", longPressText = "m"),
                T9RetypeKey()
            ),
            listOf(
                T9DigitKey("7", "7", "PQRS", longPressText = "p"),
                T9DigitKey("8", "8", "TUV", longPressText = "t"),
                T9DigitKey("9", "9", "WXYZ", longPressText = "w"),
                ReturnKey(0.18f)
            )
        )
    }

    val backspace: ImageKeyView by lazy { findViewById(R.id.button_backspace) }
    val `return`: ImageKeyView by lazy { findViewById(R.id.button_return) }

    override fun onReturnDrawableUpdate(returnDrawable: Int) {
        `return`.img.imageResource = returnDrawable
    }
}

@SuppressLint("ViewConstructor")
class T9Keyboard(
    context: Context,
    theme: Theme,
) : LinearLayout(context) {

    companion object {
        const val Name = "T9"
        const val SchemaId = "t9"
        const val RetypeAction = "__t9_retype__"
        const val BackspaceAction = "__t9_backspace__"
    }

    private val railComponent = T9SideRailComponent()
    private val railUi = T9SideRailUi(context, theme)
    private val mainKeyboard = T9MainKeyboard(context, theme)

    private var punctuationMapping: Map<String, String> = emptyMap()

    var keyActionListener: KeyActionListener?
        get() = mainKeyboard.keyActionListener
        set(value) {
            mainKeyboard.keyActionListener = value
        }

    var popupActionListener: PopupActionListener?
        get() = mainKeyboard.popupActionListener
        set(value) {
            mainKeyboard.popupActionListener = value
        }

    var onRailItemClickListener: ((T9SideRailComponent.Item) -> Unit)? = null
    var onRetypeRequested: (() -> Unit)? = null

    init {
        orientation = HORIZONTAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)

        railUi.layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 0.28f)
        mainKeyboard.layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 0.72f)

        addView(railUi)
        addView(mainKeyboard)

        railComponent.bind(railUi::submitState)
        railUi.onItemClick = { railComponent.dispatchItemClick(it) }
        railComponent.setOnItemClickListener { onRailItemClickListener?.invoke(it) }
        railComponent.showPunctuation(punctuationMapping)
    }

    fun submitRailCandidates(candidates: Collection<T9SideRailEntry>) {
        railComponent.showCandidates(candidates)
    }

    fun submitRailState(state: T9SideRailComponent.State) {
        railComponent.submitState(state)
    }

    fun submitRailPunctuation(mapping: Map<String, String>) {
        punctuationMapping = mapping
        railComponent.showPunctuation(mapping)
    }

    fun updatePunctuationMapping(mapping: Map<String, String>) {
        punctuationMapping = mapping
        if (railComponent.mode == T9SideRailComponent.Mode.Punctuation) {
            railComponent.showPunctuation(mapping)
        }
    }

    fun requestRetype() {
        onRetypeRequested?.invoke()
    }

    fun onAttach() {
        mainKeyboard.onAttach()
        railComponent.showPunctuation(punctuationMapping)
    }

    fun onDetach() {
        mainKeyboard.onDetach()
        mainKeyboard.keyActionListener = null
        mainKeyboard.popupActionListener = null
        onRailItemClickListener = null
        onRetypeRequested = null
    }

    fun onReturnDrawableUpdate(@DrawableRes returnDrawable: Int) {
        mainKeyboard.onReturnDrawableUpdate(returnDrawable)
    }

    fun onPunctuationUpdate(mapping: Map<String, String>) {
        updatePunctuationMapping(mapping)
    }

    fun onInputMethodUpdate(ime: org.fcitx.fcitx5.android.core.InputMethodEntry) {
        mainKeyboard.onInputMethodUpdate(ime)
    }
}
