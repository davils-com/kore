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

package com.davils.kore.core.outcome

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.coroutines.yield
import kotlin.coroutines.cancellation.CancellationException

private const val ANSWER: Int = 42
private const val PROBLEM: String = "too long"

private val messageOf: (IllegalArgumentException) -> String? = { refusal -> refusal.message }

class OutcomeCaptureTest : FunSpec({
    context("a block that returns") {
        test("gives a success with its result") {
            outcomeOf(messageOf) { ANSWER } shouldBe Outcome.Success(ANSWER)
        }

        test("gives a success without a value for null") {
            outcomeOf(messageOf) { null } shouldBe Outcome.Success(null)
        }

        test("may suspend") {
            val outcome = outcomeOf(messageOf) {
                yield()
                ANSWER
            }
            outcome shouldBe Outcome.Success(ANSWER)
        }
    }

    context("a block that throws the named exception") {
        test("gives a failure made from it") {
            outcomeOf(messageOf) { throw IllegalArgumentException(PROBLEM) } shouldBe Outcome.Failure(PROBLEM)
        }

        test("gives a failure for a subtype as well") {
            outcomeOf(messageOf) { throw NumberFormatException(PROBLEM) } shouldBe Outcome.Failure(PROBLEM)
        }

        test("throws on what the making of the failure throws") {
            val defect = IllegalStateException(PROBLEM)
            val thrown = shouldThrow<IllegalStateException> {
                outcomeOf({ _: IllegalArgumentException -> throw defect }) { throw IllegalArgumentException(PROBLEM) }
            }
            thrown shouldBeSameInstanceAs defect
        }
    }

    context("a block that throws anything else") {
        test("throws on another exception as it is") {
            val defect = IllegalStateException(PROBLEM)
            val thrown = shouldThrow<IllegalStateException> { outcomeOf(messageOf) { throw defect } }
            thrown shouldBeSameInstanceAs defect
        }

        test("throws on an error even when every exception is named") {
            val defect = AssertionError(PROBLEM)
            val thrown = shouldThrow<AssertionError> {
                outcomeOf({ refusal: Exception -> refusal.message }) { throw defect }
            }
            thrown shouldBeSameInstanceAs defect
        }

        test("throws on a cancellation even when every exception is named") {
            val cancellation = CancellationException(PROBLEM)
            val thrown = shouldThrow<CancellationException> {
                outcomeOf({ refusal: Exception -> refusal.message }) { throw cancellation }
            }
            thrown shouldBeSameInstanceAs cancellation
        }
    }
})
