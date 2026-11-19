package shuttle.client.compiler.reference

import shuttle.internal.instruction.EqComparisonOperationInstruction
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.internal.value.ValueType
import shuttle.reference.SealedReference
import shuttle.adapter.SealedTwin
import shuttle.reference.HandleReference
import shuttle.client.field.FieldGetter
import shuttle.client.field.ExportFields
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.compiler.reference.operand.ConstantImportSource
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ExporterImpl
import shuttle.adapter.ImportAdapter
import shuttle.adapter.ExportAdapter
import shuttle.adapter.NullableTypeArgument
import shuttle.adapter.Twin
import shuttle.adapter.TwinScope
import shuttle.reference.CompositeReference
import shuttle.reference.OptionalAdapter
import shuttle.reference.OptionalReference
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.operation
import shuttle.reference.BooleanReference
import shuttle.reference.StringReference
import shuttle.reference.FlowReference
import shuttle.reference.FlowCollectorReference
import shuttle.reference.ResourceReference
import shuttle.reference.PairReference
import shuttle.reference.TripleReference

// A program value as leaves. A builtin is one leaf. A nullable value of another kind is its
// presence, then the leaves of its value. A composite has the leaves of its transfer, a twin
// those of its fields in order, a pair, a triple or a map entry those of its parts in order.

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
        // Values of two cases, or a case and a sealed value, combine as sealed values. Two
        // values of one case stay twins.
        is SealedReference<*> if other is SealedReference<*> && value.sealedWith(other) -> {
            zip(value.sealed(), other.sealed(), combine)
        }

        is SealedReferenceImpl<*> -> {
            val otherValue = (other as SealedReference<*>?)?.sealed()
            val otherLeaf = otherValue?.let(::leaf)

            value.leaf.requireSameType(otherLeaf)
            value.merged(combine(value.leaf, otherLeaf), otherValue)
        }

        is OptionalReferenceInternal<*> -> value.zip(other?.let(::optional), combine)

        is ReferenceInternal<*> -> {
            val otherLeaf = other?.let(::leaf)
            value.leaf.requireSameType(otherLeaf)
            value.withOperand(combine(value.leaf, otherLeaf))
        }

        is CompositeReferenceImpl<*, *> -> {
            val transfer = (other as CompositeReferenceImpl<*, *>?)?.transfer
            value.withTransfer(zip(value.transfer, transfer, combine))
        }

        is PairReferenceImpl<*, *> -> {
            val otherPair = other as PairReferenceImpl<*, *>?

            PairReferenceImpl(
                zip(value.first, otherPair?.first, combine),
                zip(value.second, otherPair?.second, combine)
            )
        }

        is TripleReferenceImpl<*, *, *> -> {
            val otherTriple = other as TripleReferenceImpl<*, *, *>?

            TripleReferenceImpl(
                zip(value.first, otherTriple?.first, combine),
                zip(value.second, otherTriple?.second, combine),
                zip(value.third, otherTriple?.third, combine)
            )
        }

        is MutableEntryImpl<*, *> -> {
            val otherEntry = other as MutableEntryImpl<*, *>?

            @Suppress("UNCHECKED_CAST")
            MutableEntryImpl(
                zip(value.key, otherEntry?.key, combine),
                zip(value.value, otherEntry?.value, combine),
                value.map as MutableMapReferenceImpl<Any?, Any?>
            )
        }

        is EntryImpl<*, *> -> {
            val otherEntry = other as EntryImpl<*, *>?

            EntryImpl(
                zip(value.key, otherEntry?.key, combine),
                zip(value.value, otherEntry?.value, combine)
            )
        }

        is Twin<*> -> {
            require(other == null || other::class == value::class) {
                "Two different models cannot be combined"
            }

            value.layout(ZipScope(other?.let(::fieldsOf)?.iterator(), combine))
        }

        is NullLiterals -> error(SHAPELESS_NULL)

        // Like a lambda giving nothing, or one that never gives a value, which Kotlin types
        // Nothing. Neither has leaves.
        Unit -> value
        else -> error("$value is not a program value")
    }

///////////////////////////////////////////////////////////////////////////
// Text and equality
///////////////////////////////////////////////////////////////////////////

// Whether two values of a sealed hierarchy combine as sealed values: when one is not the twin of
// a case, or when they are of different cases.
private fun SealedReference<*>.sealedWith(other: SealedReference<*>): Boolean =
    (this is SealedTwin<*, *> || other is SealedTwin<*, *>) && this::class != other::class

