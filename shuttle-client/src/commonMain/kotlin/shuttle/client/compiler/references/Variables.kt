package shuttle.client.compiler.references

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.primitives.Primitive
import shuttle.client.helpers.LazyPropertyInitializer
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

    fun loadInstruction(): LoadInstruction
}

internal sealed interface WritableVariable<T> : Variable<T> {

    fun storeInstruction(): StoreInstruction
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

    override fun loadInstruction(): LoadInstruction = ConstantLoadInstruction(index)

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

    override fun loadInstruction(): LoadInstruction = InitializedLoadInstruction(index)

    override fun storeInstruction(): StoreInstruction = InitializedStoreInstruction(index)
}

internal class UninitializedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    override val type: ValueType<T>
) : LocalVariable<T> {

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