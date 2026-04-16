/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core.data

import org.fcitx.fcitx5.android.runtime.FcitxRuntimeEnv

object EmbeddedPlugins {

    val names: Set<String> = setOf("rime")

    fun shouldIgnoreDetectedPluginPackage(
        packageName: String,
        embeddedPluginNames: Set<String> = names,
        hostAppId: String? = null
    ): Boolean {
        val resolvedHostAppId = hostAppId
            ?.takeIf { it.isNotBlank() }
            ?: runCatching { FcitxRuntimeEnv.appId }.getOrNull()
            ?: return false
        val packagePrefix = PluginDescriptor.pluginPackagePrefix(resolvedHostAppId)
        if (!packageName.startsWith(packagePrefix)) {
            return false
        }
        val pluginName = PluginDescriptor.pluginNameFromPackage(packageName)
        return pluginName in embeddedPluginNames
    }
}
