package shuttle.client.compiler.reference.number

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Conversion
import shuttle.client.compiler.operation.convert
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.compiler.reference.PrimitiveType.Companion.boolean
import shuttle.client.compiler.reference.PrimitiveType.Companion.double
import shuttle.client.compiler.reference.PrimitiveType.Companion.float
import shuttle.client.compiler.reference.PrimitiveType.Companion.int
import shuttle.client.compiler.reference.PrimitiveType.Companion.long
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.NumberReference
import shuttle.client.dsl.reference.number.NumberOperations

internal class NumberOperationsImpl<N: NumberReference<*, N>>(
    private val type: PrimitiveType<*, N>,
    override val operand: Operand
) : NumberOperations<N>,
    HasOperand {

    override fun Inc(): N = type(operate(Operation.Arithmetic.Inc))

    override fun Dec(): N = type(operate(Operation.Arithmetic.Dec))

    override fun UnaryMinus(): N = type(operate(Operation.Arithmetic.Neg))

    override fun Equals(other: NumberReference<*, *>) =
        boolean(operate(other, Operation.Comparison.Eq))

    override fun NotEquals(other: NumberReference<*, *>) =
        boolean(operate(other, Operation.Comparison.Neq))

    override fun LessThan(other: NumberReference<*, *>) =
        boolean(operate(other, Operation.Comparison.Lt))

    override fun LessThanOrEqual(other: NumberReference<*, *>) =
        boolean(operate(other, Operation.Comparison.Lte))

    override fun GreaterThan(other: NumberReference<*, *>) =
        boolean(operate(other, Operation.Comparison.Gt))

    override fun GreaterThanOrEqual(other: NumberReference<*, *>) =
        boolean(operate(other, Operation.Comparison.Gte))

    override fun ToInt(): IntReference =
        int(convert(Conversion.ToInt))

    override fun ToLong(): LongReference =
        long(convert(Conversion.ToLong))

    override fun ToFloat(): FloatReference =
        float(convert(Conversion.ToFloat))

    override fun ToDouble(): DoubleReference =
        double(convert(Conversion.ToDouble))
}