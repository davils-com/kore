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

@file:OptIn(DavilsInternal::class, ExperimentalKotest::class)

package com.davils.kore.core

import com.davils.kore.core.annotation.DavilsInternal
import io.kotest.common.ExperimentalKotest
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.PropTestConfig
import io.kotest.property.arbitrary.filter
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll
import java.math.BigDecimal

private const val CASES: Int = 20_000
private const val SEED: Long = 5_227_001_688_465_112L
private const val JAVA_SHORTEST_DIGITS: Int = 2

private val config: PropTestConfig = PropTestConfig(seed = SEED)

private val anyBits: Arb<Long> = Arb.long()

private val finiteDoubles: Arb<Double> = anyBits.map(Double::fromBits).filter(Double::isFinite)

private fun digitsOf(decimal: BigDecimal): Int = decimal.stripTrailingZeros().precision()

private fun shouldWriteLikeTheJdk(value: Double) {
    val ours = BigDecimal(ShortestDecimal.of(value).toString())
    val javas = BigDecimal(value.toString())
    val isJavaPadded = digitsOf(javas) == JAVA_SHORTEST_DIGITS && digitsOf(ours) == 1
    if (isJavaPadded) {
        ours.toDouble() shouldBe value
        return
    }
    ours.compareTo(javas) shouldBe 0
}

class ShortestDecimalDifferentialTest : FunSpec({
    test("writes the decimal of the JDK, which writes the shortest decimal with at least two digits") {
        checkAll(CASES, config, finiteDoubles) { value -> shouldWriteLikeTheJdk(value) }
    }
})
