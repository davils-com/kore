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

/**
 * The upper bounds that the logging API enforces on what a caller logs.
 *
 * Every [com.davils.kore.kheck.record.LogEvent] keeps them, however it is built. The logging itself never throws,
 * because a failure of the logging must not become a failure of the code that logs, so an event that exceeds a bound
 * is never refused. It is never shortened silently either: a field, an item, an entry, a nested value or a marker that
 * does not fit is left out and counted in [com.davils.kore.kheck.record.LogEvent.omitted], and an implementation of
 * [Logger] writes that count with the record, so the record says that it is incomplete. Only what a caller creates
 * outside a logging call, a [LoggerName] or a [com.davils.kore.kheck.record.LogMarker], is refused with an
 * [IllegalArgumentException]. An exception that the caller's own block of a logging call throws is the caller's and
 * reaches the caller. The text of a message, a field or a name is bounded where an implementation writes it.
 *
 * The limits are part of the public contract: raising one is a compatible change, lowering one a breaking change.
 *
 * @since 3.2.0
 */
public object Limits {
    /**
     * The most fields a record holds, and the most entries one group of a value holds; a field or an entry beyond it
     * is left out and counted.
     *
     * @since 3.2.0
     */
    public const val MAX_FIELDS: Int = 256

    /**
     * The deepest nesting of groups and lists in the fields of a record.
     *
     * The value of a field is at depth one, a list or group inside it at depth two, and so on. A list or group at
     * depth [MAX_DEPTH] is kept; one deeper is replaced by [com.davils.kore.kheck.record.LogValue.Null] and counted
     * once, whatever it contained.
     *
     * @since 3.2.0
     */
    public const val MAX_DEPTH: Int = 16

    /**
     * The most values one list in a field holds; a value beyond it is left out and counted.
     *
     * @since 3.2.0
     */
    public const val MAX_ITEMS: Int = 1_024

    /**
     * The most values the lists and groups of one record hold together, at every depth.
     *
     * Every item of a list and every entry of a group that the logging looks at takes one of them, kept or left out;
     * the fields of the record themselves are bounded by [MAX_FIELDS] instead. When none is left, the rest of each list
     * and group is left out and every part of it counted once, whatever it contained, and a group nested in a group
     * that a builder could no longer hold is refused before its block runs and counts one. A group at the top level is
     * still accepted, because the fields of the record are not charged, and each field its block adds is counted. So a
     * value whose parts are shared, which could stand for more values than memory holds, costs no more than this many
     * steps.
     *
     * @since 3.2.0
     */
    public const val MAX_VALUES: Int = 8_192

    /**
     * The most characters the `toString` of a [com.davils.kore.kheck.record.LogEvent] or a
     * [com.davils.kore.kheck.record.LogValue] shows; the text ends with `…` where it was cut, and showing stops there,
     * so its cost is bounded however large the event or value is. Each text, name and message in it is escaped and
     * shortened on its own as well.
     *
     * @since 3.2.0
     */
    public const val MAX_SHOWN_LENGTH: Int = 8_192

    /**
     * The most markers one record carries; a marker beyond it is left out and counted.
     *
     * @since 3.2.0
     */
    public const val MAX_MARKERS: Int = 32

    /**
     * The longest name of a logger, of a field, of an entry of a group or of a marker, in UTF-16 code units.
     *
     * A longer name of a logger or a marker is refused with an [IllegalArgumentException] where it is created; a field
     * or an entry with a longer name is left out and counted.
     *
     * @since 3.2.0
     */
    public const val MAX_NAME_LENGTH: Int = 512
}
