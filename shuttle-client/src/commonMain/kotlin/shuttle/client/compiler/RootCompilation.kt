@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.instructions.InstructionResolver
import shuttle.client.compiler.instructions.SymbolResolver
import shuttle.client.compiler.variables.ConstantVariable
import shuttle.client.compiler.variables.ExportedVariable
import shuttle.client.compiler.variables.ImportedVariable
import shuttle.client.compiler.variables.InitializedVariable
import shuttle.client.compiler.variables.UninitializedVariable
import shuttle.client.compiler.variables.VariableBase
import shuttle.client.export.Pusher
import shuttle.client.export.ExportMarker
import shuttle.client.export.Exporter
import shuttle.client.import.Puller
import shuttle.client.program.Program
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
    private val variables = Variables()

    private val blockIndexes = mutableMapOf<Block.Marker, Short>()

    private var _currentBlock = rootBlock
    private var nextInstructionId: Short = 0

    override val currentBlock: Block
        get() = notClosed { _currentBlock }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private class Variables : UnsafeCloseableScope() {

        private var variableCount: Short =  0

        val constants = mutableListOf<ConstantVariable<*>>()
        val initializeds = mutableListOf<InitializedVariable<*>>()
        val uninitializeds = mutableListOf<UninitializedVariable<*>>()
        val importeds = mutableListOf<ImportedVariable<*>>()
        val exporteds = mutableListOf<ExportedVariable<*>>()

        private inline fun <V : VariableBase<*>> createVariable(
            compilation: Compilation,
            variableName: String,
            list: MutableList<in V>,
            compute: (name: String) -> V,
        ): V = notClosed {
            getAndIncrementChecking(::variableCount) {
                "Reached the maximum number of variables"
            }

            val symbolName = "${compilation.name}@${compilation.currentBlock.name}#${variableName}"
            val variable = compute(symbolName)

            list.add(variable)
            return variable
        }

        fun <T> createConstant(
            compilation: Compilation,
            variableName: String,
            value: Value<T>
        ): ConstantVariable<T> = createVariable(
            compilation = compilation,
            variableName = variableName,
            list = constants,
            compute = { ConstantVariable(it, value) }
        )

        fun <T> createInitialized(
            compilation: Compilation,
            variableName: String,
            initialValue: Value<T>
        ): InitializedVariable<T> = createVariable(
            list = initializeds,
            compilation = compilation,
            variableName = variableName,
            compute = { InitializedVariable(it, initialValue) }
        )

        fun <T> createUninitialized(
            compilation: Compilation,
            variableName: String,
            type: ValueType<T>
        ): UninitializedVariable<T> = createVariable(
            compilation = compilation,
            variableName = variableName,
            list = uninitializeds,
            compute = { UninitializedVariable(it, type, ExportMarker(variableName)) }
        )

        fun <T> createImported(
            compilation: Compilation,
            variableName: String,
            type: ValueType<T>,
        ): ImportedVariable<T> = createVariable(
            compilation = compilation,
            variableName = variableName,
            list = importeds,
            compute = { ImportedVariable(it, type) }
        )

        fun <T> createExported(
            compilation: Compilation,
            variableName: String,
            type: ValueType<T>
        ): ExportedVariable<T> = createVariable(
            compilation = compilation,
            variableName = variableName,
            list = exporteds,
            compute = { ExportedVariable(it, type, ExportMarker(variableName)) }
        )
    }

    override fun <T> createConstantVariable(
        name: String,
        value: Value<T>
    ): ConstantVariable<T> = variables.createConstant(
        compilation = this,
        variableName = name,
        value = value
    )

    override fun <T> createInitializedVariable(
        name: String,
        initialValue: Value<T>
    ): InitializedVariable<T> = variables.createInitialized(
        compilation = this,
        variableName = name,
        initialValue = initialValue
    )

    override fun <T> createImportedVariable(
        name: String,
        type: ValueType<T>,
    ): ImportedVariable<T> = variables.createImported(
        compilation = this,
        variableName = name,
        type = type
    )

    override fun <T> createExportedVariable(
        name: String,
        type: ValueType<T>
    ): VariableBase.Exported<T> = variables.createExported(
        compilation = this,
        variableName = name,
        type = type
    )

    ///////////////////////////////////////////////////////////////////////////
    // Nesting
    ///////////////////////////////////////////////////////////////////////////

    private class NamedCompilation(
        override val name: String,
        private val parent: Compilation,
        private val variables: Variables
    ) : Compilation,
        UnsafeCloseableScope() {

        override val currentBlock: Block
            get() = notClosed { parent.currentBlock }

        override fun <T> createConstantVariable(
            name: String,
            value: Value<T>
        ): ConstantVariable<T> = variables.createConstant(
            compilation = this,
            variableName = name,
            value = value
        )

        override fun <T> createInitializedVariable(
            name: String,
            initialValue: Value<T>
        ): InitializedVariable<T> = variables.createInitialized(
            compilation = this,
            variableName = name,
            initialValue = initialValue
        )

        override fun <T> createImportedVariable(
            name: String,
            type: ValueType<T>,
        ): ImportedVariable<T> = variables.createImported(
            compilation = this,
            variableName = name,
            type = type
        )

        override fun <T> createExportedVariable(
            name: String,
            type: ValueType<T>
        ): VariableBase.Exported<T> = variables.createUninitialized(
            compilation = this,
            variableName = name,
            type = type
        )

        override fun <R> named(
            name: String,
            block: Compilation.() -> R
        ): R {
            val compilation = NamedCompilation(
                name = "${this.name}.${name}",
                parent = this,
                variables = variables
            )

            return compilation.use(block)
        }
    }

    override fun <R> named(
        name: String,
        block: Compilation.() -> R
    ): R {
        val compilation = NamedCompilation(
            name = "${this.name}.${name}",
            parent = this,
            variables = variables
        )

        return compilation.use(block)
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
    // Compile
    ///////////////////////////////////////////////////////////////////////////

    fun <Input, Export, Output> compile(
        identifier: Short,
        name: String,
        debug: Boolean,
        export: Export,
        exporter: Exporter<Export, Output>,
        pullMap: Map<ImportedVariable<*>, Puller<Input, *>>,
        pushMap: Map<ExportedVariable<*>, Pusher<*>>,
    ): Program<Input, Export, Output> = notClosed {
        check(_currentBlock == rootBlock) {
            "Cannot create program with a child block open"
        }

        rootBlock.close()
        variables.close()

        val symbolsBuilder = if (!debug) null else DebugSymbols.builder()
        val variableIndexes = mutableMapOf<VariableBase<*>, Short>()

        val constants = Array(variables.constants.size) { index ->
            variables.constants[index].let { variable ->
                variableIndexes[variable] = index.toShortChecking()
                symbolsBuilder?.addConstant(variable.name)
                variable.value
            }
        }

        val initializeds = Array(variables.initializeds.size) { index ->
            variables.initializeds[index].let { variable ->
                variableIndexes[variable] = index.toShortChecking()
                symbolsBuilder?.addInitialized(variable.name)
                variable.initialValue
            }
        }

        val uninitializeds = Array(variables.uninitializeds.size) { index ->
            variables.uninitializeds[index].let { variable ->
                variableIndexes[variable] = index.toShortChecking()
                symbolsBuilder?.addUninitialized(variable.name)
                variable.type
            }
        }

        val pullers = variables.importeds.mapIndexed { index, variable ->
            variableIndexes[variable] = index.toShortChecking()
            symbolsBuilder?.addImport(variable.name)
            checkNotNull(pullMap[variable])
        }

        val pushers = variables.exporteds.mapIndexed { index, variable ->
            variableIndexes[variable] = index.toShortChecking()
            symbolsBuilder?.addExport(variable.name)
            checkNotNull(pushMap[variable])
        }

        val imports = Array(variables.importeds.size) { index ->
            variables.importeds[index].type
        }

        val exports = Array(variables.exporteds.size) { index ->
            variables.exporteds[index].type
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
            export = export,
            exporter = exporter,
            pullers = pullers,
            pushers = pushers,
            symbols = symbolsBuilder?.build(),
            binary = ShuttleBinary(
                code = bytecode,
                constants = constants,
                initializeds = initializeds,
                uninitializeds = uninitializeds,
                imports = imports,
                exports = exports
            )
        )
    }
}