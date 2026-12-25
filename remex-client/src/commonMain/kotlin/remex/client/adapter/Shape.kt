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
package remex.client.adapter

import remex.annotation.RemexGeneratedApi
import remex.client.compiler.reference.OptionalReferenceInternal
import remex.client.compiler.reference.widenedTo

/**
 * The layout of a place of a program, as its Kotlin type gives it at every depth.
 *
 * Kotlin lets a value fill a place of a wider type, like a `List<User>` given as a `List<User?>`.
 * A nullable model has a presence that a model lacks, so the value is laid out otherwise than the
 * place. Where Kotlin widens a value so, the compiler plugin passes it to [widened] with the shape
 * of the place. `Null` takes the shape of its place there too, every leaf null.
 */
@RemexGeneratedApi
public sealed interface Shape {

    /**
     * A value laid out by its own type, with no adapter to build it, like a value of a type
     * parameter. `Null` stays bare in such a place.
     */
    public data object Opaque : Shape

    /**
     * A value laid out by its own type, which [adapter] builds with every leaf null where `Null`
     * fills the place, like `Int.adapter`, the companion of a model, or the adapter of a composite
     * or a handle.
     */
    public class Value(public val adapter: Any) : Shape

    /**
     * A nullable [value]. A value that is not null takes the presence its kind has when nullable.
     */
    public class Nullable(public val value: Shape) : Shape

    /**
     * A collection or a flow of [kind], whose elements take the [element] shape.
     */
    public class Elements(public val kind: Kind, public val element: Shape) : Shape {

        /**
         * The type of a collection or a flow, which an absent one takes.
         */
        public enum class Kind {
            Collection,
            MutableCollection,
            List,
            MutableList,
            Set,
            MutableSet,
            Array,
            Flow
        }
    }

    /**
     * A map, [mutable] or not, whose keys take the [key] shape and whose values take the [value]
     * shape.
     */
    public class Entries(
        public val key: Shape,
        public val value: Shape,
        public val mutable: Boolean
    ) : Shape

    /**
     * A pair or a triple, whose parts take the [parts] shapes, in order.
     */
    public class Parts(public vararg val parts: Shape) : Shape

    /**
     * The job of a task, which `Launch` returns. It never crosses, so no adapter builds it.
     */
    public data object Job : Shape

    /**
     * The job of a task that gives a value, which `Async` returns. The value takes the [result]
     * shape.
     */
    public class Deferred(public val result: Shape) : Shape

    /**
     * A mutex, which `Mutex` creates.
     */
    public data object Mutex : Shape
}

/**
 * The [value] laid out like a place of [shape]. The compiler plugin calls it where Kotlin gives a
 * value to a wider type, like a `List<User>` given as a `List<User?>`, and where `Null` fills a
 * nullable place. The server rebuilds a collection, a map or a flow whose elements are laid out
 * otherwise.
 */
@RemexGeneratedApi
public fun <T> widened(value: T, shape: Shape): T = value.widenedTo(shape)

/**
 * The [values] of an array spread into a vararg, each laid out like an element of [shape]. A value
 * that is not null keeps its kind, which the array holds, and the vararg gives its presence. The
 * compiler plugin calls it where Kotlin spreads an array of a narrower type.
 */
@RemexGeneratedApi
public fun <T> widenedElements(values: Array<out T>, shape: Shape): Array<out T> {
    val bare = (shape as? Shape.Nullable)?.value ?: shape

    @Suppress("UNCHECKED_CAST")
    val widened = (values as Array<T>).copyOf()

    widened.indices.forEach { index ->
        val value = widened[index]
        widened[index] = value.widenedTo(if (value is OptionalReferenceInternal<*>) shape else bare)
    }

    return widened
}
