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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlin.jvm.JvmInline
import kotlin.reflect.KClass

/**
 * The dotted name of a logger, such as `com.example.billing.Invoices`, which places it in a hierarchy.
 *
 * The empty name is the [ROOT] of the hierarchy. A name is [within][isWithin] each of its ancestors, so the settings of
 * `com.example` apply to `com.example.billing.Invoices` unless a closer logger overrides them.
 *
 * A name is plain text and may come from anywhere; [toString] escapes it, and an implementation of [Logger] escapes it
 * where it writes it.
 *
 * @property value the dotted name, empty for the root.
 * @throws IllegalArgumentException if [value] is longer than [Limits.MAX_NAME_LENGTH].
 * @since 3.2.0
 */
@JvmInline
public value class LoggerName(public val value: String) {
    init {
        require(value.length <= Limits.MAX_NAME_LENGTH) { TOO_LONG }
    }

    /**
     * Whether this is the root of the hierarchy.
     *
     * @since 3.2.0
     */
    public val isRoot: Boolean get() = value.isEmpty()

    /**
     * The name one level up, the [ROOT] for a name without a dot, and `null` for the root itself.
     *
     * @since 3.2.0
     */
    public val parent: LoggerName?
        get() {
            if (isRoot) return null
            val end = value.lastIndexOf(SEPARATOR)
            if (end < 0) return ROOT
            return LoggerName(value.substring(startIndex = 0, endIndex = end))
        }

    /**
     * Returns whether this name is [ancestor] itself or lies below it.
     *
     * `a.bc` is not within `a.b`: only whole segments count.
     *
     * @param ancestor the name that may contain this one.
     * @return `true` if [ancestor] is the root, this name, or a prefix of this name that ends at a dot.
     * @since 3.2.0
     */
    public fun isWithin(ancestor: LoggerName): Boolean {
        val isSame = ancestor.isRoot || value == ancestor.value
        if (isSame) return true
        val end = ancestor.value.length
        val isBelow = value.length > end && value[end] == SEPARATOR
        return isBelow && value.startsWith(ancestor.value)
    }

    /**
     * Returns the name of a child of this name.
     *
     * @param segment the name of the child, appended after a dot; it may contain dots itself.
     * @return the name of the child.
     * @throws IllegalArgumentException if the name of the child is longer than [Limits.MAX_NAME_LENGTH].
     * @since 3.2.0
     */
    public fun child(segment: String): LoggerName {
        if (isRoot) return LoggerName(segment)
        require(segment.length < Limits.MAX_NAME_LENGTH - value.length) { TOO_LONG }
        return LoggerName(value + SEPARATOR + segment)
    }

    /**
     * Shows the name, escaped, so that it cannot forge a line of a log.
     *
     * @return the escaped name.
     * @since 3.2.0
     */
    @OptIn(DavilsInternal::class)
    override fun toString(): String = SafeText.text(value)

    /**
     * The root and the creation of names from types.
     *
     * @since 3.2.0
     */
    public companion object {
        private const val SEPARATOR: Char = '.'
        private const val COMPANION: String = ".Companion"
        private const val TOO_LONG: String = "The name of a logger must not be longer than ${Limits.MAX_NAME_LENGTH}"

        /**
         * The empty name at the top of the hierarchy.
         *
         * @since 3.2.0
         */
        public val ROOT: LoggerName = LoggerName("")

        /**
         * Returns the name of a logger for [type]: its qualified name, without the `.Companion` of a companion object.
         *
         * A type without a qualified name, such as a local or anonymous class, falls back to its name on the JVM,
         * such as `com.example.Service$1`, then to its simple name and, when it has none either, to the [ROOT]. A
         * name longer than [Limits.MAX_NAME_LENGTH] is shortened to its first [Limits.MAX_NAME_LENGTH] code units
         * instead of refused, because the name of a type is chosen by its author, not by input. Two types whose
         * names share their first [Limits.MAX_NAME_LENGTH] code units therefore get the same name and log as one
         * logger, with one level and one place in the hierarchy.
         *
         * @param type the class that logs.
         * @return the name for [type].
         * @since 3.2.0
         */
        @OptIn(DavilsInternal::class)
        public fun of(type: KClass<*>): LoggerName {
            val qualified = type.qualifiedName ?: platformNameOf(type)
            return bounded(qualified.removeSuffix(COMPANION))
        }

        /**
         * Names a logger after [text], shortened to its first [Limits.MAX_NAME_LENGTH] UTF-16 code units instead of
         * refused.
         *
         * For the bridges of other logging frameworks, whose names have no limit and whose callers must not fail. The
         * cut may split a surrogate pair; the lone surrogate is escaped wherever the name is shown. Two texts that
         * share their first [Limits.MAX_NAME_LENGTH] code units become the same name, so their records merge into one
         * logger, with one level and one place in the hierarchy; where an attacker chooses such a name, it can pose
         * as another logger whose name is that long, or move its records under that logger's level.
         *
         * Marked [DavilsInternal] for the implementations of the logging. The opt-in is a marker for the compiler, not
         * an access boundary.
         *
         * @param text the name, of any length.
         * @return the name, at most [Limits.MAX_NAME_LENGTH] characters long.
         * @since 3.2.0
         */
        @DavilsInternal
        public fun bounded(text: String): LoggerName = LoggerName(text.take(Limits.MAX_NAME_LENGTH))
    }
}
