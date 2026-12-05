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
import com.davils.kore.kheck.record.LogEvent
import com.davils.kore.kheck.record.LogMarker
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

private const val MESSAGE: String = "connected"
private const val CALLS: Int = 3

class LoggerTest : FunSpec({
    context("the logger that logs nothing") {
        test("is disabled for every level, takes events and hands itself out as its child") {
            val none = Logger.None
            LogLevel.entries.forEach { level -> none.isEnabled(level) shouldBe false }
            none.emit(LogLevel.Error, LogEvent(MESSAGE))
            none.name shouldBe LoggerName.ROOT
            none.child("pool") shouldBeSameInstanceAs none
        }

        test("never evaluates the event of a call") {
            val evaluated = mutableListOf<String>()
            val none = Logger.None
            none.error {
                evaluated += MESSAGE
                MESSAGE
            }
            evaluated.shouldBeEmpty()
        }
    }

    context("a call below the threshold") {
        test("never evaluates its event") {
            val logger = CollectingLogger(LogLevel.Info)
            val evaluated = mutableListOf<String>()
            logger.trace {
                evaluated += "trace"
                MESSAGE
            }
            logger.debug {
                evaluated += "debug"
                MESSAGE
            }
            logger.info {
                evaluated += "info"
                MESSAGE
            }
            evaluated shouldBe listOf("info")
            logger.levels shouldBe listOf(LogLevel.Info)
        }
    }

    context("a call at or above the threshold") {
        test("lets an exception of the caller's own block reach the caller and logs nothing") {
            val logger = CollectingLogger(LogLevel.Trace)
            val failure = IllegalStateException(MESSAGE)

            val thrown = shouldThrow<IllegalStateException> {
                logger.info {
                    field("before", 1)
                    throw failure
                }
            }

            thrown shouldBeSameInstanceAs failure
            logger.events.shouldBeEmpty()
        }

        test("emits one event per level with its fields, its cause and its markers") {
            val logger = CollectingLogger(LogLevel.Trace)
            val failure = IllegalStateException("refused")
            logger.trace { MESSAGE }
            logger.debug { MESSAGE }
            logger.info {
                field("attempts", CALLS)
                marker(LogMarker.AUDIT)
                MESSAGE
            }
            logger.warn { MESSAGE }
            logger.error {
                cause(failure)
                MESSAGE
            }
            logger.log(LogLevel.Off) { MESSAGE }
            logger.levels shouldBe listOf(LogLevel.Trace, LogLevel.Debug, LogLevel.Info, LogLevel.Warn, LogLevel.Error)
            val audited = logger.events[2]
            audited.fields.keys shouldBe setOf("attempts")
            audited.markers shouldBe setOf(LogMarker.AUDIT)
            logger.events.last().cause shouldBe failure
        }
    }
})
