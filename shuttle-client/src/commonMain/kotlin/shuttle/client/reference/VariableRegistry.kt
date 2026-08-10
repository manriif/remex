package shuttle.client.reference

import shuttle.closeable.UnsafeCloseableScope

internal class VariableRegistry<Input, Output>(
    private val pullableVariables: MutableMap<Short, PullableVariable<Input, *>>,
    private val pushableVariables: MutableMap<Short, PushableVariable<Output, *>>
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

    inline fun <V : PullableVariable<Input, *>> registerPullableVariable(
        block: (identifier: Short) -> V
    ): V = registerVariable { identifier ->
        val variable = block(identifier)
        pullableVariables[identifier] = variable
        return variable
    }

    inline fun <V : PushableVariable<Output, *>> registerPushableVariable(
        block: (identifier: Short) -> V
    ): V = registerVariable { identifier ->
        val variable = block(identifier)
        pushableVariables[identifier] = variable
        return variable
    }
}