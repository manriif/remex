package shuttle.client.descriptor

import shuttle.client.compiler.reference.ReadableVariable
import shuttle.client.compiler.primitive.BooleanPrimitive
import shuttle.client.compiler.primitive.ByteArrayPrimitive
import shuttle.client.compiler.primitive.BytePrimitive
import shuttle.client.compiler.primitive.CharPrimitive
import shuttle.client.compiler.primitive.DoublePrimitive
import shuttle.client.compiler.primitive.FloatPrimitive
import shuttle.client.compiler.primitive.IntPrimitive
import shuttle.client.compiler.primitive.LongPrimitive
import shuttle.client.compiler.primitive.NullableStringPrimitive
import shuttle.client.compiler.primitive.Primitive
import shuttle.client.compiler.primitive.PrimitiveProperty
import shuttle.client.compiler.primitive.ShortPrimitive
import shuttle.client.compiler.primitive.StringPrimitive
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