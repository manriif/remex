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
import remex.client.dsl.range.FloatReferenceRange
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
 * The operations of `Float` values in programs, like the members of Kotlin's `Float`. Every scope
 * of a program offers them, through `LiteralScope`.
 */
public interface FloatOperations {

    /**
     * Adds [other] to this value.
     */
    public fun FloatReference.Plus(other: ByteReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Adds [other] to this value.
     */
    public operator fun FloatReference.plus(other: ByteReference): FloatReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun FloatReference.Plus(other: ShortReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Adds [other] to this value.
     */
    public operator fun FloatReference.plus(other: ShortReference): FloatReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun FloatReference.Plus(other: IntReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Adds [other] to this value.
     */
    public operator fun FloatReference.plus(other: IntReference): FloatReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun FloatReference.Plus(other: LongReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Adds [other] to this value.
     */
    public operator fun FloatReference.plus(other: LongReference): FloatReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun FloatReference.Plus(other: FloatReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Adds [other] to this value.
     */
    public operator fun FloatReference.plus(other: FloatReference): FloatReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun FloatReference.Plus(other: DoubleReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun FloatReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun FloatReference.Minus(other: ByteReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun FloatReference.minus(other: ByteReference): FloatReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun FloatReference.Minus(other: ShortReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun FloatReference.minus(other: ShortReference): FloatReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun FloatReference.Minus(other: IntReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun FloatReference.minus(other: IntReference): FloatReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun FloatReference.Minus(other: LongReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun FloatReference.minus(other: LongReference): FloatReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun FloatReference.Minus(other: FloatReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun FloatReference.minus(other: FloatReference): FloatReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun FloatReference.Minus(other: DoubleReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun FloatReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    /**
     * Multiplies this value by [other].
     */
    public fun FloatReference.Times(other: ByteReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Multiplies this value by [other].
     */
    public operator fun FloatReference.times(other: ByteReference): FloatReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun FloatReference.Times(other: ShortReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Multiplies this value by [other].
     */
    public operator fun FloatReference.times(other: ShortReference): FloatReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun FloatReference.Times(other: IntReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Multiplies this value by [other].
     */
    public operator fun FloatReference.times(other: IntReference): FloatReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun FloatReference.Times(other: LongReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Multiplies this value by [other].
     */
    public operator fun FloatReference.times(other: LongReference): FloatReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun FloatReference.Times(other: FloatReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Multiplies this value by [other].
     */
    public operator fun FloatReference.times(other: FloatReference): FloatReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun FloatReference.Times(other: DoubleReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun FloatReference.times(other: DoubleReference): DoubleReference = Times(other)

    /**
     * Divides this value by [other].
     */
    public fun FloatReference.Div(other: ByteReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Divides this value by [other].
     */
    public operator fun FloatReference.div(other: ByteReference): FloatReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun FloatReference.Div(other: ShortReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Divides this value by [other].
     */
    public operator fun FloatReference.div(other: ShortReference): FloatReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun FloatReference.Div(other: IntReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Divides this value by [other].
     */
    public operator fun FloatReference.div(other: IntReference): FloatReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun FloatReference.Div(other: LongReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Divides this value by [other].
     */
    public operator fun FloatReference.div(other: LongReference): FloatReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun FloatReference.Div(other: FloatReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Divides this value by [other].
     */
    public operator fun FloatReference.div(other: FloatReference): FloatReference = Div(other)

    /**
     * Divides this value by [other].
     */
    public fun FloatReference.Div(other: DoubleReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other].
     */
    public operator fun FloatReference.div(other: DoubleReference): DoubleReference = Div(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun FloatReference.Rem(other: ByteReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun FloatReference.rem(other: ByteReference): FloatReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun FloatReference.Rem(other: ShortReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun FloatReference.rem(other: ShortReference): FloatReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun FloatReference.Rem(other: IntReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun FloatReference.rem(other: IntReference): FloatReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun FloatReference.Rem(other: LongReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun FloatReference.rem(other: LongReference): FloatReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun FloatReference.Rem(other: FloatReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun FloatReference.rem(other: FloatReference): FloatReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public fun FloatReference.Rem(other: DoubleReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value.
     */
    public operator fun FloatReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the range from this value to [other], included.
     */
    public fun FloatReference.RangeTo(other: FloatReference): FloatReferenceRange =
        impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun FloatReference.rangeTo(other: FloatReference): FloatReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun FloatReference.RangeUntil(other: FloatReference): FloatReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun FloatReference.rangeUntil(other: FloatReference): FloatReferenceRange =
        RangeUntil(other)
}
