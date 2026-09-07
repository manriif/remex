@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.instructions.InstructionResolver
import shuttle.client.compiler.instructions.MarkerResolver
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
    private val rootBranch = Branch(rootNodes)
    private val rootBlock = BlockImpl("<root>", rootNodes)

    private val blockIndexes = mutableMapOf<Block.Marker, Short>()
    private var _currentBlock = rootBlock
    private var nextInstructionId: Short = 0

    private val references = VariableReferences()
    override val variables: VariableRegistry = references.Registry(this)

    override val currentBlock: Block
        get() = notClosed { _currentBlock }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private class VariableReferences : UnsafeCloseableScope() {

        private var variableCount: Short = 0

        val constants = mutableListOf<ConstantVariable<*>>()
        val initializeds = mutableListOf<InitializedVariable<*>>()
        val uninitializeds = mutableListOf<UninitializedVariable<*>>()
        val importeds = mutableListOf<ImportedVariable<*>>()
        val exporteds = mutableListOf<ExportedVariable<*>>()

        inner class Registry(private val compilation: Compilation) : VariableRegistry {

            private inline fun <V : Variable<*>> createVariable(
                compilation: Compilation,
                list: MutableList<in V>,
                kind: Char,
                name: String,
                compute: (index: Short, label: String) -> V,
            ): V = notClosed {
                getAndIncrementChecking(::variableCount) {
                    "Reached the maximum number of variables"
                }

                val index = list.size.toShortChecking()
                val label = "$kind:${compilation.name}@${compilation.currentBlock.name}#${name}"
                val variable = compute(index, label)

                list.add(variable)
                return variable
            }

            override fun <T> createConstant(
                name: String,
                value: Value<T>
            ): ConstantVariable<T> = createVariable(
                compilation = compilation,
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
                compilation = compilation,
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
                compilation = compilation,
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
                compilation = compilation,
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
                compilation = compilation,
                list = exporteds,
                kind = VARIABLE_KIND_EXPORTED,
                name = name
            ) { index, label ->
                ExportedVariable(index, name, label, type)
            }
        }

        companion object {
            const val VARIABLE_KIND_CONSTANT = 'C' // Constant
            const val VARIABLE_KIND_INITIALIZED = 'G' // Global
            const val VARIABLE_KIND_UNINITIALIZED = 'L' // Lateinit
            const val VARIABLE_KIND_IMPORTED = 'I' // Imported
            const val VARIABLE_KIND_EXPORTED = 'E' // Exported
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nesting
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <R> nestedCompilation(
        parent: Compilation,
        name: String,
        block: Compilation.() -> R
    ): R = NestedCompilation("${parent.name}.${name}").use(block)

    private inner class NestedCompilation(override val name: String) :
        Compilation,
        UnsafeCloseableScope() {

        override val currentBlock: Block
            get() = this.notClosed { this@RootCompilation.currentBlock }

        override val variables: VariableRegistry
            get() = this.notClosed { references.Registry(this) }

        override fun <R> nested(
            name: String,
            block: Compilation.() -> R
        ): R = nestedCompilation(this, name, block)
    }

    override fun <R> nested(
        name: String,
        block: Compilation.() -> R
    ): R = nestedCompilation(this, name, block)

    ///////////////////////////////////////////////////////////////////////////
    // Nodes
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface Node {

        fun contribute(resolver: MarkerResolver, builder: Bytecode.Builder)
    }

    @JvmInline
    private class Leaf(private val provider: InstructionResolver) : Node {

        override fun contribute(resolver: MarkerResolver, builder: Bytecode.Builder) {
            builder.addInstruction(provider.run {
                resolver.resolve()
            })
        }
    }

    @JvmInline
    private value class Branch(private val nodes: List<Node>) : Node {

        override fun contribute(resolver: MarkerResolver, builder: Bytecode.Builder) {
            nodes.forEach { node ->
                node.contribute(resolver, builder)
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Block
    ///////////////////////////////////////////////////////////////////////////

    private inner class BlockImpl(
        override val name: String,
        private val nodes: MutableList<Node>
    ) : Block, UnsafeCloseableScope() {

        override fun addInstruction(resolver: InstructionResolver): Unit = notClosed {
            getAndIncrementChecking(::nextInstructionId) {
                "Reached the maximum number of instructions"
            }

            nodes.add(Leaf(resolver))
        }

        override fun <R> block(
            marker: Block.Marker,
            block: Block.() -> R
        ): R = notClosed {
            val childNodes = mutableListOf<Node>()
            val block = BlockImpl(marker.name, childNodes)

            blockIndexes[marker] = nextInstructionId
            _currentBlock = block
            val result = block(block)
            _currentBlock = this

            nodes.add(Branch(childNodes.toList()))
            return result
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Compile
    ///////////////////////////////////////////////////////////////////////////

    fun compile(symbolCollector: DebugSymbols.Collector?): ShuttleBinary = notClosed {
        check(_currentBlock == rootBlock) {
            "Cannot create program with a child block open"
        }

        rootBlock.close()
        references.close()

        inline fun <V : Variable<*>, reified T> List<V>.process(
            noinline setSymbol: DebugSymbols.Collector.(String) -> Unit,
            noinline transform: (V) -> T
        ): Array<T> = Array(size) { index ->
            val variable = get(index)
            symbolCollector?.setSymbol(variable.label)
            transform(variable)
        }

        val constants = references.constants.process(
            setSymbol = DebugSymbols.Collector::addConstant,
            transform = ConstantVariable<*>::value
        )

        val initializeds = references.initializeds.process(
            setSymbol = DebugSymbols.Collector::addInitialized,
            transform = InitializedVariable<*>::initialValue
        )

        val uninitializeds = references.uninitializeds.process(
            setSymbol = DebugSymbols.Collector::addUninitialized,
            transform = UninitializedVariable<*>::type
        )

        val importeds = references.importeds.process(
            setSymbol = DebugSymbols.Collector::addImported,
            transform = ImportedVariable<*>::type
        )

        val exporteds = references.exporteds.process(
            setSymbol = DebugSymbols.Collector::addExported,
            transform = ExportedVariable<*>::type
        )

        val markerResolver = MarkerResolver(
            blockIndexes = blockIndexes.toMap()
        )

        val code = Bytecode.build {
            rootBranch.contribute(markerResolver, this)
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
}