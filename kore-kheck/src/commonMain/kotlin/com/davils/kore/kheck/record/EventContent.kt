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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.orderedCopy

@OptIn(DavilsInternal::class)
internal class EventContent(fields: Map<String, LogValue>, markers: Set<LogMarker>, val omitted: Int) {
    val fields: Map<String, LogValue> = fields.orderedCopy()

    val markers: Set<LogMarker> = markers.orderedCopy()

    companion object {
        private const val NEGATIVE_OMITTED: String = "The count of omitted parts must not be negative"

        fun bounded(fields: Map<String, LogValue>, markers: Set<LogMarker>, omitted: Int): EventContent {
            require(omitted >= 0) { NEGATIVE_OMITTED }
            val bounds = Bounds()
            bounds.count(omitted)
            val keptFields = bounds.fields(fields)
            val keptMarkers = bounds.markers(markers)
            return EventContent(fields = keptFields, markers = keptMarkers, omitted = bounds.omitted)
        }
    }
}
