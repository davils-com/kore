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

@file:OptIn(DavilsInternal::class, ExperimentalAtomicApi::class)

package com.davils.kore.core.concurrency

import com.davils.kore.core.annotation.DavilsInternal
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.plusAssign
import kotlin.coroutines.cancellation.CancellationException

private const val ANSWER: Int = 42
private const val HANDLE: String = "open handle"
private const val SIMULATED: String = "simulated"
private const val CALLS: Int = 64

private val workers: CoroutineDispatcher = sharedWorkers()

private fun sharedWorkers(dispatcher: CoroutineDispatcher = Dispatchers.Default): CoroutineDispatcher = dispatcher

private suspend fun failureOfStoppedCall(onCancel: () -> Unit, afterStop: () -> String): Throwable? {
    val started = Gate()
    val stopped = Gate()
    val seen = AtomicReference<Throwable?>(null)
    supervisorScope {
        val caller = launch(workers) {
            val failure = shouldThrow<Throwable> {
                blocking(
                    workers,
                    onCancel = {
                        stopped.open()
                        onCancel()
                    },
                ) {
                    started.open()
                    stopped.opensInTime() shouldBe true
                    afterStop()
                }
            }
            seen.store(failure)
        }
        started.opensInTime() shouldBe true
        caller.cancelAndJoin()
    }
    return seen.load()
}

class BlockingSharedTest : FunSpec({
    context("a blocking call that is not cancelled") {
        test("returns its result without being told to stop or discarding it") {
            val callbacks = AtomicInt(0)

            val result = blocking(
                workers,
                onCancel = { callbacks += 1 },
                onDiscard = { callbacks += 1 },
            ) { ANSWER }

            result shouldBe ANSWER
            callbacks.load() shouldBe 0
        }

        test("passes on the failure of the call and never tells it to stop") {
            val cancels = AtomicInt(0)

            val failure = shouldThrow<IllegalArgumentException> {
                blocking(workers, onCancel = { cancels += 1 }) {
                    throw IllegalArgumentException(SIMULATED)
                }
            }

            failure.message shouldBe SIMULATED
            cancels.load() shouldBe 0
        }

        test("keeps many calls that run at once apart") {
            supervisorScope {
                val calls = List(CALLS) { index -> async { blocking(workers, onCancel = {}) { index } } }
                calls.awaitAll() shouldBe List(CALLS) { index -> index }
            }
        }
    }

    context("a blocking call whose caller is cancelled") {
        test("never starts when it was still waiting for its dispatcher") {
            val occupied = Gate()
            val release = Gate()
            val hasRun = AtomicBoolean(false)
            val cancels = AtomicInt(0)
            val narrow = workers.limitedParallelism(1)

            supervisorScope {
                launch(narrow) {
                    occupied.open()
                    release.opensInTime()
                }
                occupied.opensInTime() shouldBe true
                val caller = launch(start = CoroutineStart.UNDISPATCHED) {
                    blocking(narrow, onCancel = { cancels += 1 }) { hasRun.store(true) }
                }
                caller.cancel()
                release.open()
                caller.join()
            }

            hasRun.load() shouldBe false
            cancels.load() shouldBe 0
        }

        test("is told to stop once while it runs and hands its late result to onDiscard") {
            val started = Gate()
            val stopped = Gate()
            val cancels = AtomicInt(0)
            val discarded = AtomicReference<String?>(null)

            supervisorScope {
                val caller = launch(start = CoroutineStart.UNDISPATCHED) {
                    blocking(
                        workers,
                        onCancel = {
                            cancels += 1
                            stopped.open()
                        },
                        onDiscard = { handle: String -> discarded.store(handle) },
                    ) {
                        started.open()
                        stopped.opensInTime() shouldBe true
                        HANDLE
                    }
                }
                started.opensInTime() shouldBe true
                caller.cancelAndJoin()
            }

            cancels.load() shouldBe 1
            discarded.load() shouldBe HANDLE
        }

        test("hands a result that was ready but never delivered to onDiscard without being told to stop") {
            val occupied = Gate()
            val release = Gate()
            val cancels = AtomicInt(0)
            val discarded = AtomicReference<String?>(null)
            val narrow = workers.limitedParallelism(1)
            val call = BlockingCall(
                onCancel = { cancels += 1 },
                onDiscard = { handle: String -> discarded.store(handle) },
            ) {
                occupied.opensInTime() shouldBe true
                HANDLE
            }

            supervisorScope {
                val caller = launch(narrow) { call.awaitOn(workers) }
                becomesTrue { call.state == BlockingState.Running } shouldBe true
                launch(narrow) {
                    occupied.open()
                    release.opensInTime()
                }
                becomesTrue { call.state == BlockingState.Done } shouldBe true
                caller.cancel()
                release.open()
                caller.join()
            }

            cancels.load() shouldBe 0
            discarded.load() shouldBe HANDLE
        }
    }

    context("failures around a cancelled call") {
        test("of onCancel are attached to the cancellation") {
            val failure = failureOfStoppedCall(onCancel = { error(SIMULATED) }) { HANDLE }

            failure.shouldBeInstanceOf<CancellationException>()
            failure.suppressedExceptions.map { suppressed -> suppressed.message } shouldBe listOf(SIMULATED)
        }

        test("of a call that broke off after it was told to stop are attached to the cancellation") {
            val failure = failureOfStoppedCall(onCancel = {}) { error(SIMULATED) }

            failure.shouldBeInstanceOf<CancellationException>()
            failure.suppressedExceptions.map { suppressed -> suppressed.message } shouldBe listOf(SIMULATED)
        }

        test("that are errors are thrown in place of the cancellation") {
            val failure = failureOfStoppedCall(onCancel = {}) { throw AssertionError(SIMULATED) }

            failure.shouldBeInstanceOf<AssertionError>()
        }
    }

    context("a cancellation that the caller did not cause") {
        test("is the cause of an IllegalStateException and never thrown as it is") {
            val failure = shouldThrow<IllegalStateException> {
                blocking(workers, onCancel = {}) { throw CancellationException(SIMULATED) }
            }

            failure::class shouldBe IllegalStateException::class
            failure.cause.shouldBeInstanceOf<CancellationException>()
        }
    }
})
