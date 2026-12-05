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

import com.davils.kore.kheck.fixture.CollectingLogger
import com.davils.kore.kheck.record.LogMarker
import com.davils.kore.kheck.record.LogValue
import com.sun.management.HotSpotDiagnosticMXBean
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import kotlin.io.path.Path
import kotlin.io.path.writeLines

private const val CALLS: Int = 1_000_000
private const val ESCAPE_ANALYSIS: String = "DoEscapeAnalysis"
internal const val CLASS_PATH: String = "java.class.path"

fun main(arguments: Array<String>) {
    val collecting = CollectingLogger(LogLevel.Off)
    val loggers = mapOf(BELOW_THRESHOLD to collecting, LOGGING_NOTHING to Logger.None)
    val (kind, result) = arguments
    val logger = loggers.getValue(kind)
    val diagnostics = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean::class.java)
    val escapeAnalysis = diagnostics.getVMOption(ESCAPE_ANALYSIS)

    logDisabled(logger)
    val before = allocatedBytes()
    logDisabled(logger)
    val allocated = allocatedBytes() - before

    val classPath = System.getProperty(CLASS_PATH)
    val lines = listOf(escapeAnalysis.value, "$allocated", "${collecting.events.size}", classPath)
    Path(result).writeLines(lines)
}

private fun logDisabled(logger: Logger) {
    val failure = IllegalStateException("refused")
    repeat(CALLS) { index ->
        logger.trace { "trace $index" }
        logger.debug {
            field("index", index)
            group("peer") { field("port", index) }
            "debug $index"
        }
        logger.info {
            field("items", LogValue.Items(listOf(LogValue.Integer(index.toLong()))))
            marker(LogMarker("m$index"))
            "info $index"
        }
        logger.warn { "warn $index" }
        logger.error {
            cause(failure)
            "error $index"
        }
        logger.log(LogLevel.Off) { "off $index" }
    }
}

private fun allocatedBytes(): Long {
    val threads = ManagementFactory.getThreadMXBean() as ThreadMXBean
    val current = Thread.currentThread()
    return threads.getThreadAllocatedBytes(current.threadId())
}
