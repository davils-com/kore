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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.kore.kheck.Limits

private const val CUT: String = "…"
private const val SEPARATOR: String = ", "

@OptIn(DavilsInternal::class)
internal class ShownText {
    private val text = StringBuilder()

    private var isFull: Boolean = false

    fun plain(part: String) {
        if (isFull) return
        val room = Limits.MAX_SHOWN_LENGTH - text.length
        if (part.length <= room) {
            text.append(part)
            return
        }
        if (room == 0) text.setLength(text.length - 1)
        val end = (room - 1).coerceAtLeast(minimumValue = 0)
        text.append(part, 0, end)
        if (text.last().isHighSurrogate()) text.setLength(text.length - 1)
        text.append(CUT)
        isFull = true
    }

    fun quoted(part: String) {
        plain(SafeText.quoted(part))
    }

    fun value(value: LogValue, level: Int) {
        if (value is LogValue.Items) return items(value.values, level)
        if (value is LogValue.Entries) return entries(value.values, level)
        plain(value.toString())
    }

    fun entries(values: Map<String, LogValue>, level: Int) {
        if (level > Limits.MAX_DEPTH) return plain(CUT)
        plain("{")
        val iterator = values.entries.iterator()
        var isFirst = true
        while (!isFull && iterator.hasNext()) {
            val entry = iterator.next()
            if (!isFirst) plain(SEPARATOR)
            isFirst = false
            quoted(entry.key)
            plain("=")
            value(entry.value, level + 1)
        }
        plain("}")
    }

    fun markers(values: Set<LogMarker>) {
        plain("[")
        val iterator = values.iterator()
        var isFirst = true
        while (!isFull && iterator.hasNext()) {
            if (!isFirst) plain(SEPARATOR)
            isFirst = false
            quoted(iterator.next().name)
        }
        plain("]")
    }

    override fun toString(): String = text.toString()

    private fun items(values: List<LogValue>, level: Int) {
        if (level > Limits.MAX_DEPTH) return plain(CUT)
        plain("[")
        val iterator = values.iterator()
        var isFirst = true
        while (!isFull && iterator.hasNext()) {
            if (!isFirst) plain(SEPARATOR)
            isFirst = false
            value(iterator.next(), level + 1)
        }
        plain("]")
    }

    companion object {
        fun of(value: LogValue): String {
            val shown = ShownText()
            shown.value(value, level = 1)
            return shown.toString()
        }
    }
}
