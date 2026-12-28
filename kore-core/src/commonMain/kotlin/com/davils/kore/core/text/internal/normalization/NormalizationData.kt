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

package com.davils.kore.core.text.internal.normalization

private const val HEX_RADIX: Int = 16
private const val ENTRY_SEPARATOR: Char = ' '
private const val CLASS_SEPARATOR: Char = ':'
private const val RANGE_SEPARATOR: Char = '-'
private const val MAPPING_SEPARATOR: Char = '>'
private const val PART_SEPARATOR: Char = '.'
private const val PAIR_SEPARATOR: Char = '+'
private const val PAIR_SHIFT: Int = 21
private const val PAIR_MASK: Long = 0x1FFFFF

internal class NormalizationData {
    private val runs: List<String> = COMBINING_CLASS_RUNS.split(ENTRY_SEPARATOR)
    private val classStarts: IntArray = IntArray(runs.size) { index -> startOf(runs[index]) }
    private val classEnds: IntArray = IntArray(runs.size) { index -> endOf(runs[index]) }
    private val classes: IntArray = IntArray(runs.size) { index -> classOf(runs[index]) }
    private val decompositions: Map<Int, IntArray> =
        CANONICAL_DECOMPOSITIONS.split(ENTRY_SEPARATOR).associate { entry -> decompositionIn(entry) }
    private val compositions: Map<Long, Int> =
        CANONICAL_COMPOSITIONS.split(ENTRY_SEPARATOR).associate { entry -> compositionIn(entry) }
    private val composites: Set<Int> = compositions.values.toSet()
    private val composingSeconds: Set<Int> =
        compositions.keys.mapTo(HashSet()) { pair -> (pair and PAIR_MASK).toInt() }

    fun combiningClassOf(codePoint: Int): Int {
        val index = runIndexOf(codePoint)
        if (codePoint !in classStarts[index]..classEnds[index]) return 0
        return classes[index]
    }

    fun decompositionOf(codePoint: Int): IntArray? = decompositions[codePoint]

    fun compositionOf(first: Int, second: Int): Int? =
        hangulCompositionOf(first, second) ?: compositions[pairOf(first, second)]

    fun isDecomposable(codePoint: Int): Boolean = codePoint in decompositions || isHangulSyllable(codePoint)

    fun isNeverComposed(codePoint: Int): Boolean = codePoint in decompositions && codePoint !in composites

    fun mayComposeWithPrevious(codePoint: Int): Boolean = codePoint in composingSeconds || isComposingJamo(codePoint)

    private fun runIndexOf(codePoint: Int): Int {
        var low = 0
        var high = classStarts.lastIndex
        while (low < high) {
            val middle = low + high + 1 ushr 1
            val isBelow = codePoint < classStarts[middle]
            if (isBelow) high = middle - 1
            if (!isBelow) low = middle
        }
        return low
    }
}

private fun startOf(run: String): Int {
    val range = run.substringBefore(CLASS_SEPARATOR)
    return codePointIn(range.substringBefore(RANGE_SEPARATOR))
}

private fun endOf(run: String): Int {
    val range = run.substringBefore(CLASS_SEPARATOR)
    return codePointIn(range.substringAfter(RANGE_SEPARATOR))
}

private fun classOf(run: String): Int = run.substringAfter(CLASS_SEPARATOR).toInt()

private fun decompositionIn(entry: String): Pair<Int, IntArray> {
    val parts = entry.substringAfter(MAPPING_SEPARATOR).split(PART_SEPARATOR)
    val codePoints = IntArray(parts.size) { index -> codePointIn(parts[index]) }
    return codePointIn(entry.substringBefore(MAPPING_SEPARATOR)) to codePoints
}

private fun compositionIn(entry: String): Pair<Long, Int> {
    val pair = entry.substringBefore(MAPPING_SEPARATOR)
    val first = codePointIn(pair.substringBefore(PAIR_SEPARATOR))
    val second = codePointIn(pair.substringAfter(PAIR_SEPARATOR))
    return pairOf(first, second) to codePointIn(entry.substringAfter(MAPPING_SEPARATOR))
}

private fun codePointIn(hex: String): Int = hex.toInt(HEX_RADIX)

private fun pairOf(first: Int, second: Int): Long = first.toLong() shl PAIR_SHIFT or second.toLong()
