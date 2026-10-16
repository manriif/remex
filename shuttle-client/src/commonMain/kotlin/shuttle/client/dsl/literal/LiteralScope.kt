@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.literal

import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference

@BlockDsl
public interface LiteralScope {

    public val Null: NullLiterals

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    public fun Literal(value: Boolean): BooleanReference

    public fun Literal(value: Byte): ByteReference

    public fun Literal(value: Short): ShortReference

    public fun Literal(value: Int): IntReference

    public fun Literal(value: Long): LongReference

    public fun Literal(value: Float): FloatReference

    public fun Literal(value: Double): DoubleReference

    public fun Literal(value: Char): CharReference

    public fun Literal(value: String): StringReference

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    public fun Literal(value: Boolean?): OptionalReference<BooleanReference>

    public fun Literal(value: Byte?): OptionalReference<ByteReference>

    public fun Literal(value: Short?): OptionalReference<ShortReference>

    public fun Literal(value: Int?): OptionalReference<IntReference>

    public fun Literal(value: Long?): OptionalReference<LongReference>

    public fun Literal(value: Float?): OptionalReference<FloatReference>

    public fun Literal(value: Double?): OptionalReference<DoubleReference>

    public fun Literal(value: Char?): OptionalReference<CharReference>

    public fun Literal(value: String?): OptionalReference<StringReference>
}