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

package com.davils.kore.core.arguments.conversion

import com.davils.kore.core.arguments.conversion.fixture.Colour
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldNotBeInstanceOf

private const val LIBRARY: String = "library"

class ChoiceConverterTest : FunSpec({
    context("the choice converter") {
        test("lists the allowed values in the order they were declared") {
            val converter = Converters.choice(LIBRARY, "service", "app")

            converter.shouldBeInstanceOf<ChoiceConverter<String>>().choices shouldBe listOf(LIBRARY, "service", "app")
        }

        test("still reads a value regardless of the case of its ASCII letters") {
            Converters.choice(LIBRARY).convert("LIBRARY") shouldBe LIBRARY
        }
    }

    context("the enum converter") {
        test("lists the names of the constants in the order they were declared") {
            val converter = Converters.enum<Colour>()

            converter.shouldBeInstanceOf<ChoiceConverter<Colour>>().choices shouldBe listOf("Red", "Green", "Blue")
        }
    }

    context("the choices") {
        test("cannot be changed through a cast") {
            val converter = Converters.choice("a", "b").shouldBeInstanceOf<ChoiceConverter<String>>()

            shouldThrowAny { (converter.choices as MutableList<String>).add("c") }
            converter.choices shouldBe listOf("a", "b")
        }
    }

    context("a custom converter") {
        test("is no choice converter even when it wraps one") {
            Converters.custom("template", Converters.choice("a")).shouldNotBeInstanceOf<ChoiceConverter<*>>()
        }
    }
})
