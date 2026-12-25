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

package remex.client.dsl.reference

import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.capability.arithmetic
import remex.client.compiler.reference.impl
import remex.client.dsl.range.DoubleReferenceRange
import remex.internal.instruction.AddArithmeticOperationInstruction
import remex.internal.instruction.DivArithmeticOperationInstruction
import remex.internal.instruction.MulArithmeticOperationInstruction
import remex.internal.instruction.RemArithmeticOperationInstruction
import remex.internal.instruction.SubArithmeticOperationInstruction
import remex.reference.ByteReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.ShortReference

/**
 * The operations of `Double` values in programs, like the members of Kotlin's `Double`. Every scope
 * of a program offers them, through `LiteralScope`.
 */
public interface DoubleOperations {

    /**
     * Adds [other] to this value.
     */
    public fun DoubleReference.Plus(other: ByteReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun DoubleReference.plus(other: ByteReference): DoubleReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun DoubleReference.Plus(other: ShortReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun DoubleReference.plus(other: ShortReference): DoubleReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun DoubleReference.Plus(other: IntReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun DoubleReference.plus(other: IntReference): DoubleReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun DoubleReference.Plus(other: LongReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun DoubleReference.plus(other: LongReference): DoubleReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun DoubleReference.Plus(other: FloatReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun DoubleReference.plus(other: FloatReference): DoubleReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun DoubleReference.Plus(other: DoubleReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun DoubleReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun DoubleReference.Minus(other: ByteReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun DoubleReference.minus(other: ByteReference): DoubleReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun DoubleReference.Minus(other: ShortReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun DoubleReference.minus(other: ShortReference): DoubleReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun DoubleReference.Minus(other: IntReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun DoubleReference.minus(other: IntReference): DoubleReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun DoubleReference.Minus(other: LongReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun DoubleReference.minus(other: LongReference): DoubleReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun DoubleReference.Minus(other: FloatReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun DoubleReference.minus(other: FloatReference): DoubleReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun DoubleReference.Minus(other: DoubleReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun DoubleReference.minus(other: DoubleReference): DoubleReference =
        Minus(other)

    /**
     * Multiplies this value by [other].
     */
    public fun DoubleReference.Times(other: ByteReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun DoubleReference.times(other: ByteReference): DoubleReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun DoubleReference.Times(other: ShortReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun DoubleReference.times(other: ShortReference): DoubleReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun DoubleReference.Times(other: IntReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun DoubleReference.times(other: IntReference): DoubleReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun DoubleReference.Times(other: LongReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun DoubleReference.times(other: LongReference): DoubleReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun DoubleReference.Times(other: FloatReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun DoubleReference.times(other: FloatReference): DoubleReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun DoubleReference.Times(other: DoubleReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun DoubleReference.times(other: DoubleReference): DoubleReference =
        Times(other)

    /**
     * Divides this value by [other].
     */
    public fun DoubleReference.Div(other: ByteReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other].
     */
    public operator fun DoubleReference.div(other: ByteReference): DoubleReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun DoubleReference.Div(other: ShortReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other].
     */
    public operator fun DoubleReference.div(other: ShortReference): DoubleReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun DoubleReference.Div(other: IntReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other].
     */
    public operator fun DoubleReference.div(other: IntReference): DoubleReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun DoubleReference.Div(other: LongReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other].
     */
    public operator fun DoubleReference.div(other: LongReference): DoubleReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun DoubleReference.Div(other: FloatReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other].
     */
    public operator fun DoubleReference.div(other: FloatReference): DoubleReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun DoubleReference.Div(other: DoubleReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other].
     */
    public operator fun DoubleReference.div(other: DoubleReference): DoubleReference = Div(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun DoubleReference.Rem(other: ByteReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun DoubleReference.rem(other: ByteReference): DoubleReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun DoubleReference.Rem(other: ShortReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun DoubleReference.rem(other: ShortReference): DoubleReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun DoubleReference.Rem(other: IntReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun DoubleReference.rem(other: IntReference): DoubleReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun DoubleReference.Rem(other: LongReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun DoubleReference.rem(other: LongReference): DoubleReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun DoubleReference.Rem(other: FloatReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun DoubleReference.rem(other: FloatReference): DoubleReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun DoubleReference.Rem(other: DoubleReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun DoubleReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the range from this value to [other], included.
     */
    public fun DoubleReference.RangeTo(other: DoubleReference): DoubleReferenceRange =
        impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun DoubleReference.rangeTo(other: DoubleReference): DoubleReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun DoubleReference.RangeUntil(other: DoubleReference): DoubleReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun DoubleReference.rangeUntil(other: DoubleReference): DoubleReferenceRange =
        RangeUntil(other)
}
