/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.reference

import remex.adapter.Adapter
import remex.adapter.BuiltinAdapter
import remex.adapter.DefaultedAdapter
import remex.adapter.FieldScope
import remex.adapter.NullableBuiltinAdapter
import remex.adapter.NullableSealedAdapter
import remex.adapter.OptionalAdapter
import remex.adapter.SealedAdapter
import remex.adapter.SealedTwin
import remex.adapter.Twin
import remex.adapter.TwinDescriptor
import remex.client.adapter.Shape
import remex.client.compiler.block.HasOperand
import remex.client.compiler.block.InstructionOperand.Companion.toOperand
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.Literals
import remex.client.compiler.literal.NullLiteralsImpl
import remex.client.compiler.range.RangeInternal
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.NullSource
import remex.client.compiler.reference.operand.operation
import remex.client.dsl.Expression
import remex.client.dsl.literal.NullLiterals
import remex.internal.instruction.EqComparisonOperationInstruction
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.value.ValueType
import remex.reference.BooleanReference
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference
import remex.reference.HandleReference
import remex.reference.OptionalReference
import remex.reference.ResourceReference
import remex.reference.SealedReference
import remex.reference.StringReference

// A program value as leaves. A builtin is one leaf. A nullable value of another kind is its
// presence, then the leaves of its value. A composite has the leaves of its transfer, a twin
// those of its fields in order, a pair, a triple or a map entry those of its parts in order, and
// a range those of its bounds.

internal class Leaf(override val operand: Operand, val valueType: ValueType<*>) : HasOperand

internal fun leavesOf(value: Any?): List<Leaf> = buildList {
    val _ = value.mapLeaves { it.also(::add).operand }
}

/**
 * The same value, each leaf read through the operand the transform gives.
 */
internal fun <T> T.mapLeaves(transform: (Leaf) -> Operand): T =
    zipLeaves(null) { leaf, _ ->
        transform(leaf)
    }

/**
 * The same value, each leaf combined with the leaf of the other value at the same place.
 */
@Suppress("UNCHECKED_CAST")
internal fun <T> T.zipLeaves(other: T?, combine: (Leaf, Leaf?) -> Operand): T =
    zip(this, other, combine) as T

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

            value.walk(ZipScope(other?.let(::fieldsOf)?.iterator(), combine))
        }

        is RangeInternal -> {
            require(other == null || other::class == value::class) {
                "Two ranges of different kinds cannot be combined"
            }

            value.zip(other as RangeInternal?, combine)
        }

        is NullLiterals -> error(SHAPELESS_NULL)
        is Expression<*> -> error(EXPRESSION_AS_VALUE)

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

/**
 * Like Kotlin's toString. A twin reads like a data class, Range(start=1, end=null).
 * Resources and streams stay on the server, so only their kind is written.
 * A twin, a composite or a resource is its own optional, so it is read before optionals.
 */
internal fun textOf(value: Any?): StringReference = when (value) {
    is ResourceReference<*> -> Literals.Literal("Resource")
    is HandleReference<*> -> Literals.Literal("Handle")
    is FlowReference<*> -> Literals.Literal("Flow")
    is FlowCollectorReference<*> -> Literals.Literal("FlowCollector")
    is CollectionReferenceImpl<*> -> value.text()
    is Map.Entry<*, *> -> textOf(value.key).impl.Plus("=").impl.Plus(textOf(value.value))
    is PairReferenceImpl<*, *> -> textOfParts(value.first, value.second)
    is TripleReferenceImpl<*, *, *> -> textOfParts(value.first, value.second, value.third)
    is CompositeReferenceImpl<*, *> -> value.ToString()
    is SealedReferenceImpl<*> -> value.text()
    is Twin<*> -> TextScope().apply { val _ = value.walk<Any?>(this) }.text
    is NullLiterals -> NullLiteralsImpl.ToString()
    is OptionalReference<*> -> value.optional.ToString()
    Unit -> Literals.Literal("kotlin.Unit")
    else -> error("$value has no text")
}

// Like Kotlin's Pair and Triple: (a, b).
private fun textOfParts(vararg parts: Any?): StringReference {
    val joined = parts.map(::textOf).reduce { text, part ->
        text.impl.Plus(", ").impl.Plus(part)
    }

    return Literals.Literal("(").impl.Plus(joined).impl.Plus(")")
}

