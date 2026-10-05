package shuttle.client.imports

import shuttle.client.compiler.array.ByteArrayReference
import shuttle.client.compiler.char.CharReference
import shuttle.client.compiler.string.StringReference
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.number.FloatReference
import shuttle.client.compiler.number.DoubleReference
import shuttle.client.compiler.number.ShortReference
import shuttle.client.compiler.number.IntReference
import shuttle.client.compiler.number.LongReference
import shuttle.client.compiler.number.ByteReference
import shuttle.client.compiler.reference.ReadableVariable
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.reference.BooleanReference
import shuttle.client.compiler.reference.ByteArrayReference
import shuttle.client.compiler.reference.NullableStringReference
import shuttle.client.compiler.reference.PrimitiveProperty
import shuttle.client.compiler.reference.StringReference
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

    override fun import(property: KProperty1<Input, Boolean>): Import<Evaluation> =
        import(property, OfBoolean, ::BooleanReference)

    override fun import(property: KProperty1<Input, Byte>): Import<ByteReference> =
        import(property, OfByte, ::ByteReference)

    override fun import(property: KProperty1<Input, Short>): Import<ShortReference> =
        import(property, OfShort, ::ShortReference)

    override fun import(property: KProperty1<Input, Int>): Import<IntReference> =
        import(property, OfInt, ::IntReference)

    override fun import(property: KProperty1<Input, Long>): Import<LongReference> =
        import(property, OfLong, ::LongReference)

    override fun import(property: KProperty1<Input, Float>): Import<FloatReference> =
        import(property, OfFloat, ::FloatReference)

    override fun import(property: KProperty1<Input, Double>): Import<DoubleReference> =
        import(property, OfDouble, ::DoubleReference)

    override fun import(property: KProperty1<Input, Char>): Import<CharReference> =
        import(property, OfChar, ::CharReference)

    override fun import(property: KProperty1<Input, String>): Import<StringReference> =
        import(property, OfString, ::StringReference)

    override fun import(property: KProperty1<Input, String?>): Import<StringReference?> =
        import(property, OfNullableString, ::NullableStringReference)

    override fun import(property: KProperty1<Input, ByteArray>): Import<ByteArrayReference> =
        import(property, OfByteArray, ::ByteArrayReference)
}