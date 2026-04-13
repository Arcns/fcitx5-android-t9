/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.t9

object T9ReadablePreview {

    fun render(
        state: T9UiState,
        livePreedit: String,
        highlightedComment: String = ""
    ): String {
        return render(
            livePreedit = livePreedit.ifBlank { state.preedit },
            highlightedComment = highlightedComment
        )
    }

    fun render(
        livePreedit: String,
        highlightedComment: String = ""
    ): String {
        val preview = if (highlightedComment.isBlank()) {
            livePreedit
        } else {
            livePreedit.t9PinyinToPinyin(highlightedComment)
        }
        return preview.replaceT9Pinyin()
    }

    private fun String.replaceT9Pinyin(): String = map(::digitPreviewChar).joinToString("")

    private fun String.t9PinyinToPinyin(comment: String, separator: String = "'"): String {
        if (comment.isBlank()) return replaceT9Pinyin()

        val commentList = comment
            .split(' ')
            .filter(String::isNotBlank)
        val t9CommentList = commentList.map { syllable ->
            T9PinyinResolver.toDigits(syllable).ifBlank { syllable }
        }

        val previewList = split(' ').map { it }.toMutableList()
        t9CommentList.forEachIndexed { index, t9Pinyin ->
            if (index >= previewList.size) return@forEachIndexed
            previewList[index] = if (previewList[index].length >= t9Pinyin.length) {
                previewList[index].replace(t9Pinyin, commentList[index])
            } else {
                commentList[index].take(previewList[index].length)
            }
        }
        return previewList.joinToString(separator)
    }

    private fun digitPreviewChar(char: Char): Char = when (char) {
        '2' -> 'a'
        '3' -> 'd'
        '4' -> 'g'
        '5' -> 'j'
        '6' -> 'm'
        '7' -> 'p'
        '8' -> 't'
        '9' -> 'w'
        else -> char
    }
}
