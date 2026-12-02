package remex.client.adapter

import remex.adapter.Descriptor
import remex.adapter.DescriptorScope
import remex.adapter.InOutAdapter
import remex.adapter.Mapper
import remex.client.compiler.reference.flatModelOf
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.modelOf
import remex.client.compiler.reference.presenceOf
import remex.client.compiler.reference.transferOf
import remex.client.field.FieldGetter
import remex.client.field.part
import remex.reference.CompositeReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.Reference
import remex.reference.TripleReference
import remex.utils.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class DescriptorScopeImpl<Root, Import>(
    private val getter: FieldGetter<Root, Import>,
    private val properties: MutableList<FieldGetter<Root, Reference?>>
) : DescriptorScope<Import>,
    UnsafeCloseableScope() {

    override fun <T> property(
        property: KProperty1<Import, T>,
        descriptor: Descriptor<T>
    ) = notClosed {
        DescriptorScopeImpl(getter.then(property), properties).use { scope ->
            descriptor.run { scope.describe() }
        }
    }

    override fun property(property: KProperty1<Import, Reference>) = notClosed {
        properties += getter.then(property)
    }

    override fun <T, M : Mapper<*, *>, P> composite(
        property: KProperty1<Import, CompositeReference<T, M>>,
        transfer: InOutAdapter<*, P>
    ) = notClosed {
        @Suppress("UNCHECKED_CAST")
        val inner = getter.then<CompositeReference<T, M>?>(property).map { transferOf(it) as P }

        DescriptorScopeImpl(inner, properties).use { scope ->
            transfer.run { scope.describe() }
        }
    }

    // Each part is described like a nested model.
    private fun <T> describePart(getter: FieldGetter<Root, T>, descriptor: Descriptor<T>) {
        DescriptorScopeImpl(getter, properties).use { scope ->
            descriptor.run { scope.describe() }
        }
    }

    override fun <A, B> pair(
        property: KProperty1<Import, PairReference<A, B>>,
        first: Descriptor<A>,
        second: Descriptor<B>
    ) = notClosed {
        val pair = getter.then(property)

        describePart(pair.part { it.impl.first }, first)
        describePart(pair.part { it.impl.second }, second)
    }

    override fun <A, B, C> triple(
        property: KProperty1<Import, TripleReference<A, B, C>>,
        first: Descriptor<A>,
        second: Descriptor<B>,
        third: Descriptor<C>
    ) = notClosed {
        val triple = getter.then(property)

        describePart(triple.part { it.impl.first }, first)
        describePart(triple.part { it.impl.second }, second)
        describePart(triple.part { it.impl.third }, third)
    }

    // A builtin is its own optional, and so is a value that takes the null itself, whose leaves
    // come alone.
    @Suppress("UNCHECKED_CAST")
    override fun <T> optionalProperty(
        property: KProperty1<Import, OptionalReference<T>>,
        descriptor: Descriptor<T>
    ) = notClosed {
        when (val form = nullableFormOf(descriptor)) {
            is NullableForm.Builtin -> property(property, nullableOf(form.adapter))

            is NullableForm.Itself -> {
                val inner = getter.then<OptionalReference<T>?>(property).map { flatModelOf(it) }

                DescriptorScopeImpl(inner, properties).use { scope ->
                    (form.adapter as Descriptor<Any?>).run { scope.describe() }
                }
            }

            NullableForm.Presence -> describePresent(property, descriptor, given = false)
        }
    }

    override fun <T> defaultedProperty(
        property: KProperty1<Import, OptionalReference<T>>,
        descriptor: Descriptor<T>
    ) = notClosed {
        describePresent(property, descriptor, given = true)
    }

    // The presence, then the leaves of the model, null below an absent one. A given defaulted
    // field is present even when null.
    private fun <T> describePresent(
        property: KProperty1<Import, OptionalReference<T>>,
        descriptor: Descriptor<T>,
        given: Boolean
    ) {
        val value = getter.then<OptionalReference<T>?>(property)
        properties.add(value.map { presenceOf(it, given) })

        @Suppress("UNCHECKED_CAST")
        val model = value.map { modelOf(it) as T }

        DescriptorScopeImpl(model, properties).use { scope ->
            descriptor.run { scope.describe() }
        }
    }
}

/**
 * The number of leaves the descriptor lists.
 */
internal fun Descriptor<*>.leafCount(): Int {
    val getters = mutableListOf<FieldGetter<Any?, Reference?>>()

    @Suppress("UNCHECKED_CAST")
    DescriptorScopeImpl(FieldGetter.self(), getters).use { scope ->
        (this as Descriptor<Any?>).run { scope.describe() }
    }

    return getters.size
}
