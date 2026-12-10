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

private const val STEP_DOWN: Long = -1L

internal fun correctedBits(approximate: Long, digits: String, exponent: Int): Long {
    val exact = BigNatural.ofDigits(digits)
    val start = approximate.coerceIn(minimumValue = 0L, maximumValue = INFINITY_BITS)
    return settledBits(exact, exponent, start)
}

private tailrec fun settledBits(exact: BigNatural, exponent: Int, bits: Long): Long {
    val step = stepOf(exact, exponent, bits)
    if (step == 0L) return bits
    return settledBits(exact, exponent, bits + step)
}

private fun stepOf(exact: BigNatural, exponent: Int, bits: Long): Long {
    if (bits < INFINITY_BITS && roundsUp(exact, exponent, bits)) return 1L
    return STEP_DOWN.takeIf { bits > 0L && roundsDown(exact, exponent, bits) } ?: 0L
}

private fun roundsUp(exact: BigNatural, exponent: Int, bits: Long): Boolean {
    val comparison = comparedWithMidpointAbove(exact, exponent, bits)
    val isTieToEven = comparison == 0 && isOdd(bits)
    return comparison > 0 || isTieToEven
}

private fun roundsDown(exact: BigNatural, exponent: Int, bits: Long): Boolean {
    val comparison = comparedWithMidpointAbove(exact, exponent, bits - 1L)
    val isTieToEven = comparison == 0 && isOdd(bits)
    return comparison < 0 || isTieToEven
}

private fun isOdd(bits: Long): Boolean = bits and 1L == 1L

private fun comparedWithMidpointAbove(exact: BigNatural, exponent: Int, bits: Long): Int {
    val midpoint = BigNatural.of(2L * significandOf(bits) + 1L)
    val midpointPower = binaryExponentOf(bits) - 1
    val left = exact.timesPowerOfFive(exponent.coerceAtLeast(0))
    val right = midpoint.timesPowerOfFive((-exponent).coerceAtLeast(0))
    val shift = exponent - midpointPower
    val shiftedLeft = left.shiftedLeft(shift.coerceAtLeast(0))
    val shiftedRight = right.shiftedLeft((-shift).coerceAtLeast(0))
    return shiftedLeft.compareTo(shiftedRight)
}
