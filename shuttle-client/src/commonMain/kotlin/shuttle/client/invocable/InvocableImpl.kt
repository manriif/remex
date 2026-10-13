package shuttle.client.invocable

import shuttle.bytecode.Symbols
import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ExportAdapterDescriptorScope
import shuttle.client.adapter.ExportDecoder
import shuttle.client.adapter.ExportEntry
import shuttle.client.adapter.ExportInterceptor
import shuttle.client.adapter.ImportAdapter
import shuttle.client.adapter.ImportAdapterConverterScope
import shuttle.client.adapter.ImportEncoder
import shuttle.client.adapter.ImportEntry
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.program.CompiledProgram
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.instruction.UninitializedPushVariableInstruction
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty1

internal sealed class InvocableImpl<Input, Import, Export : Any, Output>(
    private val invoker: Invoker,
    idGenerator: ProgramIdentifierGenerator,
    val name: String,
    importAdapter: ImportAdapter<Input, Import>,
    val exportAdapter: ExportAdapter<Export, Output>
) : Invocable<Input, Import, Export, Output> {

    private val program = lazy {
        val exports = linkedMapOf<KProperty1<Export, PrimitiveReference<*, *>>, ExportEntry<*>>()
        val interceptor = ExportInterceptor(exports)

        Compilation(interceptor).use { compilation ->
            val block = compilation.rootBlock
            val imports = linkedMapOf<KProperty1<Input, *>, ImportEntry<Input, *>>()

            val import = ImportAdapterConverterScope(block.variables, imports).use { scope ->
                importAdapter.run { scope.convert() }
            }

            val export = ExportAdapterDescriptorScope(block.variables, exports).use { scope ->
                exportAdapter.run { scope.describe() }
            }

            expandInPlace(block, import, exports.values.map { it.variable })

            val pullers = imports.values.associate { entry ->
                entry.run { variable.index to ImportEncoder(property, variable.type) }
            }

            compilation.rootLabel.place()

            val pushers = exports.values.associate { entry ->
                entry.run {
                    block.addInstruction(UninitializedPushVariableInstruction(variable.index))
                    variable.index to ExportDecoder(reference)
                }
            }

            val symbolsBuilder = if (!invoker.debug) null else Symbols.builder()
            val binary = compilation.toBinary(symbolsBuilder)

            CompiledProgram(
                identifier = idGenerator.generate(),
                name = name,
                export = export,
                exportAdapter = exportAdapter,
                encoders = pullers,
                decoders = pushers,
                symbols = symbolsBuilder?.build(),
                binary = binary
            )
        }
    }

    abstract fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: Collection<UninitializedVariable<*>>
    )

    final override fun invoke(input: Input): Invocation<Output> = invoker(program, input)

    final override fun toString(): String = program.value.toString()

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val <A, B, C : Any, D> Invocable<A, B, C, D>.impl: InvocableImpl<A, B, C, D>
            get() = when (this) {
                is InvocableImpl -> this
            }
    }
}

///////////////////////////////////////////////////////////////////////////
// Provider
///////////////////////////////////////////////////////////////////////////

/**
 * Creates the [Invocable] when the property is declared.
 * The property name becomes the invocable name.
 */
internal fun <Input, Import, Export, Output> invocableProvider(
    create: (name: String) -> Invocable<Input, Import, Export, Output>
): Invocable.Provider<Input, Import, Export, Output> = PropertyDelegateProvider { _, property ->
    val invocable = create(property.name)
    ReadOnlyProperty { _, _ -> invocable }
}
