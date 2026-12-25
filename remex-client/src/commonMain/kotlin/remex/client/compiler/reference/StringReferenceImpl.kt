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
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.ConcatStringOperationInstruction
import remex.internal.instruction.ContainsStringOperationInstruction
import remex.internal.instruction.EndsWithStringOperationInstruction
import remex.internal.instruction.GetOperationInstruction
import remex.internal.instruction.GtComparisonOperationInstruction
import remex.internal.instruction.GteComparisonOperationInstruction
import remex.internal.instruction.LtComparisonOperationInstruction
import remex.internal.instruction.LteComparisonOperationInstruction
import remex.internal.instruction.SizeOperationInstruction
import remex.internal.instruction.StartsWithStringOperationInstruction
import remex.reference.BooleanReference
import remex.reference.CharReference
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.reference.StringReference

internal class StringReferenceImpl(operand: Operand) :
    StringReference,
    BuiltinReferenceInternal<StringReference> by BuiltinReferenceImpl(BuiltinType.String, operand) {

    val Length: IntReference
        get() = BuiltinType.Int(operation(SizeOperationInstruction))

    fun Get(index: IntReference): CharReference =
        BuiltinType.Char(operation(index.referenceImpl, GetOperationInstruction))

    fun Get(index: Int): CharReference = Get(Literals.Literal(index))

    fun IsEmpty(): BooleanReference =
        Length.impl.Equals(Literals.Literal(0))

    fun IsNotEmpty(): BooleanReference =
        Length.impl.NotEquals(Literals.Literal(0))

    fun Contains(other: StringReference, ignoreCase: Boolean): BooleanReference =
        BuiltinType.Boolean(operation(other, ContainsStringOperationInstruction(ignoreCase)))

    fun Contains(other: String, ignoreCase: Boolean): BooleanReference =
        Contains(Literals.Literal(other), ignoreCase)

    fun StartsWith(other: StringReference, ignoreCase: Boolean): BooleanReference =
        BuiltinType.Boolean(operation(other, StartsWithStringOperationInstruction(ignoreCase)))

    fun StartsWith(other: String, ignoreCase: Boolean): BooleanReference =
        StartsWith(Literals.Literal(other), ignoreCase)

    fun EndsWith(other: StringReference, ignoreCase: Boolean): BooleanReference =
        BuiltinType.Boolean(operation(other, EndsWithStringOperationInstruction(ignoreCase)))

    fun EndsWith(other: String, ignoreCase: Boolean): BooleanReference =
        EndsWith(Literals.Literal(other), ignoreCase)

    fun LessThan(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, LtComparisonOperationInstruction))

    fun LessThanOrEqual(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, LteComparisonOperationInstruction))

    fun GreaterThan(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, GtComparisonOperationInstruction))

    fun GreaterThanOrEqual(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, GteComparisonOperationInstruction))

    fun Plus(other: OptionalReference<*>): StringReference =
        BuiltinType.String(operation(other.referenceImpl, ConcatStringOperationInstruction))

    fun Plus(other: String): StringReference =
        Plus(Literals.Literal(other))
}

internal val StringReference.impl: StringReferenceImpl
    get() = resolved()
