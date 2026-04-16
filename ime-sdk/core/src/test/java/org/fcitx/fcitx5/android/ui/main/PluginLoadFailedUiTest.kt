/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main

import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.data.PluginLoadFailed
import org.fcitx.fcitx5.android.core.data.PluginDescriptor
import org.junit.Assert.assertEquals
import org.junit.Test

class PluginLoadFailedUiTest {

    @Test
    fun oldApiFailureSummaryShowsSupportedApiAndRejectedApi() {
        val summary = pluginLoadFailedSummary(
            PluginLoadFailed.PluginAPIIncompatible("0.1")
        )

        assertEquals(R.string.incompatible_api, summary.resId)
        assertEquals(listOf("0.1", PluginDescriptor.pluginAPI), summary.args)
    }
}
