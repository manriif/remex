package shuttle.client.compiler.numeric

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.Conversion
import shuttle.client.compiler.numeric.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.Operation

internal interface Int64Internal : Int64, NumericInternal<Int64>

internal class Int64InternalImpl(source: StackValueSource) :
    NumericInternalImpl<Int64>(source),
    Int64Internal {

    override fun Inc(): Int64 = Int64(operate(Operation.Arithmetic.Inc))

    override fun Dec(): Int64 = Int64(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): Int64 = this

    override fun UnaryMinus(): Int64 = Int64(operate(Operation.Arithmetic.Neg))

    override fun Plus(other: Int8): Int64 = Int64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int16): Int64 = Int64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int32): Int64 = Int64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: Int8): Int64 = Int64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int16): Int64 = Int64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int32): Int64 = Int64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Sub))

    override fun Times(other: Int8): Int64 = Int64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int16): Int64 = Int64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int32): Int64 = Int64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Mul))

    override fun Div(other: Int8): Int64 = Int64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int16): Int64 = Int64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int32): Int64 = Int64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Div))

    override fun Rem(other: Int8): Int64 = Int64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int16): Int64 = Int64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int32): Int64 = Int64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int64): Int64 = Int64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Rem))

    override fun And(): Int64 = Int64(operate(Operation.Bitwise.And))

    override fun Or(): Int64 = Int64(operate(Operation.Bitwise.Or))

    override fun Xor(): Int64 = Int64(operate(Operation.Bitwise.Xor))

    override fun Inv(): Int64 = Int64(operate(Operation.Bitwise.Not))

    override fun Shl(bitCount: Int32): Int64 = Int64(operate(bitCount, Operation.Bitwise.Shl))

    override fun Shr(bitCount: Int32): Int64 = Int64(operate(bitCount, Operation.Bitwise.Shr))

    override fun Ushr(bitCount: Int32): Int64 = Int64(operate(bitCount, Operation.Bitwise.Ushr))

    override fun RangeTo(other: Int64): Int64Range = Int64Range(this, other.impl)

    override fun RangeUntil(other: Int64): Int64Range = Int64Range(this, other.Dec().impl)

    override fun ToByte(): Int8 = Int8(convert(Conversion.ToByte))

    override fun ToShort(): Int16 = Int16(convert(Conversion.ToShort))
}

internal fun Int64(source: StackValueSource): Int64 = Int64InternalImpl(source)