/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.server.fault

import kotlin.reflect.cast

/**
 * How a session matches and rebuilds the throwables of a concrete fault, through its instance of
 * the service declaring it.
 */
internal class FaultBinding<Model : Any, S>(
    private val fault: RegisteredFault.Concrete<Model>,
    private val match: (service: S, throwable: Throwable) -> Model?,
    private val reconstruct: (service: S, model: Model, cause: Throwable?) -> Throwable
) {

    fun bind(service: S): BoundFault = BoundFault(
        fault = fault,
        match = { match(service, it) },
        rebuild = { model, cause ->
            reconstruct(service, fault.model.cast(model), cause)
        }
    )
}

/**
 * A concrete fault bound to the instance of a session. It gives the model of a throwable it fits,
 * or null, and the throwable of a model of it or of a descendant.
 */
internal class BoundFault(
    val fault: RegisteredFault.Concrete<*>,
    val match: (throwable: Throwable) -> Any?,
    val rebuild: (model: Any, cause: Throwable?) -> Throwable
)

/**
 * The concrete faults a session bound.
 */
internal class BoundFaults(faults: List<BoundFault>) {

    private val byFault: Map<RegisteredFault<*>, BoundFault> = faults.associateBy { it.fault }

    fun of(fault: RegisteredFault<*>): BoundFault? = byFault[fault]
}
