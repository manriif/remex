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

import remex.client.compiler.block.Operand
import remex.client.compiler.literal.Literals
import remex.client.compiler.range.CharReferenceRangeImpl
import remex.client.compiler.range.ProgressionImpl
import remex.client.compiler.range.ProgressionKind
import remex.client.compiler.reference.operand.operation
import remex.client.dsl.range.CharReferenceRange
import remex.client.dsl.range.Progression
import remex.internal.instruction.AddArithmeticOperationInstruction
import remex.internal.instruction.DecArithmeticOperationInstruction
import remex.internal.instruction.GtComparisonOperationInstruction
import remex.internal.instruction.GteComparisonOperationInstruction
import remex.internal.instruction.IncArithmeticOperationInstruction
import remex.internal.instruction.IntConversionInstruction
import remex.internal.instruction.LtComparisonOperationInstruction
import remex.internal.instruction.LteComparisonOperationInstruction
import remex.internal.instruction.SubArithmeticOperationInstruction
import remex.reference.CharReference
import remex.reference.IntReference

internal class CharReferenceImpl(operand: Operand) :
    CharReference,
    BuiltinReferenceInternal<CharReference> by BuiltinReferenceImpl(BuiltinType.Char, operand) {

    val Code: IntReference
        get() = BuiltinType.Int(operation(IntConversionInstruction))

    fun Inc(): CharReference =
        BuiltinType.Char(operation(IncArithmeticOperationInstruction))

    fun Dec(): CharReference =
        BuiltinType.Char(operation(DecArithmeticOperationInstruction))

    fun Plus(other: IntReference): CharReference =
        BuiltinType.Char(operation(other, AddArithmeticOperationInstruction))

    fun Minus(other: CharReference): IntReference =
        BuiltinType.Int(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: IntReference): CharReference =
        BuiltinType.Char(operation(other, SubArithmeticOperationInstruction))

    fun LessThan(other: CharReference) =
        BuiltinType.Boolean(operation(other, LtComparisonOperationInstruction))

    fun LessThanOrEqual(other: CharReference) =
        BuiltinType.Boolean(operation(other, LteComparisonOperationInstruction))

    fun GreaterThan(other: CharReference) =
        BuiltinType.Boolean(operation(other, GtComparisonOperationInstruction))

    fun GreaterThanOrEqual(other: CharReference) =
        BuiltinType.Boolean(operation(other, GteComparisonOperationInstruction))

    fun RangeTo(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other)

    fun RangeUntil(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other, endExclusive = true)

    fun DownTo(other: CharReference): Progression<CharReference, IntReference> =
        ProgressionImpl(this, other, Literals.Literal(1), ProgressionKind.DownTo)
}

internal val CharReference.impl: CharReferenceImpl
    get() = resolved()
