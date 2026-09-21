package shuttle.client.compiler.number

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.evaluation.TwoSideComparisonEvaluation
import shuttle.client.compiler.number.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.Operation.Comparison.Eq
import shuttle.client.compiler.operation.Operation.Comparison.Gt
import shuttle.client.compiler.operation.Operation.Comparison.Gte
import shuttle.client.compiler.operation.Operation.Comparison.Lt
import shuttle.client.compiler.operation.Operation.Comparison.Lte
import shuttle.client.compiler.operation.Operation.Comparison.Neq
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter
import shuttle.client.imports.Importer

internal class Float32Impl(source: StackValueSource) :
    Float32(),
    NumericInternal<Float32> {

    override fun Inc(): Float32 = Float32(operate(Operation.Arithmetic.Inc))

    override fun Dec(): Float32 = Float32(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): Float32 = this

    override fun UnaryMinus(): Float32 = Float32(operate(Operation.Arithmetic.Neg))

    override fun Plus(other: Int8): Float32 = Float32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int16): Float32 = Float32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int32): Float32 = Float32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Int64): Float32 = Float32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: Int8): Float32 = Float32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int16): Float32 = Float32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int32): Float32 = Float32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Int64): Float32 = Float32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Sub))

    override fun Times(other: Int8): Float32 = Float32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int16): Float32 = Float32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int32): Float32 = Float32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Int64): Float32 = Float32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Mul))

    override fun Div(other: Int8): Float32 = Float32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int16): Float32 = Float32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int32): Float32 = Float32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Int64): Float32 = Float32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Div))

    override fun Rem(other: Int8): Float32 = Float32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int16): Float32 = Float32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int32): Float32 = Float32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Int64): Float32 = Float32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float32): Float32 = Float32(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: Float64): Float64 = Float64(operate(other, Operation.Arithmetic.Rem))

    override fun RangeTo(other: Float32): Float32Range = Float32Range(this, other.impl)

    override fun RangeUntil(other: Float32): Float32Range = Float32Range(this, other.Dec().impl)

    override fun createImporter(): Importer<Float> {
        TODO("Not yet implemented")
    }

    override fun createExport(
        exporter: Exporter,
        block: Block
    ): Export<Float> {
        TODO("Not yet implemented")
    }

    override fun push(block: Block) {
        TODO("Not yet implemented")
    }
}

internal fun Float32(source: StackValueSource): Float32 = Float32Impl(source)
