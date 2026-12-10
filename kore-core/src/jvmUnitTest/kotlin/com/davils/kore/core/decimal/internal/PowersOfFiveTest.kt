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
import java.math.BigInteger

private const val SMALLEST_POWER: Int = -342
private const val LARGEST_POWER: Int = 308
private const val SAFE_SMALLEST_POWER: Int = -27
private const val WORD_BITS: Int = 64
private const val TABLE_BITS: Int = 128
private const val HEX_RADIX: Int = 16
private const val HEX_DIGITS: Int = 32

private val five: BigInteger = BigInteger.valueOf(5L)
private val lowestTableValue: BigInteger = BigInteger.ONE.shiftLeft(TABLE_BITS - 1)
private val tableLimit: BigInteger = BigInteger.ONE.shiftLeft(TABLE_BITS)

private fun entryOf(power: Int): BigInteger {
    if (power >= 0) return normalized(five.pow(power))
    val divisor = five.pow(-power)
    val bits = divisor.subtract(BigInteger.ONE).bitLength()
    val unsafeShift = 2 * bits + 2 * WORD_BITS
    val shift = (bits + TABLE_BITS - 1).takeIf { power >= SAFE_SMALLEST_POWER } ?: unsafeShift
    val quotient = BigInteger.ONE.shiftLeft(shift).divide(divisor)
    return truncated(quotient.add(BigInteger.ONE))
}

private fun normalized(value: BigInteger): BigInteger {
    var result = value
    while (result < lowestTableValue) result = result.shiftLeft(1)
    return truncated(result)
}

private fun truncated(value: BigInteger): BigInteger {
    var result = value
    while (result >= tableLimit) result = result.shiftRight(1)
    return result
}

private fun hexOf(entry: BigInteger): String {
    val hex = entry.toString(HEX_RADIX).uppercase()
    return hex.padStart(HEX_DIGITS, '0')
}

class PowersOfFiveTest : FunSpec({
    test("holds the 128 bit powers of five that Eisel-Lemire needs, from 5^-342 to 5^308") {
        val written = POWERS_OF_FIVE.split(' ')
        val expected = (SMALLEST_POWER..LARGEST_POWER).map { power -> hexOf(entryOf(power)) }

        written shouldBe expected
    }
})
