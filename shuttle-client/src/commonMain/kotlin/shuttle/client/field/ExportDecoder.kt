package shuttle.client.field

import kotlin.reflect.KProperty1
import shuttle.adapter.Converter
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.adapter.Mapper
import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.CompositeReferenceImpl
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.reference.ResourceReferenceImpl
import shuttle.client.compiler.reference.transfer
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.OptionalReferenceInternal
import shuttle.client.resource.SessionResourceHandle
import shuttle.client.session.ClientSession
import shuttle.codec.decode
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.Primitive
import shuttle.primitive.ResourcePrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.resource.ResourceHandle
import shuttle.session.decodeLeaf
import shuttle.transport.Reader
import shuttle.value.ResourceId
import shuttle.value.ValueType

private fun <Export, Output> ExportAdapter<Export, Output>.decodeOutput(
    handle: (ResourceId) -> ResourceHandle<*>,
    leaf: (ValueType<*>) -> Any?
): Output {
    val export = DecodingExporter<Export>(leaf).describe()
    return with(DecodedConverter(handle)) { convert(export) }
}

// Decodes the leaves of an export in the adapter order, then converts the export.
// A resource becomes a handle of the session, which only accepts its own.
internal fun <Export, Output> ExportAdapter<Export, Output>.decode(
    reader: Reader,
    session: ClientSession
): Output = decodeOutput(handle = session::handle, leaf = { it.decode(reader) })

// Same, for a collected element, whose leaves carry their type.
internal fun <Export, Output> ExportAdapter<Export, Output>.decodeElement(
    reader: Reader,
    session: ClientSession
): Output = decodeOutput(handle = session::handle, leaf = { reader.decodeLeaf()?.value })

// Same, for fault data, which never holds resources.
internal fun <Export, Output> ExportAdapter<Export, Output>.decodeLeaves(
    reader: Reader
): Output = decodeOutput(
    handle = { error("A fault cannot hold a resource") },
    leaf = { reader.decodeLeaf()?.value }
)

private fun ClientSession.handle(id: ResourceId): ResourceHandle<*> {
    check(id.session == resourceSession) {
        "The server sent a resource of another connection"
    }

    return SessionResourceHandle<Any>(id, this)
}

///////////////////////////////////////////////////////////////////////////
// Decoded values
///////////////////////////////////////////////////////////////////////////

// A decoded leaf. Each leaf of a decoded export is a reference over one, so the export fits a
// program twin, which holds references, as well as any other twin. It never enters a program.
private class DecodedOperand(val value: Any?) : Operand {

    override fun emit(block: Block<*>) = error("A decoded value never enters a program")
}

