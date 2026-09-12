package shuttle.client.compiler.references

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.primitives.Primitive
import shuttle.client.helpers.LazyPropertyInitializer
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.ExportStoreVariableInstruction
import shuttle.instruction.ImportLoadVariableInstruction
import shuttle.instruction.InitializedLoadVariableInstruction
import shuttle.instruction.InitializedStoreVariableInstruction
import shuttle.instruction.LoadVariableInstruction
import shuttle.instruction.StoreVariableInstruction
import shuttle.instruction.UninitializedLoadVariableInstruction
import shuttle.instruction.UninitializedStoreVariableInstruction
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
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

internal sealed interface ReadableVariable<T> : Variable<T> {

    fun loadInstruction(): LoadVariableInstruction
}

internal sealed interface WritableVariable<T> : Variable<T> {

    fun storeInstruction(): StoreVariableInstruction
}

///////////////////////////////////////////////////////////////////////////
// Constant
///////////////////////////////////////////////////////////////////////////

internal class ConstantVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    val value: Value<T>,
) : ReadableVariable<T> {

    override val type: ValueType<T>
        get() = value.type

    override fun loadInstruction(): LoadVariableInstruction = ConstantLoadVariableInstruction(index)

    class Property<T, P : Primitive<T>>(
        registry: VariableRegistry,
        value: Value<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P
    ) : ReadOnlyProperty<Any?, P> {

        private val instance = LazyPropertyInitializer { name ->
            primitiveConstructor(registry.createConstant(name, value))
        }

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): P = instance.getOrCreate(property)
    }
}

///////////////////////////////////////////////////////////////////////////
// Local
///////////////////////////////////////////////////////////////////////////

internal sealed interface LocalVariable<T> : ReadableVariable<T>, WritableVariable<T> {

    open class Property<T, P : Primitive<T>>(
        private val block: Block,
        primitiveConstructor: (ReadableVariable<T>) -> P,
        holder: LazyPropertyInitializer.Holder<LocalVariable<T>>
    ) : ReadWriteProperty<Any?, P> {

        private val instance = LazyPropertyInitializer { name ->
            holder.create(name).let { variable ->
                variable to primitiveConstructor(variable)
            }
        }

        final override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): P = instance.getOrCreate(property).second

        final override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: P
        ) {
            val storable = instance.getOrCreate(property).first

            block.run {
                addInstruction(VariableInstructionResolver.Load(value.variable))
                addInstruction(VariableInstructionResolver.Store(storable))
            }
        }
    }
}

internal class InitializedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    val initialValue: Value<T>,
) : LocalVariable<T> {

    override val type: ValueType<T>
        get() = initialValue.type

    override fun loadInstruction(): LoadVariableInstruction = InitializedLoadVariableInstruction(index)

    override fun storeInstruction(): StoreVariableInstruction = InitializedStoreVariableInstruction(index)
}

internal class UninitializedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    override val type: ValueType<T>
) : LocalVariable<T> {

    override fun loadInstruction(): LoadVariableInstruction = UninitializedLoadVariableInstruction(index)

    override fun storeInstruction(): StoreVariableInstruction = UninitializedStoreVariableInstruction(index)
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

    override fun loadInstruction(): LoadVariableInstruction = ImportLoadVariableInstruction(index)
}

internal class ExportedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    override val type: ValueType<T>
) : WritableVariable<T> {

    override fun storeInstruction(): StoreVariableInstruction = ExportStoreVariableInstruction(index)
}