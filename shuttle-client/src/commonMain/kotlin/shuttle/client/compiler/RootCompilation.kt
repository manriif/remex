@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.instructions.InstructionResolver
import shuttle.client.compiler.instructions.SymbolResolver
import shuttle.client.compiler.references.ConstantVariable
import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.Variable
import shuttle.client.compiler.references.VariableRegistry
import shuttle.client.export.ExportMarker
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
                name: String,
                compute: (index: Short, name: String) -> V,
            ): V = notClosed {
                getAndIncrementChecking(::variableCount) {
                    "Reached the maximum number of variables"
                }

                val index = list.size.toShortChecking()
                val symbolName = "${compilation.name}@${compilation.currentBlock.name}#${name}"
                val variable = compute(index, symbolName)

                list.add(variable)
                return variable
            }

            override fun <T> createConstant(
                name: String,
                value: Value<T>
            ): ConstantVariable<T> = createVariable(
                compilation = compilation,
                list = constants,
                name = name
            ) { index, name ->
                ConstantVariable(index, name, value)
            }

            override fun <T> createInitialized(
                name: String,
                initialValue: Value<T>
            ): InitializedVariable<T> = createVariable(
                compilation = compilation,
                list = initializeds,
                name = name
            ) { index, name ->
                InitializedVariable(index, name, initialValue)
            }

            override fun <T> createUninitialized(
                name: String,
                type: ValueType<T>
            ): UninitializedVariable<T> = createVariable(
                compilation = compilation,
                list = uninitializeds,
                name = name
            ) { index, name ->
                UninitializedVariable(index, name, type)
            }

            override fun <T> createImported(
                name: String,
                type: ValueType<T>,
            ): ImportedVariable<T> = createVariable(
                compilation = compilation,
                list = importeds,
                name = name
            ) { index, name ->
                ImportedVariable(index, name, type)
            }

            override fun <T> createExported(
                marker: ExportMarker,
                type: ValueType<T>,
            ): ExportedVariable<T> = createVariable(
                compilation = compilation,
                list = exporteds,
                name = marker.name
            ) { index, name ->
                ExportedVariable(index, name, type, marker)
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nesting
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <R> namedCompilation(
        parent: Compilation,
        name: String,
        block: Compilation.() -> R
    ): R = NamedCompilation("${parent.name}.${name}").use(block)

    private inner class NamedCompilation(override val name: String) :
        Compilation,
        UnsafeCloseableScope() {

        override val currentBlock: Block
            get() = this.notClosed { this@RootCompilation.currentBlock }

        override val variables: VariableRegistry
            get() = this.notClosed { references.Registry(this) }

        override fun <R> named(
            name: String,
            block: Compilation.() -> R
        ): R = namedCompilation(this, name, block)
    }

    override fun <R> named(
        name: String,
        block: Compilation.() -> R
    ): R = namedCompilation(this, name, block)

    ///////////////////////////////////////////////////////////////////////////
    // Nodes
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface Node {

        fun contribute(resolver: SymbolResolver, builder: Bytecode.Builder)
    }

    @JvmInline
    private class Leaf(private val provider: InstructionResolver) : Node {

        override fun contribute(resolver: SymbolResolver, builder: Bytecode.Builder) {
            builder.addInstruction(provider.run {
                resolver.resolve()
            })
        }
    }

    @JvmInline
    private value class Branch(private val nodes: List<Node>) : Node {

        override fun contribute(resolver: SymbolResolver, builder: Bytecode.Builder) {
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

        override fun addInstruction(provider: InstructionResolver): Unit = notClosed {
            getAndIncrementChecking(::nextInstructionId) {
                "Reached the maximum number of instructions"
            }

            nodes.add(Leaf(provider))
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

        val variableIndexes = mutableMapOf<Variable<*>, Short>()

        inline fun <V : Variable<*>, reified T> List<V>.process(
            noinline setSymbol: DebugSymbols.Collector.(String) -> Unit,
            noinline transform: (V) -> T
        ): Array<T> = Array(size) { index ->
            val variable = get(index)
            variableIndexes[variable] = index.toShortChecking()
            symbolCollector?.setSymbol(variable.name)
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

        val symbolResolver = SymbolResolver(
            variableIndexes = variableIndexes.toMap(),
            blockIndexes = blockIndexes.toMap()
        )

        val code = Bytecode.build {
            rootBranch.contribute(symbolResolver, this)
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