package shuttle.client.adapter

import shuttle.adapter.Descriptor
import shuttle.adapter.DescriptorScope
import shuttle.client.field.FieldGetter
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.primitive.Primitive
import kotlin.reflect.KProperty1

internal class DescriptorScopeImpl<Root, Import>(
    private val getter: FieldGetter<Root, Import>,
    private val properties: MutableList<FieldGetter<Root, Primitive>>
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
}