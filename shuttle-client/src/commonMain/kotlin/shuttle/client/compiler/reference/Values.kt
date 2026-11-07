package shuttle.client.compiler.reference

import shuttle.client.field.FieldGetter
import shuttle.client.field.ExportFields
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.compiler.reference.operand.ConstantImportSource
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ExporterImpl
import shuttle.adapter.ImportAdapter
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Twin
import shuttle.adapter.TwinScope
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.OptionalAdapter
import shuttle.primitive.OptionalPrimitive
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.OptionalReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal
import shuttle.client.dsl.reference.ResourceReference
import shuttle.client.dsl.reference.StringReference
import shuttle.instruction.EqComparisonOperationInstruction
import shuttle.instruction.NullLiteralInstruction
import shuttle.value.ValueType

// A program value as leaves. A builtin is one leaf. A nullable value of another kind is its
// presence, then the leaves of its value. A composite has the leaves of its transfer, a twin
// those of its fields in order.

internal class Leaf(override val operand: Operand, val valueType: ValueType<*>) : HasOperand

internal fun leavesOf(value: Any?): List<Leaf> = buildList {
    val _ = value.mapLeaves { leaf -> leaf.also(::add).operand }
}

// The same value, each leaf read through the operand the transform gives.
internal fun <T> T.mapLeaves(transform: (Leaf) -> Operand): T =
    zipLeaves(null) { leaf, _ -> transform(leaf) }

// The same value, each leaf combined with the leaf of the other value at the same place.
@Suppress("UNCHECKED_CAST")
internal fun <T> T.zipLeaves(other: T?, combine: (Leaf, Leaf?) -> Operand): T =
    zip(this, other, combine) as T

@OptIn(ShuttleGeneratedApi::class)
private fun zip(value: Any?, other: Any?, combine: (Leaf, Leaf?) -> Operand): Any? =
    when (value) {
        is OptionalReferenceInternal<*> -> value.zip(other?.let(::optional), combine)
        is ReferenceInternal<*> -> value.withOperand(combine(value.leaf, other?.let(::leaf)))

        is CompositeReferenceImpl<*, *> -> {
            val transfer = (other as CompositeReferenceImpl<*, *>?)?.transfer
            value.withTransfer(zip(value.transfer, transfer, combine))
        }

        is Twin<*> -> value.layout(ZipScope(other?.let(::fieldsOf)?.iterator(), combine))
        is NullLiterals -> error(SHAPELESS_NULL)
        else -> error("$value is not a program value")
    }

///////////////////////////////////////////////////////////////////////////
// Text and equality
///////////////////////////////////////////////////////////////////////////

// Like Kotlin's toString. A twin reads like a data class, Range(start=1, end=null).
// Resources and streams stay on the server, so only their kind is written.
@OptIn(ShuttleGeneratedApi::class)
internal fun textOf(value: Any?): StringReference = when (value) {
    is OptionalReference<*> -> value.ToString()
    is ResourceReference<*> -> LiteralScopeImpl.Literal("Resource")
    is FlowReference<*> -> LiteralScopeImpl.Literal("Flow")
    is FlowCollectorReference<*> -> LiteralScopeImpl.Literal("FlowCollector")
    is CompositeReferenceImpl<*, *> -> textOf(value.transfer)
    is Twin<*> -> TextScope().apply { val _ = value.layout(this) }.text
    is NullLiterals -> error(SHAPELESS_NULL)
    else -> error("$value has no text")
}

// Equal when every leaf is. Two absent values are equal, their leaves are all null.
internal fun equalsOf(value: Any?, other: Any?): BooleanReference {
    val pairs = mutableListOf<Pair<Leaf, Leaf?>>()

    val _ = value.zipLeaves(other) { leaf, otherLeaf ->
        pairs += leaf to otherLeaf
        leaf.operand
    }

    val equalities = pairs.map { (leaf, otherLeaf) ->
        val right = otherLeaf ?: Leaf(Null, leaf.valueType)
        BuiltinType.Boolean(leaf.operation(right, EqComparisonOperationInstruction))
    }

    return equalities.reduceOrNull(BooleanReference::And) ?: LiteralScopeImpl.Literal(true)
}

///////////////////////////////////////////////////////////////////////////
// Scopes
///////////////////////////////////////////////////////////////////////////

@OptIn(ShuttleGeneratedApi::class)
private class ZipScope(
    private val others: Iterator<Any?>?,
    private val combine: (Leaf, Leaf?) -> Operand
) : TwinScope {

    override fun model(name: String) = Unit

    @Suppress("UNCHECKED_CAST")
    override fun <T> field(name: String, value: T): T = zip(value, others?.next(), combine) as T

    override fun <T> optionalField(name: String, value: T, adapter: Any): T =
        field(name, value.shaped(adapter))
}

// The fields of the other side of a zip, Null shaped like the field it fills.
@OptIn(ShuttleGeneratedApi::class)
private class FieldScope(private val fields: MutableList<Any?>) : TwinScope {

