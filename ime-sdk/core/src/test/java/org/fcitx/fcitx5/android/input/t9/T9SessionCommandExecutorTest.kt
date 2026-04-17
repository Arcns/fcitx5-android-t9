/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.t9

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class T9SessionCommandExecutorTest {

    @Test
    fun doesNotNormalizeDelimiterWhenCommitPreviewTailIsAscii() {
        val result = leakedTailDelimiterNormalization(
            sessionInput = "di'zhen'zai",
            commitPreview = "\\xE5\\x9C\\xB0\\xE9\\x9C\\x87\\xE2\\x80\\x98zai",
            currentCaret = "di'zhen'zai".length
        )

        assertNull(result)
    }

    @Test
    fun normalizesDelimiterOnlyWhenCommitPreviewTailIsEscapedNonAscii() {
        val sessionInput = "adgjgmg'chongqing'gtmagd"
        val result = leakedTailDelimiterNormalization(
            sessionInput = sessionInput,
            commitPreview = "\\xE5\\x8C\\x97\\xE4\\xBA\\xAC\\xE9\\x87\\x8D\\xE5\\xBA\\x86\\xE2\\x80\\x98\\xE7\\x81\\xAB\\xE8\\xBD\\xA6",
            currentCaret = sessionInput.length
        )

        assertEquals("adgjgmg'chongqinggtmagd", result?.input)
        assertEquals(sessionInput.length - 1, result?.caret)
    }

    @Test
    fun doesNotNormalizeDelimiterWhenSessionTailContainsDigits() {
        val sessionInput = "adgjgmg'chongqing'gtm4gd"
        val result = leakedTailDelimiterNormalization(
            sessionInput = sessionInput,
            commitPreview = "\\xE5\\x8C\\x97\\xE4\\xBA\\xAC\\xE9\\x87\\x8D\\xE5\\xBA\\x86\\xE2\\x80\\x98\\xE7\\x81\\xAB\\xE8\\xBD\\xA6",
            currentCaret = sessionInput.length
        )

        assertNull(result)
    }
}
