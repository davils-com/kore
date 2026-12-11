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

package com.davils.kore.core.concurrency

import com.davils.kore.core.Limits
import com.davils.kore.core.text.fixture.hostileText
import com.davils.kore.core.text.fixture.shouldBeSafeToShow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeSortedWith
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContainDuplicates
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.codepoints
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

private const val LONGEST_ARBITRARY_TEXT: Int = 24
private const val LONGEST_PADDED_TEXT: Int = 64
private const val CASES: Int = 2_000
private const val LIMIT: Int = 16
private const val EMOJI: String = "😀"

private val tokens: List<String> = listOf("sheddable", "sheddable-plus", "critical", "critical-plus")

private val paddings: List<String> =
    listOf(" ", "\t", "\n", "\r", "\u0000", " ", " ", "　", "​", "‍", "­", "﻿")

private val lookAlikes: List<Pair<String, String>> = listOf(
    "a" to "а",
    "a" to "ａ",
    "a" to "ɑ",
    "a" to "á",
    "e" to "е",
    "c" to "с",
    "i" to "ı",
    "i" to "і",
    "-" to "‐",
    "-" to "‑",
    "-" to "−",
    "-" to "－",
    "-" to "_",
    "-" to "",
)

private val mutations: List<(String) -> String> = listOf(
    { token -> token.uppercase() },
    { token -> token.replaceFirstChar { first -> first.uppercaseChar() } },
    { token -> " $token" },
    { token -> "$token " },
    { token -> "\"$token\"" },
    { token -> "$token," },
    { token -> "$token$token" },
    { token -> token.dropLast(1) },
    { token -> "$token$EMOJI" },
)

private val levels: Arb<Criticality> = Arb.element(Criticality.entries)

private val misspelledTokens: Arb<String> = arbitrary {
    val level = levels.bind()
    val padding = Arb.element(paddings).bind()
    val applicable = lookAlikes.filter { [original, _] -> original in level.token }
    val [original, replacement] = Arb.element(applicable).bind()
    val mutation = Arb.element(mutations).bind()
    val cut = Arb.int(0..level.token.length).bind()
    val head = level.token.substring(startIndex = 0, endIndex = cut)
    val tail = level.token.substring(startIndex = cut)
    val padded = head + padding + tail
    val disguised = level.token.replace(oldValue = original, newValue = replacement)
    val candidates = listOf(padded, disguised, mutation(level.token), level.name)
    Arb.element(candidates).bind()
}

private val anyText: Arb<String> = Arb.string(0..LONGEST_ARBITRARY_TEXT, Arb.codepoints())

private val tokensWithTails: Arb<String> = arbitrary {
    val level = levels.bind()
    val filler = Arb.element(paddings + listOf("x", "-plus", EMOJI)).bind()
    val count = Arb.int(1..LONGEST_PADDED_TEXT).bind()
    val text = level.token + filler.repeat(count)
    text.padEnd(Limits.MAX_CRITICALITY_TEXT_LENGTH + 1, 'x')
}

private val longTexts: Arb<String> =
    Arb.string(Limits.MAX_CRITICALITY_TEXT_LENGTH + 1..LONGEST_PADDED_TEXT, Arb.codepoints())

private fun shouldReadBackExactly(text: String) {
    val level = Criticality.parseOrNull(text)
    level?.token shouldBe text.takeIf { level != null }
}

class CriticalityTest : FunSpec({
    context("order") {
        test("orders the levels from the most to the least critical") {
            Criticality.CriticalPlus shouldBeGreaterThan Criticality.Critical
            Criticality.Critical shouldBeGreaterThan Criticality.SheddablePlus
            Criticality.SheddablePlus shouldBeGreaterThan Criticality.Sheddable
        }

        test("lists the levels from the least to the most critical") {
            Criticality.entries shouldContainExactly listOf(
                Criticality.Sheddable,
                Criticality.SheddablePlus,
                Criticality.Critical,
                Criticality.CriticalPlus,
            )
            Criticality.entries.shouldBeSortedWith(naturalOrder())
        }
    }

    context("token") {
        test("keeps the token of every level") {
            Criticality.entries.map { level -> level.token } shouldContainExactly tokens
        }

        test("gives every level its own token that is safe to show and fits the limit") {
            val texts = Criticality.entries.map { level -> level.token }

            texts.shouldNotContainDuplicates()
            texts.forEach { token ->
                token.shouldBeSafeToShow()
                token.length shouldBeLessThanOrEqual Limits.MAX_CRITICALITY_TEXT_LENGTH
                token shouldBe token.lowercase()
            }
        }
    }

    context("parseOrNull") {
        test("reads back the token of every level") {
            Criticality.entries.forEach { level -> Criticality.parseOrNull(level.token) shouldBe level }
        }

        test("refuses the empty text and the names of the constants") {
            Criticality.parseOrNull("").shouldBeNull()
            Criticality.entries.forEach { level -> Criticality.parseOrNull(level.name).shouldBeNull() }
        }

        test("refuses every token in another case, with padding, invisible characters or look-alikes") {
            checkAll(CASES, misspelledTokens) { text ->
                Criticality.parseOrNull(text).shouldBeNull()
            }
        }

        test("refuses a text of 16 code units, which no token has") {
            Criticality.entries.forEach { level ->
                val padded = level.token.padEnd(Limits.MAX_CRITICALITY_TEXT_LENGTH, ' ')

                padded.length shouldBe Limits.MAX_CRITICALITY_TEXT_LENGTH
                Criticality.parseOrNull(padded).shouldBeNull()
            }
            Criticality.parseOrNull("sheddable-plus$EMOJI").shouldBeNull()
        }

        test("refuses a text of 17 code units or more, even one that starts with a token") {
            Limits.MAX_CRITICALITY_TEXT_LENGTH shouldBe LIMIT
            Criticality.parseOrNull("sheddable-plus${EMOJI}x").shouldBeNull()
            checkAll(CASES, tokensWithTails) { text -> Criticality.parseOrNull(text).shouldBeNull() }
            checkAll(CASES, longTexts) { text -> Criticality.parseOrNull(text).shouldBeNull() }
        }

        test("reads any text either as exactly one token or not at all") {
            checkAll(CASES, anyText) { text -> shouldReadBackExactly(text) }
            checkAll(CASES, hostileText) { text -> shouldReadBackExactly(text) }
        }
    }

    context("atMost") {
        test("lowers a level above the ceiling to the ceiling and keeps every other level") {
            Criticality.CriticalPlus.atMost(Criticality.Critical) shouldBe Criticality.Critical
            Criticality.Sheddable.atMost(Criticality.Critical) shouldBe Criticality.Sheddable
            Criticality.Critical.atMost(Criticality.Critical) shouldBe Criticality.Critical
        }

        test("never returns more than the level or the ceiling for any pair") {
            Criticality.entries.forEach { level ->
                Criticality.entries.forEach { ceiling ->
                    val bounded = level.atMost(ceiling)

                    bounded shouldBeLessThanOrEqualTo ceiling
                    bounded shouldBeLessThanOrEqualTo level
                    bounded shouldBe (level.takeIf { level <= ceiling } ?: ceiling)
                }
            }
        }
    }
})
