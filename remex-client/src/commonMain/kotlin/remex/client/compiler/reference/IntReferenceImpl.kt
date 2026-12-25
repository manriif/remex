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
@file:Suppress("FunctionName")

package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.reference.capability.BitwiseOperable
import remex.client.compiler.reference.capability.BitwiseOperableImpl
import remex.client.compiler.reference.capability.IntRangeable
import remex.client.compiler.reference.capability.IntRangeableImpl
import remex.client.compiler.reference.capability.IntegerNarrowable
import remex.client.compiler.reference.capability.IntegerNarrowableImpl
import remex.client.compiler.reference.capability.Numeric
import remex.client.compiler.reference.capability.NumericImpl
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.CharConversionInstruction
import remex.reference.CharReference
import remex.reference.IntReference

internal class IntReferenceImpl(operand: Operand) :
    IntReference,
    BuiltinReferenceInternal<IntReference> by BuiltinReferenceImpl(BuiltinType.Int, operand),
    Numeric<IntReference> by NumericImpl(BuiltinType.Int, operand),
    BitwiseOperable<IntReference> by BitwiseOperableImpl(BuiltinType.Int, operand),
    IntegerNarrowable by IntegerNarrowableImpl(operand),
    IntRangeable by IntRangeableImpl(operand) {

    fun ToChar(): CharReference =
        BuiltinType.Char(operation(CharConversionInstruction))
}

internal val IntReference.impl: IntReferenceImpl
    get() = resolved()
