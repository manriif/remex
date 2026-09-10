package shuttle.client.compiler.evaluation

public sealed interface Evaluation : Evaluatable {

    public operator fun not(): Evaluatable

    public infix fun and(other: Evaluatable): Evaluatable

    public infix fun or(other: Evaluatable): Evaluatable
}