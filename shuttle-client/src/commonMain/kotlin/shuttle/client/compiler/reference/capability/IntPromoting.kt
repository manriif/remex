@file:Suppress("FunctionName")

package shuttle.client.compiler.reference.capability

import shuttle.reference.ByteReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.ShortReference

internal interface IntPromoting : IntegerNarrowable {

    fun Plus(other: ByteReference): IntReference

    fun Plus(other: ShortReference): IntReference

    fun Plus(other: IntReference): IntReference

    fun Plus(other: LongReference): LongReference

    fun Plus(other: FloatReference): FloatReference

    fun Plus(other: DoubleReference): DoubleReference

    fun Minus(other: ByteReference): IntReference

    fun Minus(other: ShortReference): IntReference

    fun Minus(other: IntReference): IntReference

    fun Minus(other: LongReference): LongReference

    fun Minus(other: FloatReference): FloatReference

    fun Minus(other: DoubleReference): DoubleReference

    fun Times(other: ByteReference): IntReference

    fun Times(other: ShortReference): IntReference

    fun Times(other: IntReference): IntReference

    fun Times(other: LongReference): LongReference

    fun Times(other: FloatReference): FloatReference

    fun Times(other: DoubleReference): DoubleReference

    fun Div(other: ByteReference): IntReference

    fun Div(other: ShortReference): IntReference

    fun Div(other: IntReference): IntReference

    fun Div(other: LongReference): LongReference

    fun Div(other: FloatReference): FloatReference

    fun Div(other: DoubleReference): DoubleReference

    fun Rem(other: ByteReference): IntReference

    fun Rem(other: ShortReference): IntReference

    fun Rem(other: IntReference): IntReference

    fun Rem(other: LongReference): LongReference

    fun Rem(other: FloatReference): FloatReference

    fun Rem(other: DoubleReference): DoubleReference

}