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

package com.davils.kore.core.version

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.time.Duration
import kotlin.time.measureTime

private const val FEWER_INTERVALS: Int = 5_000
private const val GROWTH: Int = 4
private const val MOST_SLOWDOWN: Double = 8.0
private const val MEASUREMENTS: Int = 5
private const val LABEL: String = "rc"

private fun candidate(major: Int): SemanticVersion = SemanticVersion(major, preRelease = listOf(LABEL))

private fun everyOther(first: Int, intervals: Int): List<SemanticVersionRange> =
    (first until intervals step 2).map { major -> SemanticVersionRange.exactly(candidate(major)) }

private fun unionOf(parts: List<SemanticVersionRange>): SemanticVersionRange {
    if (parts.size == 1) return parts.single()
    val half = parts.size / 2
    val lower = parts.subList(fromIndex = 0, toIndex = half)
    val upper = parts.subList(fromIndex = half, toIndex = parts.size)
    return unionOf(lower) union unionOf(upper)
}

private fun combiningTime(intervals: Int): Duration {
    val even = unionOf(everyOther(first = 0, intervals = intervals))
    val odd = unionOf(everyOther(first = 1, intervals = intervals))

    val every: SemanticVersionRange
    val shared: SemanticVersionRange
    val elapsed = measureTime {
        every = even union odd
        shared = even intersect odd
    }

    every.intervals.size shouldBe intervals
    every.contains(candidate(1)) shouldBe true
    shared shouldBe SemanticVersionRange.NONE
    every intersect even shouldBe even
    return elapsed
}

private fun shortestCombiningTime(intervals: Int): Duration = (1..MEASUREMENTS).minOf { combiningTime(intervals) }

class SemanticVersionRangeScaleTest : FunSpec({
    context("combining ranges of many intervals") {
        test("takes time that grows only a little faster than the number of their intervals") {
            combiningTime(FEWER_INTERVALS)
            val fewer = shortestCombiningTime(FEWER_INTERVALS)
            val more = shortestCombiningTime(FEWER_INTERVALS * GROWTH)

            more / fewer shouldBeLessThan MOST_SLOWDOWN
        }
    }
})
