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
package remex.client.compiler.reference

import remex.adapter.Adapter
import remex.adapter.ArrayAdapter
import remex.adapter.BuiltinAdapter
import remex.adapter.ClientCallbackAdapter
import remex.adapter.CollectorAdapter
import remex.adapter.CompositeAdapter
import remex.adapter.DefaultedAdapter
import remex.adapter.FieldScope
import remex.adapter.FlowAdapter
import remex.adapter.HandleAdapter
import remex.adapter.LeafAdapter
import remex.adapter.ListAdapter
import remex.adapter.MapAdapter
import remex.adapter.ModelAdapter
import remex.adapter.NoElementAdapter
import remex.adapter.NullableBuiltinAdapter
import remex.adapter.NullableSealedAdapter
import remex.adapter.OptionalAdapter
import remex.adapter.PairAdapter
import remex.adapter.ResourceAdapter
import remex.adapter.SealedAdapter
import remex.adapter.SetAdapter
import remex.adapter.TripleAdapter
import remex.adapter.TwinDescriptor
import remex.adapter.UnitAdapter
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.ElementSource
import remex.client.compiler.reference.operand.LeafSource
import remex.client.compiler.reference.operand.NullSource
import remex.client.compiler.reference.operand.builtinType
import remex.reference.BuiltinReference
import remex.reference.OptionalReference

/**
 * Builds the reference of an adapter, each leaf from the next operand of a source.
 *
 * One walk serves every place a reference comes from: the input of a program, the result of a
 * function, an element, a fault, an absent value or a literal. The source tells them apart.
 */
internal class ReferenceBuilder(private val source: LeafSource) {

    /**
     * The reference of what the [adapter] adapts. The [path] names its leaves, none for a value
     * that no model holds. Below an absent model every leaf is [nullable].
     */
    @Suppress("UNCHECKED_CAST")
    fun <R> build(adapter: Adapter<*, *>, path: String? = null, nullable: Boolean = false): R =
        reference(adapter, path, nullable) as R

    /**
     * The twin that the [descriptor] describes, like the one of an abstract fault, which has no
     * adapter since it never crosses.
     */
    @Suppress("UNCHECKED_CAST")
    fun <R> twin(descriptor: TwinDescriptor<*>): R =
        descriptor.fields(Fields(path = null, nullable = false), null) as R

    private fun reference(
        adapter: Adapter<*, *>,
        path: String?,
        nullable: Boolean
    ): Any? = when (adapter) {
        is BuiltinAdapter<*, *> -> adapter.builtinType(leaf(adapter, path, nullable))
        is NullableBuiltinAdapter<*, *> -> optional(adapter, leaf(adapter, path, nullable))
        is ResourceAdapter<*> -> ResourceReferenceImpl<Any?>(leaf(adapter, path, nullable))
        is HandleAdapter<*> -> HandleReferenceImpl<Any?>(leaf(adapter, path, nullable))

        is ListAdapter<*, *> -> {
            ListReferenceImpl(leaf(adapter, path, nullable), elements(adapter.element, path))
        }

        is SetAdapter<*, *> -> {
            SetReferenceImpl(leaf(adapter, path, nullable), elements(adapter.element, path))
        }

        is ArrayAdapter<*, *, *> -> {
            ArrayReferenceImpl(leaf(adapter, path, nullable), elements(adapter.element, path))
        }

        is MapAdapter<*, *, *, *> -> MapReferenceImpl(
            operand = leaf(adapter, path, nullable),
            key = elements(adapter.key, path),
            value = { element, firstField ->
                element(adapter.value, path, element, firstField)
            }
        )

        is FlowAdapter<*, *> -> {
            FlowReferenceImpl(leaf(adapter, path, nullable), elements(adapter.element, path))
        }

        is CollectorAdapter<*, *> -> {
            FlowCollectorReferenceImpl.of<Any?>(leaf(adapter, path, nullable), adapter.element)
        }

        is ClientCallbackAdapter<*> -> {
            ClientCallbackReferenceImpl<Function<*>>(leaf(adapter, path, nullable))
        }

        is NullableSealedAdapter<*> -> {
            SealedReferenceImpl<Any?>(leaf(adapter, path, nullable), nullable = true, adapter.type)
        }

        is OptionalAdapter<*, *> -> optional(adapter.adapter, path, nullable)

        is PairAdapter<*, *, *, *> -> PairReferenceImpl(
            reference(adapter.first, part(path, "first"), nullable),
            reference(adapter.second, part(path, "second"), nullable)
        )

        is TripleAdapter<*, *, *, *, *, *> -> TripleReferenceImpl(
            reference(adapter.first, part(path, "first"), nullable),
            reference(adapter.second, part(path, "second"), nullable),
            reference(adapter.third, part(path, "third"), nullable)
        )

        is CompositeAdapter<*, *, *, *> -> {
            CompositeReferenceImpl<Any?, Nothing>(
                reference(adapter.transfer, path, nullable),
                adapter.mapper
            )
        }

        // A case is a model, the companion of its class describes its twin.
        is ModelAdapter<*, *> -> adapter.fields(Fields(path, nullable), null)

        is SealedAdapter<*> -> {
            SealedReferenceImpl<Any?>(leaf(adapter, path, nullable), nullable, adapter)
        }

        is DefaultedAdapter<*, *> -> defaulted(adapter.adapter, path ?: SELF)
        is NoElementAdapter<*> -> error("An empty vararg has no element to read")
        UnitAdapter -> Unit
    }

