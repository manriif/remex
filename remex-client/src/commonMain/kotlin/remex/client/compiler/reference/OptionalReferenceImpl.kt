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

import remex.adapter.SealedTwin
import remex.client.compiler.block.InstructionOperand.Companion.toOperand
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.Literals
import remex.client.compiler.literal.NullLiteralsImpl
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.GuardOperand
import remex.client.compiler.reference.operand.SelectOperand
import remex.client.compiler.reference.operand.operation
import remex.client.dsl.literal.NullLiterals
import remex.client.field.orNullable
import remex.internal.instruction.IsNotNullComparisonOperationInstruction
import remex.internal.instruction.IsNullComparisonOperationInstruction
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.instruction.StringConversionInstruction
import remex.internal.value.ValueType
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.OptionalReference
import remex.reference.SealedReference
import remex.reference.StringReference

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

/**
 * A nullable value: its check, null when the value is absent, and the value read when present.
 * A value that takes the null itself is its own check, like Kotlin types it: a builtin or a sealed
 * value in its one leaf, and an optional in its own check, so an optional of an optional is laid
 * out like the inner one. Any other kind has a presence, true or null, before its leaves.
 * An absent value has a shape too, with every leaf null.
 */
internal class OptionalReferenceImpl<T> private constructor(
    override val operand: Operand,
    override val value: T,
    override val checksItself: Boolean
) : OptionalReferenceInternal<T> {

    override val valueType: ValueType<*>
        get() = when (val checked = value) {
            is OptionalReferenceInternal<*> if checksItself -> checked.valueType
            is BuiltinReferenceInternal<*> if checksItself -> checked.type.valueType.orNullable()
            is SealedReference<*> if checksItself -> ValueType.OfSealed.orNullable()
            else -> BuiltinType.Boolean.valueType.orNullable()
        }

    // Only the check changes. A value that is its own check reads it from there.
    override fun withOperand(operand: Operand): OptionalReference<T> {
        val read = if (checksItself) value.checkedBy(operand) else value
        return OptionalReferenceImpl(operand, read, checksItself)
    }

    override fun IsNull(): BooleanReference =
        BuiltinType.Boolean(operation(IsNullComparisonOperationInstruction))

    override fun IsNotNull(): BooleanReference =
        BuiltinType.Boolean(operation(IsNotNullComparisonOperationInstruction))

    override fun ToString(): StringReference {
        if (checksItself && value is BuiltinReferenceInternal<*>) {
            return BuiltinType.String(operation(StringConversionInstruction))
        }

        // A sealed value or an optional writes its own null, a case from its sealed value.
        if (checksItself) {
            val case = value as? SealedTwin<*, *>
            return case?.let { SealedReferenceImpl<Any?>(operand, true, it.caseType()).text() }
                ?: textOf(value)
        }

        val text = textOf(value)
        val absent = Literals.Literal("null")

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

    // Each leaf checks the presence when it is read, like a builtin checks itself.
    override fun OrThrow(): T = value.mapLeaves { GuardOperand(operand, it.operand) }

    @Suppress("UNCHECKED_CAST")
    override fun zip(
        other: OptionalReferenceInternal<*>?,
        combine: (Leaf, Leaf?) -> Operand
    ): OptionalReferenceInternal<T> {
        // An optional of an optional has the leaves of the inner one. The other value may be bare,
        // like a builtin given where an optional is.
        val inner = value as? OptionalReferenceInternal<*>

        if (checksItself && inner != null) {
            val otherInner = (other?.value as OptionalReference<*>?)?.let(::optionalOf)
            val zipped = inner.zip(otherInner, combine)

            return OptionalReferenceImpl(zipped.operand, zipped as T, checksItself = true)
        }

        val leaf = Leaf(operand, valueType)
        val otherLeaf = other?.let { Leaf(it.operand, it.valueType) }

        leaf.requireSameType(otherLeaf)

        val check = combine(leaf, otherLeaf)

        if (checksItself) {
            return OptionalReferenceImpl(check, value.checkedBy(check), checksItself = true)
        }

        val zipped = value.zipLeaves(other?.value as T?, combine)
        return OptionalReferenceImpl(check, zipped, checksItself = false)
    }

    companion object {

        /**
         * A builtin, checked by itself.
         */
        fun <P : BuiltinReference<P>> of(type: BuiltinType<*, P>, operand: Operand) =
            OptionalReferenceImpl(operand, type(operand), checksItself = true)

        /**
         * A present value. A builtin, a sealed value or an optional checks itself, any other
         * value gets a true presence.
         */
        fun <T> present(value: T): OptionalReferenceImpl<T> = when (value) {
            is BuiltinReferenceInternal<*> -> OptionalReferenceImpl(value.operand, value, true)
            is SealedReferenceImpl<*> -> OptionalReferenceImpl(value.operand, value, true)
            is OptionalReferenceInternal<*> -> OptionalReferenceImpl(value.operand, value, true)

            is SealedTwin<*, *> -> {
                val check = value.sealedOperand
                OptionalReferenceImpl(check, value.checkedBy(check), true)
            }

            else -> OptionalReferenceImpl(Literals.Literal(true).impl.operand, value, false)
        }

        /**
         * A value of another kind than a builtin, behind its presence.
         */
        fun <T> presence(presence: Operand, value: T) =
            OptionalReferenceImpl(presence, value, checksItself = false)
    }
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

private val Null: Operand = NullLiteralInstruction.toOperand()

// The value read from the check: the one leaf of a builtin or a sealed value, the check of an
// optional. A case reads its fields from its sealed value.
@Suppress("UNCHECKED_CAST")
private fun <T> T.checkedBy(check: Operand): T = when (this) {
    is OptionalReferenceInternal<*> -> withOperand(check) as T

    is SealedTwin<*, *> -> {
        val adapter = caseType().cases.single().adapter
        twinOf(adapter, ElementHandle(check::emit)) as T
    }

    else -> mapLeaves { check }
}

/**
 * The optional laid out like Kotlin types it: a sealed value behind its presence, like a case read
 * with `AsOrNull`, becomes its one leaf, null when absent.
 */
internal fun OptionalReferenceInternal<*>.flattened(): OptionalReferenceInternal<*> {
    val sealed = value as? SealedReference<*>

    if (checksItself || sealed == null) {
        return this
    }

    val leaf = SelectOperand(operand, sealed.sealedOperand, Null)
    val type = sealed.sealed().type

    return OptionalReferenceImpl.present(SealedReferenceImpl<Any?>(leaf, true, type))
}

/**
 * [other] as an optional of the same value as this one: a bare value is present, and `Null` is
 * absent like this one.
 */
internal fun <T> OptionalReferenceInternal<T>.shaped(
    other: OptionalReference<T>
): OptionalReferenceInternal<T> = when (other) {
    is NullLiterals -> mapLeaves { Null }
    else -> optionalOf(other)
}

/**
 * The value when the check is present, null otherwise.
 */
internal fun <M> presentOf(check: Operand, value: M): OptionalReference<M> =
    OptionalReferenceImpl.present(value).zip(null) { leaf, _ ->
        SelectOperand(check, leaf.operand, Null)
    }

/**
 * The value read from a handle, null when the handle is. A null handle reads null leaves, so only
 * the presence of a value other than a builtin checks it.
 */
internal fun <M> readOrNull(handle: Operand, value: M): OptionalReference<M> {
    val present = OptionalReferenceImpl.present(value)

    return if (present.checksItself) {
        present
    } else {
        OptionalReferenceImpl.presence(SelectOperand(handle, present.operand, Null), value)
    }
}

/**
 * Every optional of a program is created by the client, Null aside. Any other value is its own
 * optional, always present: a builtin, a twin, a composite or a resource.
 */
@Suppress("UNCHECKED_CAST")
internal fun <T> optionalOf(value: OptionalReference<T>): OptionalReferenceInternal<T> =
    when (value) {
        is OptionalReferenceInternal<*> -> value as OptionalReferenceInternal<T>
        is NullLiterals -> error("Null has no shape of its own")
        else -> OptionalReferenceImpl.present(value as T)
    }

/**
 * The operations of any optional. A builtin has its own, which read it as present, and so does
 * Null, which reads as absent.
 */
@Suppress("UNCHECKED_CAST")
internal val <T> OptionalReference<T>.optional: OptionalOperationsInternal<T>
    get() = when (this) {
        is BuiltinReferenceInternal<*> -> this as OptionalOperationsInternal<T>
        is NullLiterals -> NullLiteralsImpl as OptionalOperationsInternal<T>
        else -> optionalOf(this)
    }
