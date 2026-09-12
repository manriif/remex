package shuttle.client.compiler.numbers

import shuttle.client.compiler.characters.Character
import shuttle.client.compiler.orderables.Orderable

public sealed interface Numeric {

    public fun compareTo(other: Numeric): Int32

    public fun toInt(): Int32

    public fun toLong(): Int64

    public fun toFloat(): Float32

    public fun toDouble(): Float64

    ///////////////////////////////////////////////////////////////////////////
    // Variants
    ///////////////////////////////////////////////////////////////////////////

    public sealed interface Int8 : Numeric, SmallIntConvertible, Orderable<Int8> {

        public operator fun rangeTo(other: Numeric): Int32Range

        public operator fun rangeUntil(other: Numeric): Int32Range

        public fun toChar(): Character
    }

    public sealed interface Int16 : Numeric, SmallIntConvertible, Orderable<Int16> {

        public operator fun rangeTo(other: Numeric): Int32Range

        public operator fun rangeUntil(other: Numeric): Int32Range
    }

    public sealed interface Int32 : Numeric, SmallIntConvertible, Orderable<Int32> {

        public operator fun rangeTo(other: Numeric): Int32Range

        public operator fun rangeUntil(other: Numeric): Int32Range
    }

    public sealed interface Int64 : Numeric, SmallIntConvertible {

        public operator fun rangeTo(other: Numeric): Int64Range

        public operator fun rangeUntil(other: Numeric): Int64Range
    }

    public sealed interface Float32 : Numeric {

        public operator fun rangeTo(other: Numeric): Float32Range

        public operator fun rangeUntil(other: Numeric): Float32Range
    }

    public sealed interface Float64 : Numeric {

        public operator fun rangeTo(other: Numeric): Float64Range

        public operator fun rangeUntil(other: Numeric): Float64Range
    }
}