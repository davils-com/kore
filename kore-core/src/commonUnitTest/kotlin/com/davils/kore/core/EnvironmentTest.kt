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

package com.davils.kore.core

import com.davils.kore.core.text.fixture.hostileText
import com.davils.kore.core.text.fixture.shouldBeSafeToShow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.property.checkAll

private const val TOKEN: String = "API_TOKEN"
private const val SECRET: String = "s3cr3t-value"

private val variables: Map<String, String> = mapOf(TOKEN to SECRET, "HOME" to "/home/core")

class EnvironmentTest : FunSpec({
    context("a masked environment") {
        test("gives every value by its name") {
            val environment = MaskedEnvironment(variables, isCaseInsensitive = false)

            environment[TOKEN] shouldBe SECRET
            environment.containsKey("HOME") shouldBe true
            environment.containsKey("MISSING") shouldBe false
            environment shouldBe variables
        }

        test("shows names but never values") {
            val environment = MaskedEnvironment(variables, isCaseInsensitive = false)

            environment.toString() shouldBe "{API_TOKEN=****, HOME=****}"
            environment.entries.toString() shouldNotContain SECRET
            val entries = environment.entries
            val token = entries.first { entry -> entry.key == TOKEN }

            token.toString() shouldBe "API_TOKEN=****"
        }

        test("escapes hostile names") {
            checkAll(hostileText) { name ->
                val environment = MaskedEnvironment(mapOf(name to SECRET), isCaseInsensitive = false)

                environment.toString().shouldBeSafeToShow()
            }
        }

        test("compares entries like any other map") {
            val masked = MaskedEnvironment(variables, isCaseInsensitive = false).entries
            val entry = masked.first { candidate -> candidate.key == TOKEN }
            val plain = variables.entries.first { candidate -> candidate.key == TOKEN }

            (entry == plain) shouldBe true
            entry.hashCode() shouldBe plain.hashCode()
            entry.equals(TOKEN) shouldBe false
        }

        test("cannot be changed by a caller") {
            val environment: Map<String, String> = MaskedEnvironment(variables, isCaseInsensitive = false)

            shouldThrowAny { (environment as MutableMap<String, String>).clear() }
        }

        test("tells names apart by their case where the platform does") {
            val environment = MaskedEnvironment(mapOf("Path" to SECRET), isCaseInsensitive = false)

            environment["PATH"] shouldBe null
            environment.containsKey("path") shouldBe false
        }

        test("finds a name in any case where the platform ignores it, as Windows does") {
            val variables = mapOf("Path" to SECRET, "HOME" to "/home/core")
            val environment = MaskedEnvironment(variables, isCaseInsensitive = true)

            environment["PATH"] shouldBe SECRET
            environment["path"] shouldBe SECRET
            environment.containsKey("home") shouldBe true
            environment.containsKey("MISSING") shouldBe false
            environment.keys shouldBe setOf("Path", "HOME")
        }

        test("keeps the first of two names that differ only in case where the platform ignores it") {
            val environment = MaskedEnvironment(mapOf("Path" to SECRET, "PATH" to "/usr/bin"), isCaseInsensitive = true)

            environment["path"] shouldBe SECRET
            environment["PATH"] shouldBe SECRET
        }
    }

    context("a single variable of the process") {
        test("is null when it is not set") {
            processVariable("KORE_SURELY_UNSET_VARIABLE_4F2A") shouldBe null
        }

        test("refuses a name that no platform allows, without repeating it") {
            val refused = listOf("", "SECRET\u0000NAME", "N".repeat(Limits.MAX_NAME_LENGTH + 1))

            refused.forEach { name ->
                val failure = shouldThrow<IllegalArgumentException> { processVariable(name) }

                failure.message.orEmpty() shouldNotContain "SECRET"
            }
        }

        test("looks up a name with an equals sign, as Windows names its hidden variables") {
            processVariable("=KORE_SURELY_UNSET") shouldBe null
            processVariable("KORE=SURELY_UNSET") shouldBe null
        }

        test("never reads what an environment inherits, such as the functions of its prototype") {
            listOf("toString", "constructor", "__proto__", "hasOwnProperty").forEach { name ->
                processVariable(name) shouldBe null
            }
        }

        test("accepts a name of the longest length") {
            processVariable("N".repeat(Limits.MAX_NAME_LENGTH)) shouldBe null
        }
    }

    context("the names of the process variables") {
        test("are sorted, distinct and the names of the environment") {
            val names = processVariableNames()

            names shouldBe names.distinct().sorted()
            names.toSet() shouldBe processEnvironment().keys
        }

        test("cannot be changed by a caller") {
            val names = processVariableNames()

            shouldThrowAny { (names as MutableList<String>).clear() }
        }
    }

    context("the process environment") {
        test("agrees with a single variable for every name, in any case") {
            val environment = processEnvironment()

            val names = processVariableNames().filter { name -> name.uppercase().length <= Limits.MAX_NAME_LENGTH }
            names.forEach { name ->
                val shouted = name.uppercase()
                environment[shouted] shouldBe processVariable(shouted)
                environment[name] shouldBe processVariable(name)
            }
        }

        test("is masked") {
            val environment = processEnvironment()

            environment.values.forEach { value ->
                if (value.length > 1) environment.toString() shouldNotContain "=$value"
            }
        }
    }
})
