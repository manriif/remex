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
 * The operations of `Byte` values in programs, like the members of Kotlin's `Byte`. Every scope of
 * a program offers them, through `LiteralScope`.
 */
public interface ByteOperations {

    /**
     * Adds [other] to this value.
     */
    public fun ByteReference.Plus(other: ByteReference): IntReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Adds [other] to this value.
     */
    public operator fun ByteReference.plus(other: ByteReference): IntReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ByteReference.Plus(other: ShortReference): IntReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Adds [other] to this value.
     */
    public operator fun ByteReference.plus(other: ShortReference): IntReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ByteReference.Plus(other: IntReference): IntReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Adds [other] to this value.
     */
    public operator fun ByteReference.plus(other: IntReference): IntReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ByteReference.Plus(other: LongReference): LongReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Adds [other] to this value.
     */
    public operator fun ByteReference.plus(other: LongReference): LongReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ByteReference.Plus(other: FloatReference): FloatReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Adds [other] to this value.
     */
    public operator fun ByteReference.plus(other: FloatReference): FloatReference = Plus(other)

    /**
     * Adds [other] to this value.
     */
    public fun ByteReference.Plus(other: DoubleReference): DoubleReference =
        arithmetic(other, AddArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Adds [other] to this value.
     */
    public operator fun ByteReference.plus(other: DoubleReference): DoubleReference = Plus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ByteReference.Minus(other: ByteReference): IntReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ByteReference.minus(other: ByteReference): IntReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ByteReference.Minus(other: ShortReference): IntReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ByteReference.minus(other: ShortReference): IntReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ByteReference.Minus(other: IntReference): IntReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ByteReference.minus(other: IntReference): IntReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ByteReference.Minus(other: LongReference): LongReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ByteReference.minus(other: LongReference): LongReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ByteReference.Minus(other: FloatReference): FloatReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ByteReference.minus(other: FloatReference): FloatReference = Minus(other)

    /**
     * Subtracts [other] from this value.
     */
    public fun ByteReference.Minus(other: DoubleReference): DoubleReference =
        arithmetic(other, SubArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ByteReference.minus(other: DoubleReference): DoubleReference = Minus(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ByteReference.Times(other: ByteReference): IntReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ByteReference.times(other: ByteReference): IntReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ByteReference.Times(other: ShortReference): IntReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ByteReference.times(other: ShortReference): IntReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ByteReference.Times(other: IntReference): IntReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ByteReference.times(other: IntReference): IntReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ByteReference.Times(other: LongReference): LongReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ByteReference.times(other: LongReference): LongReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ByteReference.Times(other: FloatReference): FloatReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ByteReference.times(other: FloatReference): FloatReference = Times(other)

    /**
     * Multiplies this value by [other].
     */
    public fun ByteReference.Times(other: DoubleReference): DoubleReference =
        arithmetic(other, MulArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Multiplies this value by [other].
     */
    public operator fun ByteReference.times(other: DoubleReference): DoubleReference = Times(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ByteReference.Div(other: ByteReference): IntReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ByteReference.div(other: ByteReference): IntReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ByteReference.Div(other: ShortReference): IntReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ByteReference.div(other: ShortReference): IntReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ByteReference.Div(other: IntReference): IntReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ByteReference.div(other: IntReference): IntReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ByteReference.Div(other: LongReference): LongReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ByteReference.div(other: LongReference): LongReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ByteReference.Div(other: FloatReference): FloatReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ByteReference.div(other: FloatReference): FloatReference = Div(other)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public fun ByteReference.Div(other: DoubleReference): DoubleReference =
        arithmetic(other, DivArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Divides this value by [other]. Between integers, the quotient rounds towards zero, and a zero
     * divisor throws an `ArithmeticException`.
     */
    public operator fun ByteReference.div(other: DoubleReference): DoubleReference = Div(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ByteReference.Rem(other: ByteReference): IntReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ByteReference.rem(other: ByteReference): IntReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ByteReference.Rem(other: ShortReference): IntReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ByteReference.rem(other: ShortReference): IntReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ByteReference.Rem(other: IntReference): IntReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Int)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ByteReference.rem(other: IntReference): IntReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ByteReference.Rem(other: LongReference): LongReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Long)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ByteReference.rem(other: LongReference): LongReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ByteReference.Rem(other: FloatReference): FloatReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Float)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ByteReference.rem(other: FloatReference): FloatReference = Rem(other)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public fun ByteReference.Rem(other: DoubleReference): DoubleReference =
        arithmetic(other, RemArithmeticOperationInstruction, BuiltinType.Double)

    /**
     * Returns the remainder of the division of this value by [other], which has the sign of this
     * value. A zero divisor between integers throws an `ArithmeticException`.
     */
    public operator fun ByteReference.rem(other: DoubleReference): DoubleReference = Rem(other)

    /**
     * Converts this value to a `Byte`, like Kotlin's `toByte`.
     */
    public fun ByteReference.ToByte(): ByteReference = impl.ToByte()

    /**
     * Converts this value to a `Short`, like Kotlin's `toShort`.
     */
    public fun ByteReference.ToShort(): ShortReference = impl.ToShort()

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the range from this value to [other], included.
     */
    public fun ByteReference.RangeTo(other: ByteReference): IntReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun ByteReference.rangeTo(other: ByteReference): IntReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun ByteReference.RangeUntil(other: ByteReference): IntReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun ByteReference.rangeUntil(other: ByteReference): IntReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun ByteReference.DownTo(
        other: ByteReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public fun ByteReference.RangeTo(other: ShortReference): IntReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun ByteReference.rangeTo(other: ShortReference): IntReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun ByteReference.RangeUntil(other: ShortReference): IntReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun ByteReference.rangeUntil(other: ShortReference): IntReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun ByteReference.DownTo(
        other: ShortReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public fun ByteReference.RangeTo(other: IntReference): IntReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun ByteReference.rangeTo(other: IntReference): IntReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun ByteReference.RangeUntil(other: IntReference): IntReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun ByteReference.rangeUntil(other: IntReference): IntReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun ByteReference.DownTo(
        other: IntReference
    ): Progression<IntReference, IntReference> = impl.DownTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public fun ByteReference.RangeTo(other: LongReference): LongReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun ByteReference.rangeTo(other: LongReference): LongReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun ByteReference.RangeUntil(other: LongReference): LongReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun ByteReference.rangeUntil(other: LongReference): LongReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun ByteReference.DownTo(
        other: LongReference
    ): Progression<LongReference, LongReference> = impl.DownTo(other)
}
