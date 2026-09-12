package shuttle.client.compiler.numbers

import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.references.Reference

public class Float64Range internal constructor(): NumericRange<Double> {

    override fun contains(other: Reference.Argument<Double>): Evaluation {
        TODO("Not yet implemented")
    }
}