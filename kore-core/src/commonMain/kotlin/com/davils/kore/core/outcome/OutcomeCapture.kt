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

import com.davils.kore.core.failure.rethrowIfFatal
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs [block] and returns its result as a success, or as a failure if it throws an exception of the type [E].
 *
 * `outcomeOf` is the border between code that refuses with an exception of its own and an interface that answers with
 * an [Outcome]. The type of the exception follows from the parameter of [failure]:
 *
 * ```kotlin
 * val opened = outcomeOf({ refusal: StoreException -> refusal.failure }) { store.open(name) }
 * ```
 *
 * Only an exception of the type [E] becomes a failure. Every other throwable is thrown on as it is, because it is a
 * defect and no answer of [block]. Two kinds are thrown on even if [E] is a supertype of them, such as [Exception]: a
 * [CancellationException], which would otherwise be lost and with it the cancellation of the calling coroutine, and a
 * failure of the platform, as [rethrowIfFatal] describes.
 *
 * [block] may suspend where the caller may, because `outcomeOf` is inline. Foreign code, whose exceptions are not known
 * and whose cancellations are not the caller's own, runs through `isolated` or `attempted` instead.
 *
 * @param E the type of the exception that is an answer of [block].
 * @param T the type of the value.
 * @param F the type of the failure.
 * @param failure turns the exception into the failure; called only for an exception of the type [E], and what it throws
 * is thrown on.
 * @param block the code to run.
 * @return a success with the result of [block], or a failure with what [failure] made of the exception.
 * @throws CancellationException if [block] threw one.
 * @throws Throwable what [block] threw, if it is not of the type [E] or is a failure of the platform.
 * @since 3.5.0
 */
public inline fun <reified E : Exception, T, F> outcomeOf(failure: (E) -> F, block: () -> T): Outcome<T, F> {
    val result = runCatching(block)
    val thrown = result.exceptionOrNull() ?: return Outcome.Success(result.getOrThrow())
    val refusal = thrown as? E ?: throw thrown
    refusal.rethrowIfFatal()
    return Outcome.Failure(failure(refusal))
}
