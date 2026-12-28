/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.davils.kore.core.text

import com.davils.kore.core.Limits
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.internal.normalization.Composedness
import com.davils.kore.core.text.internal.normalization.NormalizationData
import com.davils.kore.core.text.internal.normalization.composeInPlace
import com.davils.kore.core.text.internal.normalization.composednessOf
import com.davils.kore.core.text.internal.normalization.decomposedCodePoints
import com.davils.kore.core.text.internal.normalization.isCanonicallyDecomposed

private const val FIRST_COMBINING: Char = '\u0300'
private const val FIRST_DECOMPOSABLE: Char = '\u00C0'

/**
 * The canonical normalisation forms of Unicode, NFC and NFD, with the same result on every target.
 *
 * Two texts that look the same may be written with different code points: `é` is one code point or an `e` followed by a
 * combining accent. A library that compares names, keys or paths brings both into one form first, usually with
 * [composed]. Kore carries the tables of the Unicode version of the JDK it is built on, because Kotlin/Native has no
 * normalisation of its own; a runtime of another Unicode version changes no result.
 *
 * Every function refuses a text of more than [Limits.MAX_NORMALIZED_TEXT_LENGTH] UTF-16 code units before it reads it,
 * and works in time close to the length of the text, however many combining marks an attacker strings together. The
 * result may be up to three times as long as the text. A lone surrogate passes through unchanged. Canonical forms keep
 * look-alikes apart: the Latin and the Cyrillic letter `a` stay different, and so do the ligature U+FB01 and the two
 * letters `fi`. Normalising neither escapes a text nor makes it safe to show; [SafeText] does that.
 *
 * The functions are pure and safe to call from any thread.
 *
 * Marked [DavilsInternal] for the libraries of Davils. The opt-in is a marker for the compiler, not an access
 * boundary: the package is exported, so any code on the class path can call it.
 *
 * @since 3.5.0
 */
@DavilsInternal
public object UnicodeNormalization {
    private val data: NormalizationData by lazy { NormalizationData() }

    /**
     * Returns [text] in normalisation form C: canonically decomposed, ordered and composed again.
     *
     * @param text the text to normalise.
     * @return the composed text, equal to [text] if that is composed already.
     * @throws IllegalArgumentException if [text] is longer than [Limits.MAX_NORMALIZED_TEXT_LENGTH]. The message never
     * repeats the text.
     * @since 3.5.0
     */
    public fun composed(text: String): String {
        requireBounded(text)
        if (text.isBelow(FIRST_COMBINING)) return text
        return when (composednessOf(text, data)) {
            Composedness.Composed -> text
            Composedness.Undecided, Composedness.NotComposed -> recomposed(text)
        }
    }

    /**
     * Returns [text] in normalisation form D: canonically decomposed, with its combining marks in canonical order.
     *
     * @param text the text to normalise.
     * @return the decomposed text, equal to [text] if that is decomposed already.
     * @throws IllegalArgumentException if [text] is longer than [Limits.MAX_NORMALIZED_TEXT_LENGTH]. The message never
     * repeats the text.
     * @since 3.5.0
     */
    public fun decomposed(text: String): String {
        if (isDecomposed(text)) return text
        return decomposedCodePoints(text, data).toText()
    }

    /**
     * Tells whether [text] is in normalisation form C already, so that [composed] returns an equal text.
     *
     * It reads the text once and allocates nothing, unless the text holds a code point that may compose with the one
     * before it, such as a combining accent; only then is the text composed and compared.
     *
     * @param text the text to check.
     * @return `true` if [text] is composed.
     * @throws IllegalArgumentException if [text] is longer than [Limits.MAX_NORMALIZED_TEXT_LENGTH]. The message never
     * repeats the text.
     * @since 3.5.0
     */
    public fun isComposed(text: String): Boolean {
        requireBounded(text)
        if (text.isBelow(FIRST_COMBINING)) return true
        return when (composednessOf(text, data)) {
            Composedness.Composed -> true
            Composedness.Undecided -> recomposed(text) == text
            Composedness.NotComposed -> false
        }
    }

    /**
     * Tells whether [text] is in normalisation form D already, so that [decomposed] returns an equal text.
     *
     * It reads the text once and never decomposes it.
     *
     * @param text the text to check.
     * @return `true` if [text] is decomposed.
     * @throws IllegalArgumentException if [text] is longer than [Limits.MAX_NORMALIZED_TEXT_LENGTH]. The message never
     * repeats the text.
     * @since 3.5.0
     */
    public fun isDecomposed(text: String): Boolean {
        requireBounded(text)
        return text.isBelow(FIRST_DECOMPOSABLE) || isCanonicallyDecomposed(text, data)
    }

    private fun recomposed(text: String): String {
        val codePoints = decomposedCodePoints(text, data)
        composeInPlace(codePoints, data)
        return codePoints.toText()
    }

    private fun requireBounded(text: String) {
        require(text.length <= Limits.MAX_NORMALIZED_TEXT_LENGTH) {
            "A text to normalise must be at most ${Limits.MAX_NORMALIZED_TEXT_LENGTH} characters long, " +
                "but was ${text.length}"
        }
    }

    private fun String.isBelow(limit: Char): Boolean = all { character -> character < limit }
}
