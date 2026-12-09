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

package com.davils.kore.core.arguments.lexer

import com.davils.kore.core.arguments.ParameterLimits
import com.davils.kore.core.arguments.declaration.readOnlyCopy
import com.davils.kore.core.arguments.report.ValueOrigin

internal class Occurrences(private val limits: ParameterLimits) {
    private val kept: MutableList<String> = mutableListOf()
    private var count: Int = 0

    fun add(raw: String, times: Int = 1) {
        count = (count.toLong() + times).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        var left = times
        while (left > 0 && limits.admitsValues(kept.size)) {
            kept += raw
            left--
        }
    }

    fun rawValues(): RawValues = RawValues(readOnlyCopy(kept), ValueOrigin.CommandLine, count)
}
