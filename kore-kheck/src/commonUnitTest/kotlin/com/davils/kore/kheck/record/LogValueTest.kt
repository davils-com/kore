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

import com.davils.kore.kheck.Limits
import com.davils.kore.kheck.fixture.hostileText
import com.davils.kore.kheck.fixture.nestedItems
import com.davils.kore.kheck.fixture.sharedEntries
import com.davils.kore.kheck.fixture.sharedItems
import com.davils.kore.kheck.fixture.shouldBeSafeToShow
import com.davils.kore.testing.HostileFragments
import com.davils.kore.testing.isSafeToShow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldEndWith
import io.kotest.property.checkAll
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val HALF: Double = 0.5
private const val ONE_HUNDRED: Double = 100.0
private const val THOUSANDTH: Double = 0.001
private const val TEN_THOUSANDTH: Double = 1.0E-4
private const val BELOW_TEN_MILLION: Double = 9_999_999.0
private const val TEN_MILLION: Double = 1.0E7
private const val SEXTILLION: Double = 1.0E21
private const val TWELVE_AND_A_HALF: Double = 12.5
private const val COLLIDING_FIRST: String = "Aa"
private const val COLLIDING_SECOND: String = "BB"
private const val FIELD: String = "f"
private const val SHARING: Int = 15
private const val VERY_DEEP: Int = 50_000
private val INSTANT: Instant = Instant.parse("2026-01-01T00:00:00Z")

