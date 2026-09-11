package shuttle.client.imports

import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.primitives.BooleanPrimitive
import shuttle.client.compiler.primitives.ByteArrayPrimitive
import shuttle.client.compiler.primitives.BytePrimitive
import shuttle.client.compiler.primitives.CharPrimitive
import shuttle.client.compiler.primitives.DoublePrimitive
import shuttle.client.compiler.primitives.FloatPrimitive
import shuttle.client.compiler.primitives.IntPrimitive
import shuttle.client.compiler.primitives.LongPrimitive
import shuttle.client.compiler.primitives.NullableStringPrimitive
import shuttle.client.compiler.primitives.Primitive
import shuttle.client.compiler.primitives.PrimitiveProperty
import shuttle.client.compiler.primitives.ShortPrimitive
import shuttle.client.compiler.primitives.StringPrimitive
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImporterScope<Input>(private val importer: Importer<Input>) :
    ImportMapper.Scope<Input>,
    UnsafeCloseableScope() {

    override fun <T> import(property: KProperty1<Input, T>): Reference.Input<T> =
        importer.import(property)

    private fun <T, P : Primitive<T>> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P
    ): Import<P> = importer.import(PrimitiveProperty(property, type, primitiveConstructor))

    override fun import(property: KProperty1<Input, Boolean>): Import<BooleanPrimitive> =
        import(property, OfBoolean, ::BooleanPrimitive)

    override fun import(property: KProperty1<Input, Byte>): Import<BytePrimitive> =
        import(property, OfByte, ::BytePrimitive)

    override fun import(property: KProperty1<Input, Short>): Import<ShortPrimitive> =
        import(property, OfShort, ::ShortPrimitive)

    override fun import(property: KProperty1<Input, Int>): Import<IntPrimitive> =
        import(property, OfInt, ::IntPrimitive)

    override fun import(property: KProperty1<Input, Long>): Import<LongPrimitive> =
        import(property, OfLong, ::LongPrimitive)

    override fun import(property: KProperty1<Input, Float>): Import<FloatPrimitive> =
        import(property, OfFloat, ::FloatPrimitive)

    override fun import(property: KProperty1<Input, Double>): Import<DoublePrimitive> =
        import(property, OfDouble, ::DoublePrimitive)

    override fun import(property: KProperty1<Input, Char>): Import<CharPrimitive> =
        import(property, OfChar, ::CharPrimitive)

    override fun import(property: KProperty1<Input, String>): Import<StringPrimitive> =
        import(property, OfString, ::StringPrimitive)

    override fun import(property: KProperty1<Input, String?>): Import<NullableStringPrimitive> =
        import(property, OfNullableString, ::NullableStringPrimitive)

    override fun import(property: KProperty1<Input, ByteArray>): Import<ByteArrayPrimitive> =
        import(property, OfByteArray, ::ByteArrayPrimitive)
}