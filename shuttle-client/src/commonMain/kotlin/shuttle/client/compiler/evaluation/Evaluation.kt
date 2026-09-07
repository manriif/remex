package shuttle.client.compiler.evaluation

public sealed interface Evaluation {

    public infix fun and(other: Evaluation): Evaluation

    public infix fun or(other: Evaluation): Evaluation

    public companion object : Evaluation {

        override fun and(other: Evaluation): Evaluation {
            TODO("Not yet implemented")
        }

        override fun or(other: Evaluation): Evaluation {
            TODO("Not yet implemented")
        }
    }
}