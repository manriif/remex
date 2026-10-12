@file:Suppress("FunctionName")

package shuttle.client.dsl.flow

public interface LoopControl {

    public fun Break(): Nothing

    public fun Continue(): Nothing
}