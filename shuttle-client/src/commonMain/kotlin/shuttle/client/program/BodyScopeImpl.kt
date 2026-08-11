package shuttle.client.program

import shuttle.bytecode.BytecodeWriter
import shuttle.client.reference.ExportVariable
import shuttle.client.reference.ImportVariable
import shuttle.client.reference.Reference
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

internal class BodyScopeImpl<Inputs, Outputs>(
    private val registry: VariableRegistry<Inputs, Outputs>,
    private val byteCode: BytecodeWriter,
    private val deepness: Short,
) : BodyScope<Inputs, Outputs>,
    UnsafeCloseableScope() {

    private var nextVariableSlot: Short = 0

    private fun scoped(block: BodyScopeImpl<Inputs, Outputs>.() -> Unit) {
        check(deepness <= Short.MAX_VALUE) {
            "No more scopes can be opened"
        }

        BodyScopeImpl(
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
        import: Reference.Import<Inputs, T>
    ): ImportVariable<Inputs, T> = createVariable(import.impl) { reference, path ->
        registry.registerPullableVariable { identifier ->
            ImportVariable(reference, identifier, path)
        }
    }

    override fun <T> variable(
        export: Reference.Export<Outputs, T>
    ): ExportVariable<Outputs, T> = createVariable(export.impl) { reference, path ->
        registry.registerPushableVariable { identifier ->
            ExportVariable(reference, identifier, path)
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

    private fun ImportVariable<*, *>.pullIfNecessary() = access {
        byteCode.writeInstruction(VariablePull(identifier, path))
    }

    private fun ExportVariable<*, *>.pushIfNecessary() = access {
        byteCode.writeInstruction(VariablePush(identifier, path))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Function
    ///////////////////////////////////////////////////////////////////////////

    fun callFunction(
        identifier: Short,
        inputVariables: Collection<ImportVariable<Inputs, *>>,
        outputVariables: Collection<ExportVariable<Outputs, *>>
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