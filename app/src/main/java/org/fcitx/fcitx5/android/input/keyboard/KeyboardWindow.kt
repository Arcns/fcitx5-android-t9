/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.transition.Slide
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.CapabilityFlags
import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.core.RimeInputMethodEntries
import org.fcitx.fcitx5.android.core.RimeInputMethodSwitcher
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.input.bar.KawaiiBarComponent
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcastReceiver
import org.fcitx.fcitx5.android.input.broadcast.ReturnKeyDrawableComponent
import org.fcitx.fcitx5.android.input.dependency.fcitx
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.dependency.theme
import org.fcitx.fcitx5.android.input.picker.PickerWindow
import org.fcitx.fcitx5.android.input.popup.PopupActionListener
import org.fcitx.fcitx5.android.input.popup.PopupComponent
import org.fcitx.fcitx5.android.input.wm.EssentialWindow
import org.fcitx.fcitx5.android.input.wm.InputWindow
import org.fcitx.fcitx5.android.input.wm.InputWindowManager
import org.mechdancer.dependency.manager.must
import splitties.views.dsl.core.add
import splitties.views.dsl.core.frameLayout
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent

class KeyboardWindow : InputWindow.SimpleInputWindow<KeyboardWindow>(), EssentialWindow,
    InputBroadcastReceiver {

    private val service by manager.inputMethodService()
    private val fcitx by manager.fcitx()
    private val theme by manager.theme()
    private val commonKeyActionListener: CommonKeyActionListener by manager.must()
    private val windowManager: InputWindowManager by manager.must()
    private val popup: PopupComponent by manager.must()
    private val bar: KawaiiBarComponent by manager.must()
    private val returnKeyDrawable: ReturnKeyDrawableComponent by manager.must()

    companion object : EssentialWindow.Key

    override val key: EssentialWindow.Key
        get() = KeyboardWindow

    override fun enterAnimation(lastWindow: InputWindow) = Slide().apply {
        slideEdge = Gravity.BOTTOM
    }.takeIf {
        // disable animation switching between picker
        lastWindow !is PickerWindow
    }

    override fun exitAnimation(nextWindow: InputWindow) =
        super.exitAnimation(nextWindow).takeIf {
            // disable animation switching between picker
            nextWindow !is PickerWindow
        }

    private lateinit var keyboardView: FrameLayout

    private val keyboards: HashMap<String, BaseKeyboard> by lazy {
        hashMapOf(
            TextKeyboard.Name to TextKeyboard(context, theme),
            NumberKeyboard.Name to NumberKeyboard(context, theme),
            T9Keyboard.Name to T9Keyboard(context, theme)
        )
    }
    private var currentKeyboardName = ""
    private var currentEditorClass = InputType.TYPE_CLASS_TEXT
    private var currentSchemaId = ""
    private var layoutRefreshGeneration = 0L
    private var lastSymbolType: String by AppPrefs.getInstance().internal.lastSymbolLayout

    private val currentKeyboard: BaseKeyboard? get() = keyboards[currentKeyboardName]

    private val keyActionListener = KeyActionListener { it, source ->
        if (it is KeyAction.LayoutSwitchAction) {
            switchLayout(it.act)
        } else {
            commonKeyActionListener.listener.onKeyAction(it, source)
        }
    }

    private val popupActionListener: PopupActionListener by lazy {
        popup.listener
    }

    // This will be called EXACTLY ONCE
    override fun onCreateView(): View {
        keyboardView = context.frameLayout(R.id.keyboard_view)
        attachLayout(TextKeyboard.Name)
        return keyboardView
    }

    private fun detachCurrentLayout() {
        currentKeyboard?.also {
            it.onDetach()
            keyboardView.removeView(it)
            it.keyActionListener = null
            it.popupActionListener = null
        }
    }

    private fun attachLayout(target: String, ime: InputMethodEntry? = null) {
        currentKeyboardName = target
        currentKeyboard?.let {
            it.keyActionListener = keyActionListener
            it.popupActionListener = popupActionListener
            keyboardView.apply { add(it, lParams(matchParent, matchParent)) }
            it.onAttach()
            it.onReturnDrawableUpdate(returnKeyDrawable.resourceId)
            it.onInputMethodUpdate(ime ?: fcitx.runImmediately { inputMethodEntryCached })
        }
    }

    private fun resolveLayout(editorClass: Int, schemaId: String): String {
        return when (editorClass) {
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_PHONE -> NumberKeyboard.Name
            else -> if (schemaId == T9Keyboard.SchemaId) T9Keyboard.Name else TextKeyboard.Name
        }
    }

    private fun scheduleRimeSelection(uniqueName: String) {
        val generation = ++layoutRefreshGeneration
        service.lifecycleScope.launch {
            fcitx.runOnReady { RimeInputMethodSwitcher.activateSelection(this, uniqueName) }
            val confirmedSchemaId = fcitx.runOnReady { currentSchema() }
            val ime = fcitx.runImmediately { inputMethodEntryCached }
            ContextCompat.getMainExecutor(service).execute {
                if (generation != layoutRefreshGeneration) return@execute
                currentSchemaId = confirmedSchemaId
                refreshLayout(ime)
            }
        }
    }

    private fun applyLayout(target: String, remember: Boolean = true, ime: InputMethodEntry? = null) {
        if (!keyboards.containsKey(target)) {
            if (remember) {
                lastSymbolType = PickerWindow.Key.Symbol.name
            }
            windowManager.attachWindow(PickerWindow.Key.Symbol)
            return
        }
        if (remember && target != TextKeyboard.Name && target != T9Keyboard.Name) {
            lastSymbolType = target
        }
        if (target == currentKeyboardName) {
            ime?.let { currentKeyboard?.onInputMethodUpdate(it) }
            return
        }
        detachCurrentLayout()
        attachLayout(target, ime)
        if (windowManager.isAttached(this)) {
            notifyBarLayoutChanged()
        }
    }

    private fun refreshLayout(ime: InputMethodEntry? = null) {
        applyLayout(resolveLayout(currentEditorClass, currentSchemaId), remember = false, ime = ime)
    }

    fun switchLayout(to: String, remember: Boolean = true) {
        val target = to.ifEmpty { lastSymbolType }
        ContextCompat.getMainExecutor(service).execute {
            when (target) {
                T9Keyboard.Name -> {
                    if (currentSchemaId != T9Keyboard.SchemaId) {
                        scheduleRimeSelection(RimeInputMethodEntries.RimeT9)
                    } else {
                        applyLayout(target, remember)
                    }
                }
                TextKeyboard.Name -> {
                    if (currentKeyboardName == T9Keyboard.Name) {
                        scheduleRimeSelection(RimeInputMethodEntries.Rime)
                    } else {
                        applyLayout(target, remember)
                    }
                }
                else -> applyLayout(target, remember)
            }
        }
    }

    override fun onStartInput(info: EditorInfo, capFlags: CapabilityFlags) {
        currentEditorClass = info.inputType and InputType.TYPE_MASK_CLASS
        val generation = ++layoutRefreshGeneration
        service.lifecycleScope.launch {
            val schemaId = fcitx.runOnReady { currentSchema() }
            val ime = fcitx.runImmediately { inputMethodEntryCached }
            ContextCompat.getMainExecutor(service).execute {
                if (generation != layoutRefreshGeneration) return@execute
                currentSchemaId = schemaId
                refreshLayout(ime)
            }
        }
    }

    override fun onImeUpdate(ime: InputMethodEntry) {
        if (ime.uniqueName != "rime") {
            layoutRefreshGeneration++
            currentSchemaId = ""
            refreshLayout(ime)
            return
        }
        val generation = ++layoutRefreshGeneration
        service.lifecycleScope.launch {
            val schemaId = fcitx.runOnReady { currentSchema() }
            ContextCompat.getMainExecutor(service).execute {
                if (generation != layoutRefreshGeneration) return@execute
                currentSchemaId = schemaId
                refreshLayout(ime)
            }
        }
    }

    override fun onPunctuationUpdate(mapping: Map<String, String>) {
        currentKeyboard?.onPunctuationUpdate(mapping)
    }

    override fun onReturnKeyDrawableUpdate(resourceId: Int) {
        currentKeyboard?.onReturnDrawableUpdate(resourceId)
    }

    override fun onAttached() {
        currentKeyboard?.let {
            it.keyActionListener = keyActionListener
            it.popupActionListener = popupActionListener
            it.onAttach()
        }
        notifyBarLayoutChanged()
    }

    override fun onDetached() {
        currentKeyboard?.let {
            it.onDetach()
            it.keyActionListener = null
            it.popupActionListener = null
        }
        popup.dismissAll()
    }

    // Call this when
    // 1) the keyboard window was newly attached
    // 2) currently keyboard window is attached and switchLayout was used
    private fun notifyBarLayoutChanged() {
        bar.onKeyboardLayoutSwitched(currentKeyboardName == NumberKeyboard.Name)
    }
}
