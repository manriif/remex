package shuttle.client.imports

import shuttle.client.compiler.primitive.array.ByteArrayReference
import shuttle.client.compiler.primitive.char.CharReference
import shuttle.client.compiler.primitive.string.StringReference
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.primitive.number.FloatReference
import shuttle.client.compiler.primitive.number.DoubleReference
import shuttle.client.compiler.primitive.number.ShortReference
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.compiler.primitive.number.LongReference
import shuttle.client.compiler.primitive.number.ByteReference
import shuttle.client.compiler.variable.ReadableVariable
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.primitive.PrimitiveProperty
import shuttle.client.compiler.primitive.string.NullableStringReference
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImporterScope<Input>(private val importer: Importer<Input>) :
    ImportMapper.Scope<Input>,
    UnsafeCloseableScope() {

    override fun <T> import(property: KProperty1<Input, T>): Reference.Input<T> =
        importer.import(property)

    private fun <T, P : Reference<T>> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P
    ): Import<P> = importer.import(PrimitiveProperty(property, type, primitiveConstructor))

    override fun import(property: KProperty1<Input, Boolean>): Import<BooleanReference> =
        import(property, OfBoolean, ::BooleanReference)

    override fun import(property: KProperty1<Input, Byte>): Import<shuttle.client.compiler.primitive.number.ByteReference> =
        import(property, OfByte, ::ByteReference)

    override fun import(property: KProperty1<Input, Short>): Import<shuttle.client.compiler.primitive.number.ShortReference> =
        import(property, OfShort, ::ShortReference)

    override fun import(property: KProperty1<Input, Int>): Import<shuttle.client.compiler.primitive.number.IntReference> =
        import(property, OfInt, ::IntReference)

    override fun import(property: KProperty1<Input, Long>): Import<shuttle.client.compiler.primitive.number.LongReference> =
        import(property, OfLong, ::LongReference)

    override fun import(property: KProperty1<Input, Float>): Import<shuttle.client.compiler.primitive.number.FloatReference> =
        import(property, OfFloat, ::FloatReference)

    override fun import(property: KProperty1<Input, Double>): Import<shuttle.client.compiler.primitive.number.DoubleReference> =
        import(property, OfDouble, ::DoubleReference)

    override fun import(property: KProperty1<Input, Char>): Import<CharReference> =
        import(property, OfChar, ::CharReference)

    override fun import(property: KProperty1<Input, String>): Import<StringReference> =
        import(property, OfString, ::StringReference)

    override fun import(property: KProperty1<Input, String?>): Import<NullableStringReference> =
        import(property, OfNullableString, ::NullableStringReference)

    override fun import(property: KProperty1<Input, ByteArray>): Import<ByteArrayReference> =
        import(property, OfByteArray, ::ByteArrayReference)
}