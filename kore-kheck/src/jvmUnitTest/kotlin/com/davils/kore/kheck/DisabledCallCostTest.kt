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

package com.davils.kore.kheck

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import java.util.concurrent.TimeUnit
import kotlin.io.path.Path
import kotlin.io.path.createTempFile
import kotlin.io.path.deleteExisting
import kotlin.io.path.readLines

internal const val BELOW_THRESHOLD: String = "below-threshold"
internal const val LOGGING_NOTHING: String = "logging-nothing"
private const val ALLOWED_BYTES: Long = 64L * 1024L
private const val PROBE: String = "com.davils.kore.kheck.DisabledCallProbeKt"
private const val WITHOUT_ESCAPE_ANALYSIS: String = "-XX:-DoEscapeAnalysis"
private const val MINUTES_TO_WAIT: Long = 2L

class DisabledCallCostTest : FunSpec({
    context("a call below the threshold of its logger") {
        test("allocates nothing without the escape analysis of the JIT, whatever its block would build") {
            val (escapeAnalysis, allocated, events) = measuredWithoutEscapeAnalysis(BELOW_THRESHOLD)

            escapeAnalysis shouldBe "false"
            allocated.toLong() shouldBeLessThan ALLOWED_BYTES
            events shouldBe "0"
        }
    }

    context("a call on the logger that logs nothing") {
        test("allocates nothing without the escape analysis of the JIT, however often it runs") {
            val (escapeAnalysis, allocated) = measuredWithoutEscapeAnalysis(LOGGING_NOTHING)

            escapeAnalysis shouldBe "false"
            allocated.toLong() shouldBeLessThan ALLOWED_BYTES
        }
    }
})

private fun measuredWithoutEscapeAnalysis(logger: String): List<String> {
    val result = createTempFile(prefix = "disabled-call-cost")
    val java = Path(System.getProperty("java.home"), "bin", "java")
    val classPath = System.getProperty("java.class.path")
    val command = listOf(java.toString(), WITHOUT_ESCAPE_ANALYSIS, "-cp", classPath, PROBE, logger, result.toString())
    val builder = ProcessBuilder(command)
    builder.inheritIO()
    val process = builder.start()
    val isDone = process.waitFor(MINUTES_TO_WAIT, TimeUnit.MINUTES)
    if (!isDone) process.destroyForcibly()
    isDone shouldBe true
    process.exitValue() shouldBe 0
    val lines = result.readLines()
    result.deleteExisting()
    return lines
}
