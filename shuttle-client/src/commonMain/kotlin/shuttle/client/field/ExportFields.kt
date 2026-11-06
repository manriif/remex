package shuttle.client.field

import kotlin.reflect.KProperty1
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ExportDescriptor
import shuttle.adapter.Exporter
import shuttle.adapter.TransferAdapter
import shuttle.client.adapter.ExporterImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.modelOf
import shuttle.client.compiler.reference.presenceOf
import shuttle.client.compiler.reference.transferOf
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.fault.CatchableImpl
import shuttle.adapter.Mapper
import shuttle.instruction.PullExceptionInstruction
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalModelPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.Primitive
import shuttle.primitive.ResourcePrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.toShortChecking
import shuttle.value.ValueType

// Receives each exported field and gives the operand that reads it.
internal fun interface ExportFields<Root> {

    fun add(path: String, valueType: ValueType<*>, getter: FieldGetter<Root, Primitive?>): Operand

    companion object {

        // Into new locals, which the invocable writes before returning.
        fun <Root> locals(
            registry: VariableRegistry,
            exports: MutableList<ExportField<Root>>
        ) = ExportFields { path, valueType, getter ->
            registry.createLocal(path, valueType, temporary = true).also { variable ->
                exports += ExportField(getter, variable)
            }
        }
    }
}

// Each field reads its leaf from the throwable when used, as this fault.
internal fun <T> CatchableImpl<*, T>.pulledFrom(throwable: Operand): T {
    var field = 0

    val fields = ExportFields<T> { _, _, _ ->
        val index = field++.toShortChecking { "Reached the maximum number of fault fields" }

        Operand { block ->
            throwable.emit(block)
            block.addInstruction(PullExceptionInstruction(namespace, identifier, index))
        }
    }

    return ExporterImpl(FieldGetter.self(), fields).use { scope ->
        exportDescriptor.run { scope.describe() }
    }
}

// The leaves of an export in the adapter order, read from its fields.
// Below an absent nullable model, the export and its leaves are null.
internal fun <T> ExportDescriptor<T>.leaves(export: T): List<Primitive?> = buildList {
    val _ = LeafExporter(export, this).describe()
}

private class LeafExporter<Export>(
    private val export: Export?,
    private val leaves: MutableList<Primitive?>
) : Exporter<Export> {

    @Suppress("UNCHECKED_CAST")
    private fun <V> get(property: KProperty1<Export, V>): V = export?.let(property::get) as V

    private fun <P : Primitive> leaf(property: KProperty1<Export, P>): P =
        get(property).also(leaves::add)

    override fun <T> exportModel(property: KProperty1<Export, T>, adapter: ExportAdapter<T, *>): T {
        val model = get(property)
        val _ = adapter.run { LeafExporter(model, leaves).describe() }
        return model
    }

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun exportBoolean(property: KProperty1<Export, BooleanPrimitive>): BooleanPrimitive =
        leaf(property)

    override fun exportByte(property: KProperty1<Export, BytePrimitive>): BytePrimitive =
        leaf(property)

    override fun exportShort(property: KProperty1<Export, ShortPrimitive>): ShortPrimitive =
        leaf(property)

    override fun exportInt(property: KProperty1<Export, IntPrimitive>): IntPrimitive =
        leaf(property)

    override fun exportLong(property: KProperty1<Export, LongPrimitive>): LongPrimitive =
        leaf(property)

    override fun exportFloat(property: KProperty1<Export, FloatPrimitive>): FloatPrimitive =
        leaf(property)

    override fun exportDouble(property: KProperty1<Export, DoublePrimitive>): DoublePrimitive =
        leaf(property)

    override fun exportChar(property: KProperty1<Export, CharPrimitive>): CharPrimitive =
        leaf(property)

    override fun exportString(property: KProperty1<Export, StringPrimitive>): StringPrimitive =
        leaf(property)

    override fun exportByteArray(
        property: KProperty1<Export, ByteArrayPrimitive>
    ): ByteArrayPrimitive = leaf(property)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override fun exportOptionalBoolean(
        property: KProperty1<Export, OptionalPrimitive<BooleanPrimitive>>
    ): OptionalPrimitive<BooleanPrimitive> = leaf(property)

    override fun exportOptionalByte(
        property: KProperty1<Export, OptionalPrimitive<BytePrimitive>>
    ): OptionalPrimitive<BytePrimitive> = leaf(property)

    override fun exportOptionalShort(
        property: KProperty1<Export, OptionalPrimitive<ShortPrimitive>>
    ): OptionalPrimitive<ShortPrimitive> = leaf(property)

    override fun exportOptionalInt(
        property: KProperty1<Export, OptionalPrimitive<IntPrimitive>>
    ): OptionalPrimitive<IntPrimitive> = leaf(property)

    override fun exportOptionalLong(
        property: KProperty1<Export, OptionalPrimitive<LongPrimitive>>
    ): OptionalPrimitive<LongPrimitive> = leaf(property)

    override fun exportOptionalFloat(
        property: KProperty1<Export, OptionalPrimitive<FloatPrimitive>>
    ): OptionalPrimitive<FloatPrimitive> = leaf(property)

    override fun exportOptionalDouble(
        property: KProperty1<Export, OptionalPrimitive<DoublePrimitive>>
    ): OptionalPrimitive<DoublePrimitive> = leaf(property)

    override fun exportOptionalChar(
        property: KProperty1<Export, OptionalPrimitive<CharPrimitive>>
    ): OptionalPrimitive<CharPrimitive> = leaf(property)

    override fun exportOptionalString(
        property: KProperty1<Export, OptionalPrimitive<StringPrimitive>>
    ): OptionalPrimitive<StringPrimitive> = leaf(property)

    override fun exportOptionalByteArray(
        property: KProperty1<Export, OptionalPrimitive<ByteArrayPrimitive>>
    ): OptionalPrimitive<ByteArrayPrimitive> = leaf(property)

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> exportResource(
        property: KProperty1<Export, ResourcePrimitive<T>>
    ): ResourcePrimitive<T> = leaf(property)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The leaves of a composite are those of its transfer.
    @Suppress("UNCHECKED_CAST")
    override fun <T, M : Mapper<T, *>, P> exportComposite(
        property: KProperty1<Export, CompositePrimitive<T, M>>,
        transfer: TransferAdapter<*, P>
    ): CompositePrimitive<T, M> {
        val composite = get(property)
        val _ = transfer.run { LeafExporter(transferOf(composite) as P, leaves).describe() }
        return composite
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    // The presence, then the leaves of the model.
    override fun <T> exportOptionalModel(
        property: KProperty1<Export, OptionalModelPrimitive<T>>,
        adapter: ExportAdapter<T, *>
    ): OptionalModelPrimitive<T> {
        val value = get(property)
        leaves.add(presenceOf(value))

        @Suppress("UNCHECKED_CAST")
        val _ = adapter.run { LeafExporter(modelOf(value) as T, leaves).describe() }

        return value
    }
}
