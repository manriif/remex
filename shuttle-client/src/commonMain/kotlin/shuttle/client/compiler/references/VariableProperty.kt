package shuttle.client.compiler.references

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.resolvers.InstructionResolver
import shuttle.client.compiler.resolvers.VariableInstructionResolver
import shuttle.client.helpers.NamedInstance
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * Base for all [VariableImpl] properties.
 */
internal abstract class VariableProperty<T, V : VariableImpl<T>>(
    private val compilation: Compilation<*>,
    holder: NamedInstance.Holder<V>
) : ReadWriteProperty<Any?, Reference.Variable<T>> {

    private val instance = NamedInstance(holder)

    protected fun read(property: KProperty<*>): V = instance.getOrCreate(property)

    protected fun write(
        property: KProperty<*>,
        value: Reference.Variable<T>
    ): V {
        val variable = instance.getOrCreate(property)
        val value = value.impl

        addInstruction(VariableInstructionResolver.Load(value))
        addInstruction(VariableInstructionResolver.Store(variable))

        return variable
    }

    protected fun addInstruction(provider: InstructionResolver) {
        compilation.currentBranch.add(provider)
    }
}