/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core.data

object EmbeddedPlugins {

    val names: Set<String> = setOf("rime")

    fun shouldIgnoreDetectedPluginPackage(
        packageName: String,
        embeddedPluginNames: Set<String> = names
    ): Boolean {
        if (!packageName.startsWith(PluginDescriptor.pluginPackagePrefix)) {
            return false
        }
        if (!packageName.endsWith(PluginDescriptor.pluginPackageSuffix)) {
            return false
        }
        val pluginName = packageName
            .removePrefix(PluginDescriptor.pluginPackagePrefix)
            .removeSuffix(PluginDescriptor.pluginPackageSuffix)
        return pluginName in embeddedPluginNames
    }
}
