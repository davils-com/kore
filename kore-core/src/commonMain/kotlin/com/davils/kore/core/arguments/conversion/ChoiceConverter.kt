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
package com.davils.kore.core.arguments.conversion

/**
 * A [Converter] that reads one of a fixed set of values and can name them, so that a caller can offer them, such as in
 * a selection or in a hint for a refused value.
 *
 * [Converters.choice] and [Converters.enum] return a converter of this kind, although their declared type stays
 * [Converter]. A converter that [Converters.custom] wraps around one is no longer a choice converter, so a caller that
 * needs the values checks for this type and never relies on a stale list. The interface is sealed: only kore implements
 * it, so what [choices] promises holds for every instance.
 *
 * @param T the type of the values this converter returns.
 * @since 3.3.0
 */
public sealed interface ChoiceConverter<out T> : Converter<T> {
    /**
     * The values this converter reads, as they were declared and in the order of their declaration, as a list that no
     * caller can change.
     *
     * The values are the declared texts, not escaped; a caller that shows one escapes it at its sink.
     *
     * @since 3.3.0
     */
    public val choices: List<String>
}
