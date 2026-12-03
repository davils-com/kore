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

package com.davils.kore.core.arguments.resolution.fixture

import com.davils.kore.core.arguments.Parameters
import com.davils.kore.core.arguments.conversion.Converters
import kotlin.coroutines.cancellation.CancellationException

internal class Cancelling : Parameters() {
    val port: Int? by optional(
        "--port",
        type = Converters.custom("port") { throw CancellationException("future was cancelled") },
    )
    val name: String? by optional("--name") {
        validate { throw CancellationException("channel was cancelled") }
    }
}
