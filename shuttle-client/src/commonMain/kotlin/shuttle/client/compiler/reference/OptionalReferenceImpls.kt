package shuttle.client.compiler.reference

import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.literal.NullLiteralsImpl
import shuttle.client.compiler.reference.operand.GuardOperand
import shuttle.client.compiler.reference.operand.SelectOperand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.literal.NullLiterals
import shuttle.internal.instruction.IsNotNullComparisonOperationInstruction
import shuttle.internal.instruction.IsNullComparisonOperationInstruction
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.internal.instruction.StringConversionInstruction
import shuttle.internal.value.ValueType
import shuttle.reference.OptionalReference
import shuttle.reference.BuiltinReference
import shuttle.reference.BooleanReference
import shuttle.reference.StringReference

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

// A nullable value: its check, null when the value is absent, and the value read when present.
// A builtin is its own check. Any other kind has a presence, true or null, before its leaves.
// An absent value has a shape too, with every leaf null.
internal class OptionalReferenceImpl<T> private constructor(
    override val operand: Operand,
    override val value: T,
    override val checksItself: Boolean
) : OptionalReferenceInternal<T> {

    override val valueType: ValueType<*>
        get() = ValueType.nullable(checkType)

    private val checkType: ValueType.Builtin<*>
        get() = when (val builtin = value) {
            is BuiltinReferenceInternal<*> if checksItself -> builtin.type.valueType
            else -> BuiltinType.Boolean.valueType
        }

    // Only the check changes. A builtin reads its value from it.
    override fun withOperand(operand: Operand): OptionalReference<T> {
        val read = if (checksItself) value.mapLeaves { operand } else value
        return OptionalReferenceImpl(operand, read, checksItself)
    }

    override fun IsNull(): BooleanReference =
        BuiltinType.Boolean(operation(IsNullComparisonOperationInstruction))

    override fun IsNotNull(): BooleanReference =
        BuiltinType.Boolean(operation(IsNotNullComparisonOperationInstruction))

    override fun ToString(): StringReference {
        if (checksItself) {
            return BuiltinType.String(operation(StringConversionInstruction))
        }

        val text = textOf(value)
        val absent = LiteralScopeImpl.Literal("null")

        return BuiltinType.String(SelectOperand(operand, text.impl.operand, absent.impl.operand))
    }

    override fun Equals(other: OptionalReference<T>): BooleanReference =
        equalsOf(this, shaped(other))

    override fun NotEquals(other: OptionalReference<T>): BooleanReference =
        Equals(other).impl.Not()

    override fun OrElse(fallback: T): T = value.zipLeaves(fallback) { leaf, other ->
        SelectOperand(operand, leaf.operand, other!!.operand)
    }

    override fun OrElse(fallback: OptionalReference<T>): OptionalReference<T> =
        zip(shaped(fallback)) { leaf, other ->
            SelectOperand(operand, leaf.operand, other!!.operand)
        }

    // Another optional of the same value: a bare value is present, Null is absent like this one.
    private fun shaped(other: OptionalReference<T>): OptionalReferenceInternal<T> = when (other) {
        is NullLiterals -> mapLeaves { Null }
        else -> optionalOf(other)
    }

    // Each leaf checks the presence when it is read, like a builtin checks itself.
    override fun OrThrow(): T = value.mapLeaves { GuardOperand(operand, it.operand) }

    override fun <M> Let(transform: LiteralScope.(T) -> M): OptionalReference<M> =
        presentOf(operand, transform(LiteralScopeImpl, value))

    @Suppress("UNCHECKED_CAST")
    override fun zip(
        other: OptionalReferenceInternal<*>?,
        combine: (Leaf, Leaf?) -> Operand
    ): OptionalReferenceInternal<T> {
        val leaf = Leaf(operand, valueType)
        val otherLeaf = other?.let { Leaf(it.operand, it.valueType) }

        leaf.requireSameType(otherLeaf)

        val check = combine(leaf, otherLeaf)

        if (checksItself) {
            return OptionalReferenceImpl(check, value.mapLeaves { check }, checksItself = true)
        }

        val zipped = value.zipLeaves(other?.value as T?, combine)
        return OptionalReferenceImpl(check, zipped, checksItself = false)
    }

    override fun toString(): String = referenceToString()

    companion object {

        // A builtin, checked by itself.
        fun <P : BuiltinReference<P>> of(type: BuiltinType<*, P>, operand: Operand) =
            OptionalReferenceImpl(operand, type(operand), checksItself = true)

        // A present value. A builtin checks itself, any other value gets a true presence.
        fun <T> present(value: T): OptionalReferenceImpl<T> = when (value) {
            is BuiltinReferenceInternal<*> -> OptionalReferenceImpl(value.operand, value, true)
            else -> OptionalReferenceImpl(LiteralScopeImpl.Literal(true).impl.operand, value, false)
        }

        // A value of another kind than a builtin, behind its presence.
        fun <T> presence(presence: Operand, value: T) =
            OptionalReferenceImpl(presence, value, checksItself = false)
    }
}

