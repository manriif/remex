package shuttle.client.compiler.variable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.CurrentBlock
import shuttle.client.compiler.reference.leavesOf
import shuttle.client.compiler.block.Operand
import shuttle.internal.instruction.ConstantLoadVariableInstruction
import shuttle.internal.instruction.LocalDeclareVariableInstruction
import shuttle.internal.instruction.LocalLoadVariableInstruction
import shuttle.internal.instruction.LocalStoreVariableInstruction
import shuttle.internal.value.Value
import shuttle.internal.value.ValueType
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
            declare(block)
        } else {
            store(block)
        }
    }

    // Pops the value and puts it in a new cell, so tasks launched later share the variable.
    fun declare(block: Block<*>) {
        block.addInstruction(LocalDeclareVariableInstruction(index))
    }

    // A value held in one local per leaf. Setting it stores the leaves of the new value.
    class Property<T>(
        private val currentBlock: CurrentBlock,
        private val variables: List<LocalVariable<*>>,
        private val value: T
    ) : ReadWriteProperty<Any?, T> {

        override fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): T = value

        override fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: T
        ) {
            val current = currentBlock()
            val leaves = leavesOf(value)

            check(leaves.size == variables.size) {
                "A value of another shape cannot be stored"
            }

            leaves.zip(variables).forEach { (leaf, variable) ->
                leaf.operand.emit(current)
                variable.store(current)
            }
        }
    }
}
