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

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKStringFromUtf16
import platform.windows.FreeEnvironmentStringsW
import platform.windows.GetEnvironmentStringsW
import platform.windows.GetEnvironmentVariableW
import platform.windows.GetLastError
import platform.windows.SetLastError
import platform.windows.WCHARVar

private const val NO_ERROR: UInt = 0u

internal actual fun environmentEntries(): List<String> {
    val block = GetEnvironmentStringsW() ?: return emptyList()
    try {
        val entries = ArrayList<String>()
        val entry = StringBuilder()
        var index = 0
        var unit = block[index].toInt()
        while (unit != 0 || entry.isNotEmpty()) {
            index++
            if (unit != 0) {
                entry.append(unit.toChar())
                unit = block[index].toInt()
                continue
            }
            entries.add(entry.toString())
            entry.clear()
            unit = block[index].toInt()
        }
        return entries
    } finally {
        FreeEnvironmentStringsW(block)
    }
}

internal actual fun variableOf(name: String): String? = memScoped { valueOf(name) }

private fun MemScope.valueOf(name: String): String? {
    val size = GetEnvironmentVariableW(name, null, 0u)
    if (size == 0u) return null
    return valueOf(name, size)
}

private fun MemScope.valueOf(name: String, size: UInt): String? {
    val buffer = allocArray<WCHARVar>(size.toInt())
    SetLastError(NO_ERROR)
    val length = GetEnvironmentVariableW(name, buffer, size)
    val isFailed = length == 0u && GetLastError() != NO_ERROR
    val isChanged = length >= size
    if (isFailed || isChanged) return null
    return buffer.toKStringFromUtf16()
}

internal actual fun environmentNamesIgnoreCase(): Boolean = true
