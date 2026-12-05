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

package com.davils.kore.kheck.fixture

import com.davils.kore.kheck.record.LogValue

fun LogValue.nestedValues(): Int = when (this) {
    is LogValue.Items -> values.sumOf { value -> 1 + value.nestedValues() }
    is LogValue.Entries -> values.values.sumOf { value -> 1 + value.nestedValues() }
    is LogValue.Text, is LogValue.Integer, is LogValue.Decimal, is LogValue.Bool -> 0
    is LogValue.Timestamp, is LogValue.Elapsed, LogValue.Secret, LogValue.Null -> 0
}

fun LogValue.depth(): Int = when (this) {
    is LogValue.Items -> 1 + (values.maxOfOrNull { value -> value.depth() } ?: 0)
    is LogValue.Entries -> 1 + (values.values.maxOfOrNull { value -> value.depth() } ?: 0)
    is LogValue.Text, is LogValue.Integer, is LogValue.Decimal, is LogValue.Bool -> 0
    is LogValue.Timestamp, is LogValue.Elapsed, LogValue.Secret, LogValue.Null -> 0
}

fun sharedItems(levels: Int, leaf: LogValue = LogValue.Null): LogValue {
    var value = leaf
    repeat(levels) { value = LogValue.Items(List(SHARED_WIDTH) { value }) }
    return value
}

fun sharedEntries(levels: Int, leaf: LogValue = LogValue.Null): LogValue {
    var value = leaf
    repeat(levels) {
        val shared = value
        value = LogValue.Entries(List(SHARED_WIDTH) { index -> "e$index" to shared }.toMap())
    }
    return value
}

fun nestedItems(levels: Int): LogValue {
    var value: LogValue = LogValue.Null
    repeat(levels) { value = LogValue.Items(listOf(value)) }
    return value
}

fun nestedEntries(levels: Int): LogValue {
    var value: LogValue = LogValue.Null
    repeat(levels) { level -> value = LogValue.Entries(mapOf("e$level" to value)) }
    return value
}

private const val SHARED_WIDTH: Int = 1_024
