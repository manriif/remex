package shuttle.client.compiler.numeric

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.numeric.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.Operation

internal interface Float64Internal : Float64, NumericInternal<Float64>

internal class Float64InternalImpl(source: StackValueSource) :
    NumericInternalImpl<Float64>(source),
    Float64Internal {

    override fun Inc(): Float64 = Float64(operate(Operation.Arithmetic.Inc))

    override fun Dec(): Float64 = Float64(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): Float64 = this

    override fun UnaryMinus(): Float64 = Float64(operate(Operation.Arithmetic.Neg))

    override fun Plus(other: Int8): Float64 = Float64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int16): Float64 = Float64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int32): Float64 = Float64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int64): Float64 = Float64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float32): Float64 = Float64(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: Int8): Float64 = Float64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int16): Float64 = Float64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int32): Float64 = Float64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int64): Float64 = Float64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float32): Float64 = Float64(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Sub))

    override fun Times(other: Int8): Float64 = Float64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int16): Float64 = Float64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int32): Float64 = Float64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int64): Float64 = Float64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float32): Float64 = Float64(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Mul))

    override fun Div(other: Int8): Float64 = Float64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int16): Float64 = Float64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int32): Float64 = Float64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int64): Float64 = Float64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Float32): Float64 = Float64(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Div))

    override fun Rem(other: Int8): Float64 = Float64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int16): Float64 = Float64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int32): Float64 = Float64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int64): Float64 = Float64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float32): Float64 = Float64(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Rem))

    override fun RangeTo(other: Float64): Float64Range = Float64Range(this, other.impl)

    override fun RangeUntil(other: Float64): Float64Range = Float64Range(this, other.Dec().impl)
}

internal fun Float64(source: StackValueSource): Float64 = Float64InternalImpl(source)
