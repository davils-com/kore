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

package com.davils.kore.kheck.record

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll

private const val CASES: Int = 10_000
private const val JAVA_PADDED_DIGITS: Int = 2

private val anyBits: Arb<Long> = Arb.long()

private val doublesOfAnyBits: Arb<Double> = anyBits.map(Double::fromBits)

private fun significantDigitsOf(text: String): Int {
    val mantissa = text.substringBefore('E')
    val digits = mantissa.filter(Char::isDigit)
    return digits.trim('0').length
}

private fun shouldWriteLikeTheJdk(value: Double) {
    val ours = writtenDecimal(value)
    val javas = value.toString()
    val isJavaPadded = significantDigitsOf(javas) == JAVA_PADDED_DIGITS && significantDigitsOf(ours) == 1
    if (isJavaPadded) {
        ours.toDouble() shouldBe value
        return
    }
    ours shouldBe javas
}

class DecimalWritingTest : FunSpec({
    test("writes a double as the JDK writes it, wherever the JDK writes the shortest decimal") {
        checkAll(CASES, doublesOfAnyBits) { value -> shouldWriteLikeTheJdk(value) }
    }
})