    private fun leaf(adapter: LeafAdapter<*, *>, path: String?, nullable: Boolean): Operand =
        source.leaf(path ?: SELF, adapter, nullable)

    private fun part(path: String?, name: String): String = "${path ?: SELF}.$name"

    @Suppress("UNCHECKED_CAST")
    private fun <P : BuiltinReference<P>> optional(
        adapter: NullableBuiltinAdapter<*, *>,
        operand: Operand
    ): OptionalReference<P> =
        OptionalReferenceImpl.of(adapter.builtin.builtinType as BuiltinType<*, P>, operand)

    // A nullable value is laid out like Kotlin types it. A builtin or a sealed value takes the
    // null in its one leaf, and a nullable value is its own optional. Any other value sits behind
    // its presence, with every leaf nullable.
    private fun optional(
        inner: Adapter<*, *>,
        path: String?,
        nullable: Boolean
    ): Any? = when {
        inner is BuiltinAdapter<*, *> -> reference(inner.nullable, path, nullable)

        inner is SealedAdapter<*> -> {
            val sealed = NullableSealedAdapter(inner)
            OptionalReferenceImpl.present(reference(sealed, path, nullable))
        }

        inner.takesNull -> OptionalReferenceImpl.present(reference(inner, path, nullable))

        else -> {
            val [presence, value] = source.presence(path ?: SELF) {
                reference(inner, path, nullable = true)
            }

            OptionalReferenceImpl.presence(presence, value)
        }
    }

    // A value that a program may leave out: its presence, then its value with every leaf nullable.
    private fun defaulted(adapter: Adapter<*, *>, path: String): OptionalReferenceImpl<Any?> {
        val [presence, held] = source.presence(path) { reference(adapter, path, nullable = true) }
        return OptionalReferenceImpl.presence(presence, held)
    }

    // The elements of a collection or of a stream, each read from its own handle.
    private fun elements(adapter: Adapter<*, *>, path: String?): (ElementHandle) -> Any? =
        { element(adapter, path, it, firstField = 0) }

    private fun element(
        adapter: Adapter<*, *>,
        path: String?,
        element: ElementHandle,
        firstField: Int
    ): Any? = ReferenceBuilder(source.element(element, firstField)).reference(adapter, path, false)

    // The fields of a model, each under the path of its name.
    private inner class Fields(
        private val path: String?,
        private val nullable: Boolean
    ) : FieldScope {

        override fun model(name: String) = Unit

        @Suppress("UNCHECKED_CAST")
        override fun <R> field(name: String, value: R?, adapter: Adapter<*, R>): R =
            reference(adapter, child(name), nullable) as R

        private fun child(name: String): String = path?.let { "$it.$name" } ?: name
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        // The name of the one leaf of a value that no model holds.
        const val SELF = "self"
    }
}

/**
 * Whether the adapter is that of a nullable type, whose value takes the null itself.
 */
internal val Adapter<*, *>.takesNull: Boolean
    get() = this is NullableBuiltinAdapter<*, *> || this is NullableSealedAdapter<*> ||
            this is OptionalAdapter<*, *>

/**
 * Whether a nullable value of what the adapter adapts takes the null in its own leaves, like
 * Kotlin types it: a builtin, a sealed value, or a value of a type that is nullable already. Any
 * other value sits behind its presence.
 */
internal val Adapter<*, *>.holdsNull: Boolean
    get() = this is BuiltinAdapter<*, *> || this is SealedAdapter<*> || takesNull

/**
 * A value of what the [adapter] adapts with every leaf null, which is the shape of an absent one.
 */
internal fun <R> absent(adapter: Adapter<*, *>): R = ReferenceBuilder(NullSource).build(adapter)

/**
 * A value of what the [adapter] adapts, read from the handle of an element that a program holds,
 * like the element of a list. A value of an entry starts after its key, at [firstField].
 */
internal fun <R> pulled(adapter: Adapter<*, *>, element: ElementHandle, firstField: Int = 0): R =
    ReferenceBuilder(ElementSource(element, firstField, input = false)).build(adapter)

/**
 * The leaves of a [value] of what the [adapter] adapts, in its order.
 */
internal fun leavesOf(value: Any?, adapter: Adapter<*, *>): List<Leaf> =
    leavesOf(value.typedBy(adapter))
