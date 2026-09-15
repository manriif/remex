package shuttle.client.compiler.numeric

import shuttle.client.compiler.character.Character
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.Conversion
import shuttle.client.compiler.numeric.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.Operation

internal interface Int32Internal : Int32, NumericInternal<Int32>

internal class Int32InternalImpl(source: StackValueSource) :
    NumericInternalImpl<Int32>(source),
    Int32Internal {

    override fun Inc(): Int32 = Int32(operate(Operation.Arithmetic.Inc))

    override fun Dec(): Int32 = Int32(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): Int32 = this

    override fun UnaryMinus(): Int32 = Int32(operate(Operation.Arithmetic.Neg))

    override fun Plus(other: Int8): Int32 = Int32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int16): Int32 = Int32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int32): Int32 = Int32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: Int8): Int32 = Int32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int16): Int32 = Int32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int32): Int32 = Int32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Sub))

    override fun Times(other: Int8): Int32 = Int32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int16): Int32 = Int32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int32): Int32 = Int32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Mul))

    override fun Div(other: Int8): Int32 = Int32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int16): Int32 = Int32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int32): Int32 = Int32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Div))

    override fun Rem(other: Int8): Int32 = Int32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int16): Int32 = Int32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int32): Int32 = Int32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Rem))

    override fun And(): Int32 = Int32(operate(Operation.Bitwise.And))

    override fun Or(): Int32 = Int32(operate(Operation.Bitwise.Or))

    override fun Xor(): Int32 = Int32(operate(Operation.Bitwise.Xor))

    override fun Inv(): Int32 = Int32(operate(Operation.Bitwise.Not))

    override fun Shl(bitCount: Int32): Int32 = Int32(operate(bitCount, Operation.Bitwise.Shl))

    override fun Shr(bitCount: Int32): Int32 = Int32(operate(bitCount, Operation.Bitwise.Shr))

    override fun Ushr(bitCount: Int32): Int32 = Int32(operate(bitCount, Operation.Bitwise.Ushr))

    override fun RangeTo(other: Int32): Int32Range = Int32Range(this, other.impl)

    override fun RangeUntil(other: Int32): Int32Range = Int32Range(this, other.Dec().impl)

    override fun ToByte(): Int8 = Int8(convert(Conversion.ToByte))

    override fun ToShort(): Int16 = Int16(convert(Conversion.ToShort))

    override fun ToChar(): Character = Character(convert(Conversion.ToChar))
}

internal fun Int32(source: StackValueSource): Int32 = Int32InternalImpl(source)
