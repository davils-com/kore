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

@file:OptIn(DavilsInternal::class)

package com.davils.kore.core.text

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.internal.normalization.NormalizationData
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll
import java.text.Normalizer

private const val MAX_CODE_POINTS: Int = 10
private const val FIRST_SURROGATE: Int = 0xD800
private const val LAST_SURROGATE: Int = 0xDFFF
private const val LOWEST_CLASS: String = "\u0334"
private const val HIGHEST_CLASS: String = "\u0345"

private val data: NormalizationData = NormalizationData()

private val surrogates: IntRange = FIRST_SURROGATE..LAST_SURROGATE

private val everyCodePoint: List<Int> =
    (Character.MIN_CODE_POINT..Character.MAX_CODE_POINT).filter { codePoint -> codePoint !in surrogates }

private val markHeavyCodePoints: Arb<Int> = Arb.int(0x0300..0x036F)

private fun textOf(codePoint: Int): String = Character.toString(codePoint)

private fun jdkComposed(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)

private fun jdkDecomposed(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)

private fun isJdkComposed(text: String): Boolean = Normalizer.isNormalized(text, Normalizer.Form.NFC)

private fun isReordered(codePoint: Int): Boolean = data.combiningClassOf(codePoint) > 0

class UnicodeNormalizationJdkTest : FunSpec({
    test("composes every code point as the JDK does") {
        val differing = everyCodePoint.filter { codePoint ->
            val text = textOf(codePoint)
            UnicodeNormalization.composed(text) != jdkComposed(text)
        }
        differing.shouldBeEmpty()
    }

    test("decomposes every code point as the JDK does") {
        val differing = everyCodePoint.filter { codePoint ->
            val text = textOf(codePoint)
            UnicodeNormalization.decomposed(text) != jdkDecomposed(text)
        }
        differing.shouldBeEmpty()
    }

    test("recomposes the decomposition of every code point as the JDK does") {
        val differing = everyCodePoint.filter { codePoint ->
            val decomposed = jdkDecomposed(textOf(codePoint))
            UnicodeNormalization.composed(decomposed) != jdkComposed(decomposed)
        }
        differing.shouldBeEmpty()
    }

    test("tells of every code point and its decomposition whether it is normalised as the JDK does") {
        val differing = everyCodePoint.filter { codePoint ->
            val text = textOf(codePoint)
            val decomposed = jdkDecomposed(text)
            val isComposedAlike = UnicodeNormalization.isComposed(text) == isJdkComposed(text)
            val isDecomposedAlike = UnicodeNormalization.isDecomposed(text) == (decomposed == text)
            val areBothAlike = isComposedAlike && isDecomposedAlike
            !areBothAlike || UnicodeNormalization.isComposed(decomposed) != isJdkComposed(decomposed)
        }
        differing.shouldBeEmpty()
    }

    test("orders every code point among marks of the lowest and the highest class as the JDK does") {
        val differing = everyCodePoint.filter { codePoint ->
            val text = HIGHEST_CLASS + textOf(codePoint) + LOWEST_CLASS
            UnicodeNormalization.decomposed(text) != jdkDecomposed(text)
        }
        differing.shouldBeEmpty()
    }

    test("gives every mark the combining class the JDK gives it") {
        val marks = everyCodePoint.filter { codePoint -> isReordered(codePoint) }
        val representatives = marks.distinctBy { mark -> data.combiningClassOf(mark) }
        val differing = marks.filter { mark ->
            representatives.any { other ->
                val text = textOf(mark) + textOf(other) + textOf(mark)
                UnicodeNormalization.decomposed(text) != jdkDecomposed(text)
            }
        }
        representatives.shouldNotBeEmpty()
        differing.shouldBeEmpty()
    }

    test("normalises sequences of letters and marks as the JDK does") {
        val letters = Arb.int(0x0041..0x024F)
        val codePoints = Arb.list(Arb.choice(letters, markHeavyCodePoints), 0..MAX_CODE_POINTS)
        checkAll(codePoints) { sequence ->
            val text = sequence.joinToString("") { codePoint -> textOf(codePoint) }
            UnicodeNormalization.composed(text) shouldBe jdkComposed(text)
            UnicodeNormalization.decomposed(text) shouldBe jdkDecomposed(text)
            UnicodeNormalization.isComposed(text) shouldBe isJdkComposed(text)
        }
    }
})
