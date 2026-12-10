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

internal const val SMALLEST_POWER_OF_TEN: Int = -342
internal const val LARGEST_POWER_OF_TEN: Int = 308
internal const val INFINITY_BITS: Long = 0x7FF0_0000_0000_0000L

private const val MANTISSA_BITS: Int = 52
private const val WORD_BITS: Int = 64
private const val PRECISION_SHIFT: Int = WORD_BITS - MANTISSA_BITS - 3
private const val MINIMUM_EXPONENT: Int = -1023
private const val INFINITE_POWER: Int = 0x7FF
private const val SAFE_SMALLEST_POWER: Int = -27
private const val SAFE_LARGEST_POWER: Int = 55
private const val SMALLEST_ROUND_TO_EVEN_POWER: Int = -4
private const val LARGEST_ROUND_TO_EVEN_POWER: Int = 23
private const val POWER_FACTOR: Int = 152_170 + 65_536
private const val POWER_SHIFT: Int = 16
private const val POWER_OFFSET: Int = 63
private const val HALF_WORD: Int = 32
private const val HALF_WORD_MASK: ULong = 0xFFFF_FFFFuL
private const val HEX_DIGITS_PER_WORD: Int = 16
private const val HEX_RADIX: Int = 16
private const val LOW_TWO_BITS: ULong = 3uL

private val powersOfFive: LongArray = decodedPowersOfFive()

internal fun eiselLemire(power: Int, significand: ULong): Approximation =
    boundaryOf(power, significand) ?: productApproximationOf(power, significand)

private fun boundaryOf(power: Int, significand: ULong): Approximation? {
    if (significand == 0uL || power < SMALLEST_POWER_OF_TEN) return Approximation(bits = 0L, isCertain = true)
    return Approximation(bits = INFINITY_BITS, isCertain = true).takeIf { power > LARGEST_POWER_OF_TEN }
}

private fun productApproximationOf(power: Int, significand: ULong): Approximation {
    val leadingZeros = significand.countLeadingZeroBits()
    val normalized = significand shl leadingZeros
    val (low, high) = productOf(power, normalized)
    val isSafe = low != ULong.MAX_VALUE || power in SAFE_SMALLEST_POWER..SAFE_LARGEST_POWER
    val upperBit = (high shr WORD_BITS - 1).toInt()
    val mantissa = high shr upperBit + PRECISION_SHIFT
    val binaryPower = binaryPowerOf(power) + upperBit - leadingZeros - MINIMUM_EXPONENT
    if (binaryPower <= 0) return subnormalOf(mantissa, binaryPower, isSafe)
    val isHalfway = low <= 1uL &&
        power in SMALLEST_ROUND_TO_EVEN_POWER..LARGEST_ROUND_TO_EVEN_POWER &&
        mantissa and LOW_TWO_BITS == 1uL &&
        mantissa shl upperBit + PRECISION_SHIFT == high
    val evened = mantissa and (1uL.takeIf { isHalfway } ?: 0uL).inv()
    return normalOf(evened, binaryPower, isSafe)
}

private fun subnormalOf(mantissa: ULong, binaryPower: Int, isSafe: Boolean): Approximation {
    val shift = -binaryPower + 1
    if (shift >= WORD_BITS) return Approximation(bits = 0L, isCertain = isSafe)
    val shifted = mantissa shr shift
    val rounded = shifted + (shifted and 1uL) shr 1
    val isNormal = rounded >= 1uL shl MANTISSA_BITS
    val exponentBits = (1L shl MANTISSA_BITS).takeIf { isNormal } ?: 0L
    return Approximation(bits = rounded.toLong() or exponentBits, isCertain = isSafe)
}

private fun normalOf(mantissa: ULong, binaryPower: Int, isSafe: Boolean): Approximation {
    val rounded = mantissa + (mantissa and 1uL) shr 1
    val isCarried = rounded >= 2uL shl MANTISSA_BITS
    val power = binaryPower + (1.takeIf { isCarried } ?: 0)
    val carriedFraction = 1uL shl MANTISSA_BITS
    val fraction = rounded.takeUnless { isCarried } ?: carriedFraction
    if (power >= INFINITE_POWER) return Approximation(bits = INFINITY_BITS, isCertain = isSafe)
    val fractionBits = (fraction and (1uL shl MANTISSA_BITS).inv()).toLong()
    return Approximation(bits = power.toLong() shl MANTISSA_BITS or fractionBits, isCertain = isSafe)
}

private fun binaryPowerOf(power: Int): Int = (power * POWER_FACTOR shr POWER_SHIFT) + POWER_OFFSET

private fun productOf(power: Int, significand: ULong): Pair<ULong, ULong> {
    val index = 2 * (power - SMALLEST_POWER_OF_TEN)
    val highFive = powersOfFive[index].toULong()
    val lowFive = powersOfFive[index + 1].toULong()
    val mask = ULong.MAX_VALUE shr MANTISSA_BITS + 3
    val firstLow = significand * highFive
    val firstHigh = multiplyHigh(left = significand, right = highFive)
    if (firstHigh and mask != mask) return Pair(first = firstLow, second = firstHigh)
    val secondHigh = multiplyHigh(left = significand, right = lowFive)
    val low = firstLow + secondHigh
    val carry = 1uL.takeIf { secondHigh > low } ?: 0uL
    return Pair(first = low, second = firstHigh + carry)
}

private fun multiplyHigh(left: ULong, right: ULong): ULong {
    val leftLow = left and HALF_WORD_MASK
    val leftHigh = left shr HALF_WORD
    val rightLow = right and HALF_WORD_MASK
    val rightHigh = right shr HALF_WORD
    val lowLow = leftLow * rightLow
    val highLow = leftHigh * rightLow
    val cross = (lowLow shr HALF_WORD) + (highLow and HALF_WORD_MASK) + leftLow * rightHigh
    return (highLow shr HALF_WORD) + (cross shr HALF_WORD) + leftHigh * rightHigh
}

private fun decodedPowersOfFive(): LongArray {
    val entries = POWERS_OF_FIVE.split(' ')
    val words = LongArray(entries.size * 2)
    entries.forEachIndexed { index, entry ->
        words[2 * index] = wordOf(entry.substring(startIndex = 0, endIndex = HEX_DIGITS_PER_WORD))
        words[2 * index + 1] = wordOf(entry.substring(HEX_DIGITS_PER_WORD))
    }
    return words
}

private fun wordOf(hex: String): Long = hex.toULong(HEX_RADIX).toLong()
