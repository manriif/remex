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
import remex.client.dsl.range.IntReferenceRange
import remex.client.dsl.range.LongReferenceRange
import remex.client.dsl.range.Progression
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
 * The operations of `Short` values in programs, like the members of Kotlin's `Short`. Every scope
 * of a program offers them, through `LiteralScope`.
 */
public interface ShortOperations {

    /**
     * Adds [other] to this value.
     */
    public fun ShortReference.Plus(other: ByteReference): IntReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Adds [other] to this value.
     */
    public operator fun ShortReference.plus(other: ByteReference): IntReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ShortReference.Plus(other: ShortReference): IntReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Adds [other] to this value.
     */
    public operator fun ShortReference.plus(other: ShortReference): IntReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ShortReference.Plus(other: IntReference): IntReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Adds [other] to this value.
     */
    public operator fun ShortReference.plus(other: IntReference): IntReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ShortReference.Plus(other: LongReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Adds [other] to this value.
     */
    public operator fun ShortReference.plus(other: LongReference): LongReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ShortReference.Plus(other: FloatReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Adds [other] to this value.
     */
    public operator fun ShortReference.plus(other: FloatReference): FloatReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ShortReference.Plus(other: DoubleReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun ShortReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ShortReference.Minus(other: ByteReference): IntReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ShortReference.minus(other: ByteReference): IntReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ShortReference.Minus(other: ShortReference): IntReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ShortReference.minus(other: ShortReference): IntReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ShortReference.Minus(other: IntReference): IntReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ShortReference.minus(other: IntReference): IntReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ShortReference.Minus(other: LongReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ShortReference.minus(other: LongReference): LongReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ShortReference.Minus(other: FloatReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ShortReference.minus(other: FloatReference): FloatReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ShortReference.Minus(other: DoubleReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ShortReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ShortReference.Times(other: ByteReference): IntReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ShortReference.times(other: ByteReference): IntReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ShortReference.Times(other: ShortReference): IntReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ShortReference.times(other: ShortReference): IntReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ShortReference.Times(other: IntReference): IntReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ShortReference.times(other: IntReference): IntReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ShortReference.Times(other: LongReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ShortReference.times(other: LongReference): LongReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ShortReference.Times(other: FloatReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ShortReference.times(other: FloatReference): FloatReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ShortReference.Times(other: DoubleReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ShortReference.times(other: DoubleReference): DoubleReference = Times(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ShortReference.Div(other: ByteReference): IntReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ShortReference.div(other: ByteReference): IntReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ShortReference.Div(other: ShortReference): IntReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ShortReference.div(other: ShortReference): IntReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ShortReference.Div(other: IntReference): IntReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ShortReference.div(other: IntReference): IntReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ShortReference.Div(other: LongReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ShortReference.div(other: LongReference): LongReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ShortReference.Div(other: FloatReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ShortReference.div(other: FloatReference): FloatReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ShortReference.Div(other: DoubleReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ShortReference.div(other: DoubleReference): DoubleReference = Div(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ShortReference.Rem(other: ByteReference): IntReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ShortReference.rem(other: ByteReference): IntReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ShortReference.Rem(other: ShortReference): IntReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ShortReference.rem(other: ShortReference): IntReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ShortReference.Rem(other: IntReference): IntReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ShortReference.rem(other: IntReference): IntReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ShortReference.Rem(other: LongReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ShortReference.rem(other: LongReference): LongReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ShortReference.Rem(other: FloatReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ShortReference.rem(other: FloatReference): FloatReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ShortReference.Rem(other: DoubleReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ShortReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    /**
     * Converts this value to a `Byte`, like Kotlin's `toByte`.
     */
    public fun ShortReference.ToByte(): ByteReference = impl.ToByte()

    /**
     * Converts this value to a `Short`, like Kotlin's `toShort`.
     */
    public fun ShortReference.ToShort(): ShortReference = impl.ToShort()

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the range from this value to [other], included.
     */
    public fun ShortReference.RangeTo(other: ByteReference): IntReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun ShortReference.rangeTo(other: ByteReference): IntReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun ShortReference.RangeUntil(other: ByteReference): IntReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun ShortReference.rangeUntil(other: ByteReference): IntReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun ShortReference.DownTo(
        other: ByteReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public fun ShortReference.RangeTo(other: ShortReference): IntReferenceRange =
        impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun ShortReference.rangeTo(other: ShortReference): IntReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun ShortReference.RangeUntil(other: ShortReference): IntReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun ShortReference.rangeUntil(other: ShortReference): IntReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun ShortReference.DownTo(
        other: ShortReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public fun ShortReference.RangeTo(other: IntReference): IntReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun ShortReference.rangeTo(other: IntReference): IntReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun ShortReference.RangeUntil(other: IntReference): IntReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun ShortReference.rangeUntil(other: IntReference): IntReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun ShortReference.DownTo(
        other: IntReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public fun ShortReference.RangeTo(other: LongReference): LongReferenceRange =
        impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun ShortReference.rangeTo(other: LongReference): LongReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun ShortReference.RangeUntil(other: LongReference): LongReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun ShortReference.rangeUntil(other: LongReference): LongReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun ShortReference.DownTo(
        other: LongReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)
}
