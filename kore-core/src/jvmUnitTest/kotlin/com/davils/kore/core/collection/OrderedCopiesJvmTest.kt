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
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val KEY: String = "key"
private const val MAP: String = "java.util.Map"
private const val SET: String = "java.util.Set"
private const val COLLECTION: String = "java.util.Collection"
private const val ITERATOR: String = "java.util.Iterator"
private const val ENTRY: String = $$"java.util.Map$Entry"
private const val PUT: String = "put"
private const val REMOVE: String = "remove"
private const val CLEAR: String = "clear"
private const val NEXT: String = "next"
private const val ITERATE: String = "iterator"

class OrderedCopiesJvmTest : FunSpec({
    context("the ordered copy of a map, called from Java") {
        test("refuses every mutator of the map, its views, its entries and its iterators") {
            val copy = linkedMapOf(KEY to 1).orderedCopy()
            val entries = JavaCall(type = MAP, name = "entrySet").view(copy)
            val iterator = JavaCall(type = COLLECTION, name = ITERATE).view(entries)
            JavaCall(type = ITERATOR, name = NEXT).on(iterator)

            JavaCall(type = MAP, name = PUT).refusedOn(copy, KEY, 2)
            JavaCall(type = MAP, name = REMOVE).refusedOn(copy, KEY)
            JavaCall(type = MAP, name = "putAll").refusedOn(copy, mapOf(KEY to 2))
            JavaCall(type = MAP, name = CLEAR).refusedOn(copy)
            JavaCall(type = SET, name = REMOVE).refusedOn(JavaCall(type = MAP, name = "keySet").view(copy), KEY)
            JavaCall(type = COLLECTION, name = CLEAR).refusedOn(JavaCall(type = MAP, name = "values").view(copy))
            JavaCall(type = SET, name = CLEAR).refusedOn(entries)
            JavaCall(type = ENTRY, name = "setValue").refusedOn(copy.entries.first(), 2)
            JavaCall(type = ITERATOR, name = REMOVE).refusedOn(iterator)
            copy shouldBe mapOf(KEY to 1)
        }

        test("refuses a null key or value with a clear exception") {
            val nullValue = linkedMapOf<String, Int>()
            JavaCall(type = MAP, name = PUT).on(nullValue, KEY, null)
            val nullKey = linkedMapOf<String, Int>()
            JavaCall(type = MAP, name = PUT).on(nullKey, null, 1)

            refusesNull { nullValue.orderedCopy() }
            refusesNull { nullKey.orderedCopy() }
        }
    }

    context("the ordered copy of a set, called from Java") {
        test("refuses every mutator of the set and of its iterator") {
            val copy = linkedSetOf(KEY).orderedCopy()
            val iterator = JavaCall(type = COLLECTION, name = ITERATE).view(copy)
            JavaCall(type = ITERATOR, name = NEXT).on(iterator)

            JavaCall(type = SET, name = "add").refusedOn(copy, "other")
            JavaCall(type = SET, name = REMOVE).refusedOn(copy, KEY)
            JavaCall(type = SET, name = CLEAR).refusedOn(copy)
            JavaCall(type = ITERATOR, name = REMOVE).refusedOn(iterator)
            copy shouldBe setOf(KEY)
        }

        test("refuses a null element with a clear exception") {
            val source = linkedSetOf(KEY)
            JavaCall(type = SET, name = "add").on(source, null)

            refusesNull { source.orderedCopy() }
        }
    }
})

private fun refusesNull(copy: () -> Any) {
    val failure = shouldThrow<NullPointerException> { copy() }

    failure.message shouldBe "A read-only copy cannot hold null"
}
