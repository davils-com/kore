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
import io.kotest.property.Arb
import io.kotest.property.arbitrary.filter
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll

private const val CASES: Int = 1_000
private const val HEX_RADIX: Int = 16
private const val HEX_DIGITS: Int = 16
private const val HALF: Double = 0.5
private const val SHIFTED: Double = 12_345.0

private val hardCases: List<Pair<String, String>> = listOf(
    "-5.227001688465112E17" to "c39d040423008832",
    "5.227001688465112E17" to "439d040423008832",
    "1E23" to "44b52d02c7e14af6",
    "-1E23" to "c4b52d02c7e14af6",
    "2E23" to "44c52d02c7e14af6",
    "5.06444609923463E16" to "43667d9bce694718",
    "2.4703282292062327e-324" to "0000000000000000",
    "2.4703282292062328e-324" to "0000000000000001",
    "4.9406564584124654e-324" to "0000000000000001",
    "2.2250738585072011e-308" to "000fffffffffffff",
    "2.2250738585072012e-308" to "0010000000000000",
    "1.7976931348623157e308" to "7fefffffffffffff",
    "1.7976931348623158e308" to "7fefffffffffffff",
    "9007199254740993" to "4340000000000000",
    "-9007199254740993" to "c340000000000000",
    "9007199254740995" to "4340000000000002",
    "0.1" to "3fb999999999999a",
    "0.30000000000000004" to "3fd3333333333334",
    "123456789012345678901234567890" to "45f8ee90ff6c373e",
    "7.620464301632361e307" to "7fdb213785af2966",
    "1e-323" to "0000000000000002",
    "0.0000000000000000000000000000000000000000000000000000000000001" to "3344919d5556eb52",
)

private val anyBits: Arb<Long> = Arb.long()

private val positiveBits: Arb<Long> = anyBits.map { bits -> bits and Long.MAX_VALUE }

private val magnitudeBits: Arb<Long> = positiveBits.filter { bits -> bits < INFINITY_BITS }

private fun hexOf(value: Double): String {
    val bits = value.toRawBits().toULong()
    return bits.toString(HEX_RADIX).padStart(HEX_DIGITS, '0')
}

private fun midpointAbove(bits: Long): Pair<String, Int> {
    val doubled = BigNatural.of(2L * significandOf(bits) + 1L)
    val power = binaryExponentOf(bits) - 1
    val scaled = doubled.shiftedLeft(power.coerceAtLeast(0)).timesPowerOfFive((-power).coerceAtLeast(0))
    return scaled.toDecimalDigits() to power.coerceAtMost(0)
}

private fun decremented(digits: String): String {
    val trailingZeros = digits.length - digits.trimEnd('0').length
    val kept = digits.dropLast(trailingZeros + 1)
    val lowered = digits[digits.length - trailingZeros - 1] - 1
    return (kept + lowered + "9".repeat(trailingZeros)).trimStart('0').ifEmpty { "0" }
}

private fun even(bits: Long): Long = bits + (bits and 1L)

class DecimalReadingTest : FunSpec({
    context("readDecimal") {
        test("rounds the hard cases to the nearest double, ties to even") {
            hardCases.forEach { (text, expected) -> hexOf(readDecimal(text)) shouldBe expected }
        }

        test("rounds the exact midpoint between two doubles to the even one") {
            checkAll(CASES, magnitudeBits) { bits ->
                val (digits, scale) = midpointAbove(bits)

                readDecimal("${digits}e$scale").toRawBits() shouldBe even(bits)
                readDecimal("-${digits}e$scale").toRawBits() shouldBe (even(bits) or Long.MIN_VALUE)
            }
        }

        test("rounds a value just beside the midpoint to the nearer double") {
            checkAll(CASES, magnitudeBits) { bits ->
                val (digits, scale) = midpointAbove(bits)

                readDecimal("${digits}1e${scale - 1}").toRawBits() shouldBe bits + 1L
                readDecimal("${decremented(digits)}9e${scale - 1}").toRawBits() shouldBe bits
            }
        }

        test("reads the exact expansion of any double as that double") {
            checkAll(CASES, magnitudeBits) { bits ->
                val value = Double.fromBits(bits)
                val exact = ExactDecimal.of(value)

                readDecimal("${exact.digits}e${exact.exponent - exact.digits.length + 1}") shouldBe value
            }
        }

        test("reads the signs, zeros and the edges of the range") {
            readDecimal("-0").toRawBits() shouldBe Long.MIN_VALUE
            readDecimal("0e999999999999") shouldBe 0.0
            readDecimal("1e999999999999") shouldBe Double.POSITIVE_INFINITY
            readDecimal("-1e999999999999") shouldBe Double.NEGATIVE_INFINITY
            readDecimal("1e-999999999999") shouldBe 0.0
            readDecimal(".5") shouldBe HALF
            readDecimal("1.") shouldBe 1.0
            readDecimal("000123.4500e+2") shouldBe SHIFTED
        }
    }
})
