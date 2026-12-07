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

package com.davils.kore.kheck.record

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.kheck.Limits
import com.davils.kore.kheck.LogLevel
import com.davils.kore.kheck.fixture.CollectingLogger
import com.davils.kore.kheck.fixture.MisreportedMap
import com.davils.kore.kheck.fixture.MisreportedSet
import com.davils.kore.kheck.fixture.depth
import com.davils.kore.kheck.fixture.nestedEntries
import com.davils.kore.kheck.fixture.nestedItems
import com.davils.kore.kheck.fixture.nestedValues
import com.davils.kore.kheck.fixture.sharedEntries
import com.davils.kore.kheck.fixture.sharedItems
import com.davils.kore.kheck.info
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import kotlin.time.Duration.Companion.seconds

private const val SHALLOW_SHARING: Int = 3
private const val DEEP_SHARING: Int = 15
private const val VERY_DEEP: Int = 50_000
private const val DEEP_GROUPS: Int = 3_000
private const val FEW: Int = 5
private const val ABUSING_GROUPS: Int = 100
private const val LOST_PARTS: Int = 3
private const val FIELD: String = "v"
private const val MESSAGE: String = "m"
private val QUICKLY = 10.seconds

private fun nestedGroups(levels: Int): LogEvent {
    val builder = LogEventBuilder()
    var runs = 0

    fun LogFieldsBuilder.nest(level: Int) {
        runs += 1
        if (level < levels) group(FIELD) { nest(level + 1) }
    }
    builder.nest(level = 0)
    runs shouldBeLessThanOrEqual Limits.MAX_DEPTH + 1
    return builder.build(MESSAGE)
}

private fun mixed(levels: Int): LogValue {
    var value: LogValue = LogValue.Null
    repeat(levels) { level ->
        val inner = value
        value = LogValue.Entries(mapOf(FIELD to inner))
        if (level % 2 == 0) value = LogValue.Items(listOf(inner))
    }
    return value
}

private fun runsOfRefusedGroups(builder: LogFieldsBuilder): Int {
    var runs = 0
    val wide: LogFieldsBuilder.() -> Unit = {
        runs += 1
        repeat(Limits.MAX_FIELDS + 44) { index -> field("f$index", index) }
    }

    builder.group("n".repeat(Limits.MAX_NAME_LENGTH + 1), wide)
    repeat(Limits.MAX_FIELDS) { index -> builder.field("x$index", index) }
    builder.group("late", wide)
    return runs
}

private fun runsOfLateGroup(builder: LogFieldsBuilder): Int {
    var runs = 0
    builder.group("late") {
        runs += 1
        field(name = "a", value = 1)
        field(name = "b", value = 2)
    }
    return runs
}

private fun runsOfInnerGroup(builder: LogFieldsBuilder): Int {
    var runs = 0
    builder.group("outer") {
        field("all", sharedItems(2))
        group("inner") { runs += 1 }
    }
    return runs
}