// Like Kotlin's toString. A twin reads like a data class, Range(start=1, end=null).
// Resources and streams stay on the server, so only their kind is written.
// A twin, a composite or a resource is its own optional, so it is read before optionals.
@OptIn(ShuttleGeneratedApi::class)
internal fun textOf(value: Any?): StringReference = when (value) {
    is ResourceReference<*> -> LiteralScopeImpl.Literal("Resource")
    is HandleReference<*> -> LiteralScopeImpl.Literal("Handle")
    is FlowReference<*> -> LiteralScopeImpl.Literal("Flow")
    is FlowCollectorReference<*> -> LiteralScopeImpl.Literal("FlowCollector")
    is CollectionReferenceImpl<*> -> value.text()
    is Map.Entry<*, *> -> textOf(value.key).impl.Plus("=").impl.Plus(textOf(value.value))
    is PairReferenceImpl<*, *> -> textOfParts(value.first, value.second)
    is TripleReferenceImpl<*, *, *> -> textOfParts(value.first, value.second, value.third)
    is CompositeReferenceImpl<*, *> -> value.ToString()
    is SealedReferenceImpl<*> -> value.text()
    is Twin<*> -> TextScope().apply { val _ = value.layout(this) }.text
    is NullLiterals -> error(SHAPELESS_NULL)
    is OptionalReference<*> -> value.optional.ToString()
    Unit -> LiteralScopeImpl.Literal("kotlin.Unit")
    else -> error("$value has no text")
}

// Like Kotlin's Pair and Triple: (a, b).
private fun textOfParts(vararg parts: Any?): StringReference = with(LiteralScopeImpl) {
    val joined = parts.map(::textOf).reduce { text, part -> text + ", " + part }
    Literal("(") + joined + ")"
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
        BuiltinType.Boolean(leaf.operation(right.operand, EqComparisonOperationInstruction))
    }

    return equalities.reduceOrNull { all, next -> all.impl.And(next) }
        ?: LiteralScopeImpl.Literal(true)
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

    @Suppress("UNCHECKED_CAST")
    override fun <T> sealedField(name: String, value: T): T =
        field(name, (value as SealedReference<*>).sealed() as T)
}

// The fields of the other side of a zip, Null shaped like the field it fills.
@OptIn(ShuttleGeneratedApi::class)
private class FieldScope(private val fields: MutableList<Any?>) : TwinScope {

    override fun model(name: String) = Unit

    override fun <T> field(name: String, value: T): T = value.also(fields::add)

    override fun <T> optionalField(name: String, value: T, adapter: Any): T =
        value.also { fields += it.shaped(adapter) }

    override fun <T> sealedField(name: String, value: T): T =
        value.also { fields += (it as SealedReference<*>).sealed() }
}

@OptIn(ShuttleGeneratedApi::class)
private class TextScope : TwinScope {

    private var model = ""
    private val fields = mutableListOf<StringReference>()

    val text: StringReference
        get() = with(LiteralScopeImpl) {
            val start = Literal("$model(")

            val joined = fields.foldIndexed(start) { index, text, field ->
                if (index == 0) text + field else text + ", " + field
            }

            joined + ")"
        }

    override fun model(name: String) {
        model = name
    }

    override fun <T> field(name: String, value: T): T = value.also {
        fields += LiteralScopeImpl.Literal("$name=").impl.Plus(textOf(it))
    }

    override fun <T> optionalField(name: String, value: T, adapter: Any): T = value.also {
        val _ = field(name, it.shaped(adapter))
    }

    // A case reads as its own twin, a sealed value as the text of its case.
    override fun <T> sealedField(name: String, value: T): T = field(name, value)
}

///////////////////////////////////////////////////////////////////////////
// Absent values
///////////////////////////////////////////////////////////////////////////

// Null takes the shape the adapter of its field gives. A twin, a composite, a resource or a
// stream, its own optional, gets its presence. Any other value has its shape already, but the
// optional value given to a defaulted nullable field.
@Suppress("UNCHECKED_CAST")
private fun <T> T.shaped(adapter: Any): T = when {
    adapter === NullableTypeArgument -> nullableArgument(this as OptionalReference<*>) as T
    this is NullLiterals -> absentOf(adapter) as T
    adapter is OptionalAdapter<*, *> -> given(this as OptionalReference<*>, adapter.adapter) as T

    this is Twin<*> || this is CompositeReference<*, *> || this is ResourceReference<*> ||
        this is FlowReference<*> || this is FlowCollectorReference<*> ||
        this is PairReference<*, *> || this is TripleReference<*, *, *> ||
        this is HandleReference<*> ->
        OptionalReferenceImpl.present(this) as T

    else -> this
}

// A presence, then the optional value, shaped by the adapter of what the field holds.
// A builtin is its own optional, so a given one has no presence yet. A given Null has no shape.
@Suppress("UNCHECKED_CAST")
private fun given(value: OptionalReference<*>, adapter: Any): OptionalReferenceInternal<*> {
    val optional = optionalOf(value)

    if (optional.checksItself) {
        return OptionalReferenceImpl.presence(LiteralScopeImpl.Literal(true).impl.operand, optional)
    }

    val shaped = when (val inner = optional.value) {
        is NullLiterals -> absentOf(adapter)
        else -> optionalOf(inner as OptionalReference<*>)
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

// Whether the adapter describes an optional itself, like a nullable builtin adapter, rather than a
// value.
internal fun describesOptional(adapter: Any): Boolean =
    absentTwin(adapter) is OptionalReferenceInternal<*>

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

// Kotlin types let two values of one kind widen, like an Int compared with a String. Their leaves
// would not match, so the program is refused while it is built.
internal fun Leaf.requireSameType(other: Leaf?) {
    val type = valueType.nonNullable
    val otherType = other?.valueType?.nonNullable

    require(otherType == null || type == otherType) {
        "$type cannot be combined with $otherType"
    }
}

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
