package shuttle.client.adapter

import kotlin.reflect.KProperty1
import shuttle.adapter.Descriptor
import shuttle.adapter.DescriptorScope
import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.reference.modelOf
import shuttle.client.compiler.reference.presenceOf
import shuttle.client.compiler.reference.transferOf
import shuttle.client.field.FieldGetter
import shuttle.adapter.Mapper
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.Primitive
import shuttle.utils.closeable.UnsafeCloseableScope

internal class DescriptorScopeImpl<Root, Import>(
    private val getter: FieldGetter<Root, Import>,
    private val properties: MutableList<FieldGetter<Root, Primitive?>>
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

    override fun property(property: KProperty1<Import, Primitive>) = notClosed {
        properties += getter.then(property)
    }

    override fun <T, M : Mapper<T, *>, P> composite(
        property: KProperty1<Import, CompositePrimitive<T, M>>,
        transfer: TransferAdapter<*, P>
    ) = notClosed {
        @Suppress("UNCHECKED_CAST")
        val inner = getter.then<CompositePrimitive<T, M>?>(property).map { transferOf(it) as P }

        DescriptorScopeImpl(inner, properties).use { scope ->
            transfer.run { scope.describe() }
        }
    }

    // The presence, then the leaves of the model, null below an absent one.
    override fun <T> optionalProperty(
        property: KProperty1<Import, OptionalPrimitive<T>>,
        descriptor: Descriptor<T>
    ) = notClosed {
        val value = getter.then<OptionalPrimitive<T>?>(property)
        properties.add(value.map(::presenceOf))

        @Suppress("UNCHECKED_CAST")
        val model = value.map { modelOf(it) as T }

        DescriptorScopeImpl(model, properties).use { scope ->
            descriptor.run { scope.describe() }
        }
    }
}
