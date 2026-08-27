package shuttle.client.compiler.references

import shuttle.client.compiler.Compilation
import shuttle.client.external.ExportDescriptor
import shuttle.client.external.Exporter
import shuttle.client.external.ImportDescriptor
import shuttle.client.external.ImportDescriptorScope
import shuttle.client.external.ImportGetter

/**
 * Base for all [Reference] implementations.
 */
internal sealed class ResolvableImpl<T> : Reference.Resolvable<T>

/**
 * Returns this [Reference] implementation.
 */
internal inline val <T> Reference.Resolvable<T>.impl: ResolvableImpl<T>
    get() = when (this) {
        is ResolvableImpl -> this
    }

/**
 * Resolvable with no variables.
 */
internal object UnitResolvable : ResolvableImpl<Unit>()

/**
 * Import resolvable.
 */
internal class ImportResolvable<Imports, T>(
    private val compilation: Compilation<Imports>,
    private val getter: ImportGetter<Imports, T>
) : ResolvableImpl<T>() {

    fun variables(descriptor: ImportDescriptor<T>): List<VariableImpl<*>> = buildList {
        ImportDescriptorScope(
            compilation = compilation,
            variables = this,
            getter = getter
        ).use { scope ->
            descriptor.run { scope.describe() }
        }
    }
}

/**
 * Export resolvable.
 */
internal class ExportResolvable<Exports, T>(
    private val compilation: Compilation<*>,
    private val exporter: Exporter<Exports>
) : ResolvableImpl<T>() {

    fun variables(descriptor: ExportDescriptor<Exports>) : List<VariableImpl<*>> {
        TODO()
    }
}