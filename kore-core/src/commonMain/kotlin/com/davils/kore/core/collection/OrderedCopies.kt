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

import com.davils.kore.core.annotation.DavilsInternal

/**
 * Copies this map into a map that no caller can change and that keeps the order of its entries, for the Davils
 * libraries that build on Kore.
 *
 * [immutableMap] promises no order on the JVM, where `java.util.Map.copyOf` iterates in an order that changes from
 * one start of the JVM to the next. This copy iterates in the order of this map on every target, so whatever is built
 * from it, such as a record of a log or a report, reads the same everywhere. It equals every map with the same
 * entries and has the same hash code, as the contract of [Map] asks, and so do its entries. Its keys, values and
 * entries and their iterators are read-only as well, so no cast can change the copy, and it is safe to share between
 * threads.
 *
 * This map is read once and not changed. The copy hashes every key once and never hashes an entry or a value, so the
 * size of a nested value costs nothing. On the JVM the work grows linearly with the size of this map, and with
 * `n log n` where many keys of a comparable type, such as strings, share one hash code. On Wasm the hash table of
 * Kotlin probes linearly, so keys that share one hash code make the work grow with the square of their number; a
 * caller that copies keys an attacker chose bounds their number first.
 *
 * Marked [DavilsInternal] for the libraries of Davils. The opt-in is a marker for the compiler, not an access
 * boundary.
 *
 * @param K the type of the keys, which cannot be nullable.
 * @param V the type of the values, which cannot be nullable.
 * @return an unchangeable copy of this map in the same order, or the empty map when this map is empty.
 * @throws NullPointerException if a caller that bypasses the type system, such as Java code, passes a map with a
 * `null` key or value.
 * @since 3.2.0
 */
@DavilsInternal
public fun <K : Any, V : Any> Map<K, V>.orderedCopy(): Map<K, V> {
    if (isEmpty()) return emptyMap()
    return ReadOnlyMap(this)
}

/**
 * Copies this set into a set that no caller can change and that keeps the order of its elements, for the Davils
 * libraries that build on Kore.
 *
 * It behaves like the [orderedCopy] of a map: unlike [immutableSet], whose copy on the JVM promises no order, it
 * iterates in the order of this set on every target, equals every set with the same elements and cannot be changed
 * through a cast of itself or of its iterator. It hashes every element once, with the cost the [orderedCopy] of a
 * map describes for its keys.
 *
 * Marked [DavilsInternal] for the libraries of Davils. The opt-in is a marker for the compiler, not an access
 * boundary.
 *
 * @param E the type of the elements, which cannot be nullable.
 * @return an unchangeable copy of this set in the same order, or the empty set when this set is empty.
 * @throws NullPointerException if a caller that bypasses the type system, such as Java code, passes a set that
 * contains `null`.
 * @since 3.2.0
 */
@DavilsInternal
public fun <E : Any> Set<E>.orderedCopy(): Set<E> {
    if (isEmpty()) return emptySet()
    val copy = LinkedHashSet<E>(size)
    forEach { element -> copy += nonNull(element) }
    return ReadOnlySet(copy)
}
