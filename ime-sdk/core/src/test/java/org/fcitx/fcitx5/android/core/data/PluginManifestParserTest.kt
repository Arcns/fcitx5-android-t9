/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginManifestParserTest {

    @Test
    fun acceptsPluginApi02Manifest() {
        val result = parsePluginManifestXml(
            """
            <plugin>
                <apiVersion>0.2</apiVersion>
                <description>Modern plugin</description>
            </plugin>
            """.trimIndent()
        )

        assertTrue(result is PluginManifestParseResult.Accepted)
        assertEquals(
            "0.2",
            (result as PluginManifestParseResult.Accepted).manifest.apiVersion
        )
    }

    @Test
    fun rejectsPluginApi01Manifest() {
        val result = parsePluginManifestXml(
            """
            <plugin>
                <apiVersion>0.1</apiVersion>
                <description>Legacy plugin</description>
            </plugin>
            """.trimIndent()
        )

        assertTrue(result is PluginManifestParseResult.Rejected)
        assertEquals(
            PluginLoadFailed.PluginAPIIncompatible("0.1"),
            (result as PluginManifestParseResult.Rejected).reason
        )
    }
}
