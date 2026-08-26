package shuttle.client.compiler

internal sealed interface Node {

    interface Leaf : Node

    interface Branch : Node {

        fun add(provider: InstructionProvider)

        fun add(
            marker: InstructionMarker,
            block: Branch.() -> Unit
        )
    }
}