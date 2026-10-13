package shuttle.client.compiler.variable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.PrimitiveReferenceInternal.Companion.impl
import shuttle.client.internal.LazyPropertyInitializer
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.InitializedLoadVariableInstruction
import shuttle.instruction.InitializedStoreVariableInstruction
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
internal sealed interface Variable<T> {

    val index: Short

    val name: String

    val symbol: String

    val type: ValueType<T>
}

internal sealed interface ReadableVariable<T> : Variable<T>, Operand {

    /**
     * Pushes the variable value into the stack.
     */
    override fun emit(block: Block<*>)
}

internal sealed interface WritableVariable<T> : Variable<T> {

    /**
     * Pops the value from the stack and writes it to the variable location.
     */
    fun store(block: Block<*>)
}

///////////////////////////////////////////////////////////////////////////
// Constant
///////////////////////////////////////////////////////////////////////////

internal class ConstantVariable<T>(
    override val index: Short,
    override val name: String,
    override val symbol: String,
    val value: Value<T>,
) : ReadableVariable<T> {

    override val type: ValueType<T>
        get() = value.type

    override fun emit(block: Block<*>) {
        block.addInstruction(ConstantLoadVariableInstruction(index))
    }

    class Property<T, R : PrimitiveReference<T, R>>(
        registry: VariableRegistry,
        value: Value<T>,
        factory: (ReadableVariable<T>) -> R
    ) : ReadOnlyProperty<Any?, R> {

        private val instance = LazyPropertyInitializer { name ->
            factory(registry.createConstant(name, value))
        }

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): R = instance.getOrCreate(property)
    }
}

///////////////////////////////////////////////////////////////////////////
// Local
///////////////////////////////////////////////////////////////////////////

internal sealed interface LocalVariable<T> : ReadableVariable<T>, WritableVariable<T> {

    open class Property<T, R : PrimitiveReference<T, R>>(
        private val block: Block<*>,
        factory: (ReadableVariable<T>) -> R,
        holder: LazyPropertyInitializer.Holder<LocalVariable<T>>
    ) : ReadWriteProperty<Any?, R> {

        private val instance = LazyPropertyInitializer { name ->
            holder.create(name).let { variable ->
                variable to factory(variable)
            }
        }

        final override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): R = instance.getOrCreate(property).second

        final override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: R
        ) {
            value.impl.operand.emit(block)
            instance.getOrCreate(property).first.store(block)
        }
    }
}

internal class InitializedVariable<T>(
    override val index: Short,
    override val name: String,
    override val symbol: String,
    val initialValue: Value<T>,
) : LocalVariable<T> {

    override fun emit(block: Block<*>) {
        block.addInstruction(InitializedLoadVariableInstruction(index))
    }

    override fun store(block: Block<*>) {
        block.addInstruction(InitializedStoreVariableInstruction(index))
    }

    override val type: ValueType<T>
        get() = initialValue.type
}

internal class UninitializedVariable<T>(
    override val index: Short,
    override val name: String,
    override val symbol: String,
    override val type: ValueType<T>
) : LocalVariable<T> {

    override fun emit(block: Block<*>) {
        block.addInstruction(UninitializedLoadVariableInstruction(index))
    }

    override fun store(block: Block<*>) {
        block.addInstruction(UninitializedStoreVariableInstruction(index))
    }
}