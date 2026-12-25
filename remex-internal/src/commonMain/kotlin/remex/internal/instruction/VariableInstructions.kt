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
package remex.internal.instruction

import remex.internal.bytecode.Symbols

/**
 * The instructions that read and write variables.
 */
public sealed class VariableInstruction(public val index: Short) : Instruction() {

    internal abstract class Codec<I : VariableInstruction>(instantiate: (Short) -> I) :
        ShortOperandCodec<I>(VariableInstruction::index, instantiate)
}

/**
 * Pushes the value of the variable in the local.
 */
public sealed class LoadVariableInstruction(index: Short) : VariableInstruction(index)

/**
 * Pops a value and stores it in the variable in the local.
 */
public sealed class StoreVariableInstruction(index: Short) : VariableInstruction(index)

///////////////////////////////////////////////////////////////////////////
// Constant
///////////////////////////////////////////////////////////////////////////

/**
 * Pushes the constant at the index.
 */
public class ConstantLoadVariableInstruction(index: Short) : LoadVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = ConstantLoad

    override fun toString(symbols: Symbols?): String =
        format("Read ${symbols.constantName(index)}", "C$index")

    internal companion object Codec : VariableInstruction.Codec<ConstantLoadVariableInstruction>(
        ::ConstantLoadVariableInstruction
    )
}

///////////////////////////////////////////////////////////////////////////
// Local
///////////////////////////////////////////////////////////////////////////

/**
 * Pushes the local at the index. A local holding a cell pushes the cell value.
 */
public class LocalLoadVariableInstruction(index: Short) : LoadVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalLoad

    override fun toString(symbols: Symbols?): String =
        format("Read ${symbols.localName(index)}", "L$index")

    internal companion object Codec :
        VariableInstruction.Codec<LocalLoadVariableInstruction>(::LocalLoadVariableInstruction)
}

/**
 * Pops a value into the local at the index. A local holding a cell stores into the cell.
 */
public class LocalStoreVariableInstruction(index: Short) : StoreVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalStore

    override fun toString(symbols: Symbols?): String =
        format("Write to ${symbols.localName(index)}", "L$index")

    internal companion object Codec :
        VariableInstruction.Codec<LocalStoreVariableInstruction>(::LocalStoreVariableInstruction)
}

/**
 * Pops a value and puts a new cell holding it into the local. Used for mutable variables.
 * Loads and stores on that local then go through the cell, which tasks launched later share.
 */
public class LocalDeclareVariableInstruction(index: Short) : StoreVariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalDeclare

    override fun toString(symbols: Symbols?): String {
        val local = symbols.localName(index)
        return format("Declare $local, shared with the tasks launched later", "L$index")
    }

    internal companion object Codec : VariableInstruction.Codec<LocalDeclareVariableInstruction>(
        ::LocalDeclareVariableInstruction
    )
}

/**
 * Pulls the imported value of the local from the client and pushes it. The local stays empty.
 */
public class LocalPullVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalPull

    override fun toString(symbols: Symbols?): String =
        format("Import ${symbols.localName(index)} from the client", "L$index")

    internal companion object Codec :
        VariableInstruction.Codec<LocalPullVariableInstruction>(::LocalPullVariableInstruction)
}

/**
 * Adds one to the number in the local. A local holding a cell changes the cell value.
 */
public class LocalIncVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalInc

    override fun toString(symbols: Symbols?): String =
        format("Increment ${symbols.localName(index)}", "L$index")

    internal companion object Codec :
        VariableInstruction.Codec<LocalIncVariableInstruction>(::LocalIncVariableInstruction)
}

/**
 * Subtracts one from the number in the local. A local holding a cell changes the cell value.
 */
public class LocalDecVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalDec

    override fun toString(symbols: Symbols?): String =
        format("Decrement ${symbols.localName(index)}", "L$index")

    internal companion object Codec :
        VariableInstruction.Codec<LocalDecVariableInstruction>(::LocalDecVariableInstruction)
}

/**
 * Sends the value of the local to the client as an export. The stack is unchanged.
 */
public class LocalPushVariableInstruction(index: Short) : VariableInstruction(index) {

    override val instructionId: InstructionId
        get() = LocalPush

    override fun toString(symbols: Symbols?): String =
        format("Export ${symbols.localName(index)} to the client", "L$index")

    internal companion object Codec :
        VariableInstruction.Codec<LocalPushVariableInstruction>(::LocalPushVariableInstruction)
}