class LogValueTest : FunSpec({
    context("equality") {
        test("compares every type by its content") {
            val pairs: List<Pair<LogValue, LogValue>> = listOf(
                LogValue.Text("a") to LogValue.Text("a"),
                LogValue.Integer(1L) to LogValue.Integer(1L),
                LogValue.Decimal(Double.NaN) to LogValue.Decimal(Double.NaN),
                LogValue.Bool(true) to LogValue.Bool(true),
                LogValue.Timestamp(INSTANT) to LogValue.Timestamp(INSTANT),
                LogValue.Elapsed(1.seconds) to LogValue.Elapsed(1.seconds),
                LogValue.Items(listOf(LogValue.Null)) to LogValue.Items(listOf(LogValue.Null)),
                LogValue.Entries(mapOf("a" to LogValue.Secret)) to LogValue.Entries(mapOf("a" to LogValue.Secret)),
            )
            pairs.forEach { (left, right) ->
                left shouldBe right
                left.hashCode() shouldBe right.hashCode()
                left shouldNotBe LogValue.Null
            }
        }

        test("tells values of the same type with a different content apart") {
            LogValue.Text("a") shouldNotBe LogValue.Text("b")
            LogValue.Integer(1L) shouldNotBe LogValue.Integer(2L)
            LogValue.Decimal(HALF) shouldNotBe LogValue.Decimal(1.0)
            LogValue.Bool(true) shouldNotBe LogValue.Bool(false)
            LogValue.Timestamp(INSTANT) shouldNotBe LogValue.Timestamp(Instant.DISTANT_PAST)
            LogValue.Elapsed(1.seconds) shouldNotBe LogValue.Elapsed(2.seconds)
            LogValue.Items(emptyList()) shouldNotBe LogValue.Items(listOf(LogValue.Null))
            LogValue.Entries(emptyMap()) shouldNotBe LogValue.Entries(mapOf("a" to LogValue.Null))
        }
    }

    context("a list or group whose parts are shared") {
        test("is equal to itself and to an equal copy, and unequal to another type or other values") {
            val colliding = LogValue.Text(COLLIDING_FIRST)
            val other = LogValue.Text(COLLIDING_SECOND)
            val list = LogValue.Items(listOf(colliding))
            val group = LogValue.Entries(mapOf(FIELD to colliding))
            val otherList = LogValue.Items(listOf(other))
            val otherGroup = LogValue.Entries(mapOf(FIELD to other))

            list.hashCode() shouldBe otherList.hashCode()
            group.hashCode() shouldBe otherGroup.hashCode()
            list shouldBe list
            group shouldBe group
            list shouldBe LogValue.Items(listOf(colliding))
            group shouldBe LogValue.Entries(mapOf(FIELD to colliding))
            list shouldNotBe otherList
            group shouldNotBe otherGroup
            list.equals(group) shouldBe false
            group.equals(list) shouldBe false
            list shouldNotBe LogValue.Items(emptyList())
            group shouldNotBe LogValue.Entries(emptyMap())
        }

        mapOf("list" to ::sharedItems, "group" to ::sharedEntries).forEach { (kind, shared) ->
            test("as a $kind is hashed quickly, alike for a copy built the same way").config(timeout = 10.seconds) {
                shared(SHARING, LogValue.Null).hashCode() shouldBe shared(SHARING, LogValue.Null).hashCode()
            }

            test("as a $kind is told apart quickly from a copy that differs deep inside").config(timeout = 10.seconds) {
                shared(SHARING, LogValue.Null) shouldNotBe shared(SHARING, LogValue.Bool(true))
            }
        }
    }

    context("showing a value") {
        test("shows every type by its content") {
            LogValue.Text("a").toString() shouldBe "\"a\""
            LogValue.Integer(1L).toString() shouldBe "1"
            LogValue.Decimal(HALF).toString() shouldBe "0.5"
            LogValue.Bool(false).toString() shouldBe "false"
            LogValue.Timestamp(INSTANT).toString() shouldBe "2026-01-01T00:00:00Z"
            LogValue.Elapsed(1.seconds).toString() shouldBe "1s"
            LogValue.Items(listOf(LogValue.Null)).toString() shouldBe "[null]"
            LogValue.Entries(mapOf("a" to LogValue.Secret)).toString() shouldBe "{\"a\"=****}"
        }

        test("writes a decimal the same way on every target, in the layout of the JVM") {
            val written = mapOf(
                1.0 to "1.0",
                -0.0 to "-0.0",
                ONE_HUNDRED to "100.0",
                THOUSANDTH to "0.001",
                TEN_THOUSANDTH to "1.0E-4",
                BELOW_TEN_MILLION to "9999999.0",
                TEN_MILLION to "1.0E7",
                SEXTILLION to "1.0E21",
                -TWELVE_AND_A_HALF to "-12.5",
                Double.MAX_VALUE to "1.7976931348623157E308",
                Double.MIN_VALUE to "5.0E-324",
                Double.NaN to "NaN",
                Double.POSITIVE_INFINITY to "Infinity",
                Double.NEGATIVE_INFINITY to "-Infinity",
            )

            written.forEach { (value, text) -> LogValue.Decimal(value).toString() shouldBe text }
        }

        test("escapes hostile text and hostile names") {
            val hostile = "x${HostileFragments.CLEAR_SCREEN}\n${HostileFragments.RIGHT_TO_LEFT_OVERRIDE}"
            isSafeToShow(LogValue.Text(hostile).toString()) shouldBe true
            isSafeToShow(LogValue.Entries(mapOf(hostile to LogValue.Null)).toString()) shouldBe true
        }

        test("escapes any hostile text and name, however deeply it is nested") {
            checkAll(genA = hostileText, genB = hostileText) { name, text ->
                val nested = LogValue.Items(listOf(LogValue.Entries(mapOf(name to LogValue.Text(text)))))

                val entries = LogValue.Entries(mapOf(text to nested))

                entries.toString().shouldBeSafeToShow()
            }
        }

        test("shows a list whose parts are shared in bounded time and length").config(timeout = 10.seconds) {
            val shown = sharedItems(SHARING).toString()

            shown.length shouldBe Limits.MAX_SHOWN_LENGTH
            shown shouldEndWith "…"
        }

        test("shows a list nested far deeper than the limit without exhausting the stack") {
            val shown = nestedItems(VERY_DEEP).toString()

            shown shouldBe "[".repeat(Limits.MAX_DEPTH) + "…" + "]".repeat(Limits.MAX_DEPTH)
        }

        test("never shows a secret") {
            LogValue.Secret.toString() shouldBe "****"
            LogValue.Entries(mapOf("password" to LogValue.Secret)).toString() shouldBe "{\"password\"=****}"
        }
    }

    context("collections") {
        test("are copies that a change of the source does not reach") {
            val source = mutableListOf<LogValue>(LogValue.Null)
            val items = LogValue.Items(source)
            source += LogValue.Secret
            items.values shouldBe listOf(LogValue.Null)
        }

        test("keep the order of named values and cannot be changed through a cast") {
            val source = linkedMapOf("z" to LogValue.Null, "a" to LogValue.Secret)
            val entries = LogValue.Entries(source)
            source.clear()

            entries.values.keys.toList() shouldBe listOf("z", "a")
            shouldThrowAny { (entries.values as MutableMap<String, LogValue>).clear() }
            shouldThrowAny { (LogValue.Items(listOf(LogValue.Null)).values as MutableList<LogValue>).clear() }
        }
    }
})
