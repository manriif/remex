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
 * The operations of `Long` values in programs, like the members of Kotlin's `Long`. Every scope of
 * a program offers them, through `LiteralScope`.
 */
public interface LongOperations {

    /**
     * Adds [other] to this value.
     */
    public fun LongReference.Plus(other: ByteReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Adds [other] to this value.
     */
    public operator fun LongReference.plus(other: ByteReference): LongReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun LongReference.Plus(other: ShortReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Adds [other] to this value.
     */
    public operator fun LongReference.plus(other: ShortReference): LongReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun LongReference.Plus(other: IntReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Adds [other] to this value.
     */
    public operator fun LongReference.plus(other: IntReference): LongReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun LongReference.Plus(other: LongReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Adds [other] to this value.
     */
    public operator fun LongReference.plus(other: LongReference): LongReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun LongReference.Plus(other: FloatReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Adds [other] to this value.
     */
    public operator fun LongReference.plus(other: FloatReference): FloatReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun LongReference.Plus(other: DoubleReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun LongReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun LongReference.Minus(other: ByteReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun LongReference.minus(other: ByteReference): LongReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun LongReference.Minus(other: ShortReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun LongReference.minus(other: ShortReference): LongReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun LongReference.Minus(other: IntReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun LongReference.minus(other: IntReference): LongReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun LongReference.Minus(other: LongReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun LongReference.minus(other: LongReference): LongReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun LongReference.Minus(other: FloatReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun LongReference.minus(other: FloatReference): FloatReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun LongReference.Minus(other: DoubleReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun LongReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    /**
     * Multiplies this value by [other].
     */
    public fun LongReference.Times(other: ByteReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Multiplies this value by [other].
     */
    public operator fun LongReference.times(other: ByteReference): LongReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun LongReference.Times(other: ShortReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Multiplies this value by [other].
     */
    public operator fun LongReference.times(other: ShortReference): LongReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun LongReference.Times(other: IntReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Multiplies this value by [other].
     */
    public operator fun LongReference.times(other: IntReference): LongReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun LongReference.Times(other: LongReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Multiplies this value by [other].
     */
    public operator fun LongReference.times(other: LongReference): LongReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun LongReference.Times(other: FloatReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Multiplies this value by [other].
     */
    public operator fun LongReference.times(other: FloatReference): FloatReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun LongReference.Times(other: DoubleReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun LongReference.times(other: DoubleReference): DoubleReference = Times(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun LongReference.Div(other: ByteReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun LongReference.div(other: ByteReference): LongReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun LongReference.Div(other: ShortReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun LongReference.div(other: ShortReference): LongReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun LongReference.Div(other: IntReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun LongReference.div(other: IntReference): LongReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun LongReference.Div(other: LongReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun LongReference.div(other: LongReference): LongReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun LongReference.Div(other: FloatReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun LongReference.div(other: FloatReference): FloatReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun LongReference.Div(other: DoubleReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun LongReference.div(other: DoubleReference): DoubleReference = Div(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun LongReference.Rem(other: ByteReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun LongReference.rem(other: ByteReference): LongReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun LongReference.Rem(other: ShortReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun LongReference.rem(other: ShortReference): LongReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun LongReference.Rem(other: IntReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun LongReference.rem(other: IntReference): LongReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun LongReference.Rem(other: LongReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun LongReference.rem(other: LongReference): LongReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun LongReference.Rem(other: FloatReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun LongReference.rem(other: FloatReference): FloatReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun LongReference.Rem(other: DoubleReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun LongReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    /**
     * Converts this value to a `Byte`, like Kotlin's `toByte`.
     */
    public fun LongReference.ToByte(): ByteReference = impl.ToByte()

    /**
     * Converts this value to a `Short`, like Kotlin's `toShort`.
     */
    public fun LongReference.ToShort(): ShortReference = impl.ToShort()

    ///////////////////////////////////////////////////////////////////////////
    // Bitwise
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Performs a bitwise AND of this value and [other].
     */
    public infix fun LongReference.And(other: LongReference): LongReference = impl.And(other)

    /**
     * Performs a bitwise OR of this value and [other].
     */
    public infix fun LongReference.Or(other: LongReference): LongReference = impl.Or(other)

    /**
     * Performs a bitwise XOR of this value and [other].
     */
    public infix fun LongReference.Xor(other: LongReference): LongReference = impl.Xor(other)

    /**
     * Inverts the bits of this value.
     */
    public fun LongReference.Inv(): LongReference = impl.Inv()

    /**
     * Shifts the bits of this value left by [bitCount] bits.
     */
    public infix fun LongReference.Shl(bitCount: IntReference): LongReference = impl.Shl(bitCount)

    /**
     * Shifts the bits of this value right by [bitCount] bits, which keeps its sign.
     */
    public infix fun LongReference.Shr(bitCount: IntReference): LongReference = impl.Shr(bitCount)

    /**
     * Shifts the bits of this value right by [bitCount] bits, filling the left with zeros.
     */
    public infix fun LongReference.Ushr(bitCount: IntReference): LongReference = impl.Ushr(bitCount)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the range from this value to [other], included.
     */
    public fun LongReference.RangeTo(other: LongReference): LongReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun LongReference.rangeTo(other: LongReference): LongReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun LongReference.RangeUntil(other: LongReference): LongReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun LongReference.rangeUntil(other: LongReference): LongReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun LongReference.DownTo(
        other: LongReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public fun LongReference.RangeTo(other: ByteReference): LongReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun LongReference.rangeTo(other: ByteReference): LongReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun LongReference.RangeUntil(other: ByteReference): LongReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun LongReference.rangeUntil(other: ByteReference): LongReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun LongReference.DownTo(
        other: ByteReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public fun LongReference.RangeTo(other: ShortReference): LongReferenceRange =
        impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun LongReference.rangeTo(other: ShortReference): LongReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun LongReference.RangeUntil(other: ShortReference): LongReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun LongReference.rangeUntil(other: ShortReference): LongReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun LongReference.DownTo(
        other: ShortReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public fun LongReference.RangeTo(other: IntReference): LongReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun LongReference.rangeTo(other: IntReference): LongReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun LongReference.RangeUntil(other: IntReference): LongReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun LongReference.rangeUntil(other: IntReference): LongReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun LongReference.DownTo(
        other: IntReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)
}
