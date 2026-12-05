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

import com.davils.kore.kheck.Limits

internal class Bounds {
    private var budget: Int = Limits.MAX_VALUES

    var omitted: Int = 0
        private set

    fun count(parts: Int) {
        val total = omitted.toLong() + parts.toLong()
        omitted = total.coerceAtMost(maximumValue = Int.MAX_VALUE.toLong()).toInt()
    }

    fun take(): Boolean {
        if (budget == 0) return false
        budget -= 1
        return true
    }

    fun bound(value: LogValue, level: Int): LogValue = when (value) {
        is LogValue.Items -> items(value, level)
        is LogValue.Entries -> entries(value, level)
        is LogValue.Text, is LogValue.Integer, is LogValue.Decimal, is LogValue.Bool -> value
        is LogValue.Timestamp, is LogValue.Elapsed, LogValue.Secret, LogValue.Null -> value
    }

    fun fields(source: Map<String, LogValue>): Map<String, LogValue> {
        val kept = LinkedHashMap<String, LogValue>()
        val iterator = source.entries.iterator()
        while (kept.size < Limits.MAX_FIELDS && iterator.hasNext()) {
            val entry = iterator.next()
            if (fits(entry.key)) kept[entry.key] = bound(entry.value, level = 1)
        }
        count(source.size - kept.size)
        return kept
    }

    fun markers(source: Set<LogMarker>): Set<LogMarker> {
        val kept = source.take(Limits.MAX_MARKERS)
        count(source.size - kept.size)
        return kept.toCollection(LinkedHashSet(kept.size))
    }

    private fun items(value: LogValue.Items, level: Int): LogValue {
        if (level > Limits.MAX_DEPTH) return cut()
        val source = value.values
        val limit = minOf(a = source.size, b = Limits.MAX_ITEMS)
        val kept = ArrayList<LogValue>(limit)
        while (kept.size < limit && take()) {
            kept += bound(source[kept.size], level + 1)
        }
        count(source.size - kept.size)
        return LogValue.Items(kept)
    }

    private fun entries(value: LogValue.Entries, level: Int): LogValue {
        if (level > Limits.MAX_DEPTH) return cut()
        val source = value.values
        val kept = LinkedHashMap<String, LogValue>()
        val iterator = source.entries.iterator()
        while (kept.size < Limits.MAX_FIELDS && iterator.hasNext() && take()) {
            val entry = iterator.next()
            if (fits(entry.key)) kept[entry.key] = bound(entry.value, level + 1)
        }
        count(source.size - kept.size)
        return LogValue.Entries(kept)
    }

    private fun cut(): LogValue {
        count(1)
        return LogValue.Null
    }

    companion object {
        fun fits(name: String): Boolean = name.length <= Limits.MAX_NAME_LENGTH
    }
}
