/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RimeBootstrapTest {

    @Test
    fun appendRimeWhenAvailableAndMissing() {
        val result = RimeBootstrap.planEnabledIme(
            availableIme = listOf("pinyin", "rime"),
            enabledIme = listOf("pinyin", "wbx")
        )

        assertTrue(result.changed)
        assertEquals(listOf("pinyin", "wbx", "rime"), result.enabledIme)
    }

    @Test
    fun keepOrderWhenRimeAlreadyEnabled() {
        val result = RimeBootstrap.planEnabledIme(
            availableIme = listOf("pinyin", "rime"),
            enabledIme = listOf("wbx", "rime", "pinyin")
        )

        assertFalse(result.changed)
        assertEquals(listOf("wbx", "rime", "pinyin"), result.enabledIme)
    }

    @Test
    fun ignoreMissingRime() {
        val result = RimeBootstrap.planEnabledIme(
            availableIme = listOf("pinyin", "wbx"),
            enabledIme = listOf("pinyin", "wbx")
        )

        assertFalse(result.changed)
        assertEquals(listOf("pinyin", "wbx"), result.enabledIme)
    }

    @Test
    fun remainIdempotentAcrossRepeatedApplications() {
        val first = RimeBootstrap.planEnabledIme(
            availableIme = listOf("pinyin", "rime"),
            enabledIme = listOf("pinyin")
        )
        val second = RimeBootstrap.planEnabledIme(
            availableIme = listOf("pinyin", "rime"),
            enabledIme = first.enabledIme
        )

        assertTrue(first.changed)
        assertFalse(second.changed)
        assertEquals(first.enabledIme, second.enabledIme)
    }
}
