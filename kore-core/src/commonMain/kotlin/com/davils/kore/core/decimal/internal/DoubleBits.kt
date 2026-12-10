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

private const val MANTISSA_BITS: Int = 52
private const val EXPONENT_MASK: Long = 0x7FFL
private const val FRACTION_MASK: Long = (1L shl MANTISSA_BITS) - 1L
private const val SUBNORMAL_EXPONENT: Int = -1074
private const val EXPONENT_BIAS: Int = 1075

internal fun significandOf(bits: Long): Long {
    val fraction = bits and FRACTION_MASK
    if (biasedExponentOf(bits) == 0) return fraction
    return fraction or (1L shl MANTISSA_BITS)
}

internal fun binaryExponentOf(bits: Long): Int {
    val biased = biasedExponentOf(bits)
    if (biased == 0) return SUBNORMAL_EXPONENT
    return biased - EXPONENT_BIAS
}

private fun biasedExponentOf(bits: Long): Int = (bits ushr MANTISSA_BITS and EXPONENT_MASK).toInt()