/**
 * Equal when every leaf is. Two absent values are equal, their leaves are all null.
 */
internal fun equalsOf(value: Any?, other: Any?): BooleanReference {
    val pairs = mutableListOf<Pair<Leaf, Leaf?>>()

    val _ = value.zipLeaves(other) { leaf, otherLeaf ->
        pairs += leaf to otherLeaf
        leaf.operand
    }

    val equalities = pairs.map { [leaf, otherLeaf] ->
        val right = otherLeaf ?: Leaf(Null, leaf.valueType)
        BuiltinType.Boolean(leaf.operation(right.operand, EqComparisonOperationInstruction))
    }

    return equalities.reduceOrNull { all, next ->
        all.impl.And(next)
    } ?: Literals.Literal(true)
}

///////////////////////////////////////////////////////////////////////////
// Scopes
///////////////////////////////////////////////////////////////////////////

private class ZipScope(
    private val others: Iterator<Any?>?,
    private val combine: (Leaf, Leaf?) -> Operand
) : FieldScope {

    override fun model(name: String) = Unit

    @Suppress("UNCHECKED_CAST")
    override fun <R> field(name: String, value: R?, adapter: Adapter<*, R>): R =
        zip(value.typedBy(adapter), others?.next(), combine) as R
}

// The fields of the other side of a zip, each laid out like its type.
private class OtherFields(private val fields: MutableList<Any?>) : FieldScope {

    override fun model(name: String) = Unit

    override fun <R> field(name: String, value: R?, adapter: Adapter<*, R>): R =
        value!!.also { fields += it.typedBy(adapter) }
}

private class TextScope : FieldScope {

    private var model = ""
    private val fields = mutableListOf<StringReference>()

    val text: StringReference
        get() {
            // An object has no fields, and reads by its name alone like a Kotlin data object.
            if (fields.isEmpty()) {
                return Literals.Literal(model)
            }

            val start = Literals.Literal("$model(")

            val joined = fields.foldIndexed(start) { index, text, field ->
                if (index == 0) text.impl.Plus(field) else text.impl.Plus(", ").impl.Plus(field)
            }

            return joined.impl.Plus(")")
        }

    override fun model(name: String) {
        model = name
    }

    // A case reads as its own twin, a sealed value as the text of its case.
    override fun <R> field(name: String, value: R?, adapter: Adapter<*, R>): R = value!!.also {
        val read = if (it is SealedTwin<*, *>) it else it.typedBy(adapter)
        fields += Literals.Literal("$name=").impl.Plus(textOf(read))
    }
}

// Shapes the optional fields of a twin that a program builds. Any other field has its shape, a
// sealed one included, which is read as given until it is laid out.
private object ShapingScope : FieldScope {

    override fun model(name: String) = Unit

    @Suppress("UNCHECKED_CAST")
    override fun <R> field(name: String, value: R?, adapter: Adapter<*, R>): R = when (adapter) {
        is DefaultedAdapter<*, *> -> value!!.typedBy(adapter)

        is OptionalAdapter<*, *>, is NullableBuiltinAdapter<*, *> -> {
            optionalOf((value as OptionalReference<*>).typedBy(adapter)) as R
        }

        else -> value!!
    }
}

/**
 * The twin with each nullable field typed like its field, so that Null has a shape.
 */
internal fun <R : Twin<R>> R.shapedFields(): R = walk(ShapingScope)

// Gives the fields of the twin to the scope, through what describes it.
@Suppress("UNCHECKED_CAST")
private fun <T> Twin<*>.walk(scope: FieldScope): T =
    (descriptor() as TwinDescriptor<Any?>).fields(scope, this) as T

///////////////////////////////////////////////////////////////////////////
// Absent values
///////////////////////////////////////////////////////////////////////////

/**
 * The value as one of the type that the [adapter] adapts. Null takes the shape of the type. The
 * twin of a case is a sealed value where the type is sealed. A value that is not null is present
 * where the type is nullable, a sealed one behind a presence in its one leaf.
 */
