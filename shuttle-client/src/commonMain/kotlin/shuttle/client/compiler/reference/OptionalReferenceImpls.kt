package shuttle.client.compiler.reference

import shuttle.adapter.Twin
import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.literal.NullLiteralsImpl
import shuttle.client.compiler.reference.operand.GuardOperand
import shuttle.client.compiler.reference.operand.SelectOperand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.NON_NULL_MESSAGE
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.OptionalReferenceInternal
import shuttle.client.dsl.reference.ResourceReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.referenceToString
import shuttle.instruction.IsNotNullComparisonOperationInstruction
import shuttle.instruction.IsNullComparisonOperationInstruction
import shuttle.instruction.NullLiteralInstruction
import shuttle.instruction.StringConversionInstruction
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.value.ValueType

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

        return BuiltinType.String(SelectOperand(operand, text.operand, absent.operand))
    }

    override fun Equals(other: OptionalPrimitive<T>): BooleanReference =
        equalsOf(this, shaped(other))

    override fun NotEquals(other: OptionalPrimitive<T>): BooleanReference = Equals(other).Not()

    override fun OrElse(fallback: T): T = value.zipLeaves(fallback) { leaf, other ->
        SelectOperand(operand, leaf.operand, other!!.operand)
    }

    override fun OrElse(fallback: OptionalPrimitive<T>): OptionalReference<T> =
        zip(shaped(fallback)) { leaf, other ->
            SelectOperand(operand, leaf.operand, other!!.operand)
        }

    // Another optional of the same value: a bare value is present, Null is absent like this one.
    @Suppress("UNCHECKED_CAST")
    private fun shaped(other: OptionalPrimitive<T>): OptionalReferenceInternal<T> = when (other) {
        is NullLiterals -> mapLeaves { Null }
        else -> optionalOf(other.reference) as OptionalReferenceInternal<T>
    }

    // Each leaf checks the presence when it is read, like a builtin checks itself.
    override fun OrThrow(): T = value.mapLeaves { GuardOperand(operand, it.operand) }

    override fun <M> Map(transform: LiteralScope.(T) -> M): OptionalReference<M> =
        presentOf(operand, transform(LiteralScopeImpl, value))

    @Suppress("UNCHECKED_CAST")
    override fun zip(
        other: OptionalReferenceInternal<*>?,
        combine: (Leaf, Leaf?) -> Operand
    ): OptionalReferenceInternal<T> {
        val check = combine(Leaf(operand, valueType), other?.let { Leaf(it.operand, it.valueType) })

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
            else -> OptionalReferenceImpl(LiteralScopeImpl.Literal(true).operand, value, false)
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

    override fun Equals(other: OptionalPrimitive<P>): BooleanReference = optional.Equals(other)

    override fun NotEquals(other: OptionalPrimitive<P>): BooleanReference =
        optional.NotEquals(other)

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun IsNull(): BooleanReference = optional.IsNull()

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun IsNotNull(): BooleanReference = optional.IsNotNull()

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun OrElse(fallback: P): P = type(operand)

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun OrElse(fallback: OptionalPrimitive<P>): OptionalReference<P> = optional

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun OrThrow(): P = type(operand)

    @Deprecated(NON_NULL_MESSAGE, level = HIDDEN)
    override fun <M> Map(transform: LiteralScope.(P) -> M): OptionalReference<M> =
        optional.Map(transform)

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

// A non-null builtin used as an optional is its own check.
@Suppress("UNCHECKED_CAST")
internal fun <T> optionalOf(value: OptionalReference<T>): OptionalReferenceInternal<T> =
    when (value) {
        is OptionalReferenceInternal -> value
        is BuiltinReference<*> -> OptionalReferenceImpl.present(value as T)
    }

// The presence and the model of a nullable model or composite field, as exports read them.
// Null has neither, below an absent nullable model there is no field.
// A builtin is only the value of a defaulted nullable field, given so present.
internal fun presenceOf(value: OptionalPrimitive<*>?): OptionalReference<BooleanReference>? =
    when (value) {
        null -> null
        is NullLiterals -> NullLiteralsImpl.of(BuiltinType.Boolean)
        else -> OptionalReferenceImpl.of(BuiltinType.Boolean, presenceOperand(value))
    }

private fun presenceOperand(value: OptionalPrimitive<*>): Operand {
    val optional = optionalOf(value.reference)
    return if (optional.checksItself) LiteralScopeImpl.Literal(true).operand else optional.operand
}

internal fun modelOf(value: OptionalPrimitive<*>?): Any? = when (value) {
    null, is NullLiterals -> null
    else -> optionalOf(value.reference).value
}

// Every optional of a program is created by the client, as a reference, Null aside.
// A twin, a composite or a resource is its own optional, always present.
internal val OptionalPrimitive<*>.reference: OptionalReference<Any?>
    @Suppress("UNCHECKED_CAST")
    get() = when (this) {
        is Twin<*>, is CompositePrimitive<*, *>, is ResourceReference<*> ->
            OptionalReferenceImpl.present(this)

        else -> this as OptionalReference<Any?>
    }
