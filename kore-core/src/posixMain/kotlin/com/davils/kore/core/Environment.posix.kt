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

@file:OptIn(ExperimentalForeignApi::class)

package com.davils.kore.core

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.toKString
import platform.posix.getenv

internal expect fun environmentBlock(): CPointer<CPointerVar<ByteVar>>?

internal actual fun environmentEntries(): List<String> {
    val entries = environmentBlock() ?: return emptyList()
    val collected = ArrayList<String>()
    var entry = entries[0]
    while (entry != null) {
        collected.add(entry.toKString())
        entry = entries[collected.size]
    }
    return collected
}

internal actual fun variableOf(name: String): String? = getenv(name)?.toKString()

internal actual fun environmentNamesIgnoreCase(): Boolean = false
