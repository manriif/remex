@file:Suppress("FunctionName")

package shuttle.client.compiler.number

import shuttle.client.compiler.enumeration.RangeSource
import shuttle.client.compiler.reference.PrimitiveReference

public sealed class Float32 :
    PrimitiveReference<Float>,
    Numeric<Float32>,
    Floating<Float32>,
    RangeSource<Float32, Float32Range> {

    public abstract fun Plus(other: Int8): Float32

    public operator fun plus(other: Int8): Float32 = Plus(other)

    public abstract fun Plus(other: Int16): Float32

    public operator fun plus(other: Int16): Float32 = Plus(other)

    public abstract fun Plus(other: Int32): Float32

    public operator fun plus(other: Int32): Float32 = Plus(other)

    public abstract fun Plus(other: Int64): Float32

    public operator fun plus(other: Int64): Float32 = Plus(other)

    public abstract fun Plus(other: Float32): Float32

    public operator fun plus(other: Float32): Float32 = Plus(other)

    public abstract fun Plus(other: Float64): Float64

    public operator fun plus(other: Float64): Float64 = Plus(other)

    public abstract fun Minus(other: Int8): Float32

    public operator fun minus(other: Int8): Float32 = Minus(other)

    public abstract fun Minus(other: Int16): Float32

    public operator fun minus(other: Int16): Float32 = Minus(other)

    public abstract fun Minus(other: Int32): Float32

    public operator fun minus(other: Int32): Float32 = Minus(other)

    public abstract fun Minus(other: Int64): Float32

    public operator fun minus(other: Int64): Float32 = Minus(other)

    public abstract fun Minus(other: Float32): Float32

    public operator fun minus(other: Float32): Float32 = Minus(other)

    public abstract fun Minus(other: Float64): Float64

    public operator fun minus(other: Float64): Float64 = Minus(other)

    public abstract fun Times(other: Int8): Float32

    public operator fun times(other: Int8): Float32 = Times(other)

    public abstract fun Times(other: Int16): Float32

    public operator fun times(other: Int16): Float32 = Times(other)

    public abstract fun Times(other: Int32): Float32

    public operator fun times(other: Int32): Float32 = Times(other)

    public abstract fun Times(other: Int64): Float32

    public operator fun times(other: Int64): Float32 = Times(other)

    public abstract fun Times(other: Float32): Float32

    public operator fun times(other: Float32): Float32 = Times(other)

    public abstract fun Times(other: Float64): Float64

    public operator fun times(other: Float64): Float64 = Times(other)

    public abstract fun Div(other: Int8): Float32

    public operator fun div(other: Int8): Float32 = Div(other)

    public abstract fun Div(other: Int16): Float32

    public operator fun div(other: Int16): Float32 = Div(other)

    public abstract fun Div(other: Int32): Float32

    public operator fun div(other: Int32): Float32 = Div(other)

    public abstract fun Div(other: Int64): Float32

    public operator fun div(other: Int64): Float32 = Div(other)

    public abstract fun Div(other: Float32): Float32

    public operator fun div(other: Float32): Float32 = Div(other)

    public abstract fun Div(other: Float64): Float64

    public operator fun div(other: Float64): Float64 = Div(other)

    public abstract fun Rem(other: Int8): Float32

    public operator fun rem(other: Int8): Float32 = Rem(other)

    public abstract fun Rem(other: Int16): Float32

    public operator fun rem(other: Int16): Float32 = Rem(other)

    public abstract fun Rem(other: Int32): Float32

    public operator fun rem(other: Int32): Float32 = Rem(other)

    public abstract fun Rem(other: Int64): Float32

    public operator fun rem(other: Int64): Float32 = Rem(other)

    public abstract fun Rem(other: Float32): Float32

    public operator fun rem(other: Float32): Float32 = Rem(other)

    public abstract fun Rem(other: Float64): Float64

    public operator fun rem(other: Float64): Float64 = Rem(other)
}