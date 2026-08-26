package shuttle.client.reference

import shuttle.client.helpers.NamedInstance
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.InstructionProvider
import shuttle.client.compiler.VariableInstructionProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * Base for all variable properties.
 */
internal abstract class ReadOnlyVariableProperty<T, V : Variable<T>>(
    private val compilation: Compilation,
    holder: NamedInstance.Holder<VariableRegistry.Registration<V>>
) : ReadOnlyProperty<Any?, Reference.Variable<T>> {

    protected val instance = NamedInstance(holder)

    protected fun read(property: KProperty<*>): V = instance.getOrCreate(property).variable

    protected fun addInstruction(provider: InstructionProvider) {
        compilation.currentBranch.add(provider)
    }
}

/**
 * Base for all writable variable properties.
 */
internal abstract class ReadWriteVariableProperty<T, V : Variable<T>>(
    compilation: Compilation,
    holder: NamedInstance.Holder<VariableRegistry.Registration<V>>
) : ReadWriteProperty<Any?, Reference.Variable<T>>,
    ReadOnlyVariableProperty<T, V>(compilation, holder) {

    protected fun write(
        property: KProperty<*>,
        value: Reference.Variable<T>
    ): V {
        val variable = instance.getOrCreate(property).variable
        val value = value.impl

        addInstruction(VariableInstructionProvider.Load(value))
        addInstruction(VariableInstructionProvider.Store(variable))

        return variable
    }
}