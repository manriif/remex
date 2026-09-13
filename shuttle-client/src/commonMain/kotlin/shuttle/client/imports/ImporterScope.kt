package shuttle.client.imports

import shuttle.client.compiler.reference.ReadableVariable
import shuttle.client.compiler.reference.Reference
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