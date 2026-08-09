package shuttle.client.reference

import shuttle.instruction.Path

/**
 * Base for all [Variable] implementations.
 */
internal abstract class VariableBase<T>(val path: Path) : Variable<T>

internal class ReadableVariable<T>(
    path: Path
) : VariableBase<T>(path)

internal class WritableVariable<T>(
    path: Path
) : Variable.Mutable<T>,
    VariableBase<T>(path)