@file:Suppress("FunctionName")

package remex.client.dsl.flow

public interface LoopControl {

    public fun Break(): Nothing

    public fun Continue(): Nothing
}