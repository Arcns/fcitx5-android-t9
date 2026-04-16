/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmbeddedPluginsTest {
    private companion object {
        private const val HOST_APP_ID = "org.fcitx.fcitx5.android"

        fun pluginPackage(name: String): String =
            PluginDescriptor.pluginPackagePrefix(HOST_APP_ID) + name
    }

    @Test
    fun ignoreExternalRimePluginWhenEmbedded() {
        assertTrue(
            EmbeddedPlugins.shouldIgnoreDetectedPluginPackage(
                packageName = pluginPackage("rime"),
                embeddedPluginNames = setOf("rime"),
                hostAppId = HOST_APP_ID
            )
        )
    }

    @Test
    fun keepOtherExternalPluginsVisible() {
        assertFalse(
            EmbeddedPlugins.shouldIgnoreDetectedPluginPackage(
                packageName = pluginPackage("chewing"),
                embeddedPluginNames = setOf("rime"),
                hostAppId = HOST_APP_ID
            )
        )
    }

    @Test
    fun keepUnknownPackagesVisible() {
        assertFalse(
            EmbeddedPlugins.shouldIgnoreDetectedPluginPackage(
                packageName = "org.example.unrelated.package",
                embeddedPluginNames = setOf("rime"),
                hostAppId = HOST_APP_ID
            )
        )
    }
}
