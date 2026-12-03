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

package com.davils.kore.core.failure

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

private const val ANSWER: Int = 42
private const val RETURNS_THE_RESULT: String = "returns the result of the block"
private const val CONTAINS_AS_THROWN: String = "contains an exception as it was thrown"
private const val BROKEN: String = "broken"
private const val FOREIGN_MESSAGE: String =
    "The attempt ended in a cancellation that did not come from the cancellation of its caller"

private fun brokenCall(failure: Throwable): Int = throw failure

class ContainmentTest : FunSpec({
    context("contained") {
        test(RETURNS_THE_RESULT) {
            contained { ANSWER }.getOrNull() shouldBe ANSWER
        }

        test(CONTAINS_AS_THROWN) {
            val failure = IllegalStateException(BROKEN)

            contained { brokenCall(failure) }.exceptionOrNull() shouldBeSameInstanceAs failure
        }

        test("contains an error that is no failure of the platform") {
            val failure = NotImplementedError("later")

            contained { brokenCall(failure) }.exceptionOrNull() shouldBeSameInstanceAs failure
        }

        test("passes on every cancellation unchanged") {
            val cancellation = CancellationException("stop")

            val thrown = shouldThrow<CancellationException> { contained { brokenCall(cancellation) } }

            thrown shouldBeSameInstanceAs cancellation
        }
    }

    context("isolated") {
        test(RETURNS_THE_RESULT) {
            isolated { ANSWER }.getOrNull() shouldBe ANSWER
        }

        test(CONTAINS_AS_THROWN) {
            val failure = IllegalStateException(BROKEN)

            isolated { brokenCall(failure) }.exceptionOrNull() shouldBeSameInstanceAs failure
        }

        test("contains an error that is no failure of the platform") {
            val failure = NotImplementedError("later")

            isolated { brokenCall(failure) }.exceptionOrNull() shouldBeSameInstanceAs failure
        }

        test("contains a cancellation as the cause of an IllegalStateException") {
            val cancellation = CancellationException("stop")

            val failure = isolated { brokenCall(cancellation) }.exceptionOrNull()

            val wrapped = failure.shouldBeInstanceOf<IllegalStateException>()
            wrapped.cause shouldBeSameInstanceAs cancellation
            wrapped.message shouldBe FOREIGN_MESSAGE
        }

        test("contains the cancellation of a cancelled channel") {
            val channel = Channel<Int>()
            channel.cancel()

            val failure = isolated { channel.tryReceive().getOrThrow() }.exceptionOrNull()

            val wrapped = failure.shouldBeInstanceOf<IllegalStateException>()
            wrapped.cause.shouldBeInstanceOf<CancellationException>()
        }

        test("contains a cancellation while its own coroutine is being cancelled") {
            val cancellation = CancellationException("late")
            var outcome: Result<Int>? = null

            coroutineScope {
                launch {
                    currentCoroutineContext().cancel()
                    outcome = isolated { brokenCall(cancellation) }
                }
            }

            val wrapped = outcome?.exceptionOrNull().shouldBeInstanceOf<IllegalStateException>()
            wrapped.cause shouldBeSameInstanceAs cancellation
        }

        test("never makes a later getOrThrow throw a cancellation") {
            val result = isolated { brokenCall(CancellationException("stop")) }

            shouldThrow<IllegalStateException> { result.getOrThrow() }
        }
    }

    context("attempted") {
        test(RETURNS_THE_RESULT) {
            attempted { ANSWER }.getOrNull() shouldBe ANSWER
        }

        test(CONTAINS_AS_THROWN) {
            val failure = IllegalArgumentException("refused")

            attempted { brokenCall(failure) }.exceptionOrNull() shouldBeSameInstanceAs failure
        }

        test("contains a cancellation that does not come from its caller") {
            val foreign = CompletableDeferred<Int>()
            foreign.cancel()

            val failure = attempted { foreign.await() }.exceptionOrNull()

            val wrapped = failure.shouldBeInstanceOf<IllegalStateException>()
            wrapped.cause.shouldBeInstanceOf<CancellationException>()
        }

        test("passes on the cancellation of its own coroutine") {
            val never = CompletableDeferred<Int>()
            var outcome: Result<Int>? = null

            coroutineScope {
                val job = launch(start = CoroutineStart.UNDISPATCHED) { outcome = attempted { never.await() } }
                job.cancelAndJoin()
                job.isCancelled shouldBe true
            }

            outcome.shouldBeNull()
        }
    }

    context("rethrowIfFatal") {
        test("returns for an ordinary exception") {
            IllegalStateException(BROKEN).rethrowIfFatal()
        }

        test("throws a cancellation again") {
            val cancellation = CancellationException("stop")

            val thrown = shouldThrow<CancellationException> { cancellation.rethrowIfFatal() }

            thrown shouldBeSameInstanceAs cancellation
        }
    }
})
