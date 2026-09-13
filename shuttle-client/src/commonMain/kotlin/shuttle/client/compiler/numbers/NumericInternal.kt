package shuttle.client.compiler.numbers

import shuttle.client.compiler.evaluation.TwoPopComparisonEvaluation
import shuttle.client.compiler.numbers.NumericInternal.Companion.impl
import shuttle.client.compiler.block.StackValue
import shuttle.client.compiler.operations.Operation

internal sealed interface NumericInternal<N : Numeric<N>> : Numeric<N>, StackValue {

    companion object {

        val <N : Numeric<N>> Numeric<N>.impl: NumericInternal<N>
            get() = when (this) {
                is NumericInternal -> this
            }
    }
}

internal abstract class NumericInternalImpl<N : Numeric<N>>(stackValue: StackValue) :
    NumericInternal<N>,
    StackValue by stackValue {

    ///////////////////////////////////////////////////////////////////////////
    // Resolutions
    ///////////////////////////////////////////////////////////////////////////

    protected fun value(operation: Operation) =
        SelfNumericOperationValue(this, operation)

    protected fun value(other: Numeric<*>, operation: Operation) =
        TwoPopNumericOperationValue(this, other.impl, operation)

    protected fun value(conversion: NumberConversion) =
        ConversionNumericOperationValue(this, conversion)

    ///////////////////////////////////////////////////////////////////////////
    // Comparisons
    ///////////////////////////////////////////////////////////////////////////

    override fun Equals(other: Numeric<*>) = TwoPopComparisonEvaluation(this, other.impl, Eq)

    override fun NotEquals(other: Numeric<*>) = TwoPopComparisonEvaluation(this, other.impl, Neq)

    override fun GreaterThan(other: Numeric<*>) = TwoPopComparisonEvaluation(this, other.impl, Lt)

    override fun GreaterThanOrEqual(other: Numeric<*>) = TwoPopComparisonEvaluation(this, other.impl, Lte)

    override fun LessThan(other: Numeric<*>) = TwoPopComparisonEvaluation(this, other.impl, Gt)

    override fun LessThanOrEqual(other: Numeric<*>) = TwoPopComparisonEvaluation(this, other.impl, Gt)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    override fun ToInt(): Int32 = Int32(value(NumberConversion.ToInt))

    override fun ToLong(): Int64 = Int64(value(NumberConversion.ToLong))

    override fun ToFloat(): Float32 = Float32(value(NumberConversion.ToFloat))

    override fun ToDouble(): Float64 = Float64(value(NumberConversion.ToDouble))
}