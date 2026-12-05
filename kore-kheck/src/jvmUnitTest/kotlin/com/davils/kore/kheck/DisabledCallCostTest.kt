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
import com.sun.management.ThreadMXBean
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.longs.shouldBeLessThan
import java.lang.management.ManagementFactory
import java.util.concurrent.FutureTask
import kotlin.concurrent.thread

private const val CALLS: Int = 1_000_000
private const val ALLOWED_BYTES: Long = 64L * 1024L

class DisabledCallCostTest : FunSpec({
    context("a call below the threshold of its logger") {
        test("allocates nothing, however often it runs and whatever its block would build") {
            val logger = CollectingLogger(LogLevel.Off)

            allocatedOnOwnThread { logDisabled(logger) } shouldBeLessThan ALLOWED_BYTES
            logger.events.shouldBeEmpty()
        }
    }

    context("a call on the logger that logs nothing") {
        test("allocates nothing, however often it runs") {
            allocatedOnOwnThread { logDisabled(Logger.None) } shouldBeLessThan ALLOWED_BYTES
        }
    }
})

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

private fun allocatedOnOwnThread(calls: () -> Unit): Long {
    val measurement = FutureTask {
        calls()
        val before = allocatedBytes()
        calls()
        allocatedBytes() - before
    }
    val worker = thread(name = "disabled-call-cost") { measurement.run() }
    worker.join()
    return measurement.get()
}

private fun allocatedBytes(): Long {
    val threads = ManagementFactory.getThreadMXBean() as ThreadMXBean
    val current = Thread.currentThread()
    return threads.getThreadAllocatedBytes(current.threadId())
}
