package shuttle.client.compiler.references

internal sealed class ReferenceImpl<Imports, T> : Reference<Imports, T>

/**
 * Returns this [VariableImpl] implementation.
 */
internal inline val <Import, T> Reference<Import, T>.impl: ReferenceImpl<Import, T>
    get() = when (this) {
        is ReferenceImpl> -> this
    }