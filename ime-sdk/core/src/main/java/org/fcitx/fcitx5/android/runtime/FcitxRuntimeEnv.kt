/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.runtime

import android.content.BroadcastReceiver
import android.content.ComponentCallbacks
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.Process
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.plus
import org.fcitx.fcitx5.android.daemon.FcitxDaemon
import org.fcitx.fcitx5.android.data.clipboard.ClipboardManager
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.sdk.FcitxHostConfig
import org.fcitx.fcitx5.android.utils.Locales
import org.fcitx.fcitx5.android.utils.setupForest
import org.fcitx.fcitx5.android.utils.userManager
import timber.log.Timber

object FcitxRuntimeEnv {

    private val initLock = Any()
    @Volatile
    private var initialized = false
    private var lastPid: Int? = null

    @Volatile
    var isDirectBootMode: Boolean = false
        private set

    lateinit var appContext: Context
        private set

    lateinit var directBootAwareContext: Context
        private set

    @Volatile
    private var hostConfigBacking = FcitxHostConfig(null, null)

    val appScope = MainScope() + CoroutineName("FcitxRuntime")

    val appId: String
        get() = appContext.packageName

    val hostConfig: FcitxHostConfig
        get() = hostConfigBacking

    val actionRestartFcitxInstance: String
        get() = "$appId.action.RESTART_FCITX_INSTANCE"

    val pluginManifestAction: String
        get() = "$appId.plugin.MANIFEST"

    val pluginServiceAction: String
        get() = "$appId.plugin.SERVICE"

    val remoteServiceAction: String
        get() = "$appId.IPC"

    val providerAuthority: String
        get() = "$appId.provider"

    val permissionIpc: String
        get() = "$appId.permission.IPC"

    val permissionPlugin: String
        get() = "$appId.permission.PLUGIN"

    val settingsRouteExtra: String
        get() = "$appId.EXTRA_SETTINGS_ROUTE"

    val pluginPackagePrefix: String
        get() = "$appId.plugin."

    val permissionTestInputMethod: String
        get() = "android.permission.READ_INPUT_STATE"

    const val DATA_DESCRIPTOR_NAME: String = "descriptor.json"

    val dataDescriptorName: String
        get() = DATA_DESCRIPTOR_NAME

    val isInitialized: Boolean
        get() = initialized

    private val shutdownReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_SHUTDOWN) return
            Timber.d("Device shutting down, trying to save fcitx state...")
            val fcitx = FcitxDaemon.getFirstConnectionOrNull()
                ?: return Timber.d("No active fcitx connection, skipping")
            fcitx.runImmediately { save() }
        }
    }

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_USER_UNLOCKED) return
            if (!isDirectBootMode) return
            Timber.d("Device unlocked, switching runtime env to credential storage")
            isDirectBootMode = false
            directBootAwareContext = appContext
            AppPrefs.getInstance().syncToDeviceEncryptedStorage()
            ThemeManager.syncToDeviceEncryptedStorage()
        }
    }

    private val restartFcitxInstanceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != actionRestartFcitxInstance) return
            if (FcitxDaemon.getFirstConnectionOrNull() != null) {
                Timber.i("Received broadcast '${intent.action}', restart fcitx instance")
                FcitxDaemon.restartFcitx()
            } else {
                Timber.i("Received broadcast '${intent.action}', but no fcitx instance")
            }
        }
    }

    private val configCallbacks = object : ComponentCallbacks {
        override fun onConfigurationChanged(newConfig: Configuration) {
            ThemeManager.onSystemPlatteChange(newConfig)
            Locales.onLocaleChange(newConfig)
        }

        override fun onLowMemory() {
            // no-op
        }
    }

    fun init(context: Context) {
        synchronized(initLock) {
            if (initialized) return
            appContext = context.applicationContext
            hostConfigBacking = FcitxHostConfig.from(appContext)
            isDirectBootMode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                !appContext.userManager.isUserUnlocked
            directBootAwareContext = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isDirectBootMode) {
                appContext.createDeviceProtectedStorageContext()
            } else {
                appContext
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isDirectBootMode) {
                appContext.registerReceiver(unlockReceiver, IntentFilter(Intent.ACTION_USER_UNLOCKED))
            }

            val sharedPrefs = PreferenceManager.getDefaultSharedPreferences(directBootAwareContext)
            Timber.setupForest(verbose = sharedPrefs.getBoolean("verbose_log", false))
            AppPrefs.init(sharedPrefs)
            AppPrefs.getInstance().internal.pid.apply {
                val currentPid = Process.myPid()
                lastPid = getValue()
                setValue(currentPid)
            }
            ClipboardManager.init(directBootAwareContext)
            ThemeManager.init(appContext.resources.configuration)
            Locales.onLocaleChange(appContext.resources.configuration)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && !isDirectBootMode) {
                AppPrefs.getInstance().syncToDeviceEncryptedStorage()
                ThemeManager.syncToDeviceEncryptedStorage()
            }
            appContext.registerReceiver(shutdownReceiver, IntentFilter(Intent.ACTION_SHUTDOWN))
            appContext.registerComponentCallbacks(configCallbacks)
            ContextCompat.registerReceiver(
                appContext,
                restartFcitxInstanceReceiver,
                IntentFilter(actionRestartFcitxInstance),
                permissionTestInputMethod,
                null,
                ContextCompat.RECEIVER_EXPORTED
            )
            initialized = true
            Timber.d("FcitxRuntimeEnv initialized: appId=$appId isDirectBootMode=$isDirectBootMode")
        }
    }

    fun getLastPid() = lastPid
}
