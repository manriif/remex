package shuttle.client.compiler.numeric

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.Conversion
import shuttle.client.compiler.evaluation.TwoSideComparisonEvaluation
import shuttle.client.compiler.numeric.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.conversion.ConversionSource
import shuttle.client.compiler.operation.OneSideOperationSource
import shuttle.client.compiler.operation.TwoSideOperationSource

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

    protected fun operate(operation: Operation.OneSide) =
        OneSideOperationSource(this, operation)

    protected fun operate(other: Numeric<*>, operation: Operation.TwoSide) =
        TwoSideOperationSource(this, other.impl, operation)

    protected fun convert(conversion: Conversion) =
        ConversionSource(this, conversion)

    ///////////////////////////////////////////////////////////////////////////
    // Comparisons
    ///////////////////////////////////////////////////////////////////////////

    override fun Equals(other: Numeric<*>) =
        TwoSideComparisonEvaluation(this, other.impl, Eq)

    override fun NotEquals(other: Numeric<*>) =
        TwoSideComparisonEvaluation(this, other.impl, Neq)

    override fun LessThan(other: Numeric<*>) =
        TwoSideComparisonEvaluation(this, other.impl, Lt)

    override fun LessThanOrEqual(other: Numeric<*>) =
        TwoSideComparisonEvaluation(this, other.impl, Lte)

    override fun GreaterThan(other: Numeric<*>) =
        TwoSideComparisonEvaluation(this, other.impl, Gt)

    override fun GreaterThanOrEqual(other: Numeric<*>) =
        TwoSideComparisonEvaluation(this, other.impl, Gte)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    override fun ToInt(): Int32 = Int32(convert(Conversion.ToInt))

    override fun ToLong(): Int64 = Int64(convert(Conversion.ToLong))

    override fun ToFloat(): Float32 = Float32(convert(Conversion.ToFloat))

    override fun ToDouble(): Float64 = Float64(convert(Conversion.ToDouble))
}