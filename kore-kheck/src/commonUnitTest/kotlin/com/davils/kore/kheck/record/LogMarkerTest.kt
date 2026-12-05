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

import com.davils.kore.kheck.Limits
import com.davils.kore.kheck.fixture.hostileText
import com.davils.kore.kheck.fixture.shouldBeSafeToShow
import com.davils.kore.testing.HostileFragments
import com.davils.kore.testing.isSafeToShow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.checkAll

class LogMarkerTest : FunSpec({
    context("markers") {
        test("show their name") {
            LogMarker.AUDIT.toString() shouldBe "AUDIT"
            LogMarker.SECURITY.name shouldBe "SECURITY"
        }

        test("escape a hostile name") {
            isSafeToShow(LogMarker("a${HostileFragments.ESCAPE}[2J").toString()) shouldBe true
        }

        test("refuse a blank name and a name longer than the limit") {
            shouldThrow<IllegalArgumentException> { LogMarker(" ") }
            shouldThrow<IllegalArgumentException> { LogMarker("m".repeat(Limits.MAX_NAME_LENGTH + 1)) }
            shouldThrow<IllegalArgumentException> { LogMarker(" ".repeat(Limits.MAX_NAME_LENGTH + 1)) }
            LogMarker("m".repeat(Limits.MAX_NAME_LENGTH)).name.length shouldBe Limits.MAX_NAME_LENGTH
        }

        test("escape any hostile name") {
            checkAll(hostileText) { text ->
                val marker = LogMarker("m$text")

                marker.toString().shouldBeSafeToShow()
            }
        }
    }
})
