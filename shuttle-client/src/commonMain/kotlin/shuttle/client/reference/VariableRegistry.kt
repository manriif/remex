package shuttle.client.reference

import shuttle.closeable.UnsafeCloseableScope

internal class VariableRegistry<Imports, Exports>(
    private val pullableVariables: MutableMap<Short, PullableVariable<Imports, *>>,
    private val pushableVariables: MutableMap<Short, PushableVariable<Exports, *>>
) : UnsafeCloseableScope() {

    private var nextVariableId: Short = 0

    private inline fun <V : VariableBase<*>> registerVariable(
        block: (identifier: Short) -> V
    ): V {
        check(nextVariableId < Short.MAX_VALUE) {
            "Reached the maximum number of variables"
        }

        val identifier = nextVariableId++
        val variable = block(identifier)

        return variable
    }

    inline fun <V : PullableVariable<Imports, *>> registerPullableVariable(
        block: (identifier: Short) -> V
    ): V = registerVariable { identifier ->
        val variable = block(identifier)
        pullableVariables[identifier] = variable
        return variable
    }

    inline fun <V : PushableVariable<Exports, *>> registerPushableVariable(
        block: (identifier: Short) -> V
    ): V = registerVariable { identifier ->
        val variable = block(identifier)
        pushableVariables[identifier] = variable
        return variable
    }
}