class EventLimitsTest : FunSpec({
    context("a value whose parts are shared") {
        listOf(SHALLOW_SHARING, DEEP_SHARING).forEach { levels ->
            test("at depth $levels is bounded by the total of values, through a logger").config(timeout = QUICKLY) {
                val logger = CollectingLogger(LogLevel.Trace)

                logger.info {
                    field(FIELD, sharedItems(levels))
                    MESSAGE
                }

                val event = logger.events.single()
                event.fields.getValue(FIELD).nestedValues() shouldBeLessThanOrEqual Limits.MAX_VALUES
                event.omitted shouldBeGreaterThan 0
            }

            val throughConstructor = "at depth $levels is bounded by the total of values, through the constructor"
            test(throughConstructor).config(timeout = QUICKLY) {
                val event = LogEvent(MESSAGE, fields = mapOf(FIELD to sharedItems(levels)))

                event.fields.getValue(FIELD).nestedValues() shouldBeLessThanOrEqual Limits.MAX_VALUES
                event.omitted shouldBeGreaterThan 0
            }
        }
    }

    context("an event built with the constructor") {
        test("bounds groups whose parts are shared by the total of values").config(timeout = QUICKLY) {
            val event = LogEvent(MESSAGE, fields = mapOf(FIELD to sharedEntries(SHALLOW_SHARING)))

            event.fields.getValue(FIELD).nestedValues() shouldBeLessThanOrEqual Limits.MAX_VALUES
            event.omitted shouldBeGreaterThan 0
        }

        test("keeps every limit of the builder") {
            val fields = fieldsOf(Limits.MAX_FIELDS + 1)
            val markers = markersOf(Limits.MAX_MARKERS + 1)
            val event = LogEvent(message = MESSAGE, fields = fields, markers = markers, omitted = 1)

            event.fields.size shouldBe Limits.MAX_FIELDS
            event.markers.size shouldBe Limits.MAX_MARKERS
            event.omitted shouldBe LOST_PARTS
        }

        test("cuts a list nested far deeper than the limit without exhausting the stack").config(timeout = QUICKLY) {
            val event = LogEvent(MESSAGE, fields = mapOf(FIELD to nestedItems(VERY_DEEP)))

            event.fields.getValue(FIELD).depth() shouldBe Limits.MAX_DEPTH
            event.omitted shouldBe 1
        }

        test("copies groups nested far deeper than the limit in linear time").config(timeout = QUICKLY) {
            val event = LogEvent(MESSAGE, fields = mapOf(FIELD to nestedEntries(DEEP_GROUPS)))

            event.fields.getValue(FIELD).depth() shouldBe Limits.MAX_DEPTH
            event.omitted shouldBe 1
        }

        test("equals an event built by the builder from the same value, for any nesting and width") {
            val depths = Arb.int(0..Limits.MAX_DEPTH + 2)
            val widths = Arb.int(0..DEEP_SHARING)
            checkAll(genA = depths, genB = widths) { levels, extra ->
                val value = LogValue.Items(List(extra) { nestedItems(levels) } + sharedItems(levels % 3))
                val builder = LogEventBuilder()
                builder.field(FIELD, value)

                val built = builder.build(MESSAGE)
                val constructed = LogEvent(MESSAGE, fields = mapOf(FIELD to value))
                built shouldBe constructed
                LogEvent(MESSAGE, fields = built.fields).omitted shouldBe 0
            }
        }
    }

    context("the count of omitted parts") {
        test("stops at the largest integer instead of overflowing") {
            val fields = mapOf("n".repeat(Limits.MAX_NAME_LENGTH + 1) to LogValue.Null)
            val event = LogEvent(MESSAGE, fields = fields, omitted = Int.MAX_VALUE)

            event.omitted shouldBe Int.MAX_VALUE
        }

        test("never becomes negative for a map or a set that reports fewer parts than it holds") {
            val fields = MisreportedMap(fieldsOf(FEW))
            val markers = MisreportedSet(markersOf(FEW).toList())
            val event = LogEvent(message = MESSAGE, fields = fields, markers = markers)

            event.fields.size shouldBe FEW
            event.markers.size shouldBe FEW
            event.omitted shouldBe 0
        }

        test("counts what is left out of a map or a set that reports fewer parts than it holds") {
            val fields = MisreportedMap(fieldsOf(Limits.MAX_FIELDS + 1))
            val markers = MisreportedSet(markersOf(Limits.MAX_MARKERS + 1).toList())
            val event = LogEvent(message = MESSAGE, fields = fields, markers = markers)

            event.fields.size shouldBe Limits.MAX_FIELDS
            event.markers.size shouldBe Limits.MAX_MARKERS
            event.omitted shouldBe 2
        }

        test("counts a marker that a set yields twice") {
            val markers = MisreportedSet(listOf(LogMarker.AUDIT, LogMarker.AUDIT))
            val event = LogEvent(message = MESSAGE, markers = markers)

            event.markers shouldBe setOf(LogMarker.AUDIT)
            event.omitted shouldBe 1
        }

        test("ignores a negative count") {
            val bounds = Bounds()
            bounds.count(-FEW)

            bounds.omitted shouldBe 0
        }

        test("stops at the largest integer in every addition") {
            val bounds = Bounds()
            bounds.count(Int.MAX_VALUE - 1)
            bounds.count(Int.MAX_VALUE)
            bounds.count(1)

            bounds.omitted shouldBe Int.MAX_VALUE
        }
    }

    context("the depth of lists and groups") {
        test("keeps a list at the deepest depth and cuts one deeper") {
            val kept = LogEvent(MESSAGE, fields = mapOf(FIELD to nestedItems(Limits.MAX_DEPTH)))
            val cut = LogEvent(MESSAGE, fields = mapOf(FIELD to nestedItems(Limits.MAX_DEPTH + 1)))

            kept.fields.getValue(FIELD).depth() shouldBe Limits.MAX_DEPTH
            kept.omitted shouldBe 0
            cut.fields.getValue(FIELD).depth() shouldBe Limits.MAX_DEPTH
            cut.omitted shouldBe 1
        }

        test("keeps a group at the deepest depth and cuts one deeper, without running its block") {
            val kept = nestedGroups(Limits.MAX_DEPTH)
            val cut = nestedGroups(Limits.MAX_DEPTH + 1)
            val keptValue = kept.fields.getValue(FIELD)
            val cutValue = cut.fields.getValue(FIELD)

            keptValue.depth() shouldBe Limits.MAX_DEPTH
            kept.omitted shouldBe 0
            cutValue.depth() shouldBe Limits.MAX_DEPTH
            cut.omitted shouldBe 1
        }

        test("counts lists and groups mixed alike") {
            LogEvent(MESSAGE, fields = mapOf(FIELD to mixed(Limits.MAX_DEPTH))).omitted shouldBe 0
            LogEvent(MESSAGE, fields = mapOf(FIELD to mixed(Limits.MAX_DEPTH + 1))).omitted shouldBe 1
        }
    }

    context("a block that reaches a builder it was not given") {
        test("cannot push the fields of the record beyond the limit") {
            val builder = LogEventBuilder()
            builder.abuse(level = 0)

            builder.collected().size shouldBe Limits.MAX_FIELDS
            builder.omitted shouldBe ABUSING_GROUPS
            val event = builder.build(MESSAGE)
            event.fields.size shouldBe Limits.MAX_FIELDS
            event.omitted shouldBe ABUSING_GROUPS
        }

        test("cannot push the entries of a nested group beyond the limit") {
            val builder = LogEventBuilder()
            builder.group(FIELD) { abuse(level = 0) }

            val event = builder.build(MESSAGE)
            val group = event.fields.getValue(FIELD) as LogValue.Entries
            group.values.size shouldBe Limits.MAX_FIELDS
            event.omitted shouldBe ABUSING_GROUPS
        }

        test("cannot take the name of the group whose block runs") {
            val builder = LogEventBuilder()
            builder.group(FIELD) { builder.field(name = FIELD, value = MESSAGE) }

            val event = builder.build(MESSAGE)
            event.fields.getValue(FIELD) shouldBe LogValue.Entries(emptyMap())
            event.omitted shouldBe 1
        }
    }

    context("a group that cannot be added") {
        test("counts one and never runs its block, whatever the block would add") {
            val builder = LogFieldsBuilder()
            val runs = runsOfRefusedGroups(builder)

            builder.omitted shouldBe 2
            runs shouldBe 0
        }

        test("is still accepted at the top level when the total is used up, and counts each field of its block") {
            val builder = LogFieldsBuilder()
            builder.field("all", sharedItems(2))
            val before = builder.omitted
            val runs = runsOfLateGroup(builder)

            runs shouldBe 1
            builder.collected().getValue("late") shouldBe LogValue.Entries(emptyMap())
            builder.omitted shouldBe before + 2
        }

        test("counts one when the total of values is used up, without running its block") {
            val builder = LogFieldsBuilder()
            val runs = runsOfInnerGroup(builder)

            runs shouldBe 0
            (builder.collected().getValue("outer") as LogValue.Entries).values.keys shouldBe setOf("all")
        }
    }
})

private fun LogFieldsBuilder.abuse(level: Int) {
    val outer = this
    var depth = level

    fun LogFieldsBuilder.deeper() {
        depth += 1
        if (depth < ABUSING_GROUPS) {
            outer.group("g$depth") { deeper() }
            return
        }
        repeat(Limits.MAX_FIELDS) { index -> outer.field(name = "a$index", value = index) }
    }
    outer.group("g$depth") { deeper() }
}

private fun fieldsOf(count: Int): Map<String, LogValue> = List(count) { index -> "f$index" to LogValue.Null }.toMap()

private fun markersOf(count: Int): Set<LogMarker> = List(count) { index -> LogMarker("m$index") }.toSet()