    override fun model(name: String) = Unit

    override fun <T> field(name: String, value: T): T = value.also(fields::add)

    override fun <T> optionalField(name: String, value: T, adapter: Any): T =
        value.also { fields += it.shaped(adapter) }
}

@OptIn(ShuttleGeneratedApi::class)
private class TextScope : TwinScope {

    private var model = ""
    private val fields = mutableListOf<StringReference>()

    val text: StringReference
        get() {
            val start = LiteralScopeImpl.Literal("$model(")

            val joined = fields.foldIndexed(start) { index, text, field ->
                if (index == 0) text + field else text + ", " + field
            }

            return joined + ")"
        }

    override fun model(name: String) {
        model = name
    }

    override fun <T> field(name: String, value: T): T = value.also {
        fields += LiteralScopeImpl.Literal("$name=") + textOf(it)
    }

    override fun <T> optionalField(name: String, value: T, adapter: Any): T = value.also {
        val _ = field(name, it.shaped(adapter))
    }
}

///////////////////////////////////////////////////////////////////////////
// Absent values
///////////////////////////////////////////////////////////////////////////

// Null takes the shape the adapter of its field gives. A twin, a composite or a resource, its
// own optional, gets its presence. Any other value has its shape already, but the optional
// value given to a defaulted nullable field.
@Suppress("UNCHECKED_CAST")
private fun <T> T.shaped(adapter: Any): T = when {
    this is NullLiterals -> absentOf(adapter) as T
    adapter is OptionalAdapter<*, *> -> given(this as OptionalPrimitive<*>, adapter.adapter) as T
    this is Twin<*> || this is CompositePrimitive<*, *> || this is ResourceReference<*> ->
        OptionalReferenceImpl.present(this) as T

    else -> this
}

// A presence, then the optional value, shaped by the adapter of what the field holds.
// A builtin is its own optional, so a given one has no presence yet. A given Null has no shape.
@Suppress("UNCHECKED_CAST")
private fun given(value: OptionalPrimitive<*>, adapter: Any): OptionalReferenceInternal<*> {
    val optional = optionalOf(value.reference)

    if (optional.checksItself) {
        return OptionalReferenceImpl.presence(LiteralScopeImpl.Literal(true).operand, optional)
    }

    val shaped = when (val inner = optional.value) {
        is NullLiterals -> absentOf(adapter)
        else -> optionalOf((inner as OptionalPrimitive<*>).reference)
    }

    return OptionalReferenceImpl.presence(optional.operand, shaped)
}

// An absent value with the shape the adapter describes, every leaf null.
// A nullable builtin adapter describes the optional itself, any other adapter its value.
internal fun absentOf(adapter: Any): OptionalReferenceInternal<*> {
    val value = absentTwin(adapter)

    return when (value) {
        is OptionalReferenceInternal<*> -> value
        else -> OptionalReferenceImpl.presence(Null, value)
    }
}

// An export adapter describes the twin from null fields, an import adapter creates it from a
// null source. A transfer adapter is both.
@Suppress("UNCHECKED_CAST")
internal fun absentTwin(adapter: Any): Any? = when (adapter) {
    is ExportAdapter<*, *> -> {
        val nulls = ExportFields<Any?> { _, _, _ -> Null }

        ExporterImpl(FieldGetter.self<Any?>(), nulls, nullable = true).use { exporter ->
            (adapter as ExportAdapter<Any?, *>).run { exporter.describe() }
        }
    }

    is ReferenceImportAdapter<*, *> -> nullImporter().use { importer ->
        (adapter as ReferenceImportAdapter<Any?, *>).run { importer.create() }
    }

    is ImportAdapter<*, *> -> nullImporter().use { importer ->
        (adapter as ImportAdapter<Any?, *>).run { importer.create() }
    }

    else -> error("$adapter is not an adapter")
}

private fun nullImporter() = ReferenceImporterImpl(
    source = ConstantImportSource(null),
    getter = FieldGetter.self<Any?>(),
    nullable = true
)

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

private val Null: Operand = NullLiteralInstruction.toOperand()

private val ReferenceInternal<*>.leaf: Leaf
    get() = Leaf(operand, valueType)

private fun leaf(value: Any): Leaf = (value as ReferenceInternal<*>).leaf

// A non-null builtin is an optional of itself.
@Suppress("UNCHECKED_CAST")
private fun optional(value: Any): OptionalReferenceInternal<*> =
    optionalOf(value as OptionalReference<Any?>)

@OptIn(ShuttleGeneratedApi::class)
private fun fieldsOf(twin: Any): List<Any?> = buildList {
    val _ = (twin as Twin<*>).layout(FieldScope(this))
}

// A bare Null where no field gives it a shape, like the value of Async { Null }.
private const val SHAPELESS_NULL = "Null has no shape here, no field gives it one. " +
        "Use a typed null, like Null(Int) or Null(Span)."
