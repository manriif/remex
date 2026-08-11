package shuttle.client.program

import shuttle.bytecode.BytecodeWriter
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.FunctionCall
import shuttle.instruction.VariableLoad
import shuttle.instruction.VariablePull
import shuttle.instruction.VariablePush
import shuttle.instruction.VariableStore
import shuttle.instruction.writeInstruction

internal class FrameScopeImpl<Imports, Exports>(
    private val registry: VariableRegistry<Imports, Exports>,
    private val byteCode: BytecodeWriter,
    private val deepness: Short,
) : FrameScope<Imports, Exports>,
    UnsafeCloseableScope() {

    private var nextVariableSlot: Short = 0

    private fun scoped(block: FrameScopeImpl<Imports, Exports>.() -> Unit) {
        check(deepness <= Short.MAX_VALUE) {
            "No more scopes can be opened"
        }

        FrameScopeImpl(
            registry = registry,
            byteCode = byteCode,
            deepness = (deepness + 1).toShort()
        ).use(block)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    /*private inline fun <T, R : VariableReference<T>, V : VariableBase<T>> createVariable(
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
    }*/


    /*override fun <T> declare(init: Reference.Import<Imports, T>): ImportVariable<Imports, T> =
        createVariable(init.impl) { reference, path ->
            registry.importVariable { identifier ->
                ImportVariable(reference, identifier, path)
            }
        }

    override fun <T> declare(initialValue: Reference.Export<Exports, T>): ExportVariable<Exports, T> =
        createVariable(initialValue.impl) { reference, path ->
            registry.exportVariable { identifier ->
                ExportVariable(reference, identifier, path)
            }
        }*/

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
        byteCode.writeInstruction(VariablePull(index, path))
    }

    private fun ExportVariable<*, *>.pushIfNecessary() = access {
        byteCode.writeInstruction(VariablePush(index, path))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Function
    ///////////////////////////////////////////////////////////////////////////

    fun callFunction(
        identifier: Short,
        inputVariables: Collection<ImportVariable<Imports, *>>,
        outputVariables: Collection<ExportVariable<Exports, *>>
    ) {
        inputVariables.reversed().forEach { variable ->
            variable.pullIfNecessary()
            byteCode.writeInstruction(VariableLoad(variable.path))
        }

        byteCode.writeInstruction(FunctionCall(identifier))

        outputVariables.reversed().forEach { variable ->
            byteCode.writeInstruction(VariableStore(variable.path))
            variable.pushIfNecessary()
        }
    }
}