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
import com.davils.kore.kheck.fixture.nestedEntries
import com.davils.kore.testing.isSafeToShow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldEndWith

private const val PAIR: String = "😀"
private const val CUT: String = "…"

class ShownTextTest : FunSpec({
    context("the parts of a shown text") {
        test("separates the markers of an event and quotes each") {
            val event = LogEvent("m", markers = setOf(LogMarker.AUDIT, LogMarker.SECURITY))

            event.toString() shouldContain """markers=["AUDIT", "SECURITY"]"""
        }

        test("shows a group nested deeper than the limit as a mark") {
            val shown = nestedEntries(Limits.MAX_DEPTH + 1).toString()

            shown shouldContain CUT
            shown shouldEndWith "}".repeat(Limits.MAX_DEPTH)
        }
    }

    context("the length of a shown text") {
        test("keeps a text of exactly the most characters whole") {
            val shown = ShownText()
            shown.plain("a".repeat(Limits.MAX_SHOWN_LENGTH))

            shown.toString() shouldBe "a".repeat(Limits.MAX_SHOWN_LENGTH)
        }

        test("keeps one character back for the mark when a text is cut") {
            val shown = ShownText()
            shown.plain("a".repeat(Limits.MAX_SHOWN_LENGTH - 1))
            shown.plain("bc")

            shown.toString() shouldBe "a".repeat(Limits.MAX_SHOWN_LENGTH - 1) + CUT
        }

        test("gives up the last character for the mark when the text is already full") {
            val shown = ShownText()
            shown.plain("a".repeat(Limits.MAX_SHOWN_LENGTH))
            shown.plain("b")
            shown.plain("c")

            shown.toString() shouldBe "a".repeat(Limits.MAX_SHOWN_LENGTH - 1) + CUT
        }

        test("never leaves half a character before the mark") {
            val shown = ShownText()
            shown.plain("a".repeat(Limits.MAX_SHOWN_LENGTH - 2) + PAIR)
            shown.plain("b")

            val text = shown.toString()
            isSafeToShow(text) shouldBe true
            text shouldEndWith "a$CUT"
        }
    }
})
