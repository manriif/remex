package shuttle.client.compiler.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.Conversion
import shuttle.client.compiler.conversion.ConversionSource
import shuttle.client.compiler.evaluation.TwoSideComparisonEvaluation
import shuttle.client.compiler.number.NumberReferenceInternal.Companion.impl
import shuttle.client.compiler.operation.Operation.Comparison.Eq
import shuttle.client.compiler.operation.Operation.Comparison.Gt
import shuttle.client.compiler.operation.Operation.Comparison.Gte
import shuttle.client.compiler.operation.Operation.Comparison.Lt
import shuttle.client.compiler.operation.Operation.Comparison.Lte
import shuttle.client.compiler.operation.Operation.Comparison.Neq

internal class NumberReferenceBaseImpl(private val source: StackValueSource) : NumberReferenceBase {

    ///////////////////////////////////////////////////////////////////////////
    // Comparisons
    ///////////////////////////////////////////////////////////////////////////

    override fun Equals(other: NumberReference<*>) =
        TwoSideComparisonEvaluation(source, other.impl.source, Eq)

    override fun NotEquals(other: NumberReference<*>) =
        TwoSideComparisonEvaluation(source, other.impl.source, Neq)

    override fun LessThan(other: NumberReference<*>) =
        TwoSideComparisonEvaluation(source, other.impl.source, Lt)

    override fun LessThanOrEqual(other: NumberReference<*>) =
        TwoSideComparisonEvaluation(source, other.impl.source, Lte)

    override fun GreaterThan(other: NumberReference<*>) =
        TwoSideComparisonEvaluation(source, other.impl.source, Gt)

    override fun GreaterThanOrEqual(other: NumberReference<*>) =
        TwoSideComparisonEvaluation(source, other.impl.source, Gte)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    override fun ToInt(): IntReference =
        IntReference(ConversionSource(source, Conversion.ToInt))

    override fun ToLong(): LongReference =
        LongReference(ConversionSource(source, Conversion.ToLong))

    override fun ToFloat(): FloatReference =
        FloatReference(ConversionSource(source, Conversion.ToFloat))

    override fun ToDouble(): DoubleReference =
        DoubleReference(ConversionSource(source, Conversion.ToDouble))
}