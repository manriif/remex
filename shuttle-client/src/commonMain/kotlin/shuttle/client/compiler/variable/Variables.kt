package shuttle.client.compiler.variable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.PrimitiveReferenceInternal.Companion.impl
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.LocalLoadVariableInstruction
import shuttle.instruction.LocalStoreVariableInstruction
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * Base for all [Variable] implementations.
 */
internal sealed interface Variable<T> : Operand {

    val index: Short

    val name: String

    val symbol: String

    val type: ValueType<T>

    /**
     * Pushes the variable value into the stack.
     */
    override fun emit(block: Block<*>)
}

///////////////////////////////////////////////////////////////////////////
// Constant
///////////////////////////////////////////////////////////////////////////

internal class ConstantVariable<T>(
    override val index: Short,
    override val name: String,
    override val symbol: String,
    val value: Value<T>,
) : Variable<T> {

    override val type: ValueType<T>
        get() = value.type

    override fun emit(block: Block<*>) {
        block.addInstruction(ConstantLoadVariableInstruction(index))
    }
}

///////////////////////////////////////////////////////////////////////////
// Local
///////////////////////////////////////////////////////////////////////////

internal class LocalVariable<T>(
    override val index: Short,
    override val name: String,
    override val symbol: String,
    override val type: ValueType<T>
) : Variable<T> {

    override fun emit(block: Block<*>) {
        block.addInstruction(LocalLoadVariableInstruction(index))
    }

    /**
     * Pops the value from the stack and writes it to the variable location.
     */
    fun store(block: Block<*>) {
        block.addInstruction(LocalStoreVariableInstruction(index))
    }

    class Property<T, P : PrimitiveReference<T, P>>(
        private val block: Block<*>,
        private val variable: LocalVariable<T>,
        private val reference: P
    ) : ReadWriteProperty<Any?, P> {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): P = reference

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: P
        ) {
            value.impl.operand.emit(block)
            variable.store(block)
        }
    }
}
