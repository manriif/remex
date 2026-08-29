@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.instruction.SymbolResolver
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.Variable
import shuttle.client.compiler.references.VariableContainer
import shuttle.client.compiler.references.variableSymbolName
import shuttle.client.external.ImportResolver
import shuttle.client.external.Instantiator
import shuttle.client.program.Program
import shuttle.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking
import shuttle.toShortChecking
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.experimental.ExperimentalTypeInference
import kotlin.jvm.JvmInline
import kotlin.reflect.KMutableProperty0

internal class RootCompilation<Imports>(override val name: String) :
    Compilation<Imports>,
    UnsafeCloseableScope() {

    private val rootNodes = mutableListOf<Node>()
    private val rootBranch = Branch(rootNodes)
    private val rootBlock = BlockImpl("<root>", rootNodes)

    private val blockIndexes = mutableMapOf<Block.Marker, Short>()
    private val initializedVariables = mutableListOf<InitializedVariable<Imports, *>>()
    private val importedVariables = mutableListOf<ImportedVariable<Imports, *>>()
    private val exportedVariables = mutableListOf<ExportedVariable<Imports, *>>()

    private var _currentBlock = rootBlock
    private var nextInstructionId: Short = 0
    private var localVariableCount: Short = 0
    private var importedVariableCount: Short = 0
    private var exportedVariableCount: Short = 0

    override val variables: VariableContainer<Imports> = Variables()

    override val currentBlock: Block
        get() = notClosed { _currentBlock }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private inner class Variables : VariableContainer<Imports> {

        private inline fun <V : Variable<*, *>> create(
            counter: KMutableProperty0<Short>,
            list: MutableList<in V>,
            baseName: String,
            noinline lazyMessage: () -> String,
            compute: (name: String) -> V,
        ): V = notClosed {
            getAndIncrementChecking(counter, lazyMessage)

            val variableName = variableSymbolName(name, _currentBlock.name, name)
            val variable = compute(variableName)

            list.add(variable)
            return variable
        }

        override fun <T> create(
            name: String,
            initialValue: Value<T>
        ): InitializedVariable<Imports, T> = create(
            counter = ::localVariableCount,
            list = initializedVariables,
            baseName = name,
            lazyMessage = { "Reached the maximum number of local variables" },
            compute = { InitializedVariable(it, initialValue) }
        )

        override fun <T> create(
            name: String,
            resolver: ImportResolver<Imports, T>
        ): ImportedVariable<Imports, T> = create(
            counter = ::importedVariableCount,
            list = importedVariables,
            baseName = name,
            lazyMessage = { "Reached the maximum number of imported variables" },
            compute = { ImportedVariable(it, resolver) }
        )

        override fun <T> create(
            name: String,
            ref: Reference.Exportable<Imports, T>
        ): Variable.Storable<Imports, T> = create(
            counter = ::exportedVariableCount,
            list = exportedVariables,
            baseName = name,
            lazyMessage = { "Reached the maximum number of exported variables" },
            compute = { ExportedVariable(it, resolver) }
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nodes
    ///////////////////////////////////////////////////////////////////////////

    private sealed interface Node {

        fun contribute(resolver: SymbolResolver, builder: Bytecode.Builder)
    }

    @JvmInline
    private value class Leaf(private val provider: InstructionResolver) : Node {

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
    // Compilation
    ///////////////////////////////////////////////////////////////////////////

    fun <Exports> compile(
        identifier: Short,
        name: String,
        debug: Boolean,
        instantiator: Instantiator<Exports>
    ): Program<Imports, Exports> = notClosed {
        check(_currentBlock == rootBlock) {
            "Cannot create program with a child block open"
        }

        rootBlock.close()

        val symbolsBuilder = if (!debug) null else DebugSymbols.builder()
        val variableIndexes = mutableMapOf<Variable<*, *>, Short>()
        val constants = mutableListOf<Value<*>>()
        val locals = mutableListOf<Value<*>>()
        val imports = mutableListOf<ValueType<*>>()
        val exports = mutableListOf<ValueType<*>>()

        initializedVariables.forEach { variable ->
            if (variable.isConstant) {
                variableIndexes[variable] = constants.size.toShortChecking()
                constants.add(variable.initialValue)
                symbolsBuilder?.addConstant(variable.name)
            } else {
                variableIndexes[variable] = locals.size.toShortChecking()
                locals.add(variable.initialValue)
                symbolsBuilder?.addLocal(variable.name)
            }
        }

        val importResolvers = importedVariables.mapIndexed { index, variable ->
            variableIndexes[variable] = index.toShortChecking()
            symbolsBuilder?.addImport(variable.name)
            variable.resolver
        }

        val exportResolvers = exportedVariables.mapIndexed { index, variable ->
            rootNodes.add(Leaf(VariableInstructionResolver.Push(variable)))
            variableIndexes[variable] = index.toShortChecking()
            symbolsBuilder?.addImport(variable.name)
            variable.resolver
        }

        val symbolResolver = SymbolResolver(
            variableIndexes = variableIndexes.toMap(),
            blockIndexes = blockIndexes.toMap()
        )

        val bytecode = Bytecode.build {
            rootBranch.contribute(symbolResolver, this)
        }

        return Program(
            identifier = identifier,
            name = name,
            instantiator = instantiator,
            importResolvers = importResolvers,
            exportResolvers = exportResolvers,
            symbols = symbolsBuilder?.build(),
            binary = ShuttleBinary(
                code = bytecode,
                constants = constants,
                initialized = locals.toList(),
                imports = imports.toList(),
                exports = exports.toList()
            )
        )
    }
}