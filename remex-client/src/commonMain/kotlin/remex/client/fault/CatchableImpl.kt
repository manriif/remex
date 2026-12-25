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
package remex.client.fault

import remex.adapter.LeafCodec
import remex.adapter.ModelAdapter
import remex.adapter.TwinDescriptor
import remex.client.field.decodeLeaves
import remex.transport.Reader
import kotlin.reflect.KClass
import kotlin.reflect.safeCast

internal sealed class CatchableImpl<Model : Any, Export>(
    val name: String,
    val signature: Long,
    val namespace: Short,
    val identifier: Short,
    val model: KClass<Model>,
    // The model of the parent fault, in the same service or in the stdlib service.
    val parent: KClass<*>?
) : Catchable<Model, Export> {

    /**
     * Describes the fields a catch reads.
     */
    abstract val exportDescriptor: TwinDescriptor<Export>

    /**
     * A fault the server sends, which the client rebuilds.
     * The client sends one back for the throwable of a failing stream.
     */
    class Concrete<Model : Any, Export>(
        name: String,
        signature: Long,
        namespace: Short,
        identifier: Short,
        model: KClass<Model>,
        parent: KClass<*>?,
        val adapter: ModelAdapter<Model, Export>,
        private val reconstructor: FaultReconstructor<Model>,
        private val matcher: (throwable: Throwable) -> Model?
    ) : CatchableImpl<Model, Export>(name, signature, namespace, identifier, model, parent),
        ConcreteCatchable<Model, Export> {

        // The companion of a fault is its adapter and describes its twin.
        override val exportDescriptor: TwinDescriptor<Export>
            get() = adapter

        /**
         * Writes the leaves of a model, in the order the server reads them.
         */
        val encoder: LeafCodec<Model>
            get() = adapter

        fun reconstruct(reader: Reader, cause: () -> Throwable?): Throwable {
            val model = adapter.decodeLeaves(reader)
            return reconstructor.reconstruct(model, cause())
        }

        // The model of a throwable this fault fits, or null.
        fun match(throwable: Throwable): Model? = matcher(throwable)

        // The match of a model, when it is an instance of this fault's model.
        fun matchOf(value: Any): FaultMatch<Model>? =
            model.safeCast(value)?.let { FaultMatch(this, it) }
    }

    /**
     * A group of faults, only caught.
     */
    class Abstract<Model : Any, Export>(
        name: String,
        signature: Long,
        namespace: Short,
        identifier: Short,
        model: KClass<Model>,
        parent: KClass<*>?,
        override val exportDescriptor: TwinDescriptor<Export>
    ) : CatchableImpl<Model, Export>(name, signature, namespace, identifier, model, parent)

    companion object {

        val <M, T> Catchable<M, T>.impl: CatchableImpl<*, T>
            get() = when (this) {
                is CatchableImpl<*, T> -> this
            }

        val <M, T> ConcreteCatchable<M, T>.impl: Concrete<*, T>
            get() = when (this) {
                is Concrete<*, T> -> this
            }
    }
}
