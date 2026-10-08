package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.Conversion
import shuttle.client.compiler.conversion.convert
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.primitive.number.NumberReferenceInternal.Companion.impl

internal class NumberReferenceBaseImpl(override val source: StackValueSource) :
    NumberReferenceBase,
    StackValueSource.Owner {

    override fun Equals(other: NumberReference<*>) =
        BooleanReference(operate(other.impl, Operation.Comparison.Eq))

    override fun NotEquals(other: NumberReference<*>) =
        BooleanReference(operate(other.impl, Operation.Comparison.Neq))

    override fun LessThan(other: NumberReference<*>) =
        BooleanReference(operate(other.impl, Operation.Comparison.Lt))

    override fun LessThanOrEqual(other: NumberReference<*>) =
        BooleanReference(operate(other.impl, Operation.Comparison.Lte))

    override fun GreaterThan(other: NumberReference<*>) =
        BooleanReference(operate(other.impl, Operation.Comparison.Gt))

    override fun GreaterThanOrEqual(other: NumberReference<*>) =
        BooleanReference(operate(other.impl, Operation.Comparison.Gte))

    override fun ToInt(): IntReference =
        IntReference(convert(Conversion.ToInt))

    override fun ToLong(): LongReference =
        LongReference(convert(Conversion.ToLong))

    override fun ToFloat(): FloatReference =
        FloatReference(convert(Conversion.ToFloat))

    override fun ToDouble(): DoubleReference =
        DoubleReference(convert(Conversion.ToDouble))
}