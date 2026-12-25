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

import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.server.interpreter.Invocation
import remex.server.interpreter.RuntimeValue
import remex.server.interpreter.StackLeafWriter
import kotlin.reflect.KClass

/**
 * A service fault: the model of a matching throwable, written as the fault leaves.
 * Faults form a tree through their parents, like Kotlin exceptions through their superclasses.
 */
internal sealed class RegisteredFault<Model : Any>(
    // The id of the service declaring it.
    val service: String,
    val name: String,
    val signature: Long,
    val model: KClass<Model>,
    // The model of the parent fault, in the same service or in the stdlib service.
    val parentModel: KClass<*>?,
    val write: (model: Model, results: LeafWriter) -> Unit
) {

    // Resolved once the service and the stdlib service are registered.
    var parent: RegisteredFault<*>? = null

    val depth: Int by lazy { generateSequence(parent) { it.parent }.count() }

    /**
     * Whether this fault is the other one or one of its descendants.
     */
    fun isA(other: RegisteredFault<*>): Boolean =
        generateSequence<RegisteredFault<*>>(this) { it.parent }.any { it === other }

    /**
     * The leaves of a model of this fault or of a descendant. Its sealed values and collections
     * are handles of the invocation.
     */
    @Suppress("UNCHECKED_CAST")
    fun leaves(model: Any, invocation: Invocation): List<RuntimeValue> {
        val leaves = mutableListOf<RuntimeValue>()
        write(model as Model, StackLeafWriter(leaves, invocation))
        return leaves
    }

    ///////////////////////////////////////////////////////////////////////////
    // Kinds
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A fault programs create and the server sends. Its session matches and rebuilds its
     * throwables, see FaultBinding.
     */
    class Concrete<Model : Any>(
        service: String,
        name: String,
        signature: Long,
        model: KClass<Model>,
        parentModel: KClass<*>?,
        write: (model: Model, results: LeafWriter) -> Unit,
        // Builds the model from the leaves a program pops.
        val read: (arguments: LeafReader) -> Model
    ) : RegisteredFault<Model>(service, name, signature, model, parentModel, write)

    /**
     * A group of faults. Programs catch it but it is never created or sent.
     */
    class Abstract<Model : Any>(
        service: String,
        name: String,
        signature: Long,
        model: KClass<Model>,
        parentModel: KClass<*>?,
        write: (model: Model, results: LeafWriter) -> Unit
    ) : RegisteredFault<Model>(service, name, signature, model, parentModel, write)
}
