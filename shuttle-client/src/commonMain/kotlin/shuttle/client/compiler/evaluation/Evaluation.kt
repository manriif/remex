@file:Suppress("FunctionName")

package shuttle.client.compiler.evaluation

public sealed interface Evaluation {

    public infix fun And(other: Evaluation): Evaluation

    public infix fun Or(other: Evaluation): Evaluation

    public fun Not(): Evaluation

    public operator fun not(): Evaluation = Not()
}