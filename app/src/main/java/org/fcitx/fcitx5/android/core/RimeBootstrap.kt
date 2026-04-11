/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core

import android.os.Build

object RimeBootstrap {

    private const val RIME_IME = "rime"

    data class Plan(
        val enabledIme: List<String>,
        val changed: Boolean
    )

    fun planEnabledIme(
        availableIme: List<String>,
        enabledIme: List<String>,
        wantsRime: Boolean
    ): Plan {
        if (RIME_IME !in availableIme) {
            return Plan(enabledIme = enabledIme, changed = false)
        }
        val withoutRime = enabledIme.filterNot { it == RIME_IME }
        if (!wantsRime) {
            return if (withoutRime == enabledIme) {
                Plan(enabledIme = enabledIme, changed = false)
            } else {
                Plan(enabledIme = withoutRime, changed = true)
            }
        }
        if (RIME_IME in enabledIme) {
            return Plan(enabledIme = enabledIme, changed = false)
        }
        return Plan(enabledIme = enabledIme + RIME_IME, changed = true)
    }

    suspend fun runIfNeeded(fcitx: FcitxAPI) {
        val prefs = org.fcitx.fcitx5.android.data.prefs.AppPrefs.getInstance().internal
        val wantsRime = prefs.rimeInputMethodEnabled.getValue() || prefs.rimeT9InputMethodEnabled.getValue()
        val planned = planEnabledIme(
            availableIme = fcitx.availableIme().map { it.uniqueName },
            enabledIme = fcitx.enabledIme().map { it.uniqueName },
            wantsRime = wantsRime
        )
        if (!planned.changed) {
            return
        }
        fcitx.setEnabledIme(planned.enabledIme.toTypedArray())
        if (wantsRime) {
            fcitx.setAddonSubConfig(RIME_IME, "deploy")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            SubtypeManager.syncWith(fcitx.enabledIme())
        }
    }
}
