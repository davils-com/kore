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

package com.davils.kore.kheck.record

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.kheck.Limits
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val LONG: Long = 7L
private const val DECIMAL: Double = 0.5
private const val ENTRIES: String = "entries"
private const val ITEMS: String = "items"
private const val MESSAGE: String = "message"
private const val LOST_ITEMS: Int = 3
private const val LOST_ENTRIES: Int = 2
private const val LOST_FIELDS: Int = 3

private fun runsGroup(builder: LogFieldsBuilder, name: String): Boolean {
    var isRun = false
    builder.group(name) { isRun = true }
    return isRun
}

@OptIn(DavilsInternal::class)
class LogFieldsBuilderTest : FunSpec({
    context("fields") {
        test("type every value") {
            val instant = Instant.parse("2026-01-01T00:00:00Z")
            val builder = LogEventBuilder()
            builder.field(name = "text", value = "a")
            builder.field("int", 1)
            builder.field("long", LONG)
            builder.field("decimal", DECIMAL)
            builder.field("flag", false)
            builder.timestamp("at", instant)
            builder.duration("took", 2.seconds)
            builder.secret("key")
            builder.marker(LogMarker.SECURITY)
            val event = builder.build(MESSAGE)
            event.fields shouldBe mapOf(
                "text" to LogValue.Text("a"),
                "int" to LogValue.Integer(1L),
                "long" to LogValue.Integer(LONG),
                "decimal" to LogValue.Decimal(DECIMAL),
                "flag" to LogValue.Bool(false),
                "at" to LogValue.Timestamp(instant),
                "took" to LogValue.Elapsed(2.seconds),
                "key" to LogValue.Secret,
            )
            event.markers shouldBe setOf(LogMarker.SECURITY)
            event.cause shouldBe null
            event.omitted shouldBe 0
        }

        test("write a missing text as null and a group as nested entries") {
            val builder = LogFieldsBuilder()
            builder.field(name = "owner", value = null as String?)
            builder.group("peer") {
                field("port", 1)
            }
            builder.field("tags", LogValue.Items(listOf(LogValue.Text("a"))))
            builder.collected() shouldBe mapOf(
                "owner" to LogValue.Null,
                "peer" to LogValue.Entries(mapOf("port" to LogValue.Integer(1L))),
                "tags" to LogValue.Items(listOf(LogValue.Text("a"))),
            )
            LogFieldsBuilder().collected() shouldBe emptyMap()
        }

        test("keep the first value of a repeated name and count the later one once, without its value") {
            val builder = LogFieldsBuilder()
            builder.field(name = "name", value = "first")
            builder.field(name = "name", value = LogValue.Items(List(Limits.MAX_ITEMS * 2) { LogValue.Null }))
            val isRun = runsGroup(builder, "name")
            builder.collected() shouldBe mapOf("name" to LogValue.Text("first"))
            builder.omitted shouldBe 2
            isRun shouldBe false
        }
    }

    context("limits") {
        test("leave out and count the fields beyond the most a record holds") {
            val builder = LogFieldsBuilder()
            repeat(Limits.MAX_FIELDS + 2) { index -> builder.field("f$index", index) }
            builder.field(name = "f0", value = "replaced")
            builder.collected().size shouldBe Limits.MAX_FIELDS
            builder.collected()["f0"] shouldBe LogValue.Integer(0L)
            builder.omitted shouldBe LOST_FIELDS
        }

        test("leave out and count a field whose name is too long") {
            val builder = LogFieldsBuilder()
            builder.field("n".repeat(Limits.MAX_NAME_LENGTH + 1), 1)
            builder.collected() shouldBe emptyMap()
            builder.omitted shouldBe 1
        }

        test("leave out and count the groups nested deeper than the limit") {
            val builder = LogFieldsBuilder()

            fun LogFieldsBuilder.nest(level: Int) {
                if (level == 0) {
                    field("leaf", true)
                    return
                }
                group("g") { nest(level - 1) }
            }
            builder.nest(Limits.MAX_DEPTH + 2)
            builder.omitted shouldBe 1
        }

        test("cut lists and entries that exceed the limits and count what they lose") {
            val builder = LogFieldsBuilder()
            val many = List(Limits.MAX_ITEMS + LOST_ITEMS) { index -> LogValue.Integer(index.toLong()) }
            builder.field(ITEMS, LogValue.Items(many))
            val wide = (0..Limits.MAX_FIELDS).associate { index -> "k$index" to LogValue.Bool(true) }
            builder.field(ENTRIES, LogValue.Entries(wide + ("n".repeat(Limits.MAX_NAME_LENGTH + 1) to LogValue.Null)))
            val items = builder.collected().getValue(ITEMS) as LogValue.Items
            items.values.size shouldBe Limits.MAX_ITEMS
            val entries = builder.collected().getValue(ENTRIES) as LogValue.Entries
            entries.values.size shouldBe Limits.MAX_FIELDS
            builder.omitted shouldBe LOST_ITEMS + LOST_ENTRIES
        }

        test("leave out and count an entry whose name is too long") {
            val builder = LogFieldsBuilder()
            val long = "n".repeat(Limits.MAX_NAME_LENGTH + 1)
            builder.field(ENTRIES, LogValue.Entries(mapOf(long to LogValue.Null, "short" to LogValue.Null)))
            (builder.collected().getValue(ENTRIES) as LogValue.Entries).values.keys shouldBe setOf("short")
            builder.omitted shouldBe 1
        }

        test("replace a value nested deeper than the limit by null and count it") {
            val deepest: LogValue = LogValue.Text("deep")
            val value = (0 until Limits.MAX_DEPTH).fold(deepest) { inner, index ->
                LogValue.Items(listOf(LogValue.Entries(mapOf("e$index" to inner))))
            }
            val builder = LogFieldsBuilder()
            builder.field("deep", value)
            builder.omitted shouldBe 1
        }

        test("replace a list nested deeper than the limit by null and count it") {
            val deepest: LogValue = LogValue.Null
            val value = (0..Limits.MAX_DEPTH).fold(deepest) { inner, _ -> LogValue.Items(listOf(inner)) }
            val builder = LogFieldsBuilder()
            builder.field(name = "deep", value = value)
            builder.omitted shouldBe 1
        }

        test("count every field and every item they leave out, for any number of them") {
            val fieldCounts = Arb.int(0..Limits.MAX_FIELDS * 2)
            val itemCounts = Arb.int(0..Limits.MAX_ITEMS * 2)
            checkAll(genA = fieldCounts, genB = itemCounts) { fields, items ->
                val wide = LogFieldsBuilder()
                repeat(fields) { index -> wide.field("f$index", index) }
                val long = LogFieldsBuilder()
                long.field(ITEMS, LogValue.Items(List(items) { LogValue.Null }))

                wide.collected().size + wide.omitted shouldBe fields
                val kept = long.collected().getValue(ITEMS) as LogValue.Items
                kept.values.size + long.omitted shouldBe items
            }
        }

        test("count every marker they leave out, for any number of them") {
            checkAll(Arb.int(0..Limits.MAX_MARKERS * 2)) { count ->
                val builder = LogEventBuilder()
                repeat(count) { index -> builder.marker(LogMarker("m$index")) }
                val event = builder.build(MESSAGE)

                event.markers.size + event.omitted shouldBe count
            }
        }

        test("leave out and count the markers beyond the most an event carries") {
            val builder = LogEventBuilder()
            repeat(Limits.MAX_MARKERS + 1) { index -> builder.marker(LogMarker("m$index")) }
            builder.marker(LogMarker("m0"))
            val event = builder.build(MESSAGE)
            event.markers.size shouldBe Limits.MAX_MARKERS
            event.omitted shouldBe 1
        }
    }
})
