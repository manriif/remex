package shuttle.client.descriptor

import shuttle.client.compiler.reference.ReadableVariable
import shuttle.client.compiler.reference.BooleanReference
import shuttle.client.compiler.reference.ByteArrayReference
import shuttle.client.compiler.reference.ByteReference
import shuttle.client.compiler.reference.CharReference
import shuttle.client.compiler.reference.DoubleReference
import shuttle.client.compiler.reference.FloatReference
import shuttle.client.compiler.reference.IntReference
import shuttle.client.compiler.reference.LongReference
import shuttle.client.compiler.reference.NullableStringReference
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.reference.PrimitiveProperty
import shuttle.client.compiler.reference.ShortReference
import shuttle.client.compiler.reference.StringReference
import shuttle.closeable.UnsafeCloseableScope
import shuttle.descriptor.Descriptor
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class DescriptorScope<Parent>(
    private val properties: MutableList<PrimitiveProperty<Parent, *, *>>
) : Descriptor.Scope<Parent>,
    UnsafeCloseableScope() {

    private fun <T, P: Reference<T>> declare(
        property: KProperty1<Parent, T>,
        type: ValueType<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P
    ) {
        properties.add(PrimitiveProperty(property, type, primitiveConstructor))
    }

    override fun declare(property: KProperty1<Parent, Boolean>) =
        declare(property, OfBoolean, ::BooleanReference)

    override fun declare(property: KProperty1<Parent, Byte>) =
        declare(property, OfByte, ::ByteReference)

    override fun declare(property: KProperty1<Parent, Short>) =
        declare(property, OfShort, ::ShortReference)

    override fun declare(property: KProperty1<Parent, Int>) =
        declare(property, OfInt, ::IntReference)

    override fun declare(property: KProperty1<Parent, Long>) =
        declare(property, OfLong, ::LongReference)

    override fun declare(property: KProperty1<Parent, Float>) =
        declare(property, OfFloat, ::FloatReference)

    override fun declare(property: KProperty1<Parent, Double>) =
        declare(property, OfDouble, ::DoubleReference)

    override fun declare(property: KProperty1<Parent, Char>) =
        declare(property, OfChar, ::CharReference)

    override fun declare(property: KProperty1<Parent, String>) =
        declare(property, OfString, ::StringReference)

    override fun declare(property: KProperty1<Parent, String?>) =
        declare(property, OfNullableString, ::NullableStringReference)

    override fun declare(property: KProperty1<Parent, ByteArray>) =
        declare(property, OfByteArray, ::ByteArrayReference)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun <Parent> Descriptor<Parent>.properties() = buildList {
    DescriptorScope(this).use { scope ->
        scope.describe()
    }
}