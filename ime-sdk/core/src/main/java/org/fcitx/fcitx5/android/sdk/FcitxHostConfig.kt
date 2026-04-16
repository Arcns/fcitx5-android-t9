/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.sdk

import android.content.Context
import android.content.pm.PackageManager
import org.fcitx.fcitx5.android.R

data class FcitxHostConfig(
    val appNameResId: Int?,
    val appIconResId: Int?
) {
    fun resolveAppName(context: Context): CharSequence {
        val resolvedResId = appNameResId?.takeIf { it != 0 } ?: return context.getText(R.string.app_name)
        return runCatching { context.getText(resolvedResId) }
            .getOrElse { context.getText(R.string.app_name) }
    }

    fun resolveAppIconResId(): Int {
        return appIconResId?.takeIf { it != 0 } ?: R.mipmap.app_icon
    }

    companion object {
        private const val METADATA_APP_NAME_RES = "org.fcitx.fcitx5.android.sdk.host.APP_NAME_RES"
        private const val METADATA_APP_ICON_RES = "org.fcitx.fcitx5.android.sdk.host.APP_ICON_RES"

        fun from(context: Context): FcitxHostConfig {
            val appInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA
            )
            val metadata = appInfo.metaData
            val appNameRes = metadata?.getInt(METADATA_APP_NAME_RES)?.takeIf { it != 0 }
            val appIconRes = metadata?.getInt(METADATA_APP_ICON_RES)?.takeIf { it != 0 }
            return FcitxHostConfig(
                appNameResId = appNameRes,
                appIconResId = appIconRes
            )
        }
    }
}
