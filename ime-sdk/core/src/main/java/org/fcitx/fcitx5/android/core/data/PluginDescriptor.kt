/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2024 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core.data

/**
 * Metadata of a plugin, at `res/xml/plugin.xml`
 */
data class PluginDescriptor(
    /**
     * Must have package prefix "<hostApplicationId>.plugin.".
     */
    val packageName: String,
    /**
     * For future incompatible updates
     */
    val apiVersion: String,
    /**
     * May provide gettext domain
     */
    val domain: String?,
    /**
     * Can use string resource, e.g. `@string/description`
     */
    val description: String,
    /**
     * Contains IPC service with action `${mainApplicationId}.plugin.SERVICE`. Default to `false`.
     */
    val hasService: Boolean,
    val versionName: String,
    val nativeLibraryDir: String
) {
    val name = pluginNameFromPackage(packageName)

    companion object {
        fun pluginPackagePrefix(appId: String): String = "$appId.plugin."

        fun pluginNameFromPackage(packageName: String): String =
            packageName
                .substringAfter(".plugin.", packageName)
                .removeSuffix(".debug")

        const val pluginAPI = "0.2"
    }
}
