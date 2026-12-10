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

private const val MINUS: Char = '-'
private const val PLUS: Char = '+'
private const val POINT: Char = '.'
private const val EXPONENT_CAP: Long = 1_000_000_000L
private const val RADIX: Long = 10L

internal class DecimalText private constructor(
    val isNegative: Boolean,
    val digits: String,
    val exponent: Long,
) {
    companion object {
        fun of(text: String): DecimalText {
            val isNegative = text.startsWith(MINUS)
            val unsigned = text.removePrefix(MINUS.toString())
            val exponentAt = unsigned.indexOfFirst { character -> character == 'e' || character == 'E' }
            val mantissaEnd = exponentAt.takeIf { at -> at >= 0 } ?: unsigned.length
            val mantissa = unsigned.substring(startIndex = 0, endIndex = mantissaEnd)
            val fraction = mantissa.substringAfter(POINT, missingDelimiterValue = "")
            val all = mantissa.substringBefore(POINT) + fraction
            val unpadded = all.trimStart('0')
            val significant = unpadded.trimEnd('0')
            val trailingZeros = unpadded.length - significant.length
            val written = writtenExponentOf(unsigned.substring(mantissaEnd))
            val exponent = written - fraction.length + trailingZeros
            return DecimalText(isNegative = isNegative, digits = significant, exponent = exponent)
        }
    }
}

private fun writtenExponentOf(marker: String): Long {
    val signed = marker.drop(1)
    val isNegative = signed.startsWith(MINUS)
    val digits = signed.removePrefix(MINUS.toString()).removePrefix(PLUS.toString())
    val magnitude = digits.fold(initial = 0L) { value, digit ->
        minOf(a = value * RADIX + digit.digitToInt(), b = EXPONENT_CAP)
    }
    if (isNegative) return -magnitude
    return magnitude
}
