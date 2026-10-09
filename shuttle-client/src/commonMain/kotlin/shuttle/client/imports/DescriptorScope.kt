package shuttle.client.imports

import shuttle.client.compiler.primitive.PrimitiveMetadata
import shuttle.closeable.UnsafeCloseableScope
import shuttle.function.Descriptor
import kotlin.reflect.KProperty1

internal class DescriptorScope<Parent>(
    private val properties: MutableList<PrimitiveProperty<Parent, *, *>>
) : Descriptor.Scope<Parent>,
    UnsafeCloseableScope() {

    private fun <T> declare(
        metadata: PrimitiveMetadata<T, *>,
        property: KProperty1<Parent, T>
    ) {
        properties.add(PrimitiveProperty(metadata, property))
    }

    override fun declare(property: KProperty1<Parent, Boolean>) = declare(boolean, property)

    override fun declare(property: KProperty1<Parent, Byte>) = declare(byte, property)

    override fun declare(property: KProperty1<Parent, Short>) = declare(short, property)

    override fun declare(property: KProperty1<Parent, Int>) = declare(int, property)

    override fun declare(property: KProperty1<Parent, Long>) = declare(long, property)

    override fun declare(property: KProperty1<Parent, Float>) = declare(float, property)

    override fun declare(property: KProperty1<Parent, Double>) = declare(double, property)

    override fun declare(property: KProperty1<Parent, Char>) = declare(char, property)

    override fun declare(property: KProperty1<Parent, String>) = declare(string, property)

    override fun declare(property: KProperty1<Parent, String?>) = declare(nullableString, property)

    override fun declare(property: KProperty1<Parent, ByteArray>) = declare(byteArray, property)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun <Parent> Descriptor<Parent>.properties() = buildList {
    DescriptorScope(this).use { scope ->
        scope.describe()
    }
}