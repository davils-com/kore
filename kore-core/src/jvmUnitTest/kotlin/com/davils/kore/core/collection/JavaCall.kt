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

package com.davils.kore.core.collection

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.types.shouldBeInstanceOf
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method

class JavaCall(type: String, private val name: String) {
    private val methods: List<Method> = Class.forName(type).methods.filter { method -> method.name == name }

    fun on(target: Any, vararg arguments: Any?): Any? = methodFor(arguments.size).invoke(target, *arguments)

    fun view(target: Any): Any = checkNotNull(on(target)) { name }

    fun refusedOn(target: Any, vararg arguments: Any?) {
        val method = methodFor(arguments.size)
        val failure = shouldThrow<InvocationTargetException> { method.invoke(target, *arguments) }

        failure.cause.shouldBeInstanceOf<UnsupportedOperationException>()
    }

    private fun methodFor(arity: Int): Method = methods.first { method -> method.parameterCount == arity }
}
