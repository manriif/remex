package shuttle.client.compiler.variable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.CurrentBlock
import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.LocalDeclareVariableInstruction
import shuttle.instruction.LocalLoadVariableInstruction
import shuttle.instruction.LocalStoreVariableInstruction
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KProperty

/**
 * Base for all [Variable] implementations.
 */
internal sealed interface Variable<T> : Operand {

    val index: Short

    val name: String

    val scope: String

    val type: ValueType<T>

    /**
     * Pushes the variable value into the stack.
     */
    override fun emit(block: Block<*>)
}

///////////////////////////////////////////////////////////////////////////
// Constant
///////////////////////////////////////////////////////////////////////////

internal class ConstantVariable<T : Any>(
    override val index: Short,
    override val name: String,
    override val scope: String,
    val value: Value.Builtin<T>,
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
    override var name: String,
    override var scope: String,
    override val type: ValueType<T>,
    var temporary: Boolean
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

    // A var is shared with the tasks launched after its declaration, like a captured Kotlin var.
    fun initialize(block: Block<*>, property: KProperty<*>) {
        if (property is KMutableProperty<*>) {
            // Pops the value and puts it in a new cell, so tasks launched later share the variable.
            block.addInstruction(LocalDeclareVariableInstruction(index))
        } else {
            store(block)
        }
    }

    class Property<R : Reference>(
        private val currentBlock: CurrentBlock,
        private val variable: LocalVariable<*>,
        private val reference: R
    ) : ReadWriteProperty<Any?, R> {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): R = reference

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: R
        ) {
            val current = currentBlock()
            value.referenceImpl.operand.emit(current)
            variable.store(current)
        }
    }
}
