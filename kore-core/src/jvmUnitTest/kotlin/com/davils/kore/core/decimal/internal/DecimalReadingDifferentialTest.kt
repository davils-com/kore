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

@file:OptIn(ExperimentalKotest::class)

package com.davils.kore.core.decimal.internal

import io.kotest.common.ExperimentalKotest
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.PropTestConfig
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.filter
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll
import java.math.BigDecimal
import kotlin.math.nextUp

private const val CASES: Int = 20_000
private const val SEED: Long = 324_997_113_989_394_910L
private const val LONGEST_RANDOM_DIGITS: Int = 40
private const val LONGEST_DIGITS: Int = 800
private const val SMALLEST_EXPONENT: Int = -360
private const val LARGEST_EXPONENT: Int = 330
private const val DIGITS: String = "0123456789"

private val config: PropTestConfig = PropTestConfig(seed = SEED)

private val anyBits: Arb<Long> = Arb.long()

private val magnitudes: Arb<Double> = anyBits.map { bits -> Double.fromBits(bits and Long.MAX_VALUE) }

private val finiteMagnitudes: Arb<Double> = magnitudes.filter(Double::isFinite)

private val randomDecimals: Arb<String> = arbitrary { random ->
    val length = 1 + random.random.nextInt(LONGEST_RANDOM_DIGITS)
    val picked = (1..length).map { DIGITS[random.random.nextInt(DIGITS.length)] }
    val digits = picked.joinToString(separator = "")
    val exponent = random.random.nextInt(from = SMALLEST_EXPONENT, until = LARGEST_EXPONENT)
    "${digits}e$exponent"
}

private val longDecimals: Arb<String> = Arb.int(1..LONGEST_DIGITS).map { length ->
    "0." + "7".repeat(length) + "1"
}

private fun exactOf(value: Double): BigDecimal = BigDecimal(value)

private fun midpointAbove(value: Double): BigDecimal {
    val next = value.nextUp()
    val upper = BigDecimal(Double.MAX_VALUE).add(BigDecimal(Math.ulp(Double.MAX_VALUE)))
    val above = upper.takeIf { next.isInfinite() } ?: exactOf(next)
    val sum = exactOf(value).add(above)
    return sum.divide(BigDecimal.valueOf(2L))
}

private fun shouldReadLikeTheJdk(text: String) {
    readDecimal(text).toRawBits() shouldBe text.toDouble().toRawBits()
}

class DecimalReadingDifferentialTest : FunSpec({
    test("reads the shortest text of any double as the JDK does") {
        checkAll(CASES, config, finiteMagnitudes) { value -> shouldReadLikeTheJdk(value.toString()) }
    }

    test("reads the exact expansion of any double as the JDK does") {
        checkAll(CASES, config, finiteMagnitudes) { value -> shouldReadLikeTheJdk(exactOf(value).toPlainString()) }
    }

    test("rounds the midpoint between two doubles to the even one, and its neighbours away from it") {
        checkAll(CASES, config, finiteMagnitudes) { value ->
            val midpoint = midpointAbove(value).toPlainString()
            shouldReadLikeTheJdk(midpoint)
            shouldReadLikeTheJdk("-$midpoint")
            shouldReadLikeTheJdk(midpoint.withNudge("1"))
            shouldReadLikeTheJdk(midpoint.withNudgeDown())
        }
    }

    test("reads random digits with any exponent as the JDK does") {
        checkAll(CASES, config, randomDecimals) { text -> shouldReadLikeTheJdk(text) }
    }

    test("reads long digit strings as the JDK does") {
        checkAll(LONGEST_DIGITS, config, longDecimals) { text -> shouldReadLikeTheJdk(text) }
    }

    test("reads the values at the edges of the double range as the JDK does") {
        val edges = listOf(
            "4.9406564584124654e-324", "2.4703282292062327e-324", "2.4703282292062328e-324",
            "2.2250738585072011e-308", "2.2250738585072012e-308", "2.2250738585072014e-308",
            "1.7976931348623157e308", "1.7976931348623158e308", "1.797693134862315807e308",
            "1.7976931348623159e308", "-5.227001688465112E17", "5.227001688465112E17", "9007199254740993",
            "9007199254740992.5", "1e23", "8.98846567431158e307", "0.1", "0", "-0", ".5", "1.", "1e-400",
            "1e400", "0.000000000000000000000000000000000000000000001e-300",
        )
        edges.forEach(::shouldReadLikeTheJdk)
    }
})

private fun String.withNudge(digit: String): String {
    val hasPoint = contains('.')
    if (hasPoint) return this + "000000000000000000000" + digit
    return "$this.000000000000000000000$digit"
}

private fun String.withNudgeDown(): String {
    val decreased = BigDecimal(this).subtract(BigDecimal("1e-1200"))
    return decreased.toPlainString()
}
