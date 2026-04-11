/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core

object RimeInputMethodEntries {

    const val Rime = "rime"
    const val RimeT9 = "rime-t9"
    const val T9Schema = "t9"

    data class SettingsEntries(
        val available: List<InputMethodEntry>,
        val enabled: List<InputMethodEntry>
    )

    data class SwitcherEntries(
        val enabled: List<InputMethodEntry>,
        val currentUniqueName: String
    )

    data class CollapsedSelection(
        val engineEnabledIme: List<String>,
        val rimeEnabled: Boolean,
        val rimeT9Enabled: Boolean
    )

    data class ActivationPlan(
        val targetImeUniqueName: String,
        val targetSchemaId: String?,
        val rememberedNonT9SchemaId: String
    )

    fun isSynthetic(entry: InputMethodEntry) = entry.uniqueName == RimeT9

    fun configTargetUniqueName(entry: InputMethodEntry) =
        if (isSynthetic(entry)) Rime else entry.uniqueName

    fun expandForSettings(
        available: List<InputMethodEntry>,
        enabled: List<InputMethodEntry>,
        rimeEnabled: Boolean,
        t9Enabled: Boolean,
        t9Available: Boolean,
        t9DisplayName: String = "Rime T9"
    ): SettingsEntries {
        val rime = available.firstOrNull { it.uniqueName == Rime }
            ?: return SettingsEntries(available = available, enabled = enabled)
        if (!t9Available) {
            return SettingsEntries(
                available = available,
                enabled = enabled.filterNot { it.uniqueName == RimeT9 }
            )
        }
        val t9Entry = syntheticT9Entry(rime, t9DisplayName)
        val expandedAvailable = available + t9Entry
        val nonRimeEnabled = enabled.filterNot { it.uniqueName == Rime }
        val expandedEnabled = buildList {
            addAll(nonRimeEnabled)
            if (rimeEnabled) add(rime)
            if (t9Enabled) add(t9Entry)
        }
        return SettingsEntries(expandedAvailable, expandedEnabled)
    }

    fun collapseFromSettings(selected: List<InputMethodEntry>): CollapsedSelection {
        val rimeEnabled = selected.any { it.uniqueName == Rime }
        val rimeT9Enabled = selected.any { it.uniqueName == RimeT9 }
        val engineEnabledIme = buildList {
            addAll(
                selected.map { it.uniqueName }.filterNot {
                    it == Rime || it == RimeT9
                }
            )
            if (rimeEnabled || rimeT9Enabled) {
                add(Rime)
            }
        }
        return CollapsedSelection(engineEnabledIme, rimeEnabled, rimeT9Enabled)
    }

    fun expandForSwitcher(
        enabled: List<InputMethodEntry>,
        current: InputMethodEntry,
        currentSchemaId: String,
        rimeEnabled: Boolean,
        t9Enabled: Boolean,
        t9Available: Boolean,
        t9DisplayName: String = "Rime T9"
    ): SwitcherEntries {
        val rime = enabled.firstOrNull { it.uniqueName == Rime }
            ?: return SwitcherEntries(enabled = enabled, currentUniqueName = current.uniqueName)
        if (!t9Available) {
            return SwitcherEntries(enabled = enabled.filterNot { it.uniqueName == RimeT9 }, current.uniqueName)
        }
        val t9Entry = syntheticT9Entry(rime, t9DisplayName)
        val expandedEnabled = buildList {
            addAll(enabled.filterNot { it.uniqueName == Rime })
            if (rimeEnabled) add(rime)
            if (t9Enabled) add(t9Entry)
        }
        val currentUniqueName = when {
            current.uniqueName != Rime -> current.uniqueName
            currentSchemaId == T9Schema && t9Enabled -> RimeT9
            else -> Rime
        }
        return SwitcherEntries(expandedEnabled, currentUniqueName)
    }

    fun nextEntry(
        enabled: List<InputMethodEntry>,
        currentUniqueName: String,
        forward: Boolean = true
    ): InputMethodEntry? {
        if (enabled.isEmpty()) return null
        val currentIndex = enabled.indexOfFirst { it.uniqueName == currentUniqueName }
        if (currentIndex < 0) return enabled.first()
        val delta = if (forward) 1 else -1
        val targetIndex = (currentIndex + delta + enabled.size) % enabled.size
        return enabled[targetIndex]
    }

    fun planActivation(
        targetUniqueName: String,
        currentImeUniqueName: String,
        currentSchemaId: String,
        rememberedNonT9SchemaId: String,
        defaultNonT9SchemaId: String
    ): ActivationPlan {
        val remembered = when {
            currentImeUniqueName == Rime &&
                currentSchemaId.isNotBlank() &&
                currentSchemaId != T9Schema -> currentSchemaId
            else -> rememberedNonT9SchemaId
        }
        val restoreSchema = remembered.takeIf { it.isNotBlank() }
            ?: defaultNonT9SchemaId.takeIf { it.isNotBlank() && it != T9Schema }
        return when (targetUniqueName) {
            RimeT9 -> ActivationPlan(
                targetImeUniqueName = Rime,
                targetSchemaId = T9Schema,
                rememberedNonT9SchemaId = remembered
            )
            Rime -> ActivationPlan(
                targetImeUniqueName = Rime,
                targetSchemaId = restoreSchema,
                rememberedNonT9SchemaId = remembered
            )
            else -> ActivationPlan(
                targetImeUniqueName = targetUniqueName,
                targetSchemaId = null,
                rememberedNonT9SchemaId = remembered
            )
        }
    }

    fun defaultT9DisplayName(baseDisplayName: String): String {
        val stem = baseDisplayName.removeSuffix("输入法").trim()
        return if (stem.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN }) {
            "${stem}九宫格"
        } else {
            "$stem T9"
        }
    }

    private fun syntheticT9Entry(base: InputMethodEntry, displayName: String) =
        base.copy(
            uniqueName = RimeT9,
            name = displayName,
            nativeName = displayName,
            subMode = InputMethodSubMode()
        )
}
