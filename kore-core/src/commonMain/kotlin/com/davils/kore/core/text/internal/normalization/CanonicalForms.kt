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

package com.davils.kore.core.text.internal.normalization

import com.davils.kore.core.text.internal.allCodePoints
import com.davils.kore.core.text.internal.charCountOf
import com.davils.kore.core.text.internal.codePointAt

private const val BLOCKED: Int = 256

internal fun decomposedCodePoints(text: String, data: NormalizationData): CodePointBuffer {
    val codePoints = CodePointBuffer(text.length)
    var index = 0
    while (index < text.length) {
        val codePoint = text.codePointAt(index)
        appendDecomposition(codePoint, codePoints, data)
        index += charCountOf(codePoint)
    }
    orderCanonically(codePoints, data)
    return codePoints
}

internal fun composeInPlace(codePoints: CodePointBuffer, data: NormalizationData) {
    var starterIndex = 0
    var lastClass = BLOCKED
    var written = 0
    for (index in 0 until codePoints.size) {
        val codePoint = codePoints[index]
        val combiningClass = data.combiningClassOf(codePoint)
        val isReachable = lastClass == 0 || lastClass < combiningClass
        val composite = data.compositionOf(first = codePoints[starterIndex], second = codePoint).takeIf { isReachable }
        if (composite != null) {
            codePoints[starterIndex] = composite
            continue
        }
        val isStarter = combiningClass == 0
        if (isStarter) starterIndex = written
        val hasStarter = isStarter || lastClass != BLOCKED
        if (hasStarter) lastClass = combiningClass
        codePoints[written] = codePoint
        written += 1
    }
    codePoints.truncate(written)
}

internal fun composednessOf(text: String, data: NormalizationData): Composedness {
    var lastClass = 0
    var composedness = Composedness.Composed
    val isPossible = text.allCodePoints { codePoint ->
        val combiningClass = data.combiningClassOf(codePoint)
        val isInOrder = combiningClass == 0 || lastClass <= combiningClass
        lastClass = combiningClass
        if (data.mayComposeWithPrevious(codePoint)) composedness = Composedness.Undecided
        isInOrder && !data.isNeverComposed(codePoint)
    }
    if (!isPossible) return Composedness.NotComposed
    return composedness
}

internal fun isCanonicallyDecomposed(text: String, data: NormalizationData): Boolean {
    var lastClass = 0
    return text.allCodePoints { codePoint ->
        val combiningClass = data.combiningClassOf(codePoint)
        val isInOrder = combiningClass == 0 || lastClass <= combiningClass
        lastClass = combiningClass
        isInOrder && !data.isDecomposable(codePoint)
    }
}

private fun appendDecomposition(codePoint: Int, target: CodePointBuffer, data: NormalizationData) {
    if (isHangulSyllable(codePoint)) {
        appendHangulDecomposition(codePoint, target)
        return
    }
    val decomposition = data.decompositionOf(codePoint)
    if (decomposition == null) target.add(codePoint)
    decomposition?.let(target::addAll)
}

private fun orderCanonically(codePoints: CodePointBuffer, data: NormalizationData) {
    var runStart = 0
    var lastClass = 0
    var isOrdered = true
    for (index in 0 until codePoints.size) {
        val combiningClass = data.combiningClassOf(codePoints[index])
        val isStarter = combiningClass == 0
        if (isStarter) {
            if (!isOrdered) codePoints.sortStably(from = runStart, until = index, key = data::combiningClassOf)
            runStart = index + 1
            isOrdered = true
        }
        if (!isStarter) isOrdered = isOrdered && lastClass <= combiningClass
        lastClass = combiningClass
    }
    if (!isOrdered) codePoints.sortStably(from = runStart, until = codePoints.size, key = data::combiningClassOf)
}
