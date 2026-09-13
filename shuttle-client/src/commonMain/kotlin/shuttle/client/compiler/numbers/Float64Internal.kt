package shuttle.client.compiler.numbers

import shuttle.client.compiler.block.StackValue
import shuttle.client.compiler.operations.Operation

internal interface Float64Internal : Float64, NumericInternal<Float64>

internal class Float64InternalImpl(stackValue: StackValue) :
    NumericInternalImpl<Float64>(stackValue),
    Float64Internal {

    override fun Inc(): Float64 = Float64(value(Operation.Arithmetic.Inc))

    override fun Dec(): Float64 = Float64(value(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): Float64 = this

    override fun UnaryMinus(): Float64 = Float64(value(Operation.Arithmetic.Neg))

    override fun Plus(other: Int8): Float64 = Float64(value(Operation.Arithmetic.Add))

    override fun Plus(other: Int16): Float64 = Float64(value(Operation.Arithmetic.Add))

    override fun Plus(other: Int32): Float64 = Float64(value(Operation.Arithmetic.Add))

    override fun Plus(other: Int64): Float64 = Float64(value(Operation.Arithmetic.Add))

    override fun Plus(other: Float32): Float64 = Float64(value(Operation.Arithmetic.Add))

    override fun Plus(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Add))

    override fun Minus(other: Int8): Float64 = Float64(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Int16): Float64 = Float64(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Int32): Float64 = Float64(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Int64): Float64 = Float64(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Float32): Float64 = Float64(value(Operation.Arithmetic.Sub))

    override fun Minus(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Sub))

    override fun Times(other: Int8): Float64 = Float64(value(Operation.Arithmetic.Mul))

    override fun Times(other: Int16): Float64 = Float64(value(Operation.Arithmetic.Mul))

    override fun Times(other: Int32): Float64 = Float64(value(Operation.Arithmetic.Mul))

    override fun Times(other: Int64): Float64 = Float64(value(Operation.Arithmetic.Mul))

    override fun Times(other: Float32): Float64 = Float64(value(Operation.Arithmetic.Mul))

    override fun Times(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Mul))

    override fun Div(other: Int8): Float64 = Float64(value(Operation.Arithmetic.Div))

    override fun Div(other: Int16): Float64 = Float64(value(Operation.Arithmetic.Div))

    override fun Div(other: Int32): Float64 = Float64(value(Operation.Arithmetic.Div))

    override fun Div(other: Int64): Float64 = Float64(value(Operation.Arithmetic.Div))

    override fun Div(other: Float32): Float64 = Float64(value(Operation.Arithmetic.Div))

    override fun Div(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Div))

    override fun Rem(other: Int8): Float64 = Float64(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Int16): Float64 = Float64(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Int32): Float64 = Float64(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Int64): Float64 = Float64(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Float32): Float64 = Float64(value(Operation.Arithmetic.Rem))

    override fun Rem(other: Float64): Float64 = Float64(value(Operation.Arithmetic.Rem))

    override fun RangeTo(other: Float64): Float64Range {
        TODO("Not yet implemented")
    }

    override fun RangeUntil(other: Float64): Float64Range {
        TODO("Not yet implemented")
    }
}

internal fun Float64(stackValue: StackValue): Float64 = Float64InternalImpl(stackValue)
