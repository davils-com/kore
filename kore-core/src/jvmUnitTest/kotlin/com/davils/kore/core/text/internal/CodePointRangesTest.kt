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

package com.davils.kore.core.text.internal

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

private val everyCodePoint: IntRange = Character.MIN_CODE_POINT..Character.MAX_CODE_POINT

class CodePointRangesTest : FunSpec({
    context("the escaped code points that the native targets read") {
        test("hold exactly the code points whose category the JVM escapes") {
            val ranges = codePointRanges(ESCAPED_CODE_POINTS)
            val differing = everyCodePoint.filter { codePoint ->
                ranges.holdsCodePoint(codePoint) != isEscapedCategory(codePoint)
            }
            differing.shouldBeEmpty()
        }
    }

    context("the combining marks that the native targets read") {
        test("hold exactly the code points the JVM reads as a combining mark") {
            val ranges = codePointRanges(COMBINING_MARKS)
            val differing = everyCodePoint.filter { codePoint ->
                ranges.holdsCodePoint(codePoint) != isCombiningMark(codePoint)
            }
            differing.shouldBeEmpty()
        }
    }

    context("a code point outside every range") {
        test("is held by none") {
            val ranges = codePointRanges("0041-005A 0061")
            ranges.holdsCodePoint('@'.code) shouldBe false
            ranges.holdsCodePoint('['.code) shouldBe false
            ranges.holdsCodePoint('b'.code) shouldBe false
            ranges.holdsCodePoint(-1) shouldBe false
        }

        test("is held when it is the first or last of a range or a range of its own") {
            val ranges = codePointRanges("0041-005A 0061")
            ranges.holdsCodePoint('A'.code) shouldBe true
            ranges.holdsCodePoint('Z'.code) shouldBe true
            ranges.holdsCodePoint('a'.code) shouldBe true
        }
    }
})
