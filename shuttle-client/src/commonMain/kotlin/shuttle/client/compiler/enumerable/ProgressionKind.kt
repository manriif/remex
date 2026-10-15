package shuttle.client.compiler.enumerable

import shuttle.client.compiler.operation.Operation

internal enum class ProgressionKind(
    val operation: Operation,
    val stepOperation: Operation.Binary
) {
    To(Operation.Progression, Operation.Arithmetic.Add),
    Until(Operation.ProgressionUntil, Operation.Arithmetic.Add),
    DownTo(Operation.ProgressionDownTo, Operation.Arithmetic.Sub)
}