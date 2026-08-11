package shuttle.client.program

import shuttle.closeable.UnsafeCloseableScope

internal class VariableRegistry<Imports, Exports>(
    private val importVariables: MutableMap<Short, ImportVariable<Imports, *>>,
    private val exportVariables: MutableMap<Short, ExportVariable<Exports, *>>
) : UnsafeCloseableScope() {

    private var nextLocalVariableIndex: Short = 0
    private var nextExternalVariableIndex: Short = 0

    ///////////////////////////////////////////////////////////////////////////
    // External
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <V : VariableBase<*>> externalVariable(block: (index: Short) -> V): V {
        check(nextExternalVariableIndex < Short.MAX_VALUE) {
            "Reached the maximum number of variables"
        }

        val identifier = nextExternalVariableIndex++
        val variable = block(identifier)

        return variable
    }

    @IgnorableReturnValue
    fun <V : ImportVariable<Imports, *>> importVariable(block: (index: Short) -> V): V =
        externalVariable { identifier ->
            val variable = block(identifier)
            importVariables[identifier] = variable
            return variable
        }

    @IgnorableReturnValue
    fun <V : ExportVariable<Exports, *>> exportVariable(block: (index: Short) -> V): V =
        externalVariable { identifier ->
            val variable = block(identifier)
            exportVariables[identifier] = variable
            return variable
        }
}