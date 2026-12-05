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

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.kheck.Limits
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Collects the typed fields of a record, in the order they are added.
 *
 * The first field of a name wins: a later field or group of the same name is left out and counted once, without
 * looking at its value, so a name an attacker chooses cannot replace a field the caller set before.
 *
 * The builder enforces the [Limits] as it goes, with the same rules as [LogEvent]: a field beyond
 * [Limits.MAX_FIELDS] and a field whose name is longer than [Limits.MAX_NAME_LENGTH] are left out; in a value, an item
 * beyond [Limits.MAX_ITEMS], an entry beyond [Limits.MAX_FIELDS] or with a name that is too long, a list or group
 * nested deeper than [Limits.MAX_DEPTH], which becomes [LogValue.Null], and everything beyond the
 * [Limits.MAX_VALUES] of the record are left out. Each part left out is counted once in [omitted], whatever it
 * contained, so that the record says that it is incomplete; the count stops at [Int.MAX_VALUE]. A group that cannot
 * be added, because of its name, the [Limits.MAX_FIELDS] or, for a group nested in a group, the depth or the
 * [Limits.MAX_VALUES], is refused before its block runs and counts one. A group at the top level is still accepted
 * when the [Limits.MAX_VALUES] are used up, and each field its block adds is counted.
 *
 * A builder is used by one thread, inside one call of the logging, and never escapes it. The builder that the block
 * of a [group] receives belongs to that call: what is added to it after [group] returned is lost, and nothing counts
 * it. Its constructor, [omitted]
 * and [collected] are marked [DavilsInternal] for the implementations of the logging, such as the bridges of other
 * logging frameworks; the opt-in is a marker for the compiler, not an access boundary.
 *
 * @since 3.2.0
 */
@DavilsDsl
@OptIn(DavilsInternal::class)
public open class LogFieldsBuilder @DavilsInternal constructor() {
    private val values = LinkedHashMap<String, LogValue>()
    private var depth: Int = 0

    internal var bounds: Bounds = Bounds()
        private set

    /**
     * How many fields, items, entries, nested values and markers this builder left out so far, nested groups
     * included; it stops at [Int.MAX_VALUE].
     *
     * @since 3.2.0
     */
    @DavilsInternal
    public val omitted: Int get() = bounds.omitted

    /**
     * Adds a field with a value of any type.
     *
     * [LogValue.Items] and [LogValue.Entries] are copied within the [Limits]: what exceeds them is left out of the
     * stored copy and counted, and the work is bounded by [Limits.MAX_VALUES] however large or shared the value is.
     *
     * @param name the name of the field.
     * @param value the value of the field.
     * @since 3.2.0
     */
    public fun field(name: String, value: LogValue) {
        if (!admits(name)) return
        values[name] = bounds.bound(value, depth + 1)
    }

    /**
     * Adds a field with text, or [LogValue.Null] for `null`.
     *
     * @param name the name of the field.
     * @param value the text, or `null`.
     * @since 3.2.0
     */
    public fun field(name: String, value: String?) {
        if (value == null) {
            field(name, LogValue.Null)
            return
        }
        field(name, LogValue.Text(value))
    }

    /**
     * Adds a field with a whole number.
     *
     * @param name the name of the field.
     * @param value the number.
     * @since 3.2.0
     */
    public fun field(name: String, value: Int) {
        field(name, LogValue.Integer(value.toLong()))
    }

    /**
     * Adds a field with a whole number.
     *
     * @param name the name of the field.
     * @param value the number.
     * @since 3.2.0
     */
    public fun field(name: String, value: Long) {
        field(name, LogValue.Integer(value))
    }

    /**
     * Adds a field with a floating point number.
     *
     * @param name the name of the field.
     * @param value the number.
     * @since 3.2.0
     */
    public fun field(name: String, value: Double) {
        field(name, LogValue.Decimal(value))
    }

    /**
     * Adds a field with a truth value.
     *
     * @param name the name of the field.
     * @param value the truth value.
     * @since 3.2.0
     */
    public fun field(name: String, value: Boolean) {
        field(name, LogValue.Bool(value))
    }

    /**
     * Adds a field with a point in time.
     *
     * @param name the name of the field.
     * @param value the point in time.
     * @since 3.2.0
     */
    public fun timestamp(name: String, value: Instant) {
        field(name, LogValue.Timestamp(value))
    }

    /**
     * Adds a field with a span of time.
     *
     * @param name the name of the field.
     * @param value the span of time.
     * @since 3.2.0
     */
    public fun duration(name: String, value: Duration) {
        field(name, LogValue.Elapsed(value))
    }

    /**
     * Adds a field that says a secret was there without revealing it; layouts write the mask instead.
     *
     * The value is dropped at once and never stored, so no part of the logging can reveal it.
     *
     * @param name the name of the field.
     * @since 3.2.0
     */
    public fun secret(name: String) {
        field(name, LogValue.Secret)
    }

    /**
     * Adds a field that groups the fields [block] adds, such as `http { field("method", "GET") }`.
     *
     * A group whose name is too long or already taken, a group beyond [Limits.MAX_FIELDS] and a group nested in a
     * group when no value of the [Limits.MAX_VALUES] is left are refused before [block] runs and count one. A group
     * deeper than [Limits.MAX_DEPTH] becomes [LogValue.Null] without running [block] and counts one as well.
     *
     * The name and its place among the [Limits.MAX_FIELDS] are taken before [block] runs, so a field or group that
     * [block] adds to this builder, by a reference it kept, can neither take the name nor push the fields beyond the
     * limit; it is left out and counted like any other. The builder that [block] receives belongs to this call: what
     * is added to it after [group] returns, through a reference that outlived the call, is lost and not counted.
     *
     * @param name the name of the group.
     * @param block adds the fields of the group.
     * @since 3.2.0
     */
    public fun group(name: String, block: LogFieldsBuilder.() -> Unit) {
        if (!admits(name)) return
        values[name] = LogValue.Null
        if (depth >= Limits.MAX_DEPTH) {
            bounds.count(1)
            return
        }
        val nested = LogFieldsBuilder()
        nested.bounds = bounds
        nested.depth = depth + 1
        nested.block()
        values[name] = LogValue.Entries(nested.values)
    }

    /**
     * Returns a copy of the fields added so far.
     *
     * @return the fields, in the order they were added.
     * @since 3.2.0
     */
    @DavilsInternal
    public fun collected(): Map<String, LogValue> {
        if (values.isEmpty()) return emptyMap()
        return LinkedHashMap(values)
    }

    internal fun fields(): Map<String, LogValue> = values

    private fun admits(name: String): Boolean {
        val isTaken = name in values
        val isRefused = !Bounds.fits(name) || isTaken || values.size >= Limits.MAX_FIELDS
        val isAdmitted = !isRefused && (depth == 0 || bounds.take())
        if (!isAdmitted) bounds.count(1)
        return isAdmitted
    }
}
