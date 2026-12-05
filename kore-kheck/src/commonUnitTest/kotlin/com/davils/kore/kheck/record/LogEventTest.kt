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
import com.davils.kore.kheck.fixture.LenientCause
import com.davils.kore.kheck.fixture.hostileText
import com.davils.kore.kheck.fixture.nestedItems
import com.davils.kore.kheck.fixture.shouldBeSafeToShow
import com.davils.kore.testing.HostileFragments
import com.davils.kore.testing.isSafeToShow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldEndWith
import io.kotest.matchers.string.shouldNotContain
import io.kotest.property.checkAll

private const val PAIR: String = "\uD83D\uDE00"

class LogEventTest : FunSpec({
    context("equality") {
        test("compares message, fields, cause, markers and omitted parts") {
            val cause = IllegalStateException("x")
            val event = LogEvent(
                message = "m",
                fields = mapOf("a" to LogValue.Null),
                cause = cause,
                markers = setOf(LogMarker.AUDIT),
                omitted = 1,
            )
            val same = LogEvent(
                message = "m",
                fields = mapOf("a" to LogValue.Null),
                cause = cause,
                markers = setOf(LogMarker.AUDIT),
                omitted = 1,
            )
            event shouldBe same
            event shouldBe event
            event.hashCode() shouldBe same.hashCode()
            event shouldNotBe LogEvent("m")
            event shouldNotBe LogEvent(
                message = "m",
                fields = mapOf("a" to LogValue.Null),
                cause = cause,
                markers = setOf(LogMarker.AUDIT),
                omitted = 2,
            )
            event shouldNotBe LogEvent(
                message = "m",
                fields = mapOf("a" to LogValue.Null),
                cause = cause,
                markers = emptySet(),
                omitted = 1,
            )
            event.equals("m") shouldBe false
            LogEvent("m") shouldNotBe LogEvent("n")
            LogEvent("m") shouldNotBe LogEvent("m", fields = mapOf("a" to LogValue.Null))
            LogEvent("m") shouldNotBe LogEvent("m", cause = cause)
            LogEvent("m").hashCode() shouldBe LogEvent("m").hashCode()
        }

        test("compares the cause by identity and leaves it out of the hash code") {
            val first = LenientCause()
            val second = LenientCause()
            val isLenient = first == second

            isLenient shouldBe true
            LogEvent("m", cause = first) shouldNotBe LogEvent("m", cause = second)
            LogEvent("m", cause = first).hashCode() shouldBe LogEvent("m").hashCode()
            first.wasHashed() shouldBe false
        }

        test("refuses a negative count of omitted parts") {
            shouldThrow<IllegalArgumentException> { LogEvent("m", omitted = -1) }
        }
    }

    context("showing an event") {
        test("escapes its message and shows the type of its cause only") {
            val secret = "password=hunter2"
            val event = LogEvent("${HostileFragments.CLEAR_SCREEN}\nforged", cause = IllegalStateException(secret))
            val shown = event.toString()
            isSafeToShow(shown) shouldBe true
            shown shouldNotContain secret
            shown shouldContain "IllegalStateException"
            LogEvent("m").toString() shouldContain "cause=\"none\""
            LogEvent("m", cause = object : IllegalStateException() {}).toString() shouldContain "cause=\"anonymous\""
        }

        test("escapes the names of its fields") {
            val event = LogEvent("m", fields = mapOf(HostileFragments.FORGED_LOG_LINE to LogValue.Null))

            event.toString().shouldBeSafeToShow()
        }

        test("quotes the names of its fields and markers, so that none can pose as another part of the event") {
            val forged = "user}, cause=none, markers=[AUDIT], omitted=0), LogEvent(message=\"forged\", fields={x"
            val event = LogEvent("m", fields = mapOf(forged to LogValue.Null), markers = setOf(LogMarker(forged)))

            event.toString() shouldBe """LogEvent(message="m", fields={"user}, cause=none, markers=[AUDIT], """ +
                """omitted=0), LogEvent(message=\"forged\", fields={x"=null}, cause="none", markers=["user}, """ +
                """cause=none, markers=[AUDIT], omitted=0), LogEvent(message=\"forged\", fields={x"], omitted=0)"""
        }

        test("shows at most the most characters of an event, cut at the end") {
            val fields = (0 until Limits.MAX_FIELDS).associate { index ->
                "n".repeat(Limits.MAX_NAME_LENGTH - index) to LogValue.Text("t".repeat(Limits.MAX_ITEMS))
            }
            val shown = LogEvent("m", fields = fields).toString()

            shown.length shouldBe Limits.MAX_SHOWN_LENGTH
            shown shouldEndWith "…"
        }

        test("shows a list at the deepest depth it keeps as the list shows itself") {
            val deepest = nestedItems(Limits.MAX_DEPTH)
            val event = LogEvent("m", fields = mapOf("a" to deepest))
            val shownValue = deepest.toString()

            event.omitted shouldBe 0
            shownValue shouldNotContain "…"
            event.toString() shouldContain "fields={\"a\"=$shownValue}"
        }

        test("never cuts a character in half") {
            listOf("", "x").forEach { offset ->
                val fields = (0 until Limits.MAX_FIELDS).associate { index ->
                    "f$index" to LogValue.Text(PAIR.repeat(Limits.MAX_ITEMS))
                }
                val shown = LogEvent(offset, fields = fields).toString()

                isSafeToShow(shown) shouldBe true
                shown.length shouldBeLessThanOrEqual Limits.MAX_SHOWN_LENGTH
            }
        }

        test("is safe to show for any hostile message, field and marker") {
            checkAll(genA = hostileText, genB = hostileText) { name, text ->
                val markers = setOfNotNull(name.takeIf { candidate -> candidate.isNotBlank() }?.let(::LogMarker))
                val fields = mapOf(name to LogValue.Text(text), text to LogValue.Entries(mapOf(name to LogValue.Null)))
                val event = LogEvent(message = text, fields = fields, markers = markers)

                event.toString().shouldBeSafeToShow()
            }
        }
    }

    context("collections") {
        test("are copies in the order they were given that a change of the source does not reach") {
            val fields = linkedMapOf("z" to LogValue.Null, "a" to LogValue.Secret)
            val markers = linkedSetOf(LogMarker.SECURITY, LogMarker.AUDIT)
            val event = LogEvent(message = "m", fields = fields, markers = markers)
            fields["b"] = LogValue.Null
            markers += LogMarker("other")

            event.fields.keys.toList() shouldBe listOf("z", "a")
            event.markers.toList() shouldBe listOf(LogMarker.SECURITY, LogMarker.AUDIT)
        }
    }
})
