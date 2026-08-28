package shuttle.client.compiler.references

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.external.Exporter
import shuttle.client.external.Importer
import shuttle.value.ValueType
import kotlin.reflect.KProperty

/**
 * Base for all [VariableImpl] implementations.
 */
internal sealed interface VariableImpl<Imports, T> : Reference.Variable<Imports, T> {

    val name: String
}

internal sealed interface LoadableVariable<Imports, T>: VariableImpl<Imports, T>

internal sealed interface StorableVariable<Imports, T>: VariableImpl<Imports, T>

internal class LocalVariable<Imports, T>(
    override val name: String,
    val type: ValueType<T>,
    val initialValue: T
) : LoadableVariable<Imports, T>,
    StorableVariable<Imports, T> {

    var isConstant = true
        private set

    class Property<Imports, T>(
        compilation: Compilation<Imports>,
        type: ValueType<T>,
        initialValue: T,
    ) : ReadWriteVariableProperty<Imports, T, LocalVariable<Imports, T>>(compilation, { name ->
        compilation.createVariable(name, type, initialValue)
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): VariableImpl<Imports, T> = read(property)

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Variable<Imports, T>
        ) = write(property, value).run {
            if (isConstant) {
                isConstant = false
            }
        }
    }
}

internal class ImportVariable<Imports, T>(
    override val name: String,
    val importer: Importer<Imports, T>
) : LoadableVariable<Imports, T> {

    private var isImported = false

    class Property<Imports, T>(
        compilation: Compilation<Imports>,
        importer: Importer<Imports, T>
    ) : ReadOnlyVariableProperty<Imports, T, ImportVariable<Imports, T>>(compilation, { name ->
        compilation.createVariable(name, importer)
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): VariableImpl<Imports, T> = read(property).apply {
            if (!isImported) {
                addInstruction(VariableInstructionResolver.Pull(this))
                isImported = true
            }
        }
    }
}

internal class ExportVariable<Imports, T>(
    override val name: String,
    val exporter: Exporter<T>
) : StorableVariable<Imports, T> {

    private var isExported = false

    class Property<Imports, T>(
        compilation: Compilation<Imports>,
        exporter: Exporter<T>
    ) : ReadOnlyVariableProperty<Imports, T, ExportVariable<Imports, T>>(compilation, { name ->
        compilation.createVariable(name, exporter)
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): VariableImpl<Imports, T> = read(property).apply {
            if (!isExported) {
                addInstruction(VariableInstructionResolver.Push(this))
                isExported = true
            }
        }
    }
}