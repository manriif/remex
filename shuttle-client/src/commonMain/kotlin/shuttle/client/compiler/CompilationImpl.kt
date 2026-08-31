@file:OptIn(ExperimentalTypeInference::class)

package shuttle.client.compiler

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.bytecode.DebugSymbols
import shuttle.client.compiler.instructions.InstructionResolver
import shuttle.client.compiler.instructions.SymbolResolver
import shuttle.client.compiler.references.ExportedVariable
import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.Variable
import shuttle.client.export.ExportDecoder
import shuttle.client.export.ExportMapper
import shuttle.client.export.ExportMarker
import shuttle.client.import.ImportEncoder
import shuttle.client.import.ImportMapper
import shuttle.client.program.Program
import shuttle.closeable.UnsafeCloseableScope
import shuttle.getAndIncrementChecking
import shuttle.toShortChecking
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.experimental.ExperimentalTypeInference
import kotlin.jvm.JvmInline

internal class CompilationImpl<Imports>(override val name: String) :
    Compilation<Imports>,
    UnsafeCloseableScope() {

    private val rootNodes = mutableListOf<Node>()
    private val rootBranch = Branch(rootNodes)
    private val rootBlock = BlockImpl("<root>", rootNodes)
    private val variables = Variables<Imports>()

    private val blockIndexes = mutableMapOf<Block.Marker, Short>()

    private var _currentBlock = rootBlock
    private var nextInstructionId: Short = 0

    override val currentBlock: Block
        get() = notClosed { _currentBlock }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private class Variables<Imports> : UnsafeCloseableScope() {

        private var variableCount: Short = 0

        val initializeds = mutableListOf<InitializedVariable<*, *>>()
        val uninitializeds = mutableListOf<UninitializedVariable<*, *>>()
        val importeds = mutableListOf<ImportedVariable<Imports, *>>()
        val exporteds = mutableListOf<ExportedVariable<*, *>>()

        private inline fun <CImports, V : Variable<*, *>> createVariable(
            compilation: Compilation<CImports>,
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

        fun <CImports, T> createInitialized(
            compilation: Compilation<CImports>,
            variableName: String,
            initialValue: Value<T>
        ): InitializedVariable<CImports, T> = createVariable(
            list = initializeds,
            compilation = compilation,
            variableName = variableName,
            compute = { InitializedVariable(it, initialValue) }
        )

        fun <CImports, T> createImported(
            compilation: Compilation<CImports>,
            variableName: String,
            type: ValueType<T>,
            mapper: ImportMapper<CImports, T>,
        ): ImportedVariable<CImports, T> = createVariable(
            compilation = compilation,
            variableName = variableName,
            list = importeds,
            compute = { ImportedVariable(it, ImportEncoder(mapper, type)) }
        )

        fun <CImports, T> createUninitialized(
            compilation: Compilation<CImports>,
            variableName: String,
            type: ValueType<T>
        ): UninitializedVariable<CImports, T> = createVariable(
            compilation = compilation,
            variableName = variableName,
            list = uninitializeds,
            compute = { UninitializedVariable(it, type, ExportMarker(variableName)) }
        )

        fun <CImports, T> createExported(
            compilation: Compilation<CImports>,
            variableName: String,
            type: ValueType<T>
        ): Variable.Exported<CImports, T> = createVariable(
            compilation = compilation,
            variableName = variableName,
            list = exporteds,
            compute = { ExportedVariable(it, ExportDecoder(ExportMarker(variableName), type)) }
        )
    }

    override fun <T> createInitializedVariable(
        name: String,
        initialValue: Value<T>
    ): InitializedVariable<Imports, T> = variables.createInitialized(
        compilation = this,
        variableName = name,
        initialValue = initialValue
    )

    override fun <T> createImportedVariable(
        name: String,
        type: ValueType<T>,
        mapper: ImportMapper<Imports, T>
    ): ImportedVariable<Imports, T> = variables.createImported(
        compilation = this,
        variableName = name,
        type = type,
        mapper = mapper
    )

    override fun <T> createExportedVariable(
        name: String,
        type: ValueType<T>
    ): Variable.Exported<Imports, T> = variables.createExported(
        compilation = this,
        variableName = name,
        type = type
    )

    ///////////////////////////////////////////////////////////////////////////
    // Nesting
    ///////////////////////////////////////////////////////////////////////////

    private class ChildCompilation<Imports, CImports>(
        override val name: String,
        private val parent: Compilation<*>,
        private val variables: Variables<Imports>,
        private val exports: MutableList<UninitializedVariable<CImports, *>>
    ) : Compilation<CImports>,
        UnsafeCloseableScope() {

        override val currentBlock: Block
            get() = notClosed { parent.currentBlock }

        override fun <T> createInitializedVariable(
            name: String,
            initialValue: Value<T>
        ): InitializedVariable<CImports, T> = variables.createInitialized(
            compilation = this,
            variableName = name,
            initialValue = initialValue
        )

        override fun <T> createImportedVariable(
            name: String,
            type: ValueType<T>,
            mapper: ImportMapper<CImports, T>
        ): ImportedVariable<CImports, T> = variables.createImported(
            compilation = this,
            variableName = name,
            type = type,
            mapper = mapper
        )

        override fun <T> createExportedVariable(
            name: String,
            type: ValueType<T>
        ): Variable.Exported<CImports, T> = variables.createUninitialized(
            compilation = this,
            variableName = name,
            type = type
        ).also(exports::add)

        override fun <I, R> child(
            name: String,
            exports: MutableList<UninitializedVariable<CImports, *>>,
            block: Compilation<I>.() -> R
        ): R {
            val compilation = ChildCompilation<Imports, I>(
                name = "${this.name}.${name}",
                parent = this,
                variables = variables,
                exports = exports
            )

            return compilation.use(block)
        }
    }

    override fun <CImports, R> child(
        name: String,
        exports: MutableList<UninitializedVariable<Imports, *>>,
        block: Compilation<CImports>.() -> R
    ): R {
        val compilation = ChildCompilation<Imports, CImports>(
            name = "${this.name}.${name}",
            parent = this,
            variables = variables,
            exports = exports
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

    fun <Exports, Output> compile(
        identifier: Short,
        name: String,
        debug: Boolean,
        mapper: ExportMapper<Exports, Output>,
        export: Exports
    ): Program<Imports, Exports, Output> = notClosed {
        check(_currentBlock == rootBlock) {
            "Cannot create program with a child block open"
        }

        rootBlock.close()
        variables.close()

        val symbolsBuilder = if (!debug) null else DebugSymbols.builder()
        val variableIndexes = mutableMapOf<Variable<*, *>, Short>()
        val constants = mutableListOf<Value<*>>()
        val initializeds = mutableListOf<Value<*>>()

        variables.initializeds.forEach { variable ->
            if (variable.isConstant) {
                variableIndexes[variable] = constants.size.toShortChecking()
                constants.add(variable.initialValue)
                symbolsBuilder?.addConstant(variable.name)
            } else {
                variableIndexes[variable] = initializeds.size.toShortChecking()
                initializeds.add(variable.initialValue)
                symbolsBuilder?.addInitialized(variable.name)
            }
        }

        val uninitializeds = Array(variables.uninitializeds.size) { index ->
            variables.uninitializeds[index].let { variable ->
                symbolsBuilder?.addUninitialized(variable.name)
                variable.type
            }
        }

        val encoders = variables.importeds.mapIndexed { index, variable ->
            variableIndexes[variable] = index.toShortChecking()
            symbolsBuilder?.addImport(variable.name)
            variable.encoder
        }

        val decoders = variables.exporteds.mapIndexed { index, variable ->
            variableIndexes[variable] = index.toShortChecking()
            symbolsBuilder?.addImport(variable.name)
            variable.decoder
        }

        val imports = Array(encoders.size) { index ->
            encoders[index].type
        }

        val exports = Array(decoders.size) { index ->
            decoders[index].type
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
            mapper = mapper,
            encoders = encoders,
            decoders = decoders,
            symbols = symbolsBuilder?.build(),
            binary = ShuttleBinary(
                code = bytecode,
                constants = constants.toTypedArray(),
                initializeds = initializeds.toTypedArray(),
                uninitializeds = uninitializeds,
                imports = imports,
                exports = exports
            )
        )
    }
}