///////////////////////////////////////////////////////////////////////////
// Builtin
///////////////////////////////////////////////////////////////////////////

// A non-null builtin, an optional of itself whose check is its value.
internal class BuiltinReferenceImpl<P : BuiltinReference<P>>(
    override val type: BuiltinType<*, P>,
    override val operand: Operand
) : BuiltinReferenceInternal<P> {

    override val valueType: ValueType<*>
        get() = type.valueType

    private val optional: OptionalReferenceImpl<P>
        get() = OptionalReferenceImpl.of(type, operand)

    override fun withOperand(operand: Operand): P = type(operand)

    override fun ToString(): StringReference = optional.ToString()

    override fun Equals(other: OptionalReference<P>): BooleanReference = optional.Equals(other)

    override fun NotEquals(other: OptionalReference<P>): BooleanReference =
        optional.NotEquals(other)

    override fun IsNull(): BooleanReference = optional.IsNull()

    override fun IsNotNull(): BooleanReference = optional.IsNotNull()

    override fun OrElse(fallback: P): P = type(operand)

    override fun OrElse(fallback: OptionalReference<P>): OptionalReference<P> = optional

    override fun OrThrow(): P = type(operand)

    override fun <M> Let(transform: LiteralScope.(P) -> M): OptionalReference<M> =
        optional.Let(transform)

    override fun toString(): String = referenceToString()
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

private val Null: Operand = NullLiteralInstruction.toOperand()

// The value when the check is present, null otherwise.
internal fun <M> presentOf(check: Operand, value: M): OptionalReference<M> =
    OptionalReferenceImpl.present(value).zip(null) { leaf, _ ->
        SelectOperand(check, leaf.operand, Null)
    }

// Every optional of a program is created by the client, Null aside. Any other value is its own
// optional, always present: a builtin, a twin, a composite or a resource.
@Suppress("UNCHECKED_CAST")
internal fun <T> optionalOf(value: OptionalReference<T>): OptionalReferenceInternal<T> =
    when (value) {
        is OptionalReferenceInternal<*> -> value as OptionalReferenceInternal<T>
        is NullLiterals -> error("Null has no shape of its own")
        else -> OptionalReferenceImpl.present(value as T)
    }

// The operations of any optional. A builtin has its own, which read it as present.
@Suppress("UNCHECKED_CAST")
internal val <T> OptionalReference<T>.optional: OptionalOperationsInternal<T>
    get() = when (this) {
        is BuiltinReferenceInternal<*> -> this as OptionalOperationsInternal<T>
        else -> optionalOf(this)
    }

// The presence and the model of a nullable model or composite field, as exports read them.
// Null has neither, below an absent nullable model there is no field.
// A builtin is present even when null when the adapter of its field describes an optional, as the
// value given to a defaulted nullable field. In a field typed by a nullable type parameter, it is
// present when not null.
internal fun presenceOf(
    value: OptionalReference<*>?,
    adapter: Any
): OptionalReference<BooleanReference>? = when (value) {
    null -> null
    is NullLiterals -> NullLiteralsImpl.of(BuiltinType.Boolean)

    else -> OptionalReferenceImpl.of(
        type = BuiltinType.Boolean,
        operand = presenceOperand(value) { describesOptional(adapter) }
    )
}

private inline fun presenceOperand(value: OptionalReference<*>, given: () -> Boolean): Operand {
    val optional = optionalOf(value)
    val present = LiteralScopeImpl.Literal(true).impl.operand

    return when {
        !optional.checksItself -> optional.operand
        given() -> present
        else -> SelectOperand(optional.operand, present, Null)
    }
}

// The value of a field typed by a nullable type parameter, behind its own presence whatever the
// argument. An optional checking itself, like a nullable builtin, gets the presence of its value,
// any other already has one. An untyped Null has no shape to take.
internal fun nullableArgument(value: OptionalReference<*>): OptionalReferenceInternal<*> {
    check(value !is NullLiterals) {
        "A field typed by a nullable type parameter takes a typed Null, like Null(Int)"
    }

    val optional = optionalOf(value)

    if (!optional.checksItself) {
        return optional
    }

    return OptionalReferenceImpl.presence(presenceOperand(optional) { false }, optional.value)
}

internal fun modelOf(value: OptionalReference<*>?): Any? = when (value) {
    null, is NullLiterals -> null
    else -> optionalOf(value).value
}
