package shuttle.client.compiler.numbers

import shuttle.client.compiler.block.StackValue
import shuttle.client.compiler.operations.Operation

internal interface Int64Internal : Int64, NumericInternal<Int64>

internal class Int64InternalImpl(stackValue: StackValue) :
    NumericInternalImpl<Int64>(stackValue),
    Int64Internal {

    override fun Inc(): Int64 = Int64(value(Operation.Arithmetic.Inc))

    override fun Dec(): Int64 = Int64(value(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): Int64 = this

    override fun UnaryMinus(): Int64 = Int64(value(Operation.Arithmetic.Neg))

    override fun Plus(other: Int8): Int64 = Int64(value(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int16): Int64 = Int64(value(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int32): Int64 = Int64(value(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int64): Int64 = Int64(value(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float32): Float32 = Float32(value(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float64): Float64 = Float64(value(other, Operation.Arithmetic.Add))

    override fun Minus(other: Int8): Int64 = Int64(value(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int16): Int64 = Int64(value(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int32): Int64 = Int64(value(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int64): Int64 = Int64(value(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float32): Float32 = Float32(value(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float64): Float64 = Float64(value(other, Operation.Arithmetic.Sub))

    override fun Times(other: Int8): Int64 = Int64(value(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int16): Int64 = Int64(value(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int32): Int64 = Int64(value(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int64): Int64 = Int64(value(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float32): Float32 = Float32(value(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float64): Float64 = Float64(value(other, Operation.Arithmetic.Mul))

    override fun Div(other: Int8): Int64 = Int64(value(other, Operation.Arithmetic.Div))

    override fun Div(other: Int16): Int64 = Int64(value(other, Operation.Arithmetic.Div))

    override fun Div(other: Int32): Int64 = Int64(value(other, Operation.Arithmetic.Div))

    override fun Div(other: Int64): Int64 = Int64(value(other, Operation.Arithmetic.Div))

    override fun Div(other: Float32): Float32 = Float32(value(other, Operation.Arithmetic.Div))

    override fun Div(other: Float64): Float64 = Float64(value(other, Operation.Arithmetic.Div))

    override fun Rem(other: Int8): Int64 = Int64(value(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int16): Int64 = Int64(value(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int32): Int64 = Int64(value(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int64): Int64 = Int64(value(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float32): Float32 = Float32(value(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float64): Float64 = Float64(value(other, Operation.Arithmetic.Rem))

    override fun And(): Int64 = Int64(value(Operation.Bitwise.And))

    override fun Or(): Int64 = Int64(value(Operation.Bitwise.Or))

    override fun Xor(): Int64 = Int64(value(Operation.Bitwise.Xor))

    override fun Inv(): Int64 = Int64(value(Operation.Bitwise.Not))

    override fun Shl(bitCount: Int32): Int64 = Int64(value(bitCount, Operation.Bitwise.Shl))

    override fun Shr(bitCount: Int32): Int64 = Int64(value(bitCount, Operation.Bitwise.Shr))

    override fun Ushr(bitCount: Int32): Int64 = Int64(value(bitCount, Operation.Bitwise.Ushr))

    override fun ToByte(): Int8 = Int8(value(NumberConversion.ToByte))

    override fun ToShort(): Int16 = Int16(value(NumberConversion.ToShort))

    override fun RangeTo(other: Int64): Int64Range = Int64Range(value(other, ))

    override fun RangeUntil(other: Int64): Int64Range {
        TODO("Not yet implemented")
    }
}

internal fun Int64(stackValue: StackValue): Int64 = Int64InternalImpl(stackValue)