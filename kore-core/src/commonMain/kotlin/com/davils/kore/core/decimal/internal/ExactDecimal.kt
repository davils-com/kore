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

internal class ExactDecimal private constructor(val digits: String, val exponent: Int) {
    companion object {
        fun of(magnitude: Double): ExactDecimal {
            val bits = magnitude.toRawBits()
            val binaryExponent = binaryExponentOf(bits)
            val scale = binaryExponent.coerceAtMost(0)
            val integer = BigNatural.of(significandOf(bits)).shiftedLeft(binaryExponent.coerceAtLeast(0))
            val scaled = integer.timesPowerOfFive(-scale)
            val written = scaled.toDecimalDigits()
            val significant = written.trimEnd('0')
            if (significant.isEmpty()) return ExactDecimal(digits = "0", exponent = 0)
            return ExactDecimal(digits = significant, exponent = written.length - 1 + scale)
        }
    }
}
