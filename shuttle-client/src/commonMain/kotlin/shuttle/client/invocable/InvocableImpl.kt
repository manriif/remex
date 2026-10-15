package shuttle.client.invocable

import shuttle.bytecode.Symbols
import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ExportAdapterDescriptorScope
import shuttle.client.field.FieldDecoder
import shuttle.client.compiler.block.ReturnInterceptor
import shuttle.client.adapter.ImportAdapter
import shuttle.client.adapter.ImportAdapterConverterScope
import shuttle.client.field.FieldGetter
import shuttle.client.field.Field
import shuttle.client.stream.StreamField
import shuttle.client.compiler.Compilation
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.reference.Reference
import shuttle.client.program.CompiledProgram
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.instruction.LocalPushVariableInstruction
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
        val exports = linkedMapOf<KProperty1<Export, Reference<*>>, LocalVariable<*>>()
        val interceptor = ReturnInterceptor(exports)

        Compilation(interceptor).use { compilation ->
            val block = compilation.rootBlock
            val fields = mutableListOf<Field<Input, *>>()
            val streamFields = mutableListOf<StreamField<Input, *>>()

            val import = ImportAdapterConverterScope(
                registry = block.variables,
                rootMapper = FieldGetter.selfMapper(),
                fields = fields,
                streamFields = streamFields
            ).use { scope ->
                importAdapter.run { scope.convert() }
            }

            val export = ExportAdapterDescriptorScope(block.variables, exports).use { scope ->
                exportAdapter.run { scope.describe() }
            }

            expandInPlace(block, import, exports.values)

            val encoders = fields.associate { entry ->
                entry.variable.index to entry.toEncoder()
            }

            val streams = streamFields.map(StreamField<Input, *>::toStream)

            compilation.rootLabel.place()

            val decoders = exports.values.associate { variable ->
                block.addInstruction(LocalPushVariableInstruction(variable.index))
                variable.index to FieldDecoder(variable.type)
            }

            val symbolsBuilder = if (!invoker.debug) null else Symbols.builder()
            val binary = compilation.toBinary(symbolsBuilder)

            CompiledProgram(
                identifier = idGenerator.generate(),
                name = name,
                export = export,
                exportAdapter = exportAdapter,
                encoders = encoders,
                decoders = decoders,
                streams = streams,
                symbols = symbolsBuilder?.build(),
                binary = binary
            )
        }
    }

    abstract fun expandInPlace(
        block: Block<Export>,
        import: Import,
        exports: Collection<LocalVariable<*>>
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
