package shuttle.client.compiler.evaluation

public sealed interface Evaluation {

    public operator fun not(): Evaluation

    public infix fun and(other: Evaluation): Evaluation

    public infix fun or(other: Evaluation): Evaluation
}