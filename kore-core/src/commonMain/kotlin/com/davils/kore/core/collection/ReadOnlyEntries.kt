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

internal class ReadOnlyEntries<K : Any, V : Any>(private val backing: Map<K, V>) : AbstractSet<Map.Entry<K, V>>() {
    override val size: Int get() = backing.size

    override fun contains(element: Map.Entry<K, V>): Boolean {
        val present = backing[element.key] ?: return false
        return present == element.value
    }

    override fun iterator(): Iterator<Map.Entry<K, V>> {
        val inner = backing.entries.iterator()
        return object : Iterator<Map.Entry<K, V>> {
            override fun hasNext(): Boolean = inner.hasNext()

            override fun next(): Map.Entry<K, V> {
                if (!inner.hasNext()) throw NoSuchElementException("The iterator has no further element")
                val entry = inner.next()
                return ReadOnlyEntry(entry.key, entry.value)
            }
        }
    }
}
