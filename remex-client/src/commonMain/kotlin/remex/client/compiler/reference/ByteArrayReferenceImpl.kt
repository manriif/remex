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
@file:Suppress("FunctionName", "PropertyName")

package remex.client.compiler.reference

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.GetOperationInstruction
import remex.internal.instruction.SetByteArrayInstruction
import remex.internal.instruction.SizeOperationInstruction
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.IntReference

internal class ByteArrayReferenceImpl(operand: Operand) :
    ByteArrayReference,
    BuiltinReferenceInternal<ByteArrayReference> by BuiltinReferenceImpl(
        BuiltinType.ByteArray,
        operand
    ) {

    val Size: IntReference
        get() = BuiltinType.Int(operation(SizeOperationInstruction))

    fun Get(index: IntReference): ByteReference =
        BuiltinType.Byte(operation(index.referenceImpl, GetOperationInstruction))

    fun Get(index: Int): ByteReference = Get(Literals.Literal(index))

    fun IsEmpty(): BooleanReference =
        Size.impl.Equals(Literals.Literal(0))

    fun IsNotEmpty(): BooleanReference =
        Size.impl.NotEquals(Literals.Literal(0))

    // Replaces the byte at the index, now.
    fun write(block: Block<*>, index: IntReference, value: ByteReference) {
        operand.emit(block)
        index.referenceImpl.operand.emit(block)
        value.referenceImpl.operand.emit(block)
        block.addInstruction(SetByteArrayInstruction)
    }
}

internal val ByteArrayReference.impl: ByteArrayReferenceImpl
    get() = resolved()
