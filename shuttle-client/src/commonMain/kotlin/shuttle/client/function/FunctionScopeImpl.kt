package shuttle.client.function

import shuttle.bytecode.BytecodeWriter
import shuttle.client.reference.InputVariable
import shuttle.client.reference.OutputVariable
import shuttle.client.reference.Reference
import shuttle.client.reference.Variable
import shuttle.client.reference.VariableBase
import shuttle.client.reference.VariableReference
import shuttle.client.reference.VariableRegistry
import shuttle.client.reference.impl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.ProcedureCall
import shuttle.instruction.VariableDeclare
import shuttle.instruction.VariableLoad
import shuttle.instruction.VariablePath
import shuttle.instruction.VariablePull
import shuttle.instruction.VariablePush
import shuttle.instruction.VariableStore
import shuttle.instruction.writeInstruction

internal class FunctionScopeImpl<Input, Output>(
    private val registry: VariableRegistry<Input, Output>,
    private val byteCode: BytecodeWriter,
    private val deepness: Short,
) : FunctionScope<Input, Output>,
    UnsafeCloseableScope() {

    private var nextVariableSlot: Short = 0

    private fun scoped(block: FunctionScopeImpl<Input, Output>.() -> Unit) {
        check(deepness <= Short.MAX_VALUE) {
            "No more scopes can be opened"
        }

        FunctionScopeImpl(
            registry = registry,
            byteCode = byteCode,
            deepness = (deepness + 1).toShort()
        ).use(block)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <T, R : VariableReference<T>, V : VariableBase<T>> createVariable(
        reference: R,
        block: (reference: R, path: VariablePath) -> V
    ): V {
        check(nextVariableSlot <= Short.MAX_VALUE) {
            "No more slot are available for new variable"
        }

        val path = VariablePath(deepness, nextVariableSlot++)
        val variable = block(reference, path)

        byteCode.writeInstruction(VariableDeclare(reference.dataType))
        return variable
    }

    override fun <T> variable(
        input: Reference.Input<Input, T>
    ): Variable.Input<T> = createVariable(input.impl) { reference, path ->
        registry.registerPullableVariable { identifier ->
            InputVariable(reference, identifier, path)
        }
    }

    override fun <T> variable(
        output: Reference.Output<Output, T>
    ): Variable.Output<T> = createVariable(output.impl) { reference, path ->
        registry.registerPushableVariable { identifier ->
            OutputVariable(reference, identifier, path)
        }
    }

    /**
     * TODO: ensure variable is in current or parent scope
     */
    private inline fun VariableBase<*>.access(block: () -> Unit) {
        if (!isAccessed) {
            isAccessed = true
            block()
        }
    }

    private fun InputVariable<*, *>.pullIfNecessary() = access {
        byteCode.writeInstruction(VariablePull(identifier, path))
    }

    private fun OutputVariable<*, *>.pushIfNecessary() = access {
        byteCode.writeInstruction(VariablePush(identifier, path))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Procedures
    ///////////////////////////////////////////////////////////////////////////

    fun callProcedure(
        identifier: Short,
        inputVariables: Collection<InputVariable<Input, *>>,
        outputVariables: Collection<OutputVariable<Output, *>>
    ) {
        inputVariables.reversed().forEach { variable ->
            variable.pullIfNecessary()
            byteCode.writeInstruction(VariableLoad(variable.path))
        }

        byteCode.writeInstruction(ProcedureCall(identifier))

        outputVariables.reversed().forEach { variable ->
            byteCode.writeInstruction(VariableStore(variable.path))
            variable.pushIfNecessary()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Functions
    ///////////////////////////////////////////////////////////////////////////
}