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

@file:OptIn(DavilsInternal::class)

package com.davils.kore.core.collection

import com.davils.kore.core.annotation.DavilsInternal
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

private const val FIRST: String = "z"
private const val SECOND: String = "a"
private const val MANY: Int = 1_000
private const val MOST_ENTRIES: Int = 64

class OrderedCopiesTest : FunSpec({
    context("the ordered copy of a map") {
        test("keeps the order of its entries and compares like a map") {
            val source = linkedMapOf(FIRST to 1, SECOND to 2)
            val copy = source.orderedCopy()
            source[FIRST] = 0

            copy.keys.toList() shouldBe listOf(FIRST, SECOND)
            copy[FIRST] shouldBe 1
            copy["missing"] shouldBe null
            copy.containsKey(SECOND) shouldBe true
            copy.containsKey("missing") shouldBe false
            copy shouldBe mapOf(SECOND to 2, FIRST to 1)
            copy.hashCode() shouldBe mapOf(SECOND to 2, FIRST to 1).hashCode()
            copy.toString() shouldBe "{z=1, a=2}"
            (copy is MutableMap<*, *>) shouldBe false
        }

        test("has entries that compare, hash and show like the entries of any map") {
            val copy = linkedMapOf(FIRST to 1, SECOND to 2).orderedCopy()
            val entry = copy.entries.first()
            val plain = mapOf(FIRST to 1).entries.first()

            entry.toString() shouldBe "z=1"
            entry shouldBe copy.entries.first()
            entry shouldNotBe copy.entries.last()
            entry.hashCode() shouldBe plain.hashCode()
            entry.equals(FIRST) shouldBe false
            (entry == plain) shouldBe true
            (entry == mapOf(FIRST to 2).entries.first()) shouldBe false
            (entry == mapOf(SECOND to 1).entries.first()) shouldBe false
        }

        test("keeps the order of many keys whose hash codes would scatter them") {
            val keys = List(MANY) { index -> "key-${MANY - index}" }
            val copy = keys.associateWith { key -> key.length }.orderedCopy()

            copy.keys.toList() shouldContainExactly keys
            copy.entries.map { entry -> entry.key } shouldContainExactly keys
        }

        test("cannot be changed through a cast of itself, its views or its entries") {
            val copy = linkedMapOf(FIRST to 1).orderedCopy()

            shouldThrowAny { (copy as MutableMap<String, Int>).clear() }
            shouldThrowAny { (copy.keys as MutableSet<String>).clear() }
            shouldThrowAny { (copy.values as MutableCollection<Int>).clear() }
            shouldThrowAny { (copy.entries as MutableSet<Map.Entry<String, Int>>).clear() }
            shouldThrowAny { (copy.entries.first() as MutableMap.MutableEntry<String, Int>).setValue(2) }
            shouldThrowAny { (copy.entries.iterator() as MutableIterator<Map.Entry<String, Int>>).remove() }
            copy shouldBe mapOf(FIRST to 1)
        }

        test("of an empty map is the empty map") {
            emptyMap<String, Int>().orderedCopy() shouldBe emptyMap()
        }

        test("equals its source and lists its entries in the same order for any map") {
            checkAll(Arb.map(Arb.string(), Arb.int(), maxSize = MOST_ENTRIES)) { source ->
                val copy = source.orderedCopy()

                copy shouldBe source
                copy.hashCode() shouldBe source.hashCode()
                copy.entries.map { entry -> entry.key to entry.value } shouldBe source.toList()
            }
        }
    }

    context("the ordered copy of a set") {
        test("keeps the order of its elements and ends its iteration") {
            val source = linkedSetOf(FIRST, SECOND)
            val copy = source.orderedCopy()
            source += "b"
            val iterator = copy.iterator()

            copy.toList() shouldBe listOf(FIRST, SECOND)
            (SECOND in copy) shouldBe true
            ("b" in copy) shouldBe false
            copy.size shouldBe 2
            copy shouldBe setOf(SECOND, FIRST)
            copy.hashCode() shouldBe setOf(SECOND, FIRST).hashCode()
            iterator.next()
            iterator.next()
            shouldThrow<NoSuchElementException> { iterator.next() }
            (iterator is MutableIterator<*>) shouldBe false
        }

        test("cannot be changed through a cast of itself or of its iterator") {
            val copy = linkedSetOf(FIRST).orderedCopy()

            shouldThrowAny { (copy as MutableSet<String>).clear() }
            shouldThrowAny { (copy.iterator() as MutableIterator<String>).remove() }
            copy shouldBe setOf(FIRST)
        }

        test("of an empty set is the empty set") {
            emptySet<String>().orderedCopy() shouldBe emptySet()
        }

        test("equals its source and lists its elements in the same order for any set") {
            checkAll(Arb.list(Arb.string(), 0..MOST_ENTRIES)) { elements ->
                val source = elements.toCollection(LinkedHashSet())
                val copy = source.orderedCopy()

                copy shouldBe source
                copy.toList() shouldBe source.toList()
            }
        }
    }
})
