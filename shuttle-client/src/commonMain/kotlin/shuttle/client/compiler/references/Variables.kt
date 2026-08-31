package shuttle.client.compiler.references

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.NamedSymbol
import shuttle.client.compiler.instructions.InstructionResolver
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.export.ExportDecoder
import shuttle.client.export.ExportMarker
import shuttle.client.import.ImportEncoder
import shuttle.client.import.ImportMapper
import shuttle.instruction.ConstantLoad
import shuttle.instruction.ExportStore
import shuttle.instruction.ImportLoad
import shuttle.instruction.InitializedLoad
import shuttle.instruction.InitializedStore
import shuttle.instruction.Instruction
import shuttle.instruction.UninitializedLoad
import shuttle.instruction.UninitializedStore
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.reflect.KProperty

/**
 * Base for all [Variable] implementations.
 */
internal sealed interface Variable<Imports, T> : Reference<Imports, T> {

    val name: String

    sealed interface Resolvable<Imports, T> :
        ResolvableReference<Imports, T>,
        Variable<Imports, T>

    sealed interface Exportable<Imports, T> :
        Variable<Imports, T>,
        Reference.Exportable<Imports, T> {

        val type: ValueType<T>
    }

    sealed interface Loadable<Imports, T> : Resolvable<Imports, T> {

        fun loadInstruction(index: Short): Instruction
    }

    sealed interface Storable<Imports, T> : Variable<Imports, T> {

        fun storeInstruction(index: Short): Instruction
    }

    sealed interface Importable<Imports, T> :
        Loadable<Imports, T>,
        Reference.Importable<Imports, T>

    sealed interface Exported<Imports, T> : Storable<Imports, T> {

        val marker: ExportMarker
    }
}

///////////////////////////////////////////////////////////////////////////
// Property
///////////////////////////////////////////////////////////////////////////

/**
 * Base for all [ReadOnlyReferenceProperty] implementations.
 */
internal abstract class VariableProperty<Imports, T, V : Variable<Imports, T>>(
    private val compilation: Compilation<Imports>,
    holder: NamedSymbol.Holder<V>
) {

    protected val instance = NamedSymbol(holder)

    protected fun addInstruction(resolver: InstructionResolver) {
        compilation.currentBlock.addInstruction(resolver)
    }
}

///////////////////////////////////////////////////////////////////////////
// Locals
///////////////////////////////////////////////////////////////////////////

internal class InitializedVariable<Imports, T>(
    override val name: String,
    val initialValue: Value<T>,
) : Variable.Exportable<Imports, T>,
    Variable.Importable<Imports, T>,
    Variable.Loadable<Imports, T>,
    Variable.Storable<Imports, T> {

    var isConstant = true
        private set

    override val type: ValueType<T>
        get() = initialValue.type

    override fun toMapper(): ImportMapper<Imports, T> {
        TODO("Not yet implemented")
    }

    override fun loadInstruction(index: Short): Instruction = if (isConstant) {
        ConstantLoad(index)
    } else {
        InitializedLoad(index)
    }

    override fun storeInstruction(index: Short): Instruction = InitializedStore(index)

    class Property<Imports, T>(
        compilation: Compilation<Imports>,
        initialValue: Value<T>,
    ) : VariableProperty<Imports, T, InitializedVariable<Imports, T>>(compilation, { name ->
        compilation.createInitializedVariable(name, initialValue)
    }), ReadWriteReferenceProperty<Imports, T> {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Exportable<Imports, T> = instance.getOrCreate(property)

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Importable<Imports, T>
        ) {
            val loadable = when (value) {
                is Variable.Importable -> value
            }

            val local = instance.getOrCreate(property)

            addInstruction(VariableInstructionResolver.Load(loadable))
            addInstruction(VariableInstructionResolver.Store(local))

            if (local.isConstant) {
                local.isConstant = false
            }
        }
    }
}

internal class UninitializedVariable<Imports, T>(
    override val name: String,
    override val type: ValueType<T>,
    override val marker: ExportMarker
) : Variable.Exportable<Imports, T>,
    Variable.Exported<Imports, T>,
    Variable.Loadable<Imports, T>,
    Variable.Storable<Imports, T> {

    override fun toMapper(): ImportMapper<Imports, T> {
        TODO("Not yet implemented")
    }

    override fun loadInstruction(index: Short): Instruction = UninitializedLoad(index)

    override fun storeInstruction(index: Short): Instruction = UninitializedStore(index)
}

///////////////////////////////////////////////////////////////////////////
// Externals
///////////////////////////////////////////////////////////////////////////

internal class ImportedVariable<Imports, T>(
    override val name: String,
    val encoder: ImportEncoder<Imports, T>,
) : Variable.Importable<Imports, T>,
    Variable.Exportable<Imports, T>,
    Variable.Loadable<Imports, T> {

    private var isImported = false

    override val type: ValueType<T>
        get() = encoder.type

    override fun loadInstruction(index: Short): Instruction = ImportLoad(index)

    override fun toMapper(): ImportMapper<Imports, T> = encoder.mapper

    class Property<Imports, T>(
        compilation: Compilation<Imports>,
        type: ValueType<T>,
        parent: ResolvableReference<>
    ) : VariableProperty<Imports, T, ImportedVariable<Imports, T>>(compilation, { name ->
        compilation.createImportedVariable(name, type, mapper)
    }), ReadOnlyReferenceProperty<Imports, T> {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Exportable<Imports, T> {
            val import = instance.getOrCreate(property)

            if (!import.isImported) {
                addInstruction(VariableInstructionResolver.Pull(import))
                import.isImported = true
            }

            return import
        }
    }
}

internal class ExportedVariable<Imports, T>(
    override val name: String,
    val decoder: ExportDecoder<T>
) : Variable.Exported<Imports, T> {

    override val marker: ExportMarker
        get() = decoder.marker

    override fun storeInstruction(index: Short): Instruction = ExportStore(index)
}