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

private const val TEN_POWER_TWENTY: String = "100000000000000000000"
private const val FIVE_POWER_THIRTY: String = "931322574615478515625"
private const val TWO_POWER_HUNDRED: String = "1267650600228229401496703205376"
private const val LONG_DIGITS: String = "123456789012345678901234567890123456789"
private const val SHIFT: Int = 100
private const val FIVES: Int = 30
private const val TEN: Long = 10L
private const val TWENTY: Int = 20

class BigNaturalTest : FunSpec({
    context("a natural number of any size") {
        test("reads and writes its decimal digits") {
            BigNatural.ofDigits(LONG_DIGITS).toDecimalDigits() shouldBe LONG_DIGITS
            BigNatural.ofDigits("0").toDecimalDigits() shouldBe "0"
            BigNatural.of(Long.MAX_VALUE).toDecimalDigits() shouldBe Long.MAX_VALUE.toString()
        }

        test("multiplies, shifts and raises by powers of five") {
            val one = BigNatural.of(1L)
            val fivePower = one.timesPowerOfFive(FIVES)
            val twoPower = one.shiftedLeft(SHIFT)
            val ten = one.timesPlus(TEN, addend = 0L)
            val fivesOfTen = one.timesPowerOfFive(TWENTY)
            val tenPower = fivesOfTen.shiftedLeft(TWENTY)

            fivePower.toDecimalDigits() shouldBe FIVE_POWER_THIRTY
            twoPower.toDecimalDigits() shouldBe TWO_POWER_HUNDRED
            ten.toDecimalDigits() shouldBe "10"
            tenPower.toDecimalDigits() shouldBe TEN_POWER_TWENTY
        }

        test("compares by value") {
            val small = BigNatural.ofDigits(LONG_DIGITS)
            val large = small.timesPlus(TEN, addend = 1L)

            (small < large) shouldBe true
            (large > small) shouldBe true
            small.compareTo(BigNatural.ofDigits(LONG_DIGITS)) shouldBe 0
            val huge = BigNatural.of(1L).shiftedLeft(SHIFT)
            huge.compareTo(BigNatural.of(Long.MAX_VALUE)) shouldBe 1
        }
    }
})
