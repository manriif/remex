package shuttle.client.compiler.references

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.resolvers.VariableInstructionResolver
import shuttle.client.external.ImportResolver
import shuttle.value.Value
import kotlin.reflect.KProperty

/**
 * Base for all [Variable] implementations.
 */
internal sealed class VariableImpl<T>(val name: String) : Reference.Variable<T>

/**
 * Returns this [VariableImpl] implementation.
 */
internal inline val <T> Reference.Variable<T>.impl: VariableImpl<T>
    get() = when (this) {
        is VariableImpl -> this
    }

/**
 * Local variable.
 */
internal class LocalVariable<T>(
    name: String,
    val initialValue: Value<T>
) : VariableImpl<T>(name) {

    var isConstant = true
        private set

    /**
     * Property for [LocalVariable].
     */
    class Property<T>(
        compilation: Compilation<*>,
        initialValue: Value<T>,
    ) : VariableProperty<T, LocalVariable<T>>(compilation, { name ->
        compilation.createVariable(name, initialValue)
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): VariableImpl<T> = read(property)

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

/**
 * Import variable.
 */
internal class ImportVariable<Imports, T>(
    name: String,
    val resolver: ImportResolver<Imports, T>
) : VariableImpl<T>(name) {

    private var isImported = false
    private var isWritten = false

    /**
     * Property for [ImportVariable].
     */
    class Property<Imports, T>(
        compilation: Compilation<Imports>,
        resolver: ImportResolver<Imports, T>
    ) : VariableProperty<T, ImportVariable<Imports, T>>(compilation, { name ->
        compilation.createVariable(name, resolver)
    }) {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): VariableImpl<T> = read(property).apply {
            if (!isWritten && !isImported) {
                addInstruction(VariableInstructionResolver.Pull(this))
                isImported = true
            }
        }

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Variable<T>
        ) = write(property, value).run {
            if (!isWritten) {
                isWritten = true
            }
        }
    }
}