package shuttle.client.compiler.operations

internal sealed interface BitwiseOperation {

    sealed interface Logical : BitwiseOperation

    data object And : Logical

    data object Or : Logical

    data object Xor : BitwiseOperation

    data object Not : BitwiseOperation

    data object Shl : BitwiseOperation

    data object Shr : BitwiseOperation

    data object Ushr : BitwiseOperation
}