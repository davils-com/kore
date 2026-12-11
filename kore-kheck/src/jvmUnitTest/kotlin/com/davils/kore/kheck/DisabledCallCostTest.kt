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
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.io.path.Path
import kotlin.io.path.createTempFile
import kotlin.io.path.deleteExisting
import kotlin.io.path.isExecutable
import kotlin.io.path.readLines
import kotlin.io.path.writeText

internal const val BELOW_THRESHOLD: String = "below-threshold"
internal const val LOGGING_NOTHING: String = "logging-nothing"
private const val ALLOWED_BYTES: Long = 64L * 1024L
private const val PROBE: String = "com.davils.kore.kheck.DisabledCallProbeKt"
private const val WITHOUT_ESCAPE_ANALYSIS: String = "-XX:-DoEscapeAnalysis"
private const val MINUTES_TO_WAIT: Long = 2L
private const val LAUNCHER: String = "java"
private const val WINDOWS_LAUNCHER: String = "java.exe"
private const val AWKWARD_ENTRY: String = """missing dir\with "quotes" and backslashes"""

class DisabledCallCostTest : FunSpec({
    context("a call below the threshold of its logger") {
        test("allocates nothing without the escape analysis of the JIT, whatever its block would build") {
            val measured = measuredWithoutEscapeAnalysis(BELOW_THRESHOLD)
            val [escapeAnalysis, allocated, events] = measured

            escapeAnalysis shouldBe "false"
            allocated.toLong() shouldBeLessThan ALLOWED_BYTES
            events shouldBe "0"
            measured.last() shouldBe probeClassPath()
        }
    }

    context("a call on the logger that logs nothing") {
        test("allocates nothing without the escape analysis of the JIT, however often it runs") {
            val [escapeAnalysis, allocated] = measuredWithoutEscapeAnalysis(LOGGING_NOTHING)

            escapeAnalysis shouldBe "false"
            allocated.toLong() shouldBeLessThan ALLOWED_BYTES
        }
    }
})

private fun measuredWithoutEscapeAnalysis(logger: String): List<String> {
    val result = createTempFile(prefix = "disabled-call-cost")
    val arguments = createTempFile(prefix = "disabled-call-cost", suffix = ".args")
    arguments.writeText("-cp ${quoted(probeClassPath())}")
    val command = listOf(javaLauncher(), WITHOUT_ESCAPE_ANALYSIS, "@$arguments", PROBE, logger, result.toString())
    val builder = ProcessBuilder(command)
    builder.inheritIO()
    val process = builder.start()
    val isDone = process.waitFor(MINUTES_TO_WAIT, TimeUnit.MINUTES)
    if (!isDone) process.destroyForcibly()
    isDone shouldBe true
    process.exitValue() shouldBe 0
    val lines = result.readLines()
    result.deleteExisting()
    arguments.deleteExisting()
    return lines
}

private fun probeClassPath(): String = System.getProperty(CLASS_PATH) + File.pathSeparator + AWKWARD_ENTRY

private fun javaLauncher(): String {
    val system = System.getProperty("os.name")
    val isWindows = system.startsWith(prefix = "Windows", ignoreCase = true)
    val name = WINDOWS_LAUNCHER.takeIf { isWindows } ?: LAUNCHER
    val launcher = Path(System.getProperty("java.home"), "bin", name)
    launcher.isExecutable() shouldBe true
    return launcher.toString()
}

private fun quoted(argument: String): String {
    val unslashed = argument.replace(oldValue = "\\", newValue = "\\\\")
    val escaped = unslashed.replace(oldValue = "\"", newValue = "\\\"")
    return "\"$escaped\""
}
