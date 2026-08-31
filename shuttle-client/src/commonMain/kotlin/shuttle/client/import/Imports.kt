package shuttle.client.import

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.variables.LoadableVariable
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal sealed interface ImportBase<Input, T> : Import<T>

///////////////////////////////////////////////////////////////////////////
// Resolvable
///////////////////////////////////////////////////////////////////////////

internal sealed interface ResolvableImport<Input, T> :
    ImportBase<Input, T>,
        Import.Resolvable<T> {


        }

internal class ProducingResolvableImport<Input, T>(
    private val property: KProperty1<Input, T>
) : ResolvableImport<Input, T>

///////////////////////////////////////////////////////////////////////////
// Resolved
///////////////////////////////////////////////////////////////////////////

internal sealed interface ResolvedImport<Input, T> :
    ImportBase<Input, T>,
    Import.Resolved<T> {

    fun getOrCreateVariable(
        compilation: Compilation,
        name: String
    ): LoadableVariable<T>
}

internal class ProducingImport<Input, T>(
    private val pullMap: PullMap<Input>,
    private val property: KProperty1<Input, T>,
    private val type: ValueType<T>
) : ImportBase<Input, T>,
    Import.Resolved<T> {

    fun getOrCreateVariable(
        compilation: Compilation,
        name: String
    ): LoadableVariable<T> {
        val variable = compilation.createImportedVariable(name, type)
        pullMap.register(variable, property)
        compilation.currentBlock.addInstruction(VariableInstructionResolver.Pull(variable))
        return variable
    }
}

internal class ConsumingImport<Input, T>(
    private val pullMap: PullMap<Input>,
    private val property: KProperty1<Input, T>,
    private val type: ValueType<T>
) : ImportBase<Input, T>,
    Import.Resolved<T> {

    fun getOrCreateVariable(
        compilation: Compilation,
        name: String
    ): LoadableVariable<T> {
        val variable = compilation.createImportedVariable(name, type)
        pullMap.register(variable, property)
        compilation.currentBlock.addInstruction(VariableInstructionResolver.Pull(variable))
        return variable
    }
}