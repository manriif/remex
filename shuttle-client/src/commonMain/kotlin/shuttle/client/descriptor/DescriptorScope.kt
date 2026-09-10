package shuttle.client.descriptor

import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.primitives.BooleanPrimitive
import shuttle.client.primitives.ByteArrayPrimitive
import shuttle.client.primitives.BytePrimitive
import shuttle.client.primitives.CharPrimitive
import shuttle.client.primitives.DoublePrimitive
import shuttle.client.primitives.FloatPrimitive
import shuttle.client.primitives.IntPrimitive
import shuttle.client.primitives.LongPrimitive
import shuttle.client.primitives.NullableStringPrimitive
import shuttle.client.primitives.Primitive
import shuttle.client.primitives.PrimitiveProperty
import shuttle.client.primitives.ShortPrimitive
import shuttle.client.primitives.StringPrimitive
import shuttle.closeable.UnsafeCloseableScope
import shuttle.descriptor.Descriptor
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class DescriptorScope<Parent>(
    private val properties: MutableList<PrimitiveProperty<Parent, *, *>>
) : Descriptor.Scope<Parent>,
    UnsafeCloseableScope() {

    private fun <T, P: Primitive<T>> declare(
        property: KProperty1<Parent, T>,
        type: ValueType<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P
    ) {
        properties.add(PrimitiveProperty(property, type, primitiveConstructor))
    }

    override fun declare(property: KProperty1<Parent, Boolean>) =
        declare(property, OfBoolean, ::BooleanPrimitive)

    override fun declare(property: KProperty1<Parent, Byte>) =
        declare(property, OfByte, ::BytePrimitive)

    override fun declare(property: KProperty1<Parent, Short>) =
        declare(property, OfShort, ::ShortPrimitive)

    override fun declare(property: KProperty1<Parent, Int>) =
        declare(property, OfInt, ::IntPrimitive)

    override fun declare(property: KProperty1<Parent, Long>) =
        declare(property, OfLong, ::LongPrimitive)

    override fun declare(property: KProperty1<Parent, Float>) =
        declare(property, OfFloat, ::FloatPrimitive)

    override fun declare(property: KProperty1<Parent, Double>) =
        declare(property, OfDouble, ::DoublePrimitive)

    override fun declare(property: KProperty1<Parent, Char>) =
        declare(property, OfChar, ::CharPrimitive)

    override fun declare(property: KProperty1<Parent, String>) =
        declare(property, OfString, ::StringPrimitive)

    override fun declare(property: KProperty1<Parent, String?>) =
        declare(property, OfNullableString, ::NullableStringPrimitive)

    override fun declare(property: KProperty1<Parent, ByteArray>) =
        declare(property, OfByteArray, ::ByteArrayPrimitive)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun <Parent> Descriptor<Parent>.properties() = buildList {
    DescriptorScope(this).use { scope ->
        scope.describe()
    }
}