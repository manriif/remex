package shuttle.client.adapter

import shuttle.client.field.part
import shuttle.client.compiler.reference.impl
import shuttle.reference.TripleReference
import shuttle.reference.PairReference
import kotlin.reflect.KProperty1
import shuttle.adapter.Descriptor
import shuttle.adapter.DescriptorScope
import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.reference.modelOf
import shuttle.client.compiler.reference.presenceOf
import shuttle.client.compiler.reference.transferOf
import shuttle.client.field.FieldGetter
import shuttle.adapter.Mapper
import shuttle.client.compiler.reference.genericLeaf
import shuttle.reference.CompositeReference
import shuttle.reference.OptionalReference
import shuttle.reference.Reference
import shuttle.utils.closeable.UnsafeCloseableScope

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

    // One leaf, the leaves of the value grouped, even below an absent model.
    override fun <T> genericProperty(
        property: KProperty1<Import, T>,
        descriptor: Descriptor<T>
    ) = notClosed {
        properties += getter.then(property).map<Reference?> { genericLeaf(descriptor.leavesOf(it)) }
    }

    override fun <T, M : Mapper<*, *>, P> composite(
        property: KProperty1<Import, CompositeReference<T, M>>,
        transfer: TransferAdapter<*, P>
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

    // The presence, then the leaves of the model, null below an absent one. A descriptor of an
    // optional takes the value of a defaulted nullable field, given even when null.
    override fun <T> optionalProperty(
        property: KProperty1<Import, OptionalReference<T>>,
        descriptor: Descriptor<T>
    ) = notClosed {
        val value = getter.then<OptionalReference<T>?>(property)
        properties.add(value.map { presenceOf(it, descriptor) })

        @Suppress("UNCHECKED_CAST")
        val model = value.map { modelOf(it) as T }

        DescriptorScopeImpl(model, properties).use { scope ->
            descriptor.run { scope.describe() }
        }
    }
}

// The leaves the descriptor lists, in its order.
private fun <T> Descriptor<T>.leavesOf(value: T): List<Reference?> {
    val getters = mutableListOf<FieldGetter<T, Reference?>>()

    DescriptorScopeImpl(FieldGetter.self<T>(), getters).use { scope ->
        run { scope.describe() }
    }

    return getters.map { it.get(value) }
}
