package shuttle.client.compiler.references

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.NamedSymbol
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.imports.Importer
import shuttle.client.imports.VariableImporter
import shuttle.instruction.ConstantLoadInstruction
import shuttle.instruction.ExportStoreInstruction
import shuttle.instruction.ImportLoadInstruction
import shuttle.instruction.InitializedLoadInstruction
import shuttle.instruction.InitializedStoreInstruction
import shuttle.instruction.LoadInstruction
import shuttle.instruction.StoreInstruction
import shuttle.instruction.UninitializedLoadInstruction
import shuttle.instruction.UninitializedStoreInstruction
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.reflect.KProperty

/**
 * Base for all [Variable] implementations.
 */
internal sealed interface Variable<T> : Reference<T> {

    val index: Short

    val name: String

    val label: String

    val type: ValueType<T>
}

internal sealed interface ReadableVariable<T> :
    Variable<T>,
    Reference.Readable<T>,
    ArgumentReference<T> {

    override fun createResolver(): Importer<T> = VariableImporter(this)

    fun loadInstruction(): LoadInstruction
}

internal sealed interface WritableVariable<T> : Variable<T> {

    fun storeInstruction(): StoreInstruction
}

///////////////////////////////////////////////////////////////////////////
// Globals
///////////////////////////////////////////////////////////////////////////

internal class ConstantVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    val value: Value<T>,
) : ReadableVariable<T> {

    override val type: ValueType<T>
        get() = value.type

    override fun loadInstruction(): LoadInstruction = ConstantLoadInstruction(index)

    class Property<T>(
        registry: VariableRegistry,
        value: Value<T>,
    ) : ReadOnlyVariableProperty<T> {

        private val instance = NamedSymbol { name ->
            registry.createConstant(name, value)
        }

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Readable<T> = instance.getOrCreate(property)
    }
}

internal class InitializedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    val initialValue: Value<T>,
) : ReadableVariable<T>,
    WritableVariable<T> {

    override val type: ValueType<T>
        get() = initialValue.type

    override fun loadInstruction(): LoadInstruction = InitializedLoadInstruction(index)

    override fun storeInstruction(): StoreInstruction = InitializedStoreInstruction(index)

    class Property<T>(
        private val block: Block,
        initialValue: Value<T>,
    ) : ReadWriteVariableProperty<T> {

        private val instance = NamedSymbol { name ->
            block.variables.createInitialized(name, initialValue)
        }

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): Reference.Readable<T> = instance.getOrCreate(property)

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Reference.Readable<T>
        ) {
            val loadable = when (value) {
                is ReadableVariable -> value
            }

            val storable = instance.getOrCreate(property)

            block.run {
                addInstruction(VariableInstructionResolver.Load(loadable))
                addInstruction(VariableInstructionResolver.Store(storable))
            }
        }
    }
}

internal class UninitializedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    override val type: ValueType<T>
) : ReadableVariable<T>,
    WritableVariable<T> {

    override fun loadInstruction(): LoadInstruction = UninitializedLoadInstruction(index)

    override fun storeInstruction(): StoreInstruction = UninitializedStoreInstruction(index)
}

///////////////////////////////////////////////////////////////////////////
// Externals
///////////////////////////////////////////////////////////////////////////

internal class ImportedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    override val type: ValueType<T>,
) : ReadableVariable<T> {

    override fun loadInstruction(): LoadInstruction = ImportLoadInstruction(index)
}

internal class ExportedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    override val type: ValueType<T>
) : WritableVariable<T> {

    override fun storeInstruction(): StoreInstruction = ExportStoreInstruction(index)
}