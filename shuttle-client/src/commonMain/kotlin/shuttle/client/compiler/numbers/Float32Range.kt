package shuttle.client.compiler.numbers

import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.references.Reference

public class Float32Range internal constructor(): NumericRange<Float> {

    override fun contains(other: Reference.Argument<Float>): Evaluation {
        TODO("Not yet implemented")
    }
}