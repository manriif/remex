package shuttle.client.compiler.numbers

import shuttle.client.compiler.enumerables.IntegerEnumerableRange
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.references.Reference

public class Int64Range internal constructor(): NumericRange<Long>, IntegerEnumerableRange<Long> {

    override fun contains(other: Reference.Argument<Long>): Evaluation {
        TODO("Not yet implemented")
    }
}