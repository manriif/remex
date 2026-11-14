package shuttle.client.compiler.literal

import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.reference.namesOf
import shuttle.reference.CompositeAdapter
import shuttle.client.compiler.reference.OptionalReferenceImpl
import kotlin.reflect.KClass
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Twin
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.absentOf
import shuttle.client.compiler.reference.equalsOf
import shuttle.client.compiler.reference.textOf
import shuttle.client.compiler.reference.CompositeReferenceImpl
import shuttle.client.compiler.reference.operand.ConstantImportSource
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.field.FieldGetter
import shuttle.adapter.Mapper
import shuttle.value.Value
import shuttle.reference.OptionalReference
import shuttle.reference.BooleanReference
import shuttle.reference.ByteReference
import shuttle.reference.ShortReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.FloatReference
import shuttle.reference.DoubleReference
import shuttle.reference.CharReference
import shuttle.reference.StringReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.CompositeReference

internal object LiteralScopeImpl : LiteralScope {

    override val Null: NullLiterals
        get() = NullLiteralsImpl

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun Literal(value: Boolean): BooleanReference =
        BuiltinType.Boolean(LiteralOperand(Value.OfBoolean(value)))

    override fun Literal(value: Byte): ByteReference =
        BuiltinType.Byte(LiteralOperand(Value.OfByte(value)))

    override fun Literal(value: Short): ShortReference =
        BuiltinType.Short(LiteralOperand(Value.OfShort(value)))

    override fun Literal(value: Int): IntReference =
        BuiltinType.Int(LiteralOperand(Value.OfInt(value)))

    override fun Literal(value: Long): LongReference =
        BuiltinType.Long(LiteralOperand(Value.OfLong(value)))

    override fun Literal(value: Float): FloatReference =
        BuiltinType.Float(LiteralOperand(Value.OfFloat(value)))

    override fun Literal(value: Double): DoubleReference =
        BuiltinType.Double(LiteralOperand(Value.OfDouble(value)))

    override fun Literal(value: Char): CharReference =
        BuiltinType.Char(LiteralOperand(Value.OfChar(value)))

    override fun Literal(value: String): StringReference =
        BuiltinType.String(LiteralOperand(Value.OfString(value)))

    override fun Literal(value: ByteArray): ByteArrayReference =
        BuiltinType.ByteArray(LiteralOperand(Value.OfByteArray(value.copyOf())))

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override fun Literal(value: Boolean?): OptionalReference<BooleanReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Boolean) else Literal(value)

    override fun Literal(value: Byte?): OptionalReference<ByteReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Byte) else Literal(value)

    override fun Literal(value: Short?): OptionalReference<ShortReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Short) else Literal(value)

    override fun Literal(value: Int?): OptionalReference<IntReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Int) else Literal(value)

    override fun Literal(value: Long?): OptionalReference<LongReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Long) else Literal(value)

    override fun Literal(value: Float?): OptionalReference<FloatReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Float) else Literal(value)

    override fun Literal(value: Double?): OptionalReference<DoubleReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Double) else Literal(value)

    override fun Literal(value: Char?): OptionalReference<CharReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.Char) else Literal(value)

    override fun Literal(value: String?): OptionalReference<StringReference> =
        if (value == null) NullLiteralsImpl.of(BuiltinType.String) else Literal(value)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The mapped value is imported as constants, like an input would be.
    override fun <T, M : Mapper<*, *>, X, P> CompositeLiteral(
        value: T,
        mapper: Mapper<T, X>,
        transfer: TransferAdapter<X, P>
    ): CompositeReference<T, M> {
        val source = ConstantImportSource(mapper.map(value))

        val inner = ReferenceImporterImpl(source, FieldGetter.self<X>()).use { importer ->
            transfer.run { importer.create() }
        }

        return CompositeReferenceImpl(inner, namesOf(mapper))
    }

    override fun <T, M : Mapper<*, *>, X, P> OptionalCompositeLiteral(
        value: T?,
        mapper: Mapper<T, X>,
        transfer: TransferAdapter<X, P>
    ): OptionalReference<CompositeReference<T, M>> {
        if (value != null) {
            return OptionalReferenceImpl.present(CompositeLiteral(value, mapper, transfer))
        }

        val absent = absentOf(CompositeAdapter<T, M, X, P>(mapper, transfer))

        @Suppress("UNCHECKED_CAST")
        return absent as OptionalReference<CompositeReference<T, M>>
    }

    ///////////////////////////////////////////////////////////////////////////
    // Null
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("UNCHECKED_CAST")
    override fun <M : Twin<M>> Null(adapter: ExportAdapter<M, *>): OptionalReference<M> =
        absentOf(adapter) as OptionalReference<M>

    override fun Null(type: Boolean.Companion): OptionalReference<BooleanReference> =
        NullLiteralsImpl.of(BuiltinType.Boolean)

    override fun Null(type: Byte.Companion): OptionalReference<ByteReference> =
        NullLiteralsImpl.of(BuiltinType.Byte)

    override fun Null(type: Short.Companion): OptionalReference<ShortReference> =
        NullLiteralsImpl.of(BuiltinType.Short)

    override fun Null(type: Int.Companion): OptionalReference<IntReference> =
        NullLiteralsImpl.of(BuiltinType.Int)

    override fun Null(type: Long.Companion): OptionalReference<LongReference> =
        NullLiteralsImpl.of(BuiltinType.Long)

    override fun Null(type: Float.Companion): OptionalReference<FloatReference> =
        NullLiteralsImpl.of(BuiltinType.Float)

    override fun Null(type: Double.Companion): OptionalReference<DoubleReference> =
        NullLiteralsImpl.of(BuiltinType.Double)

    override fun Null(type: Char.Companion): OptionalReference<CharReference> =
        NullLiteralsImpl.of(BuiltinType.Char)

    override fun Null(type: String.Companion): OptionalReference<StringReference> =
        NullLiteralsImpl.of(BuiltinType.String)

    override fun Null(type: KClass<ByteArray>): OptionalReference<ByteArrayReference> =
        NullLiteralsImpl.of(BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Model
    ///////////////////////////////////////////////////////////////////////////

    override fun Twin<*>.ToString(): StringReference = textOf(this)

    override fun <T : Twin<T>> T.Equals(other: T): BooleanReference = equalsOf(this, other)

    override fun <T : Twin<T>> T.NotEquals(other: T): BooleanReference = Equals(other).Not()
}
