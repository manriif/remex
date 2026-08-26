package shuttle.client.compiler

import shuttle.bytecode.Bytecode
import shuttle.bytecode.BytecodeWriter
import shuttle.client.reference.Variable
import shuttle.closeable.UnsafeCloseableScope

internal class Compilation {

    private var nextInstructionId: Short = 0
    private val rootBranch = BranchImpl(null)

    var currentBranch: Node.Branch = rootBranch
        private set

    ///////////////////////////////////////////////////////////////////////////
    // Compilation
    ///////////////////////////////////////////////////////////////////////////

    fun compile(): Bytecode {
        val bytecode = BytecodeWriter()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nodes
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface NodeImpl {

        fun compile(
            metadata: CompilationMetadata,
            bytecode: BytecodeWriter
        )
    }

    private class LeafImpl(
        val instructionId: Short,
        val provider: InstructionProvider
    ) : Node.Leaf, NodeImpl{

        override fun compile(
            metadata: CompilationMetadata,
            bytecode: BytecodeWriter
        ) {
            bytecode.addInstruction(provider.run {
                metadata.resolve()
            })
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Branch
    ///////////////////////////////////////////////////////////////////////////

    private inner class BranchImpl(val parent: BranchImpl?) : Node.Branch, NodeImpl {

        private val nodes = mutableListOf<NodeImpl>()

        override fun add(provider: InstructionProvider) {
            nodes.add(LeafImpl(nextInstructionId++, provider))
        }

        override fun add(
            marker: InstructionMarker,
            block: Node.Branch.() -> Unit
        ) {
            val branch = BranchImpl(this)
            currentBranch = branch
            block(branch)
            currentBranch = this
            nodes.add(branch)
            TODO("marker")
        }

        override fun compile(metadata: CompilationMetadata, bytecode: BytecodeWriter) {
            TODO("Not yet implemented")
        }
    }

    private class CompilationMetadataImpl():
        CompilationMetadata,
        UnsafeCloseableScope() {

        override val Variable<*>.index: Short
            get() = TODO("Not yet implemented")

        override val InstructionMarker.index: Short
            get() = TODO("Not yet implemented")
    }
}