@file:Suppress("FunctionName")

package shuttle.client.dsl.reference.capability

import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference

public interface IntPromoting : IntegerNarrowable {

    public fun Plus(other: ByteReference): IntReference

    public operator fun plus(other: ByteReference): IntReference = Plus(other)

    public fun Plus(other: ShortReference): IntReference

    public operator fun plus(other: ShortReference): IntReference = Plus(other)

    public fun Plus(other: IntReference): IntReference

    public operator fun plus(other: IntReference): IntReference = Plus(other)

    public fun Plus(other: LongReference): LongReference

    public operator fun plus(other: LongReference): LongReference = Plus(other)

    public fun Plus(other: FloatReference): FloatReference

    public operator fun plus(other: FloatReference): FloatReference = Plus(other)

    public fun Plus(other: DoubleReference): DoubleReference

    public operator fun plus(other: DoubleReference): DoubleReference = Plus(other)

    public fun Minus(other: ByteReference): IntReference

    public operator fun minus(other: ByteReference): IntReference = Minus(other)

    public fun Minus(other: ShortReference): IntReference

    public operator fun minus(other: ShortReference): IntReference = Minus(other)

    public fun Minus(other: IntReference): IntReference

    public operator fun minus(other: IntReference): IntReference = Minus(other)

    public fun Minus(other: LongReference): LongReference

    public operator fun minus(other: LongReference): LongReference = Minus(other)

    public fun Minus(other: FloatReference): FloatReference

    public operator fun minus(other: FloatReference): FloatReference = Minus(other)

    public fun Minus(other: DoubleReference): DoubleReference

    public operator fun minus(other: DoubleReference): DoubleReference = Minus(other)

    public fun Times(other: ByteReference): IntReference

    public operator fun times(other: ByteReference): IntReference = Times(other)

    public fun Times(other: ShortReference): IntReference

    public operator fun times(other: ShortReference): IntReference = Times(other)

    public fun Times(other: IntReference): IntReference

    public operator fun times(other: IntReference): IntReference = Times(other)

    public fun Times(other: LongReference): LongReference

    public operator fun times(other: LongReference): LongReference = Times(other)

    public fun Times(other: FloatReference): FloatReference

    public operator fun times(other: FloatReference): FloatReference = Times(other)

    public fun Times(other: DoubleReference): DoubleReference

    public operator fun times(other: DoubleReference): DoubleReference = Times(other)

    public fun Div(other: ByteReference): IntReference

    public operator fun div(other: ByteReference): IntReference = Div(other)

    public fun Div(other: ShortReference): IntReference

    public operator fun div(other: ShortReference): IntReference = Div(other)

    public fun Div(other: IntReference): IntReference

    public operator fun div(other: IntReference): IntReference = Div(other)

    public fun Div(other: LongReference): LongReference

    public operator fun div(other: LongReference): LongReference = Div(other)

    public fun Div(other: FloatReference): FloatReference

    public operator fun div(other: FloatReference): FloatReference = Div(other)

    public fun Div(other: DoubleReference): DoubleReference

    public operator fun div(other: DoubleReference): DoubleReference = Div(other)

    public fun Rem(other: ByteReference): IntReference

    public operator fun rem(other: ByteReference): IntReference = Rem(other)

    public fun Rem(other: ShortReference): IntReference

    public operator fun rem(other: ShortReference): IntReference = Rem(other)

    public fun Rem(other: IntReference): IntReference

    public operator fun rem(other: IntReference): IntReference = Rem(other)

    public fun Rem(other: LongReference): LongReference

    public operator fun rem(other: LongReference): LongReference = Rem(other)

    public fun Rem(other: FloatReference): FloatReference

    public operator fun rem(other: FloatReference): FloatReference = Rem(other)

    public fun Rem(other: DoubleReference): DoubleReference

    public operator fun rem(other: DoubleReference): DoubleReference = Rem(other)
}