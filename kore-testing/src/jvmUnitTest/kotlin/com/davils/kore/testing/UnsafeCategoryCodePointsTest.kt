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

package com.davils.kore.testing

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

private val everyCodePoint: IntRange = Character.MIN_CODE_POINT..Character.MAX_CODE_POINT

class UnsafeCategoryCodePointsTest : FunSpec({
    context("the unsafe code points that the native targets read") {
        test("hold exactly the code points whose category the JVM calls unsafe") {
            val ranges = codePointRanges(UNSAFE_CATEGORY_CODE_POINTS)
            val differing = everyCodePoint.filter { codePoint ->
                ranges.holdsCodePoint(codePoint) != hasUnsafeCategory(codePoint)
            }
            differing.shouldBeEmpty()
        }
    }

    context("the ranges of code points") {
        test("hold the first and the last code point of a range and a range of its own, and nothing beside them") {
            val ranges = codePointRanges("0041-005A 0061")
            ranges.holdsCodePoint('A'.code) shouldBe true
            ranges.holdsCodePoint('Z'.code) shouldBe true
            ranges.holdsCodePoint('a'.code) shouldBe true
            ranges.holdsCodePoint('@'.code) shouldBe false
            ranges.holdsCodePoint('b'.code) shouldBe false
        }
    }
})
