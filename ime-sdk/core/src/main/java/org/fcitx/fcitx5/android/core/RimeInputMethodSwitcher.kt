/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core

import java.io.File
import org.fcitx.fcitx5.android.core.data.DataManager
import org.fcitx.fcitx5.android.data.prefs.AppPrefs

object RimeInputMethodSwitcher {

    private val prefs
        get() = AppPrefs.getInstance().internal

    private fun rimeDataDir() = File(DataManager.dataDir, "usr/share/rime-data")

    private fun isT9Available() = File(rimeDataDir(), "t9.schema.yaml").isFile

    private fun defaultNonT9SchemaId(): String {
        val defaultYaml = File(rimeDataDir(), "default.yaml")
        if (!defaultYaml.isFile) return ""
        var inSchemaList = false
        var schemaListIndent = -1
        defaultYaml.useLines { lines ->
            lines.forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith('#')) return@forEach
                val indent = line.indexOfFirst { !it.isWhitespace() }.let { if (it >= 0) it else 0 }
                if (!inSchemaList) {
                    if (trimmed == "schema_list:") {
                        inSchemaList = true
                        schemaListIndent = indent
                    }
                    return@forEach
                }
                if (indent <= schemaListIndent && !trimmed.startsWith("- ")) return@forEach
                if (!trimmed.startsWith("- schema:")) return@forEach
                val schemaId = trimmed.substringAfter(':', "").trim()
                if (schemaId.isNotBlank() && schemaId != RimeInputMethodEntries.T9Schema) {
                    return schemaId
                }
            }
        }
        return ""
    }

    suspend fun resolveEntries(fcitx: FcitxAPI): RimeInputMethodEntries.SwitcherEntries {
        val enabled = fcitx.enabledIme().toList()
        val current = fcitx.currentIme()
        val currentSchemaId = if (current.uniqueName == RimeInputMethodEntries.Rime) {
            fcitx.currentSchema()
        } else {
            ""
        }
        val baseRime = enabled.firstOrNull { it.uniqueName == RimeInputMethodEntries.Rime }
            ?: fcitx.availableIme().firstOrNull { it.uniqueName == RimeInputMethodEntries.Rime }
        val t9DisplayName = baseRime
            ?.displayName
            ?.let(RimeInputMethodEntries::defaultT9DisplayName)
            ?: "Rime T9"
        return RimeInputMethodEntries.expandForSwitcher(
            enabled = enabled,
            current = current,
            currentSchemaId = currentSchemaId,
            rimeEnabled = prefs.rimeInputMethodEnabled.getValue(),
            t9Enabled = prefs.rimeT9InputMethodEnabled.getValue(),
            t9Available = isT9Available(),
            t9DisplayName = t9DisplayName
        )
    }

    suspend fun activateSelection(fcitx: FcitxAPI, uniqueName: String) {
        val currentIme = fcitx.currentIme()
        val currentSchemaId = if (currentIme.uniqueName == RimeInputMethodEntries.Rime) {
            fcitx.currentSchema()
        } else {
            ""
        }
        val plan = RimeInputMethodEntries.planActivation(
            targetUniqueName = uniqueName,
            currentImeUniqueName = currentIme.uniqueName,
            currentSchemaId = currentSchemaId,
            rememberedNonT9SchemaId = prefs.rimePreviousNonT9SchemaId.getValue(),
            defaultNonT9SchemaId = defaultNonT9SchemaId()
        )
        prefs.rimePreviousNonT9SchemaId.setValue(plan.rememberedNonT9SchemaId)
        if (currentIme.uniqueName != plan.targetImeUniqueName) {
            fcitx.activateIme(plan.targetImeUniqueName)
        } else if (plan.targetImeUniqueName == RimeInputMethodEntries.Rime) {
            fcitx.activateIme(plan.targetImeUniqueName)
        }
        plan.targetSchemaId?.let { targetSchemaId ->
            if (fcitx.currentSchema() != targetSchemaId) {
                fcitx.setSchema(targetSchemaId)
            }
        }
    }

    suspend fun enumerate(fcitx: FcitxAPI, forward: Boolean = true): Boolean {
        val state = resolveEntries(fcitx)
        val target = RimeInputMethodEntries.nextEntry(
            enabled = state.enabled,
            currentUniqueName = state.currentUniqueName,
            forward = forward
        ) ?: return false
        activateSelection(fcitx, target.uniqueName)
        return true
    }
}
