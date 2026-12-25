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
package remex.server.interpreter

import remex.internal.RemexBinary
import remex.internal.instruction.CallInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.LocalPullVariableInstruction
import remex.internal.instruction.LocalPushVariableInstruction
import remex.internal.instruction.LocalStoreVariableInstruction
import remex.internal.session.Layout
import remex.internal.session.ProgramLayouts
import remex.internal.value.ValueType

/**
 * A program as the client installed it, decoded once and shared by its invocations.
 */
internal class InstalledProgram(binary: RemexBinary) {

    val instructions: List<Instruction> = binary.code.instructions().toList()
    private val constants = binary.constants.map { RuntimeValue.of(it.type, it.value) }
    val locals: List<ValueType<*>> = binary.locals
    val layouts: ProgramLayouts = binary.layouts

    // The place of the input of each local among the inputs, and the layout of the export of
    // each local, by local, so a pull and a push cost no lookup by key.
    private val inputPlaces = IntArray(slots(layouts.inputs.map { it.local })) { -1 }
    private val exportLayouts = arrayOfNulls<Layout>(slots(layouts.exports.keys))

    /**
     * Whether an export may hold a resource, which the session then keeps before it closes those
     * that the invocation does not return.
     */
    val exportsResources: Boolean = layouts.exports.values.any(layouts.table::holdsResource)

    /**
     * The layout of each input, in the order that an invocation sends them.
     */
    val inputLayouts: List<Layout> = layouts.inputs.map { it.layout }

    /**
     * Where the call of a direct call stands, or -1 for any other program. A direct call only
     * gives its inputs to a function and returns what the function gave, so its function reads
     * them straight from the message of the invocation, see [DirectCallReader].
     */
    val directCall: Int = directCall()

    init {
        layouts.inputs.forEachIndexed { place, input ->
            inputPlaces[input.local.toInt()] = place
        }

        layouts.exports.forEach { [local, layout] -> exportLayouts[local.toInt()] = layout }
    }

    // The program pulls every input once, the last one first, so the function reads them in the
    // order of the message. Nothing but the stores and the pushes of the results follows the
    // call, so no instruction reads an input again.
    private fun directCall(): Int {
        val inputs = layouts.inputs
        val call = inputs.size

        val pulled = inputs.indices.all { place ->
            val pull = instructions.getOrNull(place) as? LocalPullVariableInstruction
            pull?.index == inputs[inputs.lastIndex - place].local
        }

        if (!pulled || instructions.getOrNull(call) !is CallInstruction) {
            return -1
        }

        val returned = instructions.subList(call + 1, instructions.size).all { instruction ->
            instruction is LocalStoreVariableInstruction ||
                    instruction is LocalPushVariableInstruction
        }

        // An input that holds a flow is given as a collection, which the function reads as a
        // flow of its call.
        val plain = inputLayouts.all { layouts.table.isPlain(it) }

        return if (returned && plain) call else -1
    }

    /**
     * The constant at the index, shared by every load. A load copies a byte array, which a
     * program may change.
     */
    fun constant(index: Short): RuntimeValue = constants[index.toInt()]

    /**
     * The place of the input of the [local] among the inputs of the program, or -1 when the local
     * is no input.
     */
    fun inputPlace(local: Short): Int = inputPlaces.getOrElse(local.toInt()) { -1 }

    /**
     * The layout of the export of the [local], or `null` when the local is no export.
     */
    fun exportLayout(local: Short): Layout? = exportLayouts.getOrNull(local.toInt())
}

// A slot for each of the locals, which a program numbers from zero.
private fun slots(locals: Collection<Short>): Int {
    require(locals.all { it >= 0 }) { "A local has a negative index" }
    return (locals.maxOrNull() ?: -1) + 1
}
