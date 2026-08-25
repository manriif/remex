package shuttle.client.program.compile

import shuttle.client.program.variable.VariableImpl
import shuttle.closeable.UnsafeCloseableScope

internal class ProgramCompiler(
    private val variableIndexes: Map<VariableImpl<*>, Short>
): UnsafeCloseableScope() {

    val VariableImpl<*>.index: Short
        get() = checkNotNull(variableIndexes[this])
}