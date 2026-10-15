@file:Suppress("PropertyName")

package shuttle.client.dsl.literal

import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference

public interface NullLiterals {

    public val Boolean: OptionalReference<BooleanReference>

    public val Byte: OptionalReference<ByteReference>

    public val Short: OptionalReference<ShortReference>

    public val Int: OptionalReference<IntReference>

    public val Long: OptionalReference<LongReference>

    public val Float: OptionalReference<FloatReference>

    public val Double: OptionalReference<DoubleReference>

    public val Char: OptionalReference<CharReference>

    public val String: OptionalReference<StringReference>

    public val ByteArray: OptionalReference<ByteArrayReference>
}