@Suppress("UNCHECKED_CAST")
internal fun <T> T.typedBy(adapter: Adapter<*, *>): T = when {
    adapter is NullableSealedAdapter<*> || adapter is SealedAdapter<*> -> {
        (this as SealedReference<*>).sealed() as T
    }

    adapter is DefaultedAdapter<*, *> -> given(this as OptionalReference<*>, adapter.adapter) as T
    this is NullLiterals -> absent(adapter)
    adapter is OptionalAdapter<*, *> -> optionalOf(this as OptionalReference<*>).flattened() as T
    else -> this
}

// A presence, then the optional value, shaped by the adapter of what the field holds.
// A value that is its own check has no presence yet. A given Null has no shape. A field left out
// is absent, its value too.
@Suppress("UNCHECKED_CAST")
private fun given(
    value: OptionalReference<*>,
    adapter: Adapter<*, *>
): OptionalReferenceInternal<*> {
    if (value is NullLiterals) {
        return OptionalReferenceImpl.presence(Null, absentOf(adapter))
    }

    val optional = optionalOf(value)

    if (optional.checksItself) {
        return OptionalReferenceImpl.presence(Literals.Literal(true).impl.operand, optional)
    }

    val shaped = when (val inner = optional.value) {
        is NullLiterals -> absentOf(adapter)
        else -> optionalOf(inner as OptionalReference<*>)
    }

    return OptionalReferenceImpl.presence(optional.operand, shaped)
}

/**
 * An absent value with the shape the adapter describes, every leaf null.
 * A nullable builtin adapter describes the optional itself, any other adapter its value. A sealed
 * value is its own check.
 */
internal fun absentOf(adapter: Adapter<*, *>): OptionalReferenceInternal<*> =
    when (val value = absent<Any?>(adapter)) {
        is OptionalReferenceInternal<*> -> value
        is SealedReferenceImpl<*> -> OptionalReferenceImpl.present(value)
        else -> OptionalReferenceImpl.presence(Null, value)
    }

/**
 * An absent value of a nullable type argument, laid out like Kotlin types it by the [adapter] of
 * the argument: one null leaf for a builtin, the absent value of a sealed or nullable argument, the
 * presence then null leaves for any other.
 */
internal fun absentArgument(adapter: Adapter<*, *>): OptionalReferenceInternal<*> =
    when (adapter) {
        is BuiltinAdapter<*, *> -> absentOf(adapter.nullable)
        is SealedAdapter<*> -> absentOf(NullableSealedAdapter(adapter))
        else -> absentOf(adapter)
    }

/**
 * A value laid out like [shape] with every leaf null: the null of a nullable shape, laid out like
 * Kotlin types it, or the elements of a collection that has none.
 */
internal fun absentOf(shape: Shape): Any? = when (shape) {
    is Shape.Value -> absentValue(shape.adapter)

    is Shape.Nullable -> when (val value = shape.value) {
        is Shape.Value -> when (val adapter = value.adapter) {
            is Adapter<*, *> -> absentArgument(adapter)
            else -> OptionalReferenceImpl.presence(Null, absentValue(adapter))
        }

        else -> OptionalReferenceImpl.presence(Null, absentOf(value))
    }

    is Shape.Elements -> absentElements(shape.kind, absentOf(shape.element))

    is Shape.Entries -> {
        val key = absentOf(shape.key)
        val value = absentOf(shape.value)
        val keys = { element: ElementHandle -> key.readFrom(element) }

        val values = { element: ElementHandle, first: Int ->
            value.readFrom(element, first)
        }

        if (shape.mutable) {
            MutableMapReferenceImpl(Null, keys, values)
        } else {
            MapReferenceImpl(Null, keys, values)
        }
    }

    is Shape.Parts -> {
        val parts = shape.parts.map(::absentOf)

        if (parts.size == 2) {
            PairReferenceImpl(parts[0], parts[1])
        } else {
            TripleReferenceImpl(parts[0], parts[1], parts[2])
        }
    }

    Shape.Job -> JobReferenceImpl(Null)
    Shape.Mutex -> MutexReferenceImpl(Null)

    // The deferred only tells how its value is laid out, which its task gives when awaited.
    is Shape.Deferred -> DeferredReferenceImpl(Null, absentOf(shape.result))

    Shape.Opaque -> error("A value of no known type has no null leaves")
}

