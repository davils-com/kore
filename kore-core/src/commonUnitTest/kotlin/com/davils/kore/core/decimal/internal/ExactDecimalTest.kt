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

package com.davils.kore.core.decimal.internal

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val TENTH_DIGITS: String = "1000000000000000055511151231257827021181583404541015625"
private const val SMALLEST_DIGITS: Int = 751
private const val SMALLEST_EXPONENT: Int = -324
private const val LARGEST_DIGITS: Int = 309
private const val LARGEST_EXPONENT: Int = 308

class ExactDecimalTest : FunSpec({
    context("of") {
        test("writes every digit of a double, without trailing zeros") {
            val tenth = ExactDecimal.of(0.1)
            val hundred = ExactDecimal.of(100.0)
            val oneAndAHalf = ExactDecimal.of(1.5)

            tenth.digits shouldBe TENTH_DIGITS
            tenth.exponent shouldBe -1
            hundred.digits shouldBe "1"
            hundred.exponent shouldBe 2
            oneAndAHalf.digits shouldBe "15"
            oneAndAHalf.exponent shouldBe 0
        }

        test("writes the smallest and the largest double in full") {
            val smallest = ExactDecimal.of(Double.MIN_VALUE)
            val largest = ExactDecimal.of(Double.MAX_VALUE)

            smallest.digits.length shouldBe SMALLEST_DIGITS
            smallest.exponent shouldBe SMALLEST_EXPONENT
            largest.digits.length shouldBe LARGEST_DIGITS
            largest.exponent shouldBe LARGEST_EXPONENT
        }

        test("writes zero as a single digit") {
            val zero = ExactDecimal.of(0.0)

            zero.digits shouldBe "0"
            zero.exponent shouldBe 0
        }
    }
})
