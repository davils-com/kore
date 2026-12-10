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

package com.davils.kore.core

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.fixture.hostileText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlin.time.Duration

private const val CASES: Int = 500
private const val LONGEST_ARBITRARY_TEXT: Int = 80
private const val LONGEST_READ_FRACTION: Int = 13
private const val LONGEST_FRACTION: Int = 40
private const val LARGEST_DIGIT: Int = 9

private val coarseUnits: Arb<String> = Arb.element("d", "h", "m")
private val fineUnits: Arb<String> = Arb.element("s", "ms", "us", "ns")

class DurationsTest : FunSpec({
    context("parseDurationOrNull") {
        test("reads what the standard library reads") {
            val samples = listOf("45s", "1h 30m", "-1.5d", "PT1H30M", "1d 2h 3m 4.5s", "-(1h 30m)", "0s", "250ms")

            samples.forEach { text -> parseDurationOrNull(text) shouldBe Duration.parse(text) }
        }

        test("reads a fraction of up to thirteen digits on days, hours and minutes") {
            checkAll(
                iterations = CASES,
                genA = fractionsOf(1..LONGEST_READ_FRACTION),
                genB = coarseUnits,
            ) { fraction, unit ->
                val text = fractionalText(fraction, unit)

                parseDurationOrNull(text).shouldNotBeNull() shouldBe Duration.parse(text)
            }
        }

        test("refuses a longer fraction on days, hours and minutes, which a target could round differently") {
            parseDurationOrNull("1.00000000000001h").shouldBeNull()
            parseDurationOrNull("2d 1.00000000000001m").shouldBeNull()
            parseDurationOrNull("-(1h 1.00000000000001m)").shouldBeNull()
            checkAll(
                iterations = CASES,
                genA = fractionsOf(LONGEST_READ_FRACTION + 1..LONGEST_FRACTION),
                genB = coarseUnits,
            ) { fraction, unit ->
                parseDurationOrNull(fractionalText(fraction, unit)).shouldBeNull()
            }
        }

        test("reads a fraction of any length on seconds and finer units") {
            checkAll(iterations = CASES, genA = fractionsOf(1..LONGEST_FRACTION), genB = fineUnits) { fraction, unit ->
                val text = fractionalText(fraction, unit)

                parseDurationOrNull(text).shouldNotBeNull() shouldBe Duration.parse(text)
            }
        }

        test("returns an infinite duration as it is") {
            parseDurationOrNull("Infinity") shouldBe Duration.INFINITE
            parseDurationOrNull("-Infinity") shouldBe -Duration.INFINITE
        }

        test("refuses text outside printable ASCII") {
            val refused = listOf("1 s", "1\ts", "1s\u0000", "1‮s", "\uD800s", "１s")

            refused.forEach { text -> parseDurationOrNull(text).shouldBeNull() }
        }

        test("reads text up to the longest numeric text and refuses longer text") {
            val longest = "0".repeat(Limits.MAX_NUMERIC_TEXT_LENGTH - 1) + "s"

            parseDurationOrNull(longest) shouldBe Duration.ZERO
            parseDurationOrNull("0$longest").shouldBeNull()
        }

        test("returns null or what the standard library reads for any text") {
            checkAll(CASES, Arb.string(0..LONGEST_ARBITRARY_TEXT)) { text ->
                parseDurationOrNull(text).shouldBeReadOf(text)
            }
            checkAll(CASES, hostileText) { text -> parseDurationOrNull(text).shouldBeReadOf(text) }
        }
    }
})

private fun fractionsOf(lengths: IntRange): Arb<String> = arbitrary {
    val length = Arb.int(lengths).bind()
    val digits = List(length) { Arb.int(0..LARGEST_DIGIT).bind() }
    digits.joinToString(separator = "")
}

private fun fractionalText(fraction: String, unit: String): String = "1.$fraction$unit"

private fun Duration?.shouldBeReadOf(text: String) {
    (this == null || this == Duration.parseOrNull(text)) shouldBe true
}
