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

package com.davils.kore.kheck.record

import com.davils.kore.core.ShortestDecimal
import com.davils.kore.core.annotation.DavilsInternal

private const val SMALLEST_PLAIN_EXPONENT: Int = -3
private const val LARGEST_PLAIN_EXPONENT: Int = 6
private const val ZERO: String = "0"

internal fun writtenDecimal(value: Double): String = specialTextOf(value) ?: finiteTextOf(value)

private fun specialTextOf(value: Double): String? {
    if (value.isNaN()) return "NaN"
    val infinite = "-Infinity".takeIf { value < 0.0 } ?: "Infinity"
    return infinite.takeIf { value.isInfinite() }
}

@OptIn(DavilsInternal::class)
private fun finiteTextOf(value: Double): String {
    val decimal = ShortestDecimal.of(value)
    val sign = "-".takeIf { decimal.isNegative }.orEmpty()
    if (decimal.exponent in SMALLEST_PLAIN_EXPONENT..LARGEST_PLAIN_EXPONENT) return sign + plainOf(decimal)
    return sign + scientificOf(decimal)
}

@OptIn(DavilsInternal::class)
private fun plainOf(decimal: ShortestDecimal): String {
    val digits = decimal.digits
    if (decimal.exponent < 0) return "0." + ZERO.repeat(-decimal.exponent - 1) + digits
    val wholeLength = decimal.exponent + 1
    val whole = digits.take(wholeLength).padEnd(wholeLength, '0')
    val fraction = digits.drop(wholeLength).ifEmpty { ZERO }
    return "$whole.$fraction"
}

@OptIn(DavilsInternal::class)
private fun scientificOf(decimal: ShortestDecimal): String {
    val fraction = decimal.digits.drop(1).ifEmpty { ZERO }
    return "${decimal.digits.first()}.${fraction}E${decimal.exponent}"
}
