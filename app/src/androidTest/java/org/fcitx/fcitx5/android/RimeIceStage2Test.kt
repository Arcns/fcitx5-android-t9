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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class RimeIceStage2Test {

    companion object {
        private const val RIME_PLUGIN_NAME = "rime"
        private const val RIME_PLUGIN_PACKAGE_PREFIX = "org.fcitx.fcitx5.android.plugin.rime"
        private val T9_PREEDIT_REGEX = Regex("^[a-z' ]+$")

        private fun pluginPackageName(): String =
            DataManager.getLoadedPlugins()
                .firstOrNull {
                    it.name == RIME_PLUGIN_NAME || it.packageName.startsWith(RIME_PLUGIN_PACKAGE_PREFIX)
                }
                ?.packageName
                ?: error("Rime plugin is not loaded; install plugin.rime before running stage2 tests")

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
    fun freshDataSyncShipsT9LuaProcessor() = runBlocking {
        FcitxTestEnvironment.restart(resetData = true)

        val plugin = pluginPackageName()
        val assetNames = pluginAssets().list("usr/share/rime-data")!!.toSet()
        val assetLuaNames = pluginAssets().list("usr/share/rime-data/lua")!!.toSet()
        val assetDefault = pluginAssets().open("usr/share/rime-data/default.yaml")
            .bufferedReader()
            .use { it.readText() }
        val runtimeDir = FcitxTestEnvironment.runtimeRimeDataDir()

        assertNotNull(DataManager.getLoadedPlugins().firstOrNull { it.packageName == plugin })
        assertTrue(assetNames.contains("t9.schema.yaml"))
        assertTrue(assetLuaNames.contains("fcitx5_t9_processor.lua"))
        assertTrue(assetDefault.contains("schema: t9"))
        assertTrue(runtimeDir.resolve("t9.schema.yaml").isFile)
        assertTrue(runtimeDir.resolve("lua/fcitx5_t9_processor.lua").isFile)
    }

    @Test
    fun t9SchemaRunsLuaProcessorFromEngineProcessors() = runBlocking {
        FcitxTestEnvironment.restart(resetData = true)
        FcitxTestEnvironment.waitForEnabledIme("rime")
        FcitxTestEnvironment.useIme("rime")
        FcitxTestEnvironment.setRimeSchema("t9")

        delay(300)
        FcitxTestEnvironment.sendString("94126", intervalMs = 100)
        val preedit = FcitxTestEnvironment.waitForInputPanelPreedit { it.isNotEmpty() }
        assertNotEquals("94126", preedit)
        assertTrue(preedit.matches(T9_PREEDIT_REGEX))
        FcitxTestEnvironment.fcitx.reset()

        FcitxTestEnvironment.sendString("941126", intervalMs = 100)
        val segmentedPreedit = FcitxTestEnvironment.waitForInputPanelPreedit { "'" in it }
        assertTrue(segmentedPreedit.contains("'"))
        assertFalse(segmentedPreedit.contains("1"))
        FcitxTestEnvironment.fcitx.reset()

        withPatchedT9Schema(
            transform = { schema ->
                schema.replace("    - lua_processor@*fcitx5_t9_processor\n", "")
            }
        ) {
            FcitxTestEnvironment.sendString("94126", intervalMs = 100)
            val patchedPreedit = FcitxTestEnvironment.waitForInputPanelPreedit { it.isNotEmpty() }
            assertFalse(
                "Preedit should stop matching the stage2 Lua invariant without the lua processor: $patchedPreedit",
                patchedPreedit.matches(T9_PREEDIT_REGEX) && patchedPreedit != "94126"
            )
            FcitxTestEnvironment.fcitx.reset()
        }
    }

    @Test
    fun t9InlineCandidatesReusePagedStructuredEvent() = runBlocking {
        FcitxTestEnvironment.restart(resetData = true)
        FcitxTestEnvironment.waitForEnabledIme("rime")
        FcitxTestEnvironment.useIme("rime")
        FcitxTestEnvironment.setRimeSchema("t9")
        FcitxTestEnvironment.fcitx.setCandidatePagingMode(1)

        FcitxTestEnvironment.sendString("94126", intervalMs = 100)
        val paged = FcitxTestEnvironment.waitForPagedCandidate { it.candidates.isNotEmpty() }

        assertTrue(paged.candidates.isNotEmpty())
        assertTrue(paged.candidates[0].text.isNotBlank())
        assertNotNull(paged.candidates[0].comment)
        assertTrue(FcitxTestEnvironment.fcitx.select(0))
        val commit = FcitxTestEnvironment.receiveFirstCommitString()?.data?.text
        assertTrue(!commit.isNullOrBlank())
        FcitxTestEnvironment.fcitx.reset()
    }

    @Test
    fun t9KeyboardLifecycleRestoresPreviousSchema() = runBlocking {
        FcitxTestEnvironment.restart(resetData = true)
        FcitxTestEnvironment.waitForEnabledIme("rime")
        FcitxTestEnvironment.useIme("rime")

        val previousSchema = FcitxTestEnvironment.fcitx.currentSchema()
        assertTrue(previousSchema.isNotBlank())

        FcitxTestEnvironment.setRimeSchema("t9")
        assertTrue(FcitxTestEnvironment.fcitx.currentSchema() == "t9")

        FcitxTestEnvironment.setRimeSchema(previousSchema)
        assertTrue(FcitxTestEnvironment.fcitx.currentSchema() == previousSchema)
    }

    private suspend fun withPatchedT9Schema(
        transform: (String) -> String,
        block: suspend () -> Unit
    ) {
        val runtimeFile = File(FcitxTestEnvironment.runtimeRimeDataDir(), "t9.schema.yaml")
        val original = runtimeFile.readText()
        try {
            runtimeFile.writeText(transform(original))
            FcitxTestEnvironment.restart()
            FcitxTestEnvironment.waitForEnabledIme("rime")
            FcitxTestEnvironment.useIme("rime")
            FcitxTestEnvironment.setRimeSchema("t9")
            block()
        } finally {
            runtimeFile.writeText(original)
            FcitxTestEnvironment.restart()
            FcitxTestEnvironment.waitForEnabledIme("rime")
            FcitxTestEnvironment.useIme("rime")
            FcitxTestEnvironment.setRimeSchema("t9")
        }
    }
}
