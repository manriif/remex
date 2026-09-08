@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.instructions.InstructionResolver
import shuttle.client.compiler.references.ConstantVariable
import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.Variable
import shuttle.client.compiler.references.VariableRegistry
import shuttle.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking
import shuttle.toShortChecking
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.experimental.ExperimentalTypeInference
import kotlin.jvm.JvmInline

internal class RootCompilation(override val name: String) :
    Compilation,
    UnsafeCloseableScope() {

    private val rootNodes = mutableListOf<Node>()
    private val rootMarker = BlockMarker("<root>")
    private val rootBranch = Branch(rootMarker, rootNodes)

    val rootBlock: Block
        field = BlockImpl(this, rootMarker.name, rootNodes)

    private val constants = mutableListOf<ConstantVariable<*>>()
    private val initializeds = mutableListOf<InitializedVariable<*>>()
    private val uninitializeds = mutableListOf<UninitializedVariable<*>>()
    private val importeds = mutableListOf<ImportedVariable<*>>()
    private val exporteds = mutableListOf<ExportedVariable<*>>()

    private var instructionCount: Short = 0
    private var variableCount: Short = 0

    ///////////////////////////////////////////////////////////////////////////
    // Naming
    ///////////////////////////////////////////////////////////////////////////

    private class NamedCompilation(override val name: String) :
        Compilation,
        UnsafeCloseableScope() {

        override fun <R> named(
            name: String,
            block: (Compilation) -> R
        ): R = notClosed {
            namedCompilation(this, name, block)
        }
    }

    override fun <R> named(
        name: String,
        block: (Compilation) -> R
    ): R = namedCompilation(this, name, block)

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private inner class VariableRegistryImpl(private val block: BlockImpl) :
        VariableRegistry {

        private inline fun <V : Variable<*>> createVariable(
            list: MutableList<in V>,
            kind: Char,
            name: String,
            compute: (index: Short, label: String) -> V,
        ): V = block.notClosed {
            getAndIncrementChecking(::variableCount) {
                "Reached the maximum number of variables"
            }

            val index = list.size.toShortChecking()
            val label = "$kind:${block.compilation.name}@${block.name}#${name}"
            val variable = compute(index, label)

            list.add(variable)
            return variable
        }

        override fun <T> createConstant(
            name: String,
            value: Value<T>
        ): ConstantVariable<T> = createVariable(
            list = constants,
            kind = VARIABLE_KIND_CONSTANT,
            name = name
        ) { index, label ->
            ConstantVariable(index, name, label, value)
        }

        override fun <T> createInitialized(
            name: String,
            initialValue: Value<T>
        ): InitializedVariable<T> = createVariable(
            list = initializeds,
            kind = VARIABLE_KIND_INITIALIZED,
            name = name
        ) { index, label ->
            InitializedVariable(index, name, label, initialValue)
        }

        override fun <T> createUninitialized(
            name: String,
            type: ValueType<T>
        ): UninitializedVariable<T> = createVariable(
            list = uninitializeds,
            kind = VARIABLE_KIND_UNINITIALIZED,
            name = name
        ) { index, label ->
            UninitializedVariable(index, name, label, type)
        }

        override fun <T> createImported(
            name: String,
            type: ValueType<T>,
        ): ImportedVariable<T> = createVariable(
            list = importeds,
            kind = VARIABLE_KIND_IMPORTED,
            name = name
        ) { index, label ->
            ImportedVariable(index, name, label, type)
        }

        override fun <T> createExported(
            name: String,
            type: ValueType<T>
        ): ExportedVariable<T> = createVariable(
            list = exporteds,
            kind = VARIABLE_KIND_EXPORTED,
            name = name
        ) { index, label ->
            ExportedVariable(index, name, label, type)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nodes
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface Node {

        fun preResolve(compile: Compile)

        fun postResolve(resolver: BlockMarkerResolver, builder: Bytecode.Builder)
    }

    @JvmInline
    private class Leaf(private val provider: InstructionResolver) : Node {

        override fun preResolve(compile: Compile) {
            compile.incrementInstruction()
        }

        override fun postResolve(resolver: BlockMarkerResolver, builder: Bytecode.Builder) {
            builder.addInstruction(provider.run {
                resolver.resolve()
            })
        }
    }

    private class Branch(
        private val marker: BlockMarker,
        private val nodes: List<Node>
    ) : Node {

        override fun preResolve(compile: Compile) {
            compile.resolveMarker(marker)

            nodes.forEach { node ->
                node.preResolve(compile)
            }
        }

        override fun postResolve(resolver: BlockMarkerResolver, builder: Bytecode.Builder) {
            nodes.forEach { node ->
                node.postResolve(resolver, builder)
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Block
    ///////////////////////////////////////////////////////////////////////////

    private inner class BlockImpl(
        val compilation: Compilation,
        override val name: String,
        private val nodes: MutableList<Node>,
    ) : Block,
        UnsafeCloseableScope() {

        override val variables = VariableRegistryImpl(this)
        private val closeables = mutableListOf<AutoCloseable>()

        private fun clearCloseables() {
            closeables.forEach(AutoCloseable::close)
        }

        override fun addCloseable(closeable: AutoCloseable): Unit = notClosed {
            closeables.add(closeable)
        }

        override fun addInstruction(resolver: InstructionResolver): Unit = notClosed {
            getAndIncrementChecking(::instructionCount) {
                "Reached the maximum number of instructions"
            }

            clearCloseables()
            nodes.add(Leaf(resolver))
        }

        override fun <R> blocked(
            marker: BlockMarker,
            block: BlockScope.(Block) -> R
        ): R = notClosed {
            clearCloseables()
            val childNodes = mutableListOf<Node>()

            val result = BlockImpl(compilation, marker.name, childNodes).use { block ->
                BlockScopeImpl(compilation, block, block).block(block)
            }

            nodes.add(Branch(marker, childNodes.toList()))
            return result
        }

        override fun onClose() {
            clearCloseables()
        }
    }

    private class BlockMarkerResolverImpl(private val blockIndexes: Map<BlockMarker, Short>) :
        BlockMarkerResolver,
        UnsafeCloseableScope() {

        override val BlockMarker.index: Short
            get() = checkNotNull(blockIndexes[this]) {
                "Unreferenced instruction marker $name"
            }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Compile
    ///////////////////////////////////////////////////////////////////////////

    private class Compile(private val symbolCollector: DebugSymbols.Collector?) {

        private var nextInstructionId: Short = 0
        private val blockIndexes = mutableMapOf<BlockMarker, Short>()

        inline fun <V : Variable<*>, reified T> transformVariables(
            variables: List<V>,
            setSymbol: DebugSymbols.Collector.(String) -> Unit,
            transform: (V) -> T
        ): Array<T> = Array(variables.size) { index ->
            val variable = variables[index]
            symbolCollector?.setSymbol(variable.label)
            transform(variable)
        }

        fun incrementInstruction() {
            nextInstructionId++
        }

        fun resolveMarker(marker: BlockMarker) {
            check(blockIndexes.put(marker, nextInstructionId) == null) {
                "Block marker ${marker.name} was already processed"
            }
        }

        fun markerResolver(): BlockMarkerResolver = BlockMarkerResolverImpl(blockIndexes.toMap())
    }

    fun compile(symbolCollector: DebugSymbols.Collector?): ShuttleBinary = notClosed {
        val compile = Compile(symbolCollector)

        rootBlock.close()
        rootBranch.preResolve(compile)

        val constants = compile.transformVariables(
            variables = constants,
            setSymbol = DebugSymbols.Collector::addConstant,
            transform = ConstantVariable<*>::value
        )

        val initializeds = compile.transformVariables(
            variables = initializeds,
            setSymbol = DebugSymbols.Collector::addInitialized,
            transform = InitializedVariable<*>::initialValue
        )

        val uninitializeds = compile.transformVariables(
            variables = uninitializeds,
            setSymbol = DebugSymbols.Collector::addUninitialized,
            transform = UninitializedVariable<*>::type
        )

        val importeds = compile.transformVariables(
            variables = importeds,
            setSymbol = DebugSymbols.Collector::addImported,
            transform = ImportedVariable<*>::type
        )

        val exporteds = compile.transformVariables(
            variables = exporteds,
            setSymbol = DebugSymbols.Collector::addExported,
            transform = ExportedVariable<*>::type
        )

        val code = Bytecode.build {
            rootBranch.postResolve(compile.markerResolver(), this)
        }

        return ShuttleBinary(
            code = code,
            constants = constants,
            initializeds = initializeds,
            uninitializeds = uninitializeds,
            importeds = importeds,
            exporteds = exporteds
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {
        private const val VARIABLE_KIND_CONSTANT = 'C' // Constant
        private const val VARIABLE_KIND_INITIALIZED = 'G' // Global
        private const val VARIABLE_KIND_UNINITIALIZED = 'L' // Lateinit
        private const val VARIABLE_KIND_IMPORTED = 'I' // Imported
        private const val VARIABLE_KIND_EXPORTED = 'E' // Exported

        private inline fun <R> namedCompilation(
            parent: Compilation,
            name: String,
            block: Compilation.() -> R
        ): R = NamedCompilation("${parent.name}.${name}").use(block)
    }
}