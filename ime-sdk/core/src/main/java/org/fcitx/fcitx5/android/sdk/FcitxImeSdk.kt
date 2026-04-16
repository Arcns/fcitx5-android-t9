/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.sdk

import android.content.Context
import android.content.Intent
import org.fcitx.fcitx5.android.runtime.FcitxRuntimeEnv
import org.fcitx.fcitx5.android.ui.main.MainActivity
import org.fcitx.fcitx5.android.ui.setup.SetupActivity
import org.fcitx.fcitx5.android.utils.InputMethodUtil

object FcitxImeSdk {
    @JvmStatic
    fun openSetup(context: Context) {
        FcitxRuntimeEnv.init(context.applicationContext)
        context.startActivity(Intent(context, SetupActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    @JvmStatic
    fun openSettings(context: Context) {
        FcitxRuntimeEnv.init(context.applicationContext)
        context.startActivity(Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    @JvmStatic
    fun isEnabled(): Boolean = InputMethodUtil.isEnabled()

    @JvmStatic
    fun isSelected(): Boolean = InputMethodUtil.isSelected()

    @JvmStatic
    fun showPicker() {
        InputMethodUtil.showPicker()
    }
}
