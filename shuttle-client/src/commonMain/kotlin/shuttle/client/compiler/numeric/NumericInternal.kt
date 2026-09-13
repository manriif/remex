package shuttle.client.compiler.numeric

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.evaluation.TwoPopComparisonEvaluation
import shuttle.client.compiler.numeric.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.Conversion
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.SelfConversionSource
import shuttle.client.compiler.operation.SelfOperationSource
import shuttle.client.compiler.operation.TwoPopOperationSource

internal sealed interface NumericInternal<N : Numeric<N>> : Numeric<N>, StackValueSource {

    companion object {

        val <N : Numeric<N>> Numeric<N>.impl: NumericInternal<N>
            get() = when (this) {
                is NumericInternal -> this
            }
    }
}

internal abstract class NumericInternalImpl<N : Numeric<N>>(source: StackValueSource) :
    NumericInternal<N>,
    StackValueSource by source {

    ///////////////////////////////////////////////////////////////////////////
    // Resolutions
    ///////////////////////////////////////////////////////////////////////////

    protected fun value(operation: Operation) =
        SelfOperationSource(this, operation)

    protected fun value(other: Numeric<*>, operation: Operation) =
        TwoPopOperationSource(this, other.impl, operation)

    protected fun value(conversion: Conversion) =
        SelfConversionSource(this, conversion)

    ///////////////////////////////////////////////////////////////////////////
    // Comparisons
    ///////////////////////////////////////////////////////////////////////////

    override fun Equals(other: Numeric<*>) =
        TwoPopComparisonEvaluation(this, other.impl, Eq)

    override fun NotEquals(other: Numeric<*>) =
        TwoPopComparisonEvaluation(this, other.impl, Neq)

    override fun LessThan(other: Numeric<*>) =
        TwoPopComparisonEvaluation(this, other.impl, Lt)

    override fun LessThanOrEqual(other: Numeric<*>) =
        TwoPopComparisonEvaluation(this, other.impl, Lte)

    override fun GreaterThan(other: Numeric<*>) =
        TwoPopComparisonEvaluation(this, other.impl, Gt)

    override fun GreaterThanOrEqual(other: Numeric<*>) =
        TwoPopComparisonEvaluation(this, other.impl, Gte)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    override fun ToInt(): Int32 = Int32(value(Conversion.ToInt))

    override fun ToLong(): Int64 = Int64(value(Conversion.ToLong))

    override fun ToFloat(): Float32 = Float32(value(Conversion.ToFloat))

    override fun ToDouble(): Float64 = Float64(value(Conversion.ToDouble))
}