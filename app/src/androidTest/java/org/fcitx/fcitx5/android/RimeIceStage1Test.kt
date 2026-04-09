/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android

import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.fcitx.fcitx5.android.core.data.DataManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class RimeIceStage1Test {

    companion object {
        private const val RIME_PLUGIN_NAME = "rime"
        private const val RIME_PLUGIN_PACKAGE_PREFIX = "org.fcitx.fcitx5.android.plugin.rime"

        private fun defaultSchemaStartsWithRimeIce(content: String) =
            content.contains("schema_list:\n  - schema: rime_ice")

        private fun pluginPackageName(): String =
            DataManager.getLoadedPlugins()
                .firstOrNull {
                    it.name == RIME_PLUGIN_NAME || it.packageName.startsWith(RIME_PLUGIN_PACKAGE_PREFIX)
                }
                ?.packageName
                ?: error("Rime plugin is not loaded; install plugin.rime before running stage1 tests")

        private fun pluginAssets() = InstrumentationRegistry.getInstrumentation()
            .targetContext
            .createPackageContext(pluginPackageName(), 0)
            .assets

        @BeforeClass
        @JvmStatic
        fun setup() {
            FcitxTestEnvironment.setup()
        }
    }

    @Test
    fun freshDataSyncShipsStage1RimeResources() = runBlocking {
        FcitxTestEnvironment.restart(resetData = true)

        val plugin = pluginPackageName()
        assertTrue(plugin.startsWith(RIME_PLUGIN_PACKAGE_PREFIX))
        val assetNames = pluginAssets().list("usr/share/rime-data")!!.toSet()
        val assetDefault = pluginAssets().open("usr/share/rime-data/default.yaml")
            .bufferedReader()
            .use { it.readText() }
        val runtimeDir = File(DataManager.dataDir, "usr/share/rime-data")
        val runtimeDefault = runtimeDir.resolve("default.yaml").readText()

        assertNotNull(DataManager.getLoadedPlugins().firstOrNull { it.packageName == plugin })
        assertTrue(defaultSchemaStartsWithRimeIce(assetDefault))
        assertTrue(defaultSchemaStartsWithRimeIce(runtimeDefault))
        assertFalse(assetDefault.contains("schema: t9"))
        assertFalse(runtimeDefault.contains("schema: t9"))
        assertTrue(assetNames.contains("double_pinyin.schema.yaml"))
        assertFalse(assetNames.contains("t9.schema.yaml"))
        assertTrue(runtimeDir.resolve("double_pinyin.schema.yaml").isFile)
        assertFalse(runtimeDir.resolve("t9.schema.yaml").exists())
    }

    @Test
    fun readyBootstrapAppendsRimeOnRestart() = runBlocking {
        assertTrue(FcitxTestEnvironment.fcitx.availableIme().any { it.uniqueName == "rime" })
        FcitxTestEnvironment.fcitx.setEnabledIme(arrayOf("pinyin"))
        assertEquals(listOf("pinyin"), FcitxTestEnvironment.fcitx.enabledIme().map { it.uniqueName })

        FcitxTestEnvironment.restart()
        FcitxTestEnvironment.waitForEnabledIme("rime")

        assertEquals(
            listOf("pinyin", "rime"),
            FcitxTestEnvironment.fcitx.enabledIme().map { it.uniqueName }
        )
    }

    @Test
    fun rimeIceTranslatesNiHao() = runBlocking {
        FcitxTestEnvironment.restart(resetData = true)
        FcitxTestEnvironment.waitForEnabledIme("rime")
        FcitxTestEnvironment.useIme("rime")
        delay(300)
        FcitxTestEnvironment.sendString("nihao", intervalMs = 100)
        FcitxTestEnvironment.selectCandidateText("你好")
        val commitString = FcitxTestEnvironment.receiveFirstCommitString()?.data?.text

        assertEquals("你好", commitString)
        FcitxTestEnvironment.fcitx.reset()
    }
}
