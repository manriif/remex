package shuttle.client.reference

import shuttle.client.compiler.Node
import shuttle.client.compiler.VariableInstructionProvider
import shuttle.client.external.ExportDescriptor
import shuttle.client.external.ImportDescriptor
import shuttle.client.external.ImportDescriptorScope
import shuttle.client.program.compiler.ReferenceInstructionResolver
import kotlin.reflect.KProperty

/**
 * Base for all [Reference] implementations.
 */
internal sealed class Resolvable<T>(val name: String) : Reference.Resolvable<T> {

    abstract fun load(
        branch: Node.Branch,
        descriptor: ImportDescriptor<T>
    )

    abstract fun store(
        branch: Node.Branch,
        descriptor: ExportDescriptor<T>
    )
}

/**
 * Returns this [Reference] implementation.
 */
@Suppress("RemoveRedundantQualifierName")
internal inline val <T> Reference.Resolvable<T>.impl: Resolvable<T>
    get() = when (this) {
        is shuttle.client.reference.Resolvable -> this
    }

///////////////////////////////////////////////////////////////////////////
// Unit
///////////////////////////////////////////////////////////////////////////

internal object UnitReference : Resolvable<Unit>("Unit") {

    override fun load(
        branch: Node.Branch,
        descriptor: ImportDescriptor<Unit>
    ) = Unit

    override fun store(
        branch: Node.Branch,
        descriptor: ExportDescriptor<Unit>
    ) {
        TODO("Not yet implemented")
    }
}

///////////////////////////////////////////////////////////////////////////
// Local
///////////////////////////////////////////////////////////////////////////

/**
 * Local reference.
 */
internal class LocalResolvable<T>(
    name: String
) : Reference<T>,
    Resolvable<T>(name) {

    override fun load(
        branch: Node.Branch,
        descriptor: ImportDescriptor<T>
    ) {
        TODO("Not yet implemented")
    }

    override fun store(
        branch: Node.Branch,
        descriptor: ExportDescriptor<T>
    ) {
        TODO("Not yet implemented")
    }

    /**
     * Property for [LocalResolvable].
     */
    class Property<T>(
        registry: VariableRegistry<*, *>
    ) : ReadWriteResolvableProperty<T, LocalResolvable<T>>({ name ->
        LocalResolvable(name)
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Resolvable<T> = read(property)

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Resolvable<T>
        ) = write(property, value)
    }
}

///////////////////////////////////////////////////////////////////////////
// External
///////////////////////////////////////////////////////////////////////////

/**
 * Base for external references
 */
internal sealed class ExternalResolvable<T>(name: String) : Resolvable<T>(name)

/**
 * Import reference.
 */
internal class ImportResolvable<Imports, T>(
    name: String,
    private val registry: VariableRegistry<Imports, *>,
    private val resolver: ValueResolver<Imports, T>
) : ExternalResolvable<T>(name) {

    override fun load(
        branch: Node.Branch,
        descriptor: ImportDescriptor<T>
    ) {
        val variables = mutableListOf<Variable<*>>()

        ImportDescriptorScope(
            registry = registry,
            variables = variables,
            resolver = resolver,
            parentName = name
        ).use { scope ->
            descriptor.run { scope.describe() }
        }

        when (variables.size) {
            0 -> Unit
            1 -> branch.add(VariableInstructionProvider.Load(variables.first()))
            else -> variables.reversed().forEach { variable ->
                branch.add(VariableInstructionProvider.Load(variable.impl))
            }
        }
    }

    override fun store(
        branch: Node.Branch,
        descriptor: ExportDescriptor<T>
    ) {
        TODO("Not yet implemented")
    }

    /**
     * Property for [ImportResolvable].
     */
    class Property<Imports, T>(
        registry: VariableRegistry<Imports, *>,
        resolver: ValueResolver<Imports, T>,
    ) : ReadOnlyResolvableProperty<T, ImportResolvable<Imports, T>>({ name ->
        ImportResolvable(name, registry, resolver)
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Resolvable<T> = read(property)
    }
}

/**
 * Export reference.
 */
internal class ExportResolvable<Exports, T>(
    name: String,
    private val registry: VariableRegistry<*, Exports>,
    private val writer: ExportSetter<Exports, T>
) : ExternalResolvable<T>(name) {

    override fun load(
        branch: Node.Branch,
        descriptor: ImportDescriptor<T>
    ) {
        TODO("Not yet implemented")
    }

    override fun store(
        branch: Node.Branch,
        descriptor: ExportDescriptor<T>
    ) {
        TODO("Not yet implemented")
    }

    /**
     * Property for [ExportResolvable].
     */
    class Property<Exports, T>(
        registry: VariableRegistry<*, Exports>,
        writer: ExportSetter<Exports, T>
    ) : ReadWriteResolvableProperty<T, ExportResolvable<Exports, T>>({ name ->
        ExportResolvable(name, registry, writer)
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Resolvable<T> = read(property)

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Resolvable<T>
        ) = write(property, value).run {
            frame.add(ReferenceInstructionResolver.Export(this))
        }
    }
}