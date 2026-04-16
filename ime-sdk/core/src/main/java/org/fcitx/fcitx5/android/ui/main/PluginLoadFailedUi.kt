/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main

import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.data.PluginDescriptor
import org.fcitx.fcitx5.android.core.data.FileSource
import org.fcitx.fcitx5.android.core.data.PluginLoadFailed

internal data class PluginLoadFailedSummary(
    val resId: Int,
    val args: List<Any> = emptyList()
)

internal fun pluginLoadFailedSummary(
    reason: PluginLoadFailed,
    pathConflictOwnerLabel: (PluginLoadFailed.PathConflict) -> String = { conflict ->
        when (val src = conflict.existingSrc) {
            FileSource.Main -> "main program"
            is FileSource.Plugin -> src.descriptor.name
        }
    }
): PluginLoadFailedSummary =
    when (reason) {
        is PluginLoadFailed.DataDescriptorParseError -> PluginLoadFailedSummary(
            R.string.invalid_data_descriptor
        )
        is PluginLoadFailed.MissingDataDescriptor -> PluginLoadFailedSummary(
            R.string.missing_data_descriptor
        )
        PluginLoadFailed.MissingPluginDescriptor -> PluginLoadFailedSummary(
            R.string.missing_plugin_descriptor
        )
        is PluginLoadFailed.PathConflict -> {
            PluginLoadFailedSummary(
                R.string.path_conflict,
                listOf(
                    reason.path,
                    pathConflictOwnerLabel(reason)
                )
            )
        }
        is PluginLoadFailed.PluginAPIIncompatible -> PluginLoadFailedSummary(
            R.string.incompatible_api,
            listOf(reason.api, PluginDescriptor.pluginAPI)
        )
        PluginLoadFailed.PluginDescriptorParseError -> PluginLoadFailedSummary(
            R.string.invalid_plugin_descriptor
        )
    }
