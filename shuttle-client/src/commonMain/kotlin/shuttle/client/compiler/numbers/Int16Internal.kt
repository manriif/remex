package shuttle.client.compiler.numbers

import shuttle.client.compiler.block.StackValue
import shuttle.client.compiler.operations.Operation

internal interface Int16Internal : Int16, NumericInternal<Int16>

internal class Int16InternalImpl(stackValue: StackValue) :
    NumericInternalImpl<Int16>(stackValue),
    Int16Internal {

    override fun Inc(): Int16 = Int16(value(Operation.Arithmetic.Inc))

    override fun Dec(): Int16 = Int16(value(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): Int16 = this

    override fun UnaryMinus(): Int16 = Int16(value(Operation.Arithmetic.Neg))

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

    override fun ToByte(): Int8 = Int8(value(NumberConversion.ToByte))

    override fun ToShort(): Int16 = Int16(value(NumberConversion.ToShort))

    override fun RangeTo(other: Int16): Int32Range {
        TODO("Not yet implemented")
    }

    override fun RangeUntil(other: Int16): Int32Range {
        TODO("Not yet implemented")
    }
}

internal fun Int16(stackValue: StackValue): Int16 = Int16InternalImpl(stackValue)
