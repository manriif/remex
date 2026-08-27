package shuttle.client.compiler

import shuttle.client.compiler.resolvers.InstructionResolver

internal sealed interface Node {

    interface Leaf : Node

    interface Branch : Node {

        fun add(provider: InstructionResolver)

        fun add(
            marker: InstructionMarker,
            block: Branch.() -> Unit
        )
    }
}