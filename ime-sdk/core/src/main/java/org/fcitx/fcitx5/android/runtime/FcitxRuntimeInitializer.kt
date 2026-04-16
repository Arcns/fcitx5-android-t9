/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.runtime

import android.content.Context
import androidx.startup.Initializer

class FcitxRuntimeInitializer : Initializer<FcitxRuntimeEnv> {
    override fun create(context: Context): FcitxRuntimeEnv {
        FcitxRuntimeEnv.init(context)
        return FcitxRuntimeEnv
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
