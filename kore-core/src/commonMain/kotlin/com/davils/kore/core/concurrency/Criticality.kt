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

/**
 * How important a unit of work is when there is not enough capacity for all of it, the vocabulary of admission and
 * load shedding.
 *
 * A service under load sheds the least critical work first. The four levels compare by importance, so a more critical
 * level is greater: `CriticalPlus > Critical > SheddablePlus > Sheddable`, and [entries] lists them from the least to
 * the most critical. The order and every [token] are part of the contract of this type; neither changes outside a
 * major version.
 *
 * A criticality that arrives from outside, such as in the header of a request, is never trusted as it is. Read it with
 * [parseOrNull], which accepts only the exact [token] of a level, and bound it with [atMost] by the ceiling the caller
 * is entitled to, so that a caller can lower the criticality of its work but never raise it above that ceiling.
 * Which level is the ceiling of which caller is the decision of the service, not of this type.
 *
 * The levels are immutable and safe to share between threads.
 *
 * @since 3.1.0
 */
public enum class Criticality(
    /**
     * The stable text of this level, in lowercase ASCII letters and hyphens, such as `critical-plus`.
     *
     * It is what a protocol carries and what [parseOrNull] reads back. It contains no character that needs escaping,
     * so it can be shown, logged and used as the value of a metric attribute as it is.
     *
     * @since 3.1.0
     */
    public val token: String,
) {
    /**
     * Work that may be dropped first, such as a batch job, a prefetch or a retry that is not urgent.
     *
     * @since 3.1.0
     */
    Sheddable("sheddable"),

    /**
     * Work that may be dropped, but only after every [Sheddable] unit of work, such as a background refresh that a
     * user will eventually notice.
     *
     * @since 3.1.0
     */
    SheddablePlus("sheddable-plus"),

    /**
     * Work that a user waits for, such as the request behind an interactive page; the default of most work that is
     * served.
     *
     * @since 3.1.0
     */
    Critical("critical"),

    /**
     * Work whose loss breaks the service itself, such as a health check, a lease renewal or the traffic of the
     * control plane, and which is dropped last. A service grants this level by its own declaration and never because
     * a caller asked for it.
     *
     * @since 3.1.0
     */
    CriticalPlus("critical-plus"),
    ;

    /**
     * Bounds this level by [ceiling].
     *
     * It is how a criticality that a caller asked for is limited to what the caller is entitled to: a level above the
     * ceiling becomes the ceiling, every other level stays as it is.
     *
     * @param ceiling the most critical level that is allowed.
     * @return this level if it is not above [ceiling], otherwise [ceiling].
     * @since 3.1.0
     */
    public fun atMost(ceiling: Criticality): Criticality = minOf(a = this, b = ceiling)

    /**
     * Reads criticalities.
     *
     * @since 3.1.0
     */
    public companion object {
        /**
         * Reads the level whose [token] equals [text].
         *
         * Only the exact token is accepted: no other case, no whitespace or padding, no Unicode look-alike and no name
         * of an enum constant. A text longer than [Limits.MAX_CRITICALITY_TEXT_LENGTH] is refused before a single
         * character of it is compared. Since the text may come from an attacker, the result is `null` for everything
         * that is not a token, and the caller decides whether that means a default or a refusal; this function never
         * throws.
         *
         * @param text the text to read, such as the value of a header.
         * @return the level whose token is [text], or `null` if there is none or [text] is too long.
         * @since 3.1.0
         */
        public fun parseOrNull(text: String): Criticality? {
            val isTooLong = text.length > Limits.MAX_CRITICALITY_TEXT_LENGTH
            if (isTooLong) return null
            return entries.firstOrNull { level -> level.token == text }
        }
    }
}