// Builds an export of decoded values, decoding each leaf in the adapter order.
private class DecodingExporter<Export>(private val leaf: (ValueType<*>) -> Any?) :
    Exporter<Export> {

    private fun <P : BuiltinReference<P>> decoded(type: BuiltinType<*, P>): P =
        type(DecodedOperand(leaf(type.valueType)))

    private fun <P : BuiltinReference<P>> optional(type: BuiltinType<*, P>): OptionalReference<P> {
        val value = leaf(ValueType.nullable(type.valueType))
        return OptionalReferenceImpl.of(type, DecodedOperand(value))
    }

    override fun <T> exportModel(property: KProperty1<Export, T>, adapter: ExportAdapter<T, *>): T =
        adapter.run { DecodingExporter<T>(leaf).describe() }

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun exportBoolean(property: KProperty1<Export, BooleanPrimitive>): BooleanPrimitive =
        decoded(BuiltinType.Boolean)

    override fun exportByte(property: KProperty1<Export, BytePrimitive>): BytePrimitive =
        decoded(BuiltinType.Byte)

    override fun exportShort(property: KProperty1<Export, ShortPrimitive>): ShortPrimitive =
        decoded(BuiltinType.Short)

    override fun exportInt(property: KProperty1<Export, IntPrimitive>): IntPrimitive =
        decoded(BuiltinType.Int)

    override fun exportLong(property: KProperty1<Export, LongPrimitive>): LongPrimitive =
        decoded(BuiltinType.Long)

    override fun exportFloat(property: KProperty1<Export, FloatPrimitive>): FloatPrimitive =
        decoded(BuiltinType.Float)

    override fun exportDouble(property: KProperty1<Export, DoublePrimitive>): DoublePrimitive =
        decoded(BuiltinType.Double)

    override fun exportChar(property: KProperty1<Export, CharPrimitive>): CharPrimitive =
        decoded(BuiltinType.Char)

    override fun exportString(property: KProperty1<Export, StringPrimitive>): StringPrimitive =
        decoded(BuiltinType.String)

    override fun exportByteArray(
        property: KProperty1<Export, ByteArrayPrimitive>
    ): ByteArrayPrimitive = decoded(BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalPrimitive<BooleanPrimitive>>
    ): OptionalPrimitive<BooleanPrimitive> = optional(BuiltinType.Boolean)

    override fun exportOptionalByte(
        property: KProperty1<Export, OptionalPrimitive<BytePrimitive>>
    ): OptionalPrimitive<BytePrimitive> = optional(BuiltinType.Byte)

    override fun exportOptionalShort(
        property: KProperty1<Export, OptionalPrimitive<ShortPrimitive>>
    ): OptionalPrimitive<ShortPrimitive> = optional(BuiltinType.Short)

    override fun exportOptionalInt(
        property: KProperty1<Export, OptionalPrimitive<IntPrimitive>>
    ): OptionalPrimitive<IntPrimitive> = optional(BuiltinType.Int)

    override fun exportOptionalLong(
        property: KProperty1<Export, OptionalPrimitive<LongPrimitive>>
    ): OptionalPrimitive<LongPrimitive> = optional(BuiltinType.Long)

    override fun exportOptionalFloat(
        property: KProperty1<Export, OptionalPrimitive<FloatPrimitive>>
    ): OptionalPrimitive<FloatPrimitive> = optional(BuiltinType.Float)

    override fun exportOptionalDouble(
        property: KProperty1<Export, OptionalPrimitive<DoublePrimitive>>
    ): OptionalPrimitive<DoublePrimitive> = optional(BuiltinType.Double)

    override fun exportOptionalChar(
        property: KProperty1<Export, OptionalPrimitive<CharPrimitive>>
    ): OptionalPrimitive<CharPrimitive> = optional(BuiltinType.Char)

    override fun exportOptionalString(
        property: KProperty1<Export, OptionalPrimitive<StringPrimitive>>
    ): OptionalPrimitive<StringPrimitive> = optional(BuiltinType.String)

    override fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalPrimitive<ByteArrayPrimitive>>
    ): OptionalPrimitive<ByteArrayPrimitive> = optional(BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    // The decoded id stands for a resource of any type.
    override fun <T> exportResource(
        property: KProperty1<Export, ResourcePrimitive<T>>
    ): ResourcePrimitive<T> = ResourceReferenceImpl(DecodedOperand(leaf(ValueType.OfResource)))

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, M : Mapper<T, *>, P> exportComposite(
        property: KProperty1<Export, CompositePrimitive<T, M>>,
        transfer: TransferAdapter<*, P>
    ): CompositePrimitive<T, M> {
        val inner = transfer.run { DecodingExporter<P>(leaf).describe() }
        return CompositeReferenceImpl(inner)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    // The presence, then the model, whose leaves are all nullable.
    override fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalPrimitive<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalPrimitive<T> {
        val presence = DecodedOperand(leaf(NullableBoolean))
        val nullableLeaf = { type: ValueType<*> -> leaf(type.orNullable()) }
        val model = adapter.run { DecodingExporter<T>(nullableLeaf).describe() }

        return OptionalReferenceImpl.presence(presence, model)
    }
}

private class DecodedConverter(private val handle: (ResourceId) -> ResourceHandle<*>) : Converter {

    @Suppress("UNCHECKED_CAST")
    private fun <T> Primitive.decoded(): T {
        val operand = (this as HasOperand).operand as DecodedOperand
        return operand.value as T
    }

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, O> T.modelValue(adapter: ExportAdapter<T, O>): O =
        adapter.run { convert(this@modelValue) }

    override val BooleanPrimitive.booleanValue: Boolean
        get() = decoded()

    override val BytePrimitive.byteValue: Byte
        get() = decoded()

    override val ShortPrimitive.shortValue: Short
        get() = decoded()

    override val IntPrimitive.intValue: Int
        get() = decoded()

    override val LongPrimitive.longValue: Long
        get() = decoded()

    override val FloatPrimitive.floatValue: Float
        get() = decoded()

    override val DoublePrimitive.doubleValue: Double
        get() = decoded()

    override val CharPrimitive.charValue: Char
        get() = decoded()

    override val StringPrimitive.stringValue: String
        get() = decoded()

    override val ByteArrayPrimitive.byteArrayValue: ByteArray
        get() = decoded()

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override val OptionalPrimitive<BooleanPrimitive>.optionalBooleanValue: Boolean?
        get() = decoded()

    override val OptionalPrimitive<BytePrimitive>.optionalByteValue: Byte?
        get() = decoded()

    override val OptionalPrimitive<ShortPrimitive>.optionalShortValue: Short?
        get() = decoded()

    override val OptionalPrimitive<IntPrimitive>.optionalIntValue: Int?
        get() = decoded()

    override val OptionalPrimitive<LongPrimitive>.optionalLongValue: Long?
        get() = decoded()

    override val OptionalPrimitive<FloatPrimitive>.optionalFloatValue: Float?
        get() = decoded()

    override val OptionalPrimitive<DoublePrimitive>.optionalDoubleValue: Double?
        get() = decoded()

    override val OptionalPrimitive<CharPrimitive>.optionalCharValue: Char?
        get() = decoded()

    override val OptionalPrimitive<StringPrimitive>.optionalStringValue: String?
        get() = decoded()

    override val OptionalPrimitive<ByteArrayPrimitive>.optionalByteArrayValue: ByteArray?
        get() = decoded()

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("UNCHECKED_CAST")
    override val <T> ResourcePrimitive<T>.resourceValue: ResourceHandle<T>
        get() = handle(decoded()) as ResourceHandle<T>

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("UNCHECKED_CAST")
    override fun <T, M : Mapper<T, X>, X, P> CompositePrimitive<T, M>.compositeValue(
        mapper: M,
        transfer: TransferAdapter<X, P>
    ): T {
        val inner = this.transfer as P
        return mapper.unmap(transfer.run { convert(inner) })
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("UNCHECKED_CAST")
    override fun <T, O> OptionalPrimitive<T>.optionalModelValue(
        adapter: ExportAdapter<T, O>
    ): O? {
        val optional = this as OptionalReferenceInternal<T>
        val present = optional.decoded<Boolean?>() != null

        return if (present) adapter.run { convert(optional.value) } else null
    }
}
