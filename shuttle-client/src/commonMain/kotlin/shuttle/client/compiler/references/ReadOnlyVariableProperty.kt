package shuttle.client.compiler.references

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.helpers.NamedInstance
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * Base for all [VariableImpl] properties.
 */
internal abstract class ReadOnlyVariableProperty<Imports, T, V : VariableImpl<Imports, T>>(
    private val compilation: Compilation<Imports>,
    holder: NamedInstance.Holder<V>
) : ReadOnlyProperty<Any?, Reference.Variable<Imports, T>> {

    private val instance = NamedInstance(holder)

    protected fun read(property: KProperty<*>): V = instance.getOrCreate(property)

    protected fun addInstruction(resolver: InstructionResolver) {
        compilation.currentBlock.addInstruction(resolver)
    }
}

/**
 * Base for all [VariableImpl] properties.
 */
internal abstract class ReadWriteVariableProperty<Imports, T, V : VariableImpl<Imports, T>>(
    compilation: Compilation<Imports>,
    holder: NamedInstance.Holder<V>
) : ReadOnlyVariableProperty<Imports, T, V>(compilation, holder),
    ReadWriteProperty<Any?, Reference.Variable<Imports, T>> {

    protected fun write(
        property: KProperty<*>,
        value: Reference.Variable<Imports, T>
    ): V {
        val storeVariable = read(property)

        val loadVariable = when (value) {
            is VariableImpl -> value
        }

        addInstruction(VariableInstructionResolver.Load(loadVariable))
        addInstruction(VariableInstructionResolver.Store(storeVariable))

        return storeVariable
    }
}