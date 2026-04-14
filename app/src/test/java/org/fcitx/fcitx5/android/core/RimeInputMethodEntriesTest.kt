/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RimeInputMethodEntriesTest {

    private fun entry(uniqueName: String, displayName: String = uniqueName) =
        InputMethodEntry(
            uniqueName = uniqueName,
            name = displayName,
            icon = "",
            nativeName = uniqueName,
            label = "",
            languageCode = "",
            addon = uniqueName,
            isConfigurable = true
        )

    @Test
    fun settingsEntriesExposeSyntheticT9Entry() {
        val available = listOf(entry("pinyin", "Pinyin"), entry("rime", "Rime"))
        val enabled = listOf(entry("pinyin", "Pinyin"), entry("rime", "Rime"))

        val result = RimeInputMethodEntries.expandForSettings(
            available = available,
            enabled = enabled,
            rimeEnabled = true,
            t9Enabled = true,
            t9Available = true,
            t9DisplayName = "Rime T9"
        )

        assertEquals(listOf("pinyin", "rime", "rime-t9"), result.available.map { it.uniqueName })
        assertEquals(listOf("pinyin", "rime", "rime-t9"), result.enabled.map { it.uniqueName })
        assertEquals(RimeInputMethodEntries.RimeDisplayName, result.available[1].displayName)
        assertEquals(RimeInputMethodEntries.T9DisplayName, result.available.last().displayName)
    }

    @Test
    fun collapseKeepsNativeRimeWhenOnlyT9Selected() {
        val selected = listOf(
            entry("pinyin", "Pinyin"),
            entry("rime-t9", "Rime T9")
        )

        val result = RimeInputMethodEntries.collapseFromSettings(selected)

        assertEquals(listOf("pinyin", "rime"), result.engineEnabledIme)
        assertTrue(result.rimeT9Enabled)
        assertEquals(false, result.rimeEnabled)
    }

    @Test
    fun switcherEntriesExposeSyntheticT9AsCurrentEntry() {
        val enabled = listOf(entry("pinyin", "Pinyin"), entry("rime", "Rime"))

        val result = RimeInputMethodEntries.expandForSwitcher(
            enabled = enabled,
            current = entry("rime", "Rime"),
            currentSchemaId = "t9",
            rimeEnabled = true,
            t9Enabled = true,
            t9Available = true,
            t9DisplayName = "Rime T9"
        )

        assertEquals(listOf("pinyin", "rime", "rime-t9"), result.enabled.map { it.uniqueName })
        assertEquals(RimeInputMethodEntries.RimeDisplayName, result.enabled[1].displayName)
        assertEquals(RimeInputMethodEntries.T9DisplayName, result.enabled[2].displayName)
        assertEquals("rime-t9", result.currentUniqueName)
    }

    @Test
    fun nextEntryCyclesAcrossSyntheticT9() {
        val enabled = listOf(
            entry("pinyin", "Pinyin"),
            entry("rime", "Rime"),
            entry("rime-t9", "Rime T9")
        )

        val next = RimeInputMethodEntries.nextEntry(
            enabled = enabled,
            currentUniqueName = "rime",
            forward = true
        )

        assertEquals("rime-t9", next?.uniqueName)
    }

    @Test
    fun planActivationForT9RemembersPreviousNonT9Schema() {
        val result = RimeInputMethodEntries.planActivation(
            targetUniqueName = "rime-t9",
            currentImeUniqueName = "rime",
            currentSchemaId = "double_pinyin",
            rememberedNonT9SchemaId = "",
            defaultNonT9SchemaId = "rime_ice"
        )

        assertEquals("rime", result.targetImeUniqueName)
        assertEquals("t9", result.targetSchemaId)
        assertEquals("double_pinyin", result.rememberedNonT9SchemaId)
    }

    @Test
    fun planActivationForPlainRimeRestoresRememberedSchema() {
        val result = RimeInputMethodEntries.planActivation(
            targetUniqueName = "rime",
            currentImeUniqueName = "pinyin",
            currentSchemaId = "",
            rememberedNonT9SchemaId = "double_pinyin",
            defaultNonT9SchemaId = "rime_ice"
        )

        assertEquals("rime", result.targetImeUniqueName)
        assertEquals("double_pinyin", result.targetSchemaId)
    }
}
