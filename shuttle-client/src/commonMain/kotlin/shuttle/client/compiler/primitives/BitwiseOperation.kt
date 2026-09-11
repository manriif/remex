package shuttle.client.compiler.primitives

internal sealed interface BitwiseOperation {

    sealed interface Logical : BitwiseOperation

    data object And : Logical

    data object Or : Logical

    data object Xor : BitwiseOperation

    data object Not : BitwiseOperation
}