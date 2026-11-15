package shuttle.client.adapter

import kotlin.reflect.KProperty1
import shuttle.adapter.Exporter
import shuttle.client.compiler.reference.BuiltinType
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.OptionalReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference

// The builtin exports of an exporter, which differ only by their type.
internal interface BuiltinExporter<Export> : Exporter<Export> {

    fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, P>,
        type: BuiltinType<*, P>
    ): P

    fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, OptionalReference<P>>,
        type: BuiltinType<*, P>
    ): OptionalReference<P>

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun exportBoolean(property: KProperty1<Export, BooleanReference>): BooleanReference =
        exportRegular(property, BuiltinType.Boolean)

    override fun exportByte(property: KProperty1<Export, ByteReference>): ByteReference =
        exportRegular(property, BuiltinType.Byte)

    override fun exportShort(property: KProperty1<Export, ShortReference>): ShortReference =
        exportRegular(property, BuiltinType.Short)

    override fun exportInt(property: KProperty1<Export, IntReference>): IntReference =
        exportRegular(property, BuiltinType.Int)

    override fun exportLong(property: KProperty1<Export, LongReference>): LongReference =
        exportRegular(property, BuiltinType.Long)

    override fun exportFloat(property: KProperty1<Export, FloatReference>): FloatReference =
        exportRegular(property, BuiltinType.Float)

    override fun exportDouble(property: KProperty1<Export, DoubleReference>): DoubleReference =
        exportRegular(property, BuiltinType.Double)

    override fun exportChar(property: KProperty1<Export, CharReference>): CharReference =
        exportRegular(property, BuiltinType.Char)

    override fun exportString(property: KProperty1<Export, StringReference>): StringReference =
        exportRegular(property, BuiltinType.String)

    override fun exportByteArray(
        property: KProperty1<Export, ByteArrayReference>
    ): ByteArrayReference = exportRegular(property, BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalReference<BooleanReference>>
    ): OptionalReference<BooleanReference> = exportOptional(property, BuiltinType.Boolean)

    override fun exportOptionalByte(
        property: KProperty1<Export, OptionalReference<ByteReference>>
    ): OptionalReference<ByteReference> = exportOptional(property, BuiltinType.Byte)

    override fun exportOptionalShort(
        property: KProperty1<Export, OptionalReference<ShortReference>>
    ): OptionalReference<ShortReference> = exportOptional(property, BuiltinType.Short)

    override fun exportOptionalInt(
        property: KProperty1<Export, OptionalReference<IntReference>>
    ): OptionalReference<IntReference> = exportOptional(property, BuiltinType.Int)

    override fun exportOptionalLong(
        property: KProperty1<Export, OptionalReference<LongReference>>
    ): OptionalReference<LongReference> = exportOptional(property, BuiltinType.Long)

    override fun exportOptionalFloat(
        property: KProperty1<Export, OptionalReference<FloatReference>>
    ): OptionalReference<FloatReference> = exportOptional(property, BuiltinType.Float)

    override fun exportOptionalDouble(
        property: KProperty1<Export, OptionalReference<DoubleReference>>
    ): OptionalReference<DoubleReference> = exportOptional(property, BuiltinType.Double)

    override fun exportOptionalChar(
        property: KProperty1<Export, OptionalReference<CharReference>>
    ): OptionalReference<CharReference> = exportOptional(property, BuiltinType.Char)

    override fun exportOptionalString(
        property: KProperty1<Export, OptionalReference<StringReference>>
    ): OptionalReference<StringReference> = exportOptional(property, BuiltinType.String)

    override fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalReference<ByteArrayReference>>
    ): OptionalReference<ByteArrayReference> = exportOptional(property, BuiltinType.ByteArray)
}
