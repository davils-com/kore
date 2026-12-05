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

package com.davils.kore.core.collection

internal class ReadOnlyMap<K : Any, V : Any>(source: Map<K, V>) : AbstractMap<K, V>() {
    private val backing: LinkedHashMap<K, V> = LinkedHashMap<K, V>(source.size).apply {
        source.entries.forEach { entry -> put(nonNull(entry.key), nonNull(entry.value)) }
    }

    override val entries: Set<Map.Entry<K, V>> = ReadOnlyEntries(backing)

    override val size: Int get() = backing.size

    override fun get(key: K): V? = backing[key]

    override fun containsKey(key: K): Boolean = backing.containsKey(key)
}
