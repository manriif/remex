package shuttle.client.reference

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.VariableInstructionProvider
import shuttle.value.DataType
import shuttle.value.Value
import kotlin.reflect.KProperty

/**
 * Base for all [Reference.Variable] implementations.
 */
internal sealed class Variable<T>(name: String) :
    Reference.Variable<T>,
    ReferenceImpl<T>(name)

/**
 * Returns this [Variable] implementation.
 */
@Suppress("RemoveRedundantQualifierName")
internal inline val <T> Reference.Variable<T>.impl: Variable<T>
    get() = when (this) {
        is shuttle.client.reference.Variable -> this
    }

///////////////////////////////////////////////////////////////////////////
// Local
///////////////////////////////////////////////////////////////////////////

/**
 * Local variable.
 */
internal class LocalVariable<T>(
    name: String,
    val initialValue: Value<T>
) : Variable<T>(name) {

    var isConstant = true
        private set

    /**
     * Property for [LocalVariable].
     */
    class Property<T>(
        compilation: Compilation,
        registry: VariableRegistry<*, *>,
        initialValue: Value<T>,
    ) : ReadWriteVariableProperty<T, LocalVariable<T>>(compilation, { name ->
        registry.add { LocalVariable(name, initialValue) }
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Variable<T> = read(property)

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Variable<T>
        ) = write(property, value).run {
            if (isConstant) {
                isConstant = false
            }
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// External
///////////////////////////////////////////////////////////////////////////

/**
 * Base for external variables
 */
internal sealed class ExternalVariable<T>(
    name: String,
    val dataType: DataType<T>,
) : Variable<T>(name)

/**
 * Import variable.
 */
internal class ImportVariable<Imports, T>(
    name: String,
    dataType: DataType<T>,
    val resolver: ImportResolver<Imports, T>
) : ExternalVariable<T>(name, dataType) {

    var isImported = false
        private set

    /**
     * Property for [ImportVariable].
     */
    class Property<Imports, T>(
        compilation: Compilation,
        registry: VariableRegistry<Imports, *>,
        dataType: DataType<T>,
        resolver: ImportResolver<Imports, T>
    ) : ReadOnlyVariableProperty<T, ImportVariable<Imports, T>>(compilation, { name ->
        registry.add { ImportVariable(name, dataType, resolver) }
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Variable<T> = read(property).apply {
            if (!isImported) {
                addInstruction(VariableInstructionProvider.Import(this))
                isImported = true
            }
        }
    }
}

/**
 * Export variable.
 */
internal class ExportVariable<Exports, T>(
    name: String,
    dataType: DataType<T>,
    val resolver: ExportResolver<Exports, T>
) : ExternalVariable<T>(name, dataType) {

    /**
     * Property for [ExportVariable].
     */
    class Property<Exports, T>(
        compilation: Compilation,
        registry: VariableRegistry<*, Exports>,
        dataType: DataType<T>,
        resolver: ExportResolver<Exports, T>
    ) : ReadWriteVariableProperty<T, ExportVariable<Exports, T>>(compilation, { name ->
        registry.add { ExportVariable(name, dataType, resolver) }
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Variable<T> = read(property)

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Variable<T>
        ) = write(property, value).run {
            addInstruction(VariableInstructionProvider.Export(this))
        }
    }
}