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
import com.davils.kore.kheck.Limits

/**
 * What a caller logs: a message, typed fields, an optional cause and markers.
 *
 * The level, the time and the logger are added by the logging when the event becomes a record. An event is
 * immutable; the collections it is given are copied.
 *
 * Every event keeps the [Limits], however it is built, through a call of a [com.davils.kore.kheck.Logger], a
 * [LogEventBuilder] or this constructor: a field beyond [Limits.MAX_FIELDS] or with a name longer than
 * [Limits.MAX_NAME_LENGTH], a marker beyond [Limits.MAX_MARKERS], and in a value an item beyond [Limits.MAX_ITEMS],
 * an entry beyond [Limits.MAX_FIELDS] or with a name that is too long, a list or group nested deeper than
 * [Limits.MAX_DEPTH], which becomes [LogValue.Null], and everything beyond the [Limits.MAX_VALUES] of the event are
 * left out and counted in [omitted]. The work of the constructor is bounded by these limits, however large, deep or
 * shared the values it is given are, except for one pass over the fields and markers themselves.
 *
 * @property message the message, plain text that every layout escapes where it writes it.
 * @property cause the throwable the event reports, if any.
 * @since 3.2.0
 */
@OptIn(DavilsInternal::class)
public class LogEvent internal constructor(
    public val message: String,
    public val cause: Throwable?,
    content: EventContent,
) {
    /**
     * The named values of the event, in the order they were added, within the [Limits]; the map cannot be changed.
     *
     * @since 3.2.0
     */
    public val fields: Map<String, LogValue> = content.fields

    /**
     * The markers that classify the event, at most [Limits.MAX_MARKERS]; the set cannot be changed.
     *
     * @since 3.2.0
     */
    public val markers: Set<LogMarker> = content.markers

    /**
     * How many fields, items, entries, nested values and markers were left out because they exceeded the [Limits];
     * every layout writes this count when it is not zero. The count stops at [Int.MAX_VALUE] instead of overflowing.
     *
     * @since 3.2.0
     */
    public val omitted: Int = content.omitted

    /**
     * Creates an event from its parts and applies the [Limits] to them.
     *
     * @param message the message, plain text that every layout escapes where it writes it.
     * @param fields the named values of the event, in the order they were added.
     * @param cause the throwable the event reports, if any.
     * @param markers the markers that classify the event.
     * @param omitted how many parts the caller already left out, to which the parts left out here are added.
     * @throws IllegalArgumentException if [omitted] is negative.
     * @since 3.2.0
     */
    public constructor(
        message: String,
        fields: Map<String, LogValue> = emptyMap(),
        cause: Throwable? = null,
        markers: Set<LogMarker> = emptySet(),
        omitted: Int = 0,
    ) : this(message = message, cause = cause, content = EventContent.bounded(fields, markers, omitted))

    /**
     * Returns whether [other] is an event with the same message, fields, cause, markers and count of omitted parts.
     *
     * The cause is compared by identity, even when its class overrides `equals`, so two events are equal only when
     * they report the same throwable.
     *
     * @param other the object to compare with.
     * @return `true` if both events are equal.
     * @since 3.2.0
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LogEvent) return false
        val isSameContent = message == other.message && fields == other.fields && cause === other.cause
        return isSameContent && markers == other.markers && omitted == other.omitted
    }

    /**
     * Returns a hash code consistent with [equals]; it leaves the cause out, whose `hashCode` is foreign code.
     *
     * @return the hash code.
     * @since 3.2.0
     */
    override fun hashCode(): Int {
        var result = message.hashCode()
        result = HASH_FACTOR * result + fields.hashCode()
        result = HASH_FACTOR * result + markers.hashCode()
        return HASH_FACTOR * result + omitted
    }

    /**
     * Shows the event with its message, the names of its fields and its markers escaped and quoted, so that none of
     * them can pose as another part of the event; the cause is shown by its type only, quoted as well, because its
     * message is foreign text. The text is at most [Limits.MAX_SHOWN_LENGTH] characters long and ends with `…` where
     * it was cut.
     *
     * @return the event as text.
     * @since 3.2.0
     */
    override fun toString(): String {
        var causeType = NONE
        val throwable = cause
        if (throwable != null) causeType = throwable::class.simpleName ?: ANONYMOUS
        val shown = ShownText()
        shown.plain("LogEvent(message=")
        shown.quoted(message)
        shown.plain(", fields=")
        shown.entries(fields, level = 0)
        shown.plain(", cause=")
        shown.quoted(causeType)
        shown.plain(", markers=")
        shown.markers(markers)
        shown.plain(", omitted=$omitted)")
        return shown.toString()
    }

    private companion object {
        private const val HASH_FACTOR: Int = 31
        private const val NONE: String = "none"
        private const val ANONYMOUS: String = "anonymous"
    }
}
