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
        val availableSet = availableIme.toSet()
        val normalizedEnabled = enabledIme.filter { it in availableSet }
        if (RIME_IME !in availableSet) {
            return Plan(
                enabledIme = normalizedEnabled,
                changed = normalizedEnabled != enabledIme
            )
        }
        val targetEnabled = if (wantsRime) {
            listOf(RIME_IME)
        } else {
            normalizedEnabled.filterNot { it == RIME_IME }
        }
        return Plan(
            enabledIme = targetEnabled,
            changed = targetEnabled != enabledIme
        )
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
