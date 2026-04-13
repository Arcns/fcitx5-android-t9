/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmbeddedPluginsTest {

    @Test
    fun ignoreExternalRimePluginWhenEmbedded() {
        assertTrue(
            EmbeddedPlugins.shouldIgnoreDetectedPluginPackage(
                packageName = "org.fcitx.fcitx5.android.plugin.rime.debug",
                embeddedPluginNames = setOf("rime")
            )
        )
    }

    @Test
    fun keepOtherExternalPluginsVisible() {
        assertFalse(
            EmbeddedPlugins.shouldIgnoreDetectedPluginPackage(
                packageName = "org.fcitx.fcitx5.android.plugin.chewing.debug",
                embeddedPluginNames = setOf("rime")
            )
        )
    }

    @Test
    fun keepUnknownPackagesVisible() {
        assertFalse(
            EmbeddedPlugins.shouldIgnoreDetectedPluginPackage(
                packageName = "org.example.unrelated.package",
                embeddedPluginNames = setOf("rime")
            )
        )
    }
}
