package shuttle.client.compiler.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.Conversion
import shuttle.client.compiler.conversion.ConversionSource
import shuttle.client.compiler.evaluation.TwoSideComparisonEvaluation
import shuttle.client.compiler.number.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.OneSideOperationSource
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.TwoSideOperationSource

internal sealed interface NumericInternal<N : Numeric<N>> : Numeric<N>, StackValueSource {

    companion object {

        val <N : Numeric<N>> Numeric<N>.impl: NumericInternal<N>
            get() = when (this) {
                is NumericInternal -> this
            }
    }
}

internal class NumericBase<N : Numeric<N>>(source: StackValueSource) :
    Numeric<N>,
    StackValueSource by source {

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

    override fun ToInt(): Int32 = Int32(ConversionSource(this, Conversion.ToInt))

    override fun ToLong(): Int64 = Int64(ConversionSource(this, Conversion.ToLong))

    override fun ToFloat(): Float32 = Float32(ConversionSource(this, Conversion.ToFloat))

    override fun ToDouble(): Float64 = Float64(ConversionSource(this, Conversion.ToDouble))
}

internal fun <N : Numeric<N>> NumericInternal<N>.convert(conversion: Conversion) =
    ConversionSource(this, conversion)

internal fun <N : Numeric<N>> NumericInternal<N>.operate(
    other: Numeric<*>,
    operation: Operation.TwoSide
) = TwoSideOperationSource(this, other.impl, operation)

internal fun <N : Numeric<N>> NumericInternal<N>.operate(operation: Operation.OneSide) =
    OneSideOperationSource(this, operation)