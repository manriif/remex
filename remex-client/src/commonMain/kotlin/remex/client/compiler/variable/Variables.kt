/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.variable

import remex.client.compiler.block.Block
import remex.client.compiler.block.CurrentBlock
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.inShapeOf
import remex.client.compiler.reference.leavesOf
import remex.client.dsl.literal.NullLiterals
import remex.internal.instruction.ConstantLoadVariableInstruction
import remex.internal.instruction.LocalDeclareVariableInstruction
import remex.internal.instruction.LocalLoadVariableInstruction
import remex.internal.instruction.LocalStoreVariableInstruction
import remex.internal.value.Value
import remex.internal.value.ValueType
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KProperty

private const val SHAPELESS_VARIABLE = "This variable holds a Null that nothing shapes, so it " +
        "takes no other value. Declare it with a typed null, like Null(Int)."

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

    /**
     * A var is shared with the tasks launched after its declaration, like a captured Kotlin var.
     */
    fun initialize(block: Block<*>, property: KProperty<*>) {
        if (property is KMutableProperty<*>) {
            declare(block)
        } else {
            store(block)
        }
    }

    /**
     * Pops the value and puts it in a new cell, so tasks launched later share the variable.
     */
    fun declare(block: Block<*>) {
        block.addInstruction(LocalDeclareVariableInstruction(index))
    }

    /**
     * A value held in one local per leaf. Setting it stores the leaves of the new value, in the
     * shape of the held one, like Kotlin assigning null or a value that is not null to a nullable
     * type.
     */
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
            val held = this.value

            // A Null that nothing shapes, like the value of a Let whose transform always returns,
            // has no leaf, so its variable takes Null only, like a Kotlin variable typed Nothing?.
            if (held is NullLiterals) {
                return check(value is NullLiterals) { SHAPELESS_VARIABLE }
            }

            val leaves = leavesOf(value.inShapeOf(held))

            check(leaves.size == variables.size) {
                "A value of another shape cannot be stored"
            }

            leaves.zip(variables).forEach { [leaf, variable] ->
                leaf.operand.emit(current)
                variable.store(current)
            }
        }
    }
}
