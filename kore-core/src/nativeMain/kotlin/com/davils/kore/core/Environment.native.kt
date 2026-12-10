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

package com.davils.kore.core

private const val FIRST_NAME_END: Int = 1

internal actual fun platformEnvironment(): Map<String, String> {
    val environment = LinkedHashMap<String, String>()
    environmentEntries().forEach { entry -> environment.addEntry(entry) }
    return environment.immutableMap()
}

internal actual fun platformVariable(name: String): String? = variableOf(name)

internal actual fun platformVariableNames(): Collection<String> = platformEnvironment().keys

internal actual fun platformNamesIgnoreCase(): Boolean = environmentNamesIgnoreCase()

internal expect fun environmentEntries(): List<String>

internal expect fun variableOf(name: String): String?

internal expect fun environmentNamesIgnoreCase(): Boolean

private fun MutableMap<String, String>.addEntry(entry: String) {
    val separator = entry.indexOf('=', FIRST_NAME_END)
    if (separator < 0) return
    val name = entry.substring(0, separator)
    if (name in this) return
    this[name] = entry.substring(separator + 1)
}
