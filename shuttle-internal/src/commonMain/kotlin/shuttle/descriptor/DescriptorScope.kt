package shuttle.descriptor

import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class DescriptorScope<Parent>(
    private val properties: MutableList<TypedProperty<Parent, *>>
) : Descriptor.Scope<Parent>,
    UnsafeCloseableScope() {

    private fun <T> export(
        property: KProperty1<Parent, T>,
        type: ValueType<T>,
    ) {
        properties.add(TypedProperty(property, type))
    }

    override fun declare(property: KProperty1<Parent, Boolean>) =
        export(property, ValueType.OfBoolean)

    override fun declare(property: KProperty1<Parent, Byte>) =
        export(property, ValueType.OfByte)

    override fun declare(property: KProperty1<Parent, Short>) =
        export(property, ValueType.OfShort)

    override fun declare(property: KProperty1<Parent, Int>) =
        export(property, ValueType.OfInt)

    override fun declare(property: KProperty1<Parent, Long>) =
        export(property, ValueType.OfLong)

    override fun declare(property: KProperty1<Parent, Float>) =
        export(property, ValueType.OfFloat)

    override fun declare(property: KProperty1<Parent, Double>) =
        export(property, ValueType.OfDouble)

    override fun declare(property: KProperty1<Parent, Char>) =
        export(property, ValueType.OfChar)

    override fun declare(property: KProperty1<Parent, String>) =
        export(property, ValueType.OfString)

    override fun declare(property: KProperty1<Parent, String?>) =
        export(property, ValueType.OfNullableString)

    override fun declare(property: KProperty1<Parent, ByteArray>) =
        export(property, ValueType.OfByteArray)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun <Parent> Descriptor<Parent>.properties(): List<TypedProperty<Parent, *>> = buildList {
    DescriptorScope(this).use { scope ->
        scope.describe()
    }
}