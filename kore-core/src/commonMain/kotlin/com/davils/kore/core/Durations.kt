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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.isAsciiDigit
import com.davils.kore.core.text.isAsciiLetter
import com.davils.kore.core.text.isPrintableAscii
import kotlin.time.Duration

private const val LONGEST_EXACT_FRACTION: Int = 13
private val coarseUnits: Set<String> = setOf("d", "h", "m")

/**
 * Reads [text] as a [Duration] with the same result on every target, for the Davils libraries that build on Kore.
 *
 * It reads what `Duration.parseOrNull` reads, such as `45s`, `1h 30m`, `-1.5d` or `PT1H30M`, with two restrictions.
 * The text must be printable ASCII and at most [Limits.MAX_NUMERIC_TEXT_LENGTH] characters long, which is checked
 * before anything is parsed. A fraction of more than thirteen digits on days, hours or minutes, such as
 * `1.00000000000001h`, is refused: the standard library reads it through the floating point conversion of the
 * platform, whose rounding differs between the targets. An infinite duration is returned as it is; whether it is
 * acceptable is for the caller to decide. The function is pure and safe to call from any thread.
 *
 * @param text the text to read, which may contain anything.
 * @return the duration, or `null` if [text] is no duration of this form.
 * @since 3.4.0
 */
@DavilsInternal
public fun parseDurationOrNull(text: String): Duration? {
    val isReadable = text.length <= Limits.MAX_NUMERIC_TEXT_LENGTH && text.all(::isPrintableAscii)
    if (!isReadable || hasInexactFraction(text)) return null
    return Duration.parseOrNull(text)
}

private fun hasInexactFraction(text: String): Boolean {
    val afterPoints = text.split('.').drop(1)
    return afterPoints.any(::isInexactFraction)
}

private fun isInexactFraction(afterPoint: String): Boolean {
    val digits = afterPoint.takeWhile(::isAsciiDigit)
    val unit = afterPoint.drop(digits.length).takeWhile(::isAsciiLetter)
    return digits.length > LONGEST_EXACT_FRACTION && unit in coarseUnits
}
