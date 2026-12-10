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

private const val LARGEST_DECIMAL_EXPONENT: Long = 308L
private const val SMALLEST_DECIMAL_EXPONENT: Long = -324L
private const val MOST_EXACT_DIGITS: Int = 19
private const val LARGEST_EXACT_POWER_OF_TEN: Int = 22
private const val LARGEST_EXACT_SIGNIFICAND: ULong = 1uL shl 53
private const val TEN: Double = 10.0

private val exactPowersOfTen: DoubleArray = exactPowersOfTen()

internal fun readDecimal(text: String): Double {
    val decimal = DecimalText.of(text)
    val magnitude = magnitudeOf(decimal.digits, decimal.exponent)
    if (decimal.isNegative) return -magnitude
    return magnitude
}

private fun magnitudeOf(digits: String, exponent: Long): Double =
    boundaryMagnitudeOf(digits, exponent) ?: computedMagnitudeOf(digits, exponent)

private fun boundaryMagnitudeOf(digits: String, exponent: Long): Double? {
    val count = digits.length
    if (digits.isEmpty() || exponent + count <= SMALLEST_DECIMAL_EXPONENT) return 0.0
    return Double.POSITIVE_INFINITY.takeIf { exponent + count - 1 > LARGEST_DECIMAL_EXPONENT }
}

private fun computedMagnitudeOf(digits: String, exponent: Long): Double {
    val leading = digits.take(MOST_EXACT_DIGITS)
    val significand = leading.toULong()
    val isTruncated = digits.length > leading.length
    val power = (exponent + digits.length - leading.length).toInt()
    return fastPathOf(significand, power, isTruncated) ?: approximatedMagnitudeOf(
        digits = digits,
        exponent = exponent.toInt(),
        power = power,
        significand = significand,
        isTruncated = isTruncated,
    )
}

private fun approximatedMagnitudeOf(
    digits: String,
    exponent: Int,
    power: Int,
    significand: ULong,
    isTruncated: Boolean,
): Double {
    val approximation = eiselLemire(power, significand)
    val isCertain = isSettled(
        approximation = approximation,
        power = power,
        significand = significand,
        isTruncated = isTruncated,
    )
    val bits = approximation.bits.takeIf { isCertain } ?: correctedBits(approximation.bits, digits, exponent)
    return Double.fromBits(bits)
}

private fun fastPathOf(significand: ULong, power: Int, isTruncated: Boolean): Double? {
    val isExact = !isTruncated && significand <= LARGEST_EXACT_SIGNIFICAND
    if (!isExact || power !in -LARGEST_EXACT_POWER_OF_TEN..LARGEST_EXACT_POWER_OF_TEN) return null
    return scaled(significand.toDouble(), power)
}

private fun scaled(value: Double, power: Int): Double {
    if (power < 0) return value / exactPowersOfTen[-power]
    return value * exactPowersOfTen[power]
}

private fun isSettled(approximation: Approximation, power: Int, significand: ULong, isTruncated: Boolean): Boolean =
    approximation.isCertain && (!isTruncated || isSameAbove(approximation, power, significand))

private fun isSameAbove(approximation: Approximation, power: Int, significand: ULong): Boolean =
    eiselLemire(power, significand + 1uL) == approximation.copy(isCertain = true)

private fun exactPowersOfTen(): DoubleArray {
    val powers = DoubleArray(LARGEST_EXACT_POWER_OF_TEN + 1)
    powers[0] = 1.0
    for (power in 1..LARGEST_EXACT_POWER_OF_TEN) powers[power] = powers[power - 1] * TEN
    return powers
}
