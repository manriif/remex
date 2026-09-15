package shuttle.client.compiler.numeric

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.Conversion
import shuttle.client.compiler.numeric.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.Operation

internal interface Int8Internal : Int8, NumericInternal<Int8>

internal class Int8InternalImpl(source: StackValueSource) :
    NumericInternalImpl<Int8>(source),
    Int8Internal {

    override fun Inc(): Int8 = Int8(operate(Operation.Arithmetic.Inc))

    override fun Dec(): Int8 = Int8(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): Int8 = this

    override fun UnaryMinus(): Int8 = Int8(operate(Operation.Arithmetic.Neg))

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

    override fun ToByte(): Int8 = Int8(convert(Conversion.ToByte))

    override fun ToShort(): Int16 = Int16(convert(Conversion.ToShort))

    override fun RangeTo(other: Int8): Int32Range = Int32Range(this, other.impl)

    override fun RangeUntil(other: Int8): Int32Range = Int32Range(this, other.Dec().impl)
}

internal fun Int8(source: StackValueSource): Int8 = Int8InternalImpl(source)