// The absent value of what a shape names: an adapter, or what describes the twin of an abstract
// fault, which has no adapter since it never crosses.
private fun absentValue(described: Any): Any? = when (described) {
    is Adapter<*, *> -> absent(described)
    else -> ReferenceBuilder(NullSource).twin(described as TwinDescriptor<*>)
}

// A collection or a flow of the kind with a null handle, whose elements read like the element.
private fun absentElements(kind: Shape.Elements.Kind, element: Any?): Any {
    val read = { handle: ElementHandle -> element.readFrom(handle) }

    return when (kind) {
        Shape.Elements.Kind.Collection -> CollectionViewImpl(Null, read)
        Shape.Elements.Kind.MutableCollection -> MutableCollectionViewImpl(Null, read)
        Shape.Elements.Kind.List -> ListReferenceImpl(Null, read)
        Shape.Elements.Kind.MutableList -> MutableListReferenceImpl(Null, read)
        Shape.Elements.Kind.Set -> SetReferenceImpl(Null, read)
        Shape.Elements.Kind.MutableSet -> MutableSetReferenceImpl(Null, read)
        Shape.Elements.Kind.Array -> ArrayReferenceImpl(Null, read)
        Shape.Elements.Kind.Flow -> FlowReferenceImpl(Null, read)
    }
}

///////////////////////////////////////////////////////////////////////////
// Shapes
///////////////////////////////////////////////////////////////////////////

/**
 * The shape that values stored in the same leaves share, like the branches of an `if` or the
 * elements of a list: that of the first value but Null. When one may be null, the shape is
 * nullable like the Kotlin type, so a value of another kind than a builtin takes a presence. A
 * sealed value is one leaf. None when every value is Null, which has no shape.
 */
internal fun shapeOf(values: List<Any?>): Any? {
    val first = values.firstOrNull { it !is NullLiterals } ?: return null

    val nullable = values.any { value ->
        value is NullLiterals || value is OptionalReferenceInternal<*> ||
            value is SealedReferenceImpl<*> && value.nullable
    }

    return when {
        first is SealedReference<*> -> first.sealed().let { sealed ->
            SealedReferenceImpl<Any?>(sealed.operand, nullable || sealed.nullable, sealed.type)
        }

        nullable && first !is OptionalReferenceInternal<*> -> OptionalReferenceImpl.present(first)
        else -> first
    }
}

/**
 * The value stored where a value of [shape] is, like a Kotlin value assigned to a variable of a
 * nullable type: Null is absent with every leaf null, and a value that is not null takes the
 * presence of the shape. The twin of a case is a sealed value where the shape is one, and a
 * sealed value is the twin of its case where the shape is that twin.
 */
@Suppress("UNCHECKED_CAST")
internal fun <T> T.inShapeOf(shape: Any?): T = when (shape) {
    null -> this

    is OptionalReferenceInternal<*> -> {
        val optional = shape as OptionalReferenceInternal<Any?>
        optional.shaped(this as OptionalReference<Any?>) as T
    }

    is SealedReferenceImpl<*> -> (this as SealedReference<*>).sealed() as T
    is SealedTwin<*, *> if this is SealedReferenceImpl<*> -> asCase(shape.caseType()) as T
    else -> if (this is NullLiterals) shape.mapLeaves { Null } as T else this
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

private val Null: Operand = NullLiteralInstruction.toOperand()

/**
 * Kotlin types let two values of one kind widen, like an Int compared with a String. Their leaves
 * would not match, so the program is refused while it is built.
 */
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

// The fields of the twin in order, each laid out like its type.
private fun fieldsOf(twin: Any): List<Any?> = buildList {
    val _ = (twin as Twin<*>).walk<Any?>(OtherFields(this))
}

// A bare Null where no field gives it a shape, like the value of Async { Null }.
private const val EXPRESSION_AS_VALUE = "An If, a When, a Try or a WithLock is no value on its " +
        "own. Hold it with by, as in val size by If(...) { ... }.Else { ... }, and use the val."

private const val SHAPELESS_NULL = "Null has no shape here, no field gives it one. " +
        "Use a typed null, like Null(Int) or Null(Span)."
