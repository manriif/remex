package shuttle.client.compiler.numbers

import shuttle.client.compiler.characters.Character
import shuttle.client.compiler.block.StackValue
import shuttle.client.compiler.operations.Operation

internal interface Int32Internal : Int32, NumericInternal<Int32>

internal class Int32InternalImpl(stackValue: StackValue) :
    NumericInternalImpl<Int32>(stackValue),
    Int32Internal {

    override fun Inc(): Int32 = Int32(value(Operation.Arithmetic.Inc))

    override fun Dec(): Int32 = Int32(value(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): Int32 = this

    override fun UnaryMinus(): Int32 = Int32(value(Operation.Arithmetic.Neg))

    override fun Plus(other: Int8): Int32 = Int32(value(Operation.Arithmetic.Add))

    override fun Plus(other: Int16): Int32 = Int32(value(Operation.Arithmetic.Add))

    override fun Plus(other: Int32): Int32 = Int32(value(Operation.Arithmetic.Add))

    override fun Plus(other: Int64): Int64 = Int64(value(Operation.Arithmetic.Add))

    override fun Plus(other: Float32): Float32 = Float32(value(Operation.Arithmetic.Add))

    override fun Plus(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Add))

    override fun Minus(other: Int8): Int32 = Int32(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Int16): Int32 = Int32(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Int32): Int32 = Int32(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Int64): Int64 = Int64(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Float32): Float32 = Float32(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Sub))

    override fun Times(other: Int8): Int32 = Int32(value(Operation.Arithmetic.Mul))

    override fun Times(other: Int16): Int32 = Int32(value(Operation.Arithmetic.Mul))

    override fun Times(other: Int32): Int32 = Int32(value(Operation.Arithmetic.Mul))

    override fun Times(other: Int64): Int64 = Int64(value(Operation.Arithmetic.Mul))

    override fun Times(other: Float32): Float32 = Float32(value(Operation.Arithmetic.Mul))

    override fun Times(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Mul))

    override fun Div(other: Int8): Int32 = Int32(value(Operation.Arithmetic.Div))

    override fun Div(other: Int16): Int32 = Int32(value(Operation.Arithmetic.Div))

    override fun Div(other: Int32): Int32 = Int32(value(Operation.Arithmetic.Div))

    override fun Div(other: Int64): Int64 = Int64(value(Operation.Arithmetic.Div))

    override fun Div(other: Float32): Float32 = Float32(value(Operation.Arithmetic.Div))

    override fun Div(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Div))

    override fun Rem(other: Int8): Int32 = Int32(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Int16): Int32 = Int32(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Int32): Int32 = Int32(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Int64): Int64 = Int64(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Float32): Float32 = Float32(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Rem))

    override fun And(): Int32 = Int32(value(Operation.Bitwise.And))

    override fun Or(): Int32 = Int32(value(Operation.Bitwise.Or))

    override fun Xor(): Int32 = Int32(value(Operation.Bitwise.Xor))

    override fun Inv(): Int32 = Int32(value(Operation.Bitwise.Not))

    override fun Shl(bitCount: Int32): Int32 = Int32(value(Operation.Bitwise.Shl))

    override fun Shr(bitCount: Int32): Int32 = Int32(value(Operation.Bitwise.Shr))

    override fun Ushr(bitCount: Int32): Int32 = Int32(value(Operation.Bitwise.Ushr))

    override fun ToByte(): Int8 = Int8(value(NumberConversion.ToByte))

    override fun ToShort(): Int16 = Int16(value(NumberConversion.ToShort))

    override fun ToChar(): Character {
        TODO("Not yet implemented")
    }

    override fun RangeTo(other: Int32): Int32Range {
        TODO("Not yet implemented")
    }

    override fun RangeUntil(other: Int32): Int32Range {
        TODO("Not yet implemented")
    }
}

internal fun Int32(stackValue: StackValue): Int32 = Int32InternalImpl(stackValue)
