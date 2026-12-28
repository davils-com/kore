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

import com.davils.kore.core.text.internal.textOf

private const val GROWTH_FACTOR: Int = 2

internal class CodePointBuffer(capacity: Int) {
    private var values: IntArray = IntArray(maxOf(a = 1, b = capacity))

    var size: Int = 0
        private set

    operator fun get(index: Int): Int = values[index]

    operator fun set(index: Int, codePoint: Int) {
        values[index] = codePoint
    }

    fun add(codePoint: Int) {
        val isFull = size == values.size
        if (isFull) values = values.copyOf(values.size * GROWTH_FACTOR)
        values[size] = codePoint
        size += 1
    }

    fun addAll(codePoints: IntArray) {
        codePoints.forEach { codePoint -> add(codePoint) }
    }

    fun truncate(length: Int) {
        size = length
    }

    fun sortStably(from: Int, until: Int, key: (Int) -> Int) {
        val section = values.slice(from until until)
        section.sortedBy(key).forEachIndexed { offset, codePoint -> values[from + offset] = codePoint }
    }

    fun toText(): String {
        val builder = StringBuilder(size)
        for (index in 0 until size) {
            builder.append(textOf(values[index]))
        }
        return builder.toString()
    }
}
