package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.PrimitiveType.Companion.boolean
import shuttle.client.compiler.reference.PrimitiveType.Companion.int
import shuttle.client.compiler.reference.PrimitiveType.Companion.string
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.dsl.reference.StringReference

internal class StringReferenceImpl(operand: Operand) :
    StringReference(),
    PrimitiveReferenceInternal<StringReference> by PrimitiveReferenceImpl(string, operand) {

    override val Length: IntReference
        get() = int(operation(Operation.Size))

    override fun IsEmpty(): BooleanReference =
        Length.Equals(LiteralScopeImpl.Literal(0))

    override fun IsNotEmpty(): BooleanReference =
        Length.NotEquals(LiteralScopeImpl.Literal(0))

    override fun Contains(other: StringReference, ignoreCase: Boolean): BooleanReference =
        boolean(operation(other, Operation.Text.Contains(ignoreCase)))

    override fun Contains(other: String, ignoreCase: Boolean): BooleanReference =
        Contains(LiteralScopeImpl.Literal(other), ignoreCase)

    override fun StartsWith(other: StringReference, ignoreCase: Boolean): BooleanReference =
        boolean(operation(other, Operation.Text.StartsWith(ignoreCase)))

    override fun StartsWith(other: String, ignoreCase: Boolean): BooleanReference =
        StartsWith(LiteralScopeImpl.Literal(other), ignoreCase)

    override fun EndsWith(other: StringReference, ignoreCase: Boolean): BooleanReference =
        boolean(operation(other, Operation.Text.EndsWith(ignoreCase)))

    override fun EndsWith(other: String, ignoreCase: Boolean): BooleanReference =
        EndsWith(LiteralScopeImpl.Literal(other), ignoreCase)

    override fun LessThan(other: StringReference): BooleanReference =
        boolean(operation(other, Operation.Comparison.Lt))

    override fun LessThanOrEqual(other: StringReference): BooleanReference =
        boolean(operation(other, Operation.Comparison.Lte))

    override fun GreaterThan(other: StringReference): BooleanReference =
        boolean(operation(other, Operation.Comparison.Gt))

    override fun GreaterThanOrEqual(other: StringReference): BooleanReference =
        boolean(operation(other, Operation.Comparison.Gte))

    override fun Plus(other: OptionalReference<*>): StringReference =
        string(operation(other.referenceImpl, Operation.Arithmetic.Add))

    override fun Plus(other: String): StringReference =
        Plus(LiteralScopeImpl.Literal(other))
}