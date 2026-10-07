package shuttle.client.descriptor

import shuttle.client.compiler.reference.PrimitiveMetadata
import shuttle.client.compiler.reference.PrimitiveProperty
import shuttle.closeable.UnsafeCloseableScope
import shuttle.descriptor.Descriptor
import kotlin.reflect.KProperty1

internal class DescriptorScope<Parent>(
    private val properties: MutableList<PrimitiveProperty<Parent, *, *>>
) : Descriptor.Scope<Parent>,
    UnsafeCloseableScope() {

    private fun <T> declare(
        property: KProperty1<Parent, T>,
        metadata: PrimitiveMetadata<T, *>
    ) {
        properties.add(PrimitiveProperty(property, metadata))
    }

    override fun declare(property: KProperty1<Parent, Boolean>) = declare(property, boolean)

    override fun declare(property: KProperty1<Parent, Byte>) = declare(property, byte)

    override fun declare(property: KProperty1<Parent, Short>) = declare(property, short)

    override fun declare(property: KProperty1<Parent, Int>) = declare(property, int)

    override fun declare(property: KProperty1<Parent, Long>) = declare(property, long)

    override fun declare(property: KProperty1<Parent, Float>) = declare(property, float)

    override fun declare(property: KProperty1<Parent, Double>) = declare(property, double)

    override fun declare(property: KProperty1<Parent, Char>) = declare(property, char)

    override fun declare(property: KProperty1<Parent, String>) = declare(property, string)

    override fun declare(property: KProperty1<Parent, String?>) = declare(property, nullableString)

    override fun declare(property: KProperty1<Parent, ByteArray>) = declare(property, byteArray)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun <Parent> Descriptor<Parent>.properties() = buildList {
    DescriptorScope(this).use { scope ->
        scope.describe()
    }
}