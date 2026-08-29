package shuttle.client.compiler.references

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instruction.InstructionResolver
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.external.ExportResolver
import shuttle.client.external.ImportResolver
import shuttle.client.helpers.NamedInstance
import shuttle.instruction.ConstantLoad
import shuttle.instruction.ExportStore
import shuttle.instruction.ImportLoad
import shuttle.instruction.Instruction
import shuttle.instruction.InitializedLoad
import shuttle.instruction.InitializedStore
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

    sealed interface Exportable<Imports, T> :
        Variable<Imports, T>,
        Reference.Exportable<Imports, T> {

        val type: ValueType<T>
    }

    sealed interface Loadable<Imports, T> :
        Variable<Imports, T>,
        Reference.Resolvable<Imports, T> {

        fun loadInstruction(index: Short): Instruction
    }

    sealed interface Storable<Imports, T> : Variable<Imports, T> {

        fun storeInstruction(index: Short): Instruction
    }
}

/**
 * Returns the symbol name of the variable named after [name] in the block [blockName] of the
 * compilation [compilationName].
 */
internal fun variableSymbolName(
    compilationName: String,
    blockName: String,
    name: String
): String = "$compilationName.$name#$blockName"

///////////////////////////////////////////////////////////////////////////
// Property
///////////////////////////////////////////////////////////////////////////

/**
 * Base for all [ReferenceProperty] implementations.
 */
internal abstract class VariableProperty<Imports, T, V : Variable<Imports, T>>(
    private val compilation: Compilation<Imports>,
    holder: NamedInstance.Holder<V>
) : ReferenceProperty<Imports, T> {

    protected val instance = NamedInstance(holder)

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
    Variable.Loadable<Imports, T>,
    Variable.Storable<Imports, T> {

    var isConstant = true
        private set

    override val type: ValueType<T>
        get() = initialValue.type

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
        compilation.variables.create(name, initialValue)
    }), ReferenceProperty.Local<Imports, T> {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Exportable<Imports, T> = instance.getOrCreate(property)

        private fun write(
            property: KProperty<*>,
            loadable: Variable.Loadable<Imports, T>
        ) {
            val local = instance.getOrCreate(property)

            addInstruction(VariableInstructionResolver.Load(loadable))
            addInstruction(VariableInstructionResolver.Store(local))

            if (local.isConstant) {
                local.isConstant = false
            }
        }

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Exportable<Imports, T>
        ) = write(
            property = property,
            loadable = when (value) {
                is InitializedVariable -> value
                is ImportedVariable<*, *> -> TODO()
                is UninitializedVariable<*, *> -> TODO()
            }
        )
    }
}

internal class UninitializedVariable<Imports, T>(
    override val name: String,
    override val type: ValueType<T>
) : Variable.Exportable<Imports, T>,
    Variable.Loadable<Imports, T>,
    Variable.Storable<Imports, T> {

    override fun loadInstruction(index: Short): Instruction = UninitializedLoad(index)

    override fun storeInstruction(index: Short): Instruction = UninitializedStore(index)
}

///////////////////////////////////////////////////////////////////////////
// Externals
///////////////////////////////////////////////////////////////////////////

internal class ImportedVariable<Imports, T>(
    override val name: String,
    val resolver: ImportResolver<Imports, T>
) : Reference.Imported<Imports, T>,
    Variable.Exportable<Imports, T>,
    Variable.Loadable<Imports, T> {

    private var isImported = false

    override val type: ValueType<T>
        get() = resolver.type

    override fun loadInstruction(index: Short): Instruction = ImportLoad(index)

    class Property<Imports, T>(
        compilation: Compilation<Imports>,
        resolver: ImportResolver<Imports, T>
    ) : VariableProperty<Imports, T, ImportedVariable<Imports, T>>(compilation, { name ->
        compilation.variables.create(name, resolver)
    }), ReferenceProperty.Imported<Imports, T> {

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
    val resolver: ExportResolver<T>
) : Variable.Storable<Imports, T> {

    override fun storeInstruction(index: Short): Instruction = ExportStore(index)
}