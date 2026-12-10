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

private const val LIMB_BITS: Int = 32
private const val LIMB_MASK: Long = 0xFFFF_FFFFL
private const val DECIMAL_CHUNK: Long = 1_000_000_000L
private const val DECIMAL_CHUNK_DIGITS: Int = 9
private const val FIVE_TO_THE_THIRTEENTH: Long = 1_220_703_125L
private const val FIVES_PER_STEP: Int = 13
private const val FIVE: Long = 5L
private const val TEN: Long = 10L

internal class BigNatural private constructor(private val limbs: IntArray) : Comparable<BigNatural> {
    fun timesPlus(factor: Long, addend: Long): BigNatural {
        val product = IntArray(limbs.size + 1)
        var carry = addend
        limbs.forEachIndexed { index, limb ->
            val part = (limb.toLong() and LIMB_MASK) * factor + carry
            product[index] = part.toInt()
            carry = part ushr LIMB_BITS
        }
        product[limbs.size] = carry.toInt()
        return BigNatural(trimmed(product))
    }

    fun timesPowerOfFive(exponent: Int): BigNatural {
        var result = this
        repeat(exponent / FIVES_PER_STEP) { result = result.timesPlus(FIVE_TO_THE_THIRTEENTH, addend = 0L) }
        val rest = powerOf(FIVE, exponent % FIVES_PER_STEP)
        return result.timesPlus(rest, addend = 0L)
    }

    fun shiftedLeft(bits: Int): BigNatural {
        val limbShift = bits / LIMB_BITS
        val bitShift = bits % LIMB_BITS
        val shifted = IntArray(limbs.size + limbShift + 1)
        limbs.forEachIndexed { index, limb ->
            val moved = limb.toLong() and LIMB_MASK shl bitShift
            val target = index + limbShift
            shifted[target] = shifted[target] or moved.toInt()
            shifted[target + 1] = (moved ushr LIMB_BITS).toInt()
        }
        return BigNatural(trimmed(shifted))
    }

    override fun compareTo(other: BigNatural): Int {
        val bySize = limbs.size.compareTo(other.limbs.size)
        if (bySize != 0) return bySize
        val differing = limbs.indices.reversed().firstOrNull { index -> limbs[index] != other.limbs[index] }
        return differing?.let { index -> limbs[index].toUInt().compareTo(other.limbs[index].toUInt()) } ?: 0
    }

    fun toDecimalDigits(): String {
        val work = limbs.copyOf()
        var size = work.size
        val chunks = ArrayList<Int>()
        while (size > 0) {
            chunks.add(dividedByChunk(work, size))
            size = significantSize(work, size)
        }
        if (chunks.isEmpty()) return "0"
        val leading = chunks.last().toString()
        val following = chunks.dropLast(1).asReversed()
        return leading + following.joinToString(separator = "") { chunk -> chunkDigits(chunk) }
    }

    companion object {
        fun of(value: Long): BigNatural {
            val low = value.toInt()
            val high = (value ushr LIMB_BITS).toInt()
            return BigNatural(trimmed(intArrayOf(low, high)))
        }

        fun ofDigits(digits: String): BigNatural {
            var result = BigNatural(IntArray(0))
            digits.chunked(DECIMAL_CHUNK_DIGITS).forEach { chunk ->
                val scale = powerOf(TEN, chunk.length)
                result = result.timesPlus(scale, addend = chunk.toLong())
            }
            return result
        }
    }
}

private fun powerOf(base: Long, exponent: Int): Long {
    var result = 1L
    repeat(exponent) { result *= base }
    return result
}

private fun trimmed(limbs: IntArray): IntArray = limbs.copyOf(significantSize(limbs, limbs.size))

private fun significantSize(limbs: IntArray, size: Int): Int {
    var significant = size
    while (significant > 0 && limbs[significant - 1] == 0) significant -= 1
    return significant
}

private fun dividedByChunk(work: IntArray, size: Int): Int {
    var remainder = 0L
    for (index in size - 1 downTo 0) {
        val current = remainder shl LIMB_BITS or (work[index].toLong() and LIMB_MASK)
        work[index] = (current / DECIMAL_CHUNK).toInt()
        remainder = current % DECIMAL_CHUNK
    }
    return remainder.toInt()
}

private fun chunkDigits(chunk: Int): String = chunk.toString().padStart(DECIMAL_CHUNK_DIGITS, '0')
