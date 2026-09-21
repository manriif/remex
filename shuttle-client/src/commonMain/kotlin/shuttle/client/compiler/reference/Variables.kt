package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.helpers.LazyPropertyInitializer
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

internal sealed interface ReadableVariable<T> : Variable<T>, StackValueSource {

    override fun push(block: Block) {
        block.addInstruction(VariableInstructionResolver.Load(this))
    }
}

internal sealed interface WritableVariable<T> : Variable<T>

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

    class Property<T, R : Reference<T>>(
        registry: VariableRegistry,
        value: Value<T>,
        primitiveConstructor: (ReadableVariable<T>) -> R
    ) : ReadOnlyProperty<Any?, R> {

        private val instance = LazyPropertyInitializer { name ->
            primitiveConstructor(registry.createConstant(name, value))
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

    open class Property<T, S : StackValueSource, R : Reference.Primitive<T>>(
        private val block: Block,
        primitiveConstructor: (ReadableVariable<T>) -> R,
        holder: LazyPropertyInitializer.Holder<LocalVariable<T>>
    ) : ReadWriteProperty<Any?, S> {

        private val instance = LazyPropertyInitializer { name ->
            holder.create(name).let { variable ->
                variable to primitiveConstructor(variable)
            }
        }

        final override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): R = instance.getOrCreate(property).second

        final override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: S
        ) {
            val storable = instance.getOrCreate(property).first

            value.push(block)
            block.addInstruction(VariableInstructionResolver.Store(storable))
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
}

internal class UninitializedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    override val type: ValueType<T>
) : LocalVariable<T>

///////////////////////////////////////////////////////////////////////////
// Externals
///////////////////////////////////////////////////////////////////////////

internal class ImportedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    override val type: ValueType<T>,
) : ReadableVariable<T>

internal class ExportedVariable<T>(
    override val index: Short,
    override val name: String,
    override val label: String,
    override val type: ValueType<T>
) : WritableVariable